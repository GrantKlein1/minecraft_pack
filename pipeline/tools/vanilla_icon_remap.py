#!/usr/bin/env python3
"""Remap a vanilla 16x16 item icon onto voidsteel.gpl without changing its silhouette.

Vanilla PNGs are read from the Loom-cached client jar (extracted to build-art/vanilla_bases/).

Example:
  py pipeline/tools/vanilla_icon_remap.py pipeline/recipes/icons/voidsteel_helmet.yaml
"""
from __future__ import annotations

import argparse
import glob
import os
import sys
import zipfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from PIL import Image  # noqa: E402

import mclib  # noqa: E402
import pixelize  # noqa: E402

VANILLA_EXTRACT_DIR = "build-art/vanilla_bases"
JAR_ITEM_PREFIX = "assets/minecraft/textures/item/"


def lum(c: tuple[int, int, int]) -> float:
    return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


def load_recipe(path: str) -> dict:
    return mclib.load_yaml(path)


def gradle_home() -> str:
    return os.environ.get("GRADLE_USER_HOME", os.path.expanduser("~/.gradle"))


def _jar_has_item_textures(jar_path: str) -> bool:
    probe = f"{JAR_ITEM_PREFIX}iron_ingot.png"
    try:
        with zipfile.ZipFile(jar_path, "r") as zf:
            return probe in zf.namelist()
    except (OSError, zipfile.BadZipFile):
        return False


def find_client_jar(root: str, mc_version: str) -> str | None:
    """Locate the merged/client Minecraft jar in the Fabric Loom Gradle cache."""
    gh = gradle_home()
    needles = (mc_version, mc_version.replace(".", "_"))
    patterns = [
        os.path.join(gh, "caches", "fabric-loom", "**", f"minecraft-{mc_version}-client.jar"),
        os.path.join(gh, "caches", "fabric-loom", "**", f"minecraft-{mc_version}.jar"),
        os.path.join(gh, "caches", "fabric-loom", "**", f"*minecraft*{mc_version}*client*.jar"),
        os.path.join(gh, "caches", "fabric-loom", "**", f"*minecraft*{mc_version}*.jar"),
        os.path.join(gh, "caches", "fabric-loom", "**", "minecraft-*-client.jar"),
        os.path.join(gh, "caches", "modules-2", "files-2.1", "com.mojang", "minecraft", "**", "*.jar"),
        os.path.join(root, ".gradle", "loom-cache", "**", "*.jar"),
        os.path.join(root, "build", "loom-cache", "**", "*.jar"),
    ]
    hits: list[str] = []
    for pat in patterns:
        hits.extend(glob.glob(pat, recursive=True))
    hits = [p for p in hits if os.path.isfile(p) and _jar_has_item_textures(p)]
    if not hits:
        return None

    def score(path: str) -> tuple[int, int, int]:
        name = path.lower()
        ver = sum(1 for n in needles if n.lower() in name)
        clientish = 1 if "client" in name else 0
        return (ver, clientish, -len(path))

    hits.sort(key=score, reverse=True)
    return hits[0]


def read_mc_version(root: str) -> str:
    props = os.path.join(root, "gradle.properties")
    if not os.path.isfile(props):
        return "26.3"
    with open(props, encoding="utf-8") as f:
        for line in f:
            line = line.strip()
            if line.startswith("minecraft_version="):
                return line.split("=", 1)[1].strip()
    return "26.3"


def extract_vanilla_from_jar(jar_path: str, item_name: str, out_dir: str) -> str:
    """Extract assets/minecraft/textures/item/<item_name> into out_dir (gitignored)."""
    os.makedirs(out_dir, exist_ok=True)
    arc = f"{JAR_ITEM_PREFIX}{item_name}"
    out_path = os.path.join(out_dir, item_name)
    with zipfile.ZipFile(jar_path, "r") as zf:
        try:
            data = zf.read(arc)
        except KeyError as e:
            raise SystemExit(
                f"{arc!r} not in {jar_path}. Run .\\gradlew.bat compileJava once so Loom caches the client jar."
            ) from e
    with open(out_path, "wb") as f:
        f.write(data)
    return out_path


def ensure_vanilla_texture(recipe: dict, root: str) -> str:
    rel = recipe.get("vanilla")
    if not rel:
        sys.exit("recipe needs vanilla: item PNG name, e.g. diamond_helmet.png")
    if os.path.isabs(rel) and os.path.isfile(rel):
        return rel
    extract_dir = os.path.join(root, VANILLA_EXTRACT_DIR)
    cached = os.path.join(extract_dir, os.path.basename(rel))
    if os.path.isfile(cached):
        return cached
    mc = recipe.get("minecraft_version") or read_mc_version(root)
    jar = find_client_jar(root, mc)
    if not jar:
        sys.exit(
            "No Loom client jar in Gradle cache. Run .\\gradlew.bat compileJava (or build) once, "
            f"then re-run this script. Expected minecraft_version={mc!r} under {gradle_home()}/caches/fabric-loom/"
        )
    return extract_vanilla_from_jar(jar, os.path.basename(rel), extract_dir)


def palette_from_recipe(recipe: dict, root: str) -> list[tuple[int, int, int]]:
    pal_path = recipe.get("palette", "pipeline/palettes/voidsteel.gpl")
    if not os.path.isabs(pal_path):
        pal_path = os.path.join(root, pal_path)
    cols = list(pixelize.load_palette(pal_path))
    subset = recipe.get("remap_subset")
    if subset:
        want = {pixelize.parse_hex(h) if isinstance(h, str) else tuple(h[:3]) for h in subset}
        cols = [c for c in cols if c in want]
        if not cols:
            sys.exit(f"remap_subset {subset!r} matched no colours in {pal_path}")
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


def remap_icon(recipe: dict, root: str, out_path: str | None = None) -> tuple[Image.Image, str]:
    vanilla_path = ensure_vanilla_texture(recipe, root)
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
    return out, vanilla_path


def prefetch_dawnforged_vanilla_bases(root: str) -> None:
    """Extract vanilla item PNGs for Dawnforged remap recipes (CI art gates)."""
    icons = os.path.join(root, "pipeline", "recipes", "icons")
    if not os.path.isdir(icons):
        return
    keys = ("dawnsteel", "sunheart", "sun_shard")
    for name in sorted(os.listdir(icons)):
        if not name.endswith(".yaml") or not any(k in name for k in keys):
            continue
        recipe_path = os.path.join(icons, name)
        recipe = load_recipe(recipe_path)
        if not recipe.get("vanilla"):
            continue
        ensure_vanilla_texture(recipe, root)
        print(f"cached vanilla base for {recipe.get('id', name)}")


def silhouette_ok(base: Image.Image, cand: Image.Image) -> tuple[bool, int, int]:
    missing = extra = 0
    for y in range(16):
        for x in range(16):
            b = base.getpixel((x, y))[3] > 0
            c = cand.getpixel((x, y))[3] > 0
            if b and not c:
                missing += 1
            elif c and not b:
                extra += 1
    return missing == 0 and extra == 0, missing, extra


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description="Vanilla-base icon remap (silhouette-preserving)")
    ap.add_argument("recipe", help="YAML recipe under pipeline/recipes/icons/")
    ap.add_argument("--root", default=".", help="mod repo root")
    ap.add_argument("--check-only", action="store_true", help="verify output silhouette vs vanilla")
    a = ap.parse_args(argv)
    root = os.path.abspath(a.root)
    recipe_path = os.path.join(root, a.recipe) if not os.path.isabs(a.recipe) else a.recipe
    recipe = load_recipe(recipe_path)
    vanilla_path = ensure_vanilla_texture(recipe, root)
    base = Image.open(vanilla_path).convert("RGBA")
    if base.size != (16, 16):
        base = base.resize((16, 16), Image.NEAREST)
    out, vanilla_path = remap_icon(recipe, root)
    ok, miss, ext = silhouette_ok(base, out)
    rid = recipe.get("id", os.path.splitext(os.path.basename(a.recipe))[0])
    print(f"{rid}: vanilla {os.path.basename(vanilla_path)} -> {recipe.get('output', '(memory)')}")
    print(f"  silhouette: {'OK' if ok else 'FAIL'} (missing {miss}, extra {ext})")
    return 2 if not ok else 0


if __name__ == "__main__":
    raise SystemExit(main())