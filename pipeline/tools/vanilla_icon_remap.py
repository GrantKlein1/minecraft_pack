#!/usr/bin/env python3
"""Remap a vanilla 16x16 item icon onto the Void palette without changing its silhouette.

Workflow (armor icons and shard):
  1. Start from vanilla texture (client jar or art/vanilla_bases/).
  2. Rank each distinct source colour by luma and map to the palette in the same rank order.
  3. Apply a small list of hand-placed detail pixels (rivets, trim, glow cracks).
  4. Silhouette (opaque pixel set) must match the vanilla base exactly.

Example:
  py pipeline/tools/vanilla_icon_remap.py pipeline/recipes/icons/voidsteel_helmet.yaml
"""
from __future__ import annotations

import argparse
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from PIL import Image  # noqa: E402

import mclib  # noqa: E402
import pixelize  # noqa: E402


def lum(c: tuple[int, int, int]) -> float:
    return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


def load_recipe(path: str) -> dict:
    return mclib.load_yaml(path)


def resolve_vanilla(recipe: dict, root: str) -> str:
    rel = recipe.get("vanilla")
    if not rel:
        sys.exit("recipe needs vanilla: path under art/vanilla_bases/ or absolute")
    if os.path.isabs(rel):
        return rel
    for base in (
        os.path.join(root, "art", "vanilla_bases", rel),
        os.path.join(root, rel),
    ):
        if os.path.isfile(base):
            return base
    sys.exit(f"vanilla texture not found for {rel!r}")


def palette_from_recipe(recipe: dict, root: str) -> list[tuple[int, int, int]]:
    pal_path = recipe.get("palette", "pipeline/palettes/voidsteel.gpl")
    if not os.path.isabs(pal_path):
        pal_path = os.path.join(root, pal_path)
    cols = list(pixelize.load_palette(pal_path))
    extra = recipe.get("palette_extra") or []
    for hx in extra:
        c = pixelize.parse_hex(hx) if isinstance(hx, str) else tuple(hx)
        if c not in cols:
            cols.append(c)
    return cols


def build_color_map(
    im: Image.Image, palette: list[tuple[int, int, int]]
) -> dict[tuple[int, int, int], tuple[int, int, int]]:
    src_cols: set[tuple[int, int, int]] = set()
    px = im.load()
    w, h = im.size
    for y in range(h):
        for x in range(w):
            c = px[x, y]
            if c[3] >= 128:
                src_cols.add(c[:3])
    if not src_cols:
        sys.exit("vanilla image has no opaque pixels")
    ranked_src = sorted(src_cols, key=lum)
    ranked_pal = sorted(palette, key=lum)
    n_src, n_pal = len(ranked_src), len(ranked_pal)
    mapping: dict[tuple[int, int, int], tuple[int, int, int]] = {}
    for i, sc in enumerate(ranked_src):
        j = round(i * (n_pal - 1) / max(1, n_src - 1))
        mapping[sc] = ranked_pal[j]
    return mapping


def apply_details(im: Image.Image, details: list, silhouette: set[tuple[int, int]]) -> int:
    if not details:
        return 0
    px = im.load()
    n = 0
    for entry in details:
        if len(entry) < 3:
            continue
        x, y = int(entry[0]), int(entry[1])
        colour = pixelize.parse_hex(entry[2]) if isinstance(entry[2], str) else tuple(entry[2][:3])
        if (x, y) not in silhouette:
            continue
        px[x, y] = colour + (255,)
        n += 1
    return n


def remap_icon(recipe: dict, root: str, out_path: str | None = None) -> Image.Image:
    vanilla_path = resolve_vanilla(recipe, root)
    base = Image.open(vanilla_path).convert("RGBA")
    if base.size != (16, 16):
        base = base.resize((16, 16), Image.NEAREST)
    palette = palette_from_recipe(recipe, root)
    color_map = build_color_map(base, palette)
    silhouette = {(x, y) for y in range(16) for x in range(16) if base.getpixel((x, y))[3] >= 128}
    out = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    bpx = base.load()
    opx = out.load()
    for y in range(16):
        for x in range(16):
            c = bpx[x, y]
            if c[3] < 128:
                continue
            opx[x, y] = color_map.get(c[:3], c[:3]) + (255,)
    apply_details(out, recipe.get("details") or [], silhouette)
    dest = out_path or recipe.get("output")
    if dest:
        if not os.path.isabs(dest):
            dest = os.path.join(root, dest)
        mclib.ensure_dir(dest)
        out.save(dest, optimize=True)
    return out


def silhouette_ok(base: Image.Image, cand: Image.Image) -> tuple[bool, int, int, int]:
    """Return (ok, missing_opaque, extra_opaque, total_mismatch)."""
    missing = extra = 0
    for y in range(16):
        for x in range(16):
            b = base.getpixel((x, y))[3] > 0
            c = cand.getpixel((x, y))[3] > 0
            if b and not c:
                missing += 1
            elif c and not b:
                extra += 1
    ok = missing == 0 and extra == 0
    return ok, missing, extra, missing + extra


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description="Vanilla-base icon remap (silhouette-preserving)")
    ap.add_argument("recipe", help="YAML recipe under pipeline/recipes/icons/")
    ap.add_argument("--root", default=".", help="mod repo root")
    ap.add_argument("--check-only", action="store_true", help="verify output silhouette vs vanilla")
    a = ap.parse_args(argv)
    root = os.path.abspath(a.root)
    recipe = load_recipe(os.path.join(root, a.recipe) if not os.path.isabs(a.recipe) else a.recipe)
    vanilla_path = resolve_vanilla(recipe, root)
    base = Image.open(vanilla_path).convert("RGBA")
    if base.size != (16, 16):
        base = base.resize((16, 16), Image.NEAREST)
    out = remap_icon(recipe, root)
    ok, miss, ext, tot = silhouette_ok(base, out)
    rid = recipe.get("id", os.path.splitext(os.path.basename(a.recipe))[0])
    print(f"{rid}: vanilla {os.path.basename(vanilla_path)} -> {recipe.get('output', '(memory)')}")
    print(f"  silhouette: {'OK' if ok else 'FAIL'} (missing {miss}, extra {ext})")
    if not ok:
        return 2
    if a.check_only:
        return 0
    return 0


if __name__ == "__main__":
    raise SystemExit(main())