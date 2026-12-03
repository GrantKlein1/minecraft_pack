#!/usr/bin/env python3
"""Hard gates for installed voidarsenal textures and icon recipes (CI + make_assets)."""
from __future__ import annotations

import argparse
import glob
import hashlib
import os
import sys
from collections import defaultdict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from PIL import Image  # noqa: E402

import mclib  # noqa: E402

ROOT_DEFAULT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
ASSETS_ITEM = "src/main/resources/assets/voidarsenal/textures/item"
ASSETS_BLOCK = "src/main/resources/assets/voidarsenal/textures/block"
RECIPE_GLOB = "pipeline/recipes/icons/*.yaml"
VANILLA_DIR = "build-art/vanilla_bases"

# Dawnforged 16x16 item icons that must pass depth / uniqueness gates
DAWNFORGED_ICONS = [
    "sun_shard.png",
    "dawnsteel_ingot.png",
    "sunheart_core.png",
    "dawnsteel_helmet.png",
    "dawnsteel_chestplate.png",
    "dawnsteel_leggings.png",
    "dawnsteel_boots.png",
    "sunheart_helmet.png",
    "sunheart_chestplate.png",
    "sunheart_leggings.png",
    "sunheart_boots.png",
]

PAIRED_ITEMS = [
    ("dawnsteel_helmet.png", "sunheart_helmet.png"),
    ("dawnsteel_chestplate.png", "sunheart_chestplate.png"),
    ("dawnsteel_leggings.png", "sunheart_leggings.png"),
    ("dawnsteel_boots.png", "sunheart_boots.png"),
]

MIN_OPAQUE_COLORS = 8
MAX_PIXEL_SIMILARITY = 0.90
ICON_SIZE = 16


def _opaque_colors(path: str) -> int:
    im = Image.open(path).convert("RGBA")
    if im.size != (16, 16):
        im = im.resize((16, 16), Image.NEAREST)
    cols = {px[:3] for px in im.getdata() if px[3] > 0}
    return len(cols)


def _pixels(im: Image.Image) -> list[tuple[int, int, int, int]]:
    im = im.convert("RGBA").resize((16, 16), Image.NEAREST)
    return list(im.getdata())


def pixel_similarity(a: str, b: str) -> float:
    """Fraction of canvas pixels that match exactly (including alpha)."""
    pa, pb = _pixels(Image.open(a)), _pixels(Image.open(b))
    if len(pa) != len(pb):
        return 0.0
    same = sum(1 for x, y in zip(pa, pb) if x == y)
    return same / len(pa)


def gate_min_colors(root: str) -> list[str]:
    errs = []
    for name in DAWNFORGED_ICONS:
        path = os.path.join(root, ASSETS_ITEM, name)
        if not os.path.isfile(path):
            errs.append(f"missing installed icon: {name}")
            continue
        n = _opaque_colors(path)
        if n < MIN_OPAQUE_COLORS:
            errs.append(f"{name}: only {n} opaque colours (need >={MIN_OPAQUE_COLORS})")
    return errs


def gate_no_duplicates(root: str) -> list[str]:
    errs = []
    item_dir = os.path.join(root, ASSETS_ITEM)
    paths = {n: os.path.join(item_dir, n) for n in DAWNFORGED_ICONS}
    for a, b in PAIRED_ITEMS:
        pa, pb = paths.get(a), paths.get(b)
        if not pa or not pb or not (os.path.isfile(pa) and os.path.isfile(pb)):
            continue
        if open(pa, "rb").read() == open(pb, "rb").read():
            errs.append(f"{a} and {b} are byte-identical")
        sim = pixel_similarity(pa, pb)
        if sim > MAX_PIXEL_SIMILARITY:
            errs.append(f"{a} vs {b}: {sim:.1%} pixel match (max {MAX_PIXEL_SIMILARITY:.0%})")
    seen: dict[str, str] = {}
    for name, path in paths.items():
        if not os.path.isfile(path):
            continue
        digest = hashlib.md5(open(path, "rb").read()).hexdigest()
        if digest in seen:
            errs.append(f"{name} duplicates {seen[digest]} (md5)")
        seen[digest] = name
    return errs


def gate_dawnblade_art(root: str) -> list[str]:
    errs = []
    concept_b = os.path.join(root, "art", "dawnblade", "gen", "concept_b.png")
    if not os.path.isfile(concept_b):
        errs.append("missing art base art/dawnblade/gen/concept_b.png")
    tex = os.path.join(root, ASSETS_ITEM, "dawnblade.png")
    if not os.path.isfile(tex):
        errs.append("missing installed dawnblade.png (run make_assets + generate_dawnblade_visual_assets)")
        return errs
    im = Image.open(tex).convert("RGBA")
    if im.height < ICON_SIZE * 8:
        errs.append("dawnblade.png must be 8-frame vertical strip (height >= 128)")
    else:
        digests = set()
        for frame in range(8):
            crop = im.crop((0, frame * ICON_SIZE, ICON_SIZE, (frame + 1) * ICON_SIZE))
            if unique_colors(crop) < MIN_OPAQUE_COLORS:
                errs.append(f"dawnblade frame {frame}: only {unique_colors(crop)} opaque colours")
            d = hashlib.md5(crop.tobytes()).hexdigest()
            if d in digests:
                errs.append(f"dawnblade frame {frame}: duplicate frame md5")
            digests.add(d)
    contact = os.path.join(root, "art", "dawnblade_contact_sheet.png")
    if not os.path.isfile(contact):
        errs.append("missing art/dawnblade_contact_sheet.png")
    return errs


def unique_colors(im: Image.Image) -> int:
    return len({px[:3] for px in im.getdata() if px[3] > 0})


def gate_concept_md5(root: str) -> list[str]:
    errs = []
    for gen_dir in glob.glob(os.path.join(root, "art", "**", "gen"), recursive=True):
        if not os.path.isdir(gen_dir):
            continue
        rel = os.path.relpath(gen_dir, root)
        if "dawn" not in rel.lower() and "sun_" not in rel and "sunheart" not in rel:
            continue
        by_hash: dict[str, str] = {}
        for pat in ("*.png", "*.jpg", "*.jpeg", "*.webp"):
            for path in glob.glob(os.path.join(gen_dir, pat)):
                digest = hashlib.md5(open(path, "rb").read()).hexdigest()
                if digest in by_hash:
                    errs.append(f"duplicate concept md5 in {rel}: {os.path.basename(path)} == {by_hash[digest]}")
                by_hash[digest] = os.path.basename(path)
    return errs


def gate_vanilla_bases(root: str) -> list[str]:
    errs = []
    recipes = sorted(glob.glob(os.path.join(root, RECIPE_GLOB)))
    dawn_recipes = [
        r
        for r in recipes
        if any(x in os.path.basename(r) for x in ("dawnsteel", "sunheart", "sun_shard"))
    ]
    base_dir = os.path.join(root, VANILLA_DIR)
    if dawn_recipes and (not os.path.isdir(base_dir) or not os.listdir(base_dir)):
        errs.append(
            f"{VANILLA_DIR}/ is missing or empty but {len(dawn_recipes)} vanilla-remap recipes exist "
            "(run ./gradlew compileJava once so Loom extracts client item PNGs)"
        )
        return errs
    for recipe_path in dawn_recipes:
        recipe = mclib.load_yaml(recipe_path)
        vanilla = recipe.get("vanilla")
        if not vanilla:
            continue
        cached = os.path.join(base_dir, os.path.basename(vanilla))
        if not os.path.isfile(cached):
            errs.append(f"{recipe.get('id')}: vanilla base missing {cached}")
    return errs


def gate_halo_sentinel_art(root: str) -> list[str]:
    errs = []
    for rel in (
        "art/halo_sentinel/gen/concept_c.png",
        "art/halo_sentinel/gen/texture_ref.png",
        "art/halo_sentinel/gen/turnaround_ref.png",
    ):
        if not os.path.isfile(os.path.join(root, rel)):
            errs.append(f"missing art base {rel}")
    contact = os.path.join(root, "art/halo_sentinel_contact_sheet.png")
    if not os.path.isfile(contact):
        errs.append("missing art/halo_sentinel_contact_sheet.png")
    tex = os.path.join(root, "src/main/resources/assets/voidarsenal/textures/entity/halo_sentinel.png")
    stalker = os.path.join(root, "src/main/resources/assets/voidarsenal/textures/entity/hollow_stalker.png")
    if not os.path.isfile(tex):
        errs.append("missing installed textures/entity/halo_sentinel.png (run generate_halo_sentinel_mob_assets.py --install)")
        return errs
    im = Image.open(tex).convert("RGBA")
    cols = {px[:3] for px in im.getdata() if px[3] > 0}
    if len(cols) < MIN_OPAQUE_COLORS:
        errs.append(f"halo_sentinel.png: only {len(cols)} opaque colours (need >={MIN_OPAQUE_COLORS})")
    if os.path.isfile(stalker) and open(tex, "rb").read() == open(stalker, "rb").read():
        errs.append("halo_sentinel.png is byte-identical to hollow_stalker.png")
    return errs


def run_all(root: str, *, check_vanilla: bool) -> int:
    errors: list[str] = []
    errors += gate_min_colors(root)
    errors += gate_no_duplicates(root)
    errors += gate_dawnblade_art(root)
    errors += gate_halo_sentinel_art(root)
    errors += gate_concept_md5(root)
    if check_vanilla:
        errors += gate_vanilla_bases(root)
    if errors:
        print("ART QUALITY GATES FAILED:", file=sys.stderr)
        for e in errors:
            print(f"  - {e}", file=sys.stderr)
        return 1
    print("art quality gates: OK")
    return 0


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description="Fail on flat/duplicate Dawnforged art or missing vanilla bases")
    ap.add_argument("--root", default=ROOT_DEFAULT)
    ap.add_argument(
        "--skip-vanilla-bases",
        action="store_true",
        help="skip vanilla_bases check (local dev without Loom cache)",
    )
    a = ap.parse_args(argv)
    return run_all(a.root, check_vanilla=not a.skip_vanilla_bases)


if __name__ == "__main__":
    raise SystemExit(main())