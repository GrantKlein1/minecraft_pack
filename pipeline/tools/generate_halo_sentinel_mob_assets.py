#!/usr/bin/env python3
"""Build Halo Sentinel mob assets from YAML + v2 art bases (concept_a, turnaround_ref)."""
from __future__ import annotations

import argparse
import hashlib
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from PIL import Image  # noqa: E402

import mob_build  # noqa: E402
from mclib import load_yaml, parse_hex  # noqa: E402

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
SPEC = os.path.join(ROOT, "content/specs/mobs/halo_sentinel.yaml")
OUT = os.path.join(ROOT, "build-art/halo_sentinel")

SKY_BLUE = (126, 200, 232)
GOLD = (212, 175, 55)
IVORY = (242, 232, 216)


def require_art_bases(spec: dict, root: str) -> dict[str, str]:
    assets = spec.get("assets", {})
    art = assets.get("art_base", {})
    paths = {
        "concept": os.path.join(root, art.get("concept", "art/halo_sentinel_v2/gen/concept_a.png")),
        "palette": os.path.join(root, art.get("palette", art.get("concept", "art/halo_sentinel_v2/gen/concept_a.png"))),
        "shape": os.path.join(root, art.get("shape", "art/halo_sentinel_v2/gen/turnaround_ref.png")),
    }
    missing = [k + ": " + v for k, v in paths.items() if not os.path.isfile(v)]
    if missing:
        raise SystemExit("missing art base(s) for halo_sentinel:\n  " + "\n  ".join(missing))
    return paths


def _opaque_colors(im: Image.Image) -> set[tuple[int, int, int]]:
    return {px[:3] for px in im.convert("RGBA").getdata() if px[3] > 64}


def sample_ai_palette(concept: Image.Image, texture_ref: Image.Image, limit: int = 24) -> list[tuple[int, int, int]]:
    cols: dict[tuple[int, int, int], int] = {}
    for src in (concept, texture_ref):
        im = src.convert("RGBA").resize((96, 96), Image.LANCZOS)
        for r, g, b, a in im.getdata():
            if a < 80:
                continue
            key = (r // 16 * 16 + 8, g // 16 * 16 + 8, b // 16 * 16 + 8)
            cols[key] = cols.get(key, 0) + 1
    ordered = sorted(cols.items(), key=lambda kv: -kv[1])
    palette = [c for c, _ in ordered[:limit]]
    for fallback in (IVORY, GOLD, SKY_BLUE, (138, 115, 85), (201, 184, 154), (60, 55, 50), (232, 223, 208)):
        if fallback not in palette:
            palette.append(fallback)
    return palette[: max(limit, 8)]


def nearest(rgb: tuple[int, int, int], palette: list[tuple[int, int, int]]) -> tuple[int, int, int]:
    best = palette[0]
    best_d = 1e18
    for c in palette:
        d = sum((int(rgb[i]) - c[i]) ** 2 for i in range(3))
        if d < best_d:
            best_d = d
            best = c
    return best


def is_sky_blue(rgb: tuple[int, int, int]) -> bool:
    r, g, b = rgb
    return b > 160 and g > 150 and r < 200 and (b - r) > 25


def is_gold(rgb: tuple[int, int, int], gold: tuple[int, int, int] = GOLD) -> bool:
    return sum((int(rgb[i]) - gold[i]) ** 2 for i in range(3)) < 55 ** 2


def is_ivory(rgb: tuple[int, int, int], ivory: tuple[int, int, int] = IVORY) -> bool:
    return sum((int(rgb[i]) - ivory[i]) ** 2 for i in range(3)) < 65 ** 2


def stylize_from_art(tex: Image.Image, concept: Image.Image, texture_ref: Image.Image, spec: dict) -> Image.Image:
    palette = sample_ai_palette(concept, texture_ref)
    m = spec["model"]
    pal = {k: parse_hex(v) for k, v in m["palette"].items()}
    plate_c = pal.get("plate", (201, 184, 154))
    out = tex.copy()
    px = out.load()
    tw, th = tex.size

    def near_plate(rgb: tuple[int, int, int]) -> bool:
        return sum((int(rgb[i]) - plate_c[i]) ** 2 for i in range(3)) < 70 ** 2

    for y in range(th):
        for x in range(tw):
            _, _, _, a = px[x, y]
            if a < 16:
                continue
            base = px[x, y][:3]
            gold_c = pal.get("gold", GOLD)
            ivory_c = pal.get("ivory", IVORY)
            if is_sky_blue(base):
                mapped = nearest(SKY_BLUE, palette)
            elif is_gold(base):
                mapped = nearest(gold_c, palette)
            elif is_ivory(base) or near_plate(base):
                tone = max(-1, min(1, (base[0] + base[1] + base[2]) // 120 - 4))
                mapped = nearest(ivory_c, palette)
                jitter = ((x * 17 + y * 31) % 5) - 2 + tone
                mapped = tuple(max(0, min(255, c + jitter * 2)) for c in mapped)
            else:
                shade_c = pal.get("shadow", (138, 115, 85))
                mapped = nearest(shade_c, palette)
                jitter = ((x * 13 + y * 19) % 3) - 1
                mapped = tuple(max(0, min(255, c + jitter)) for c in mapped)
            px[x, y] = mapped + (255,)
    return out


def build_emissive(tex: Image.Image) -> Image.Image:
    glow = Image.new("RGBA", tex.size, (0, 0, 0, 0))
    src = tex.load()
    dst = glow.load()
    for y in range(tex.height):
        for x in range(tex.width):
            r, g, b, a = src[x, y]
            if a < 16:
                continue
            if is_sky_blue((r, g, b)):
                dst[x, y] = (r, g, b, 255)
    return glow


def build_model_preview_sheet(spec: dict, tex: Image.Image, out_path: str) -> None:
    bones, by, tw, th = mob_build.load_model(spec)
    views = [("front", 0, 6), ("3/4", -35, 8), ("side", -90, 6)]
    tiles = [
        mob_build.label(mob_build.render(bones, by, tex, yaw=yaw, pitch=pitch, scale=9, size=(320, 400)), label)
        for label, yaw, pitch in views
    ]
    sheet = Image.new("RGBA", (sum(t.width for t in tiles), tiles[0].height), (32, 34, 38, 255))
    x = 0
    for tile in tiles:
        sheet.paste(tile, (x, 0))
        x += tile.width
    os.makedirs(os.path.dirname(out_path), exist_ok=True)
    sheet.save(out_path)


def build_contact_sheet(
    concept_path: str,
    tex: Image.Image,
    out_path: str,
    preview_views: str,
) -> None:
    from PIL import ImageDraw

    concept = Image.open(concept_path).convert("RGBA")
    views = Image.open(preview_views).convert("RGBA")
    concept_h = 420
    concept_thumb = concept.copy()
    cw, ch = concept_thumb.size
    scale = concept_h / ch
    concept_thumb = concept_thumb.resize((int(cw * scale), concept_h), Image.LANCZOS)

    pad = 16
    row_w = concept_thumb.width + pad + views.width
    h = pad * 2 + max(concept_thumb.height, views.height) + 28
    sheet = Image.new("RGBA", (row_w + pad * 2, h), (32, 34, 38, 255))
    draw = ImageDraw.Draw(sheet)
    y0 = pad + 20
    draw.text((pad, pad), "Concept A (floating seraph reference)", fill=(220, 225, 230))
    sheet.paste(concept_thumb, (pad, y0))
    x2 = pad + concept_thumb.width + pad
    draw.text((x2, pad), "Geo + texture: front / 3-4 / side", fill=(220, 225, 230))
    sheet.paste(views, (x2, y0))
    os.makedirs(os.path.dirname(out_path), exist_ok=True)
    sheet.save(out_path)


def install_file(src: str, rel_dst: str, root: str) -> None:
    dst = os.path.join(root, rel_dst)
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    with open(src, "rb") as s, open(dst, "wb") as d:
        d.write(s.read())


def gate_texture(tex_path: str, stalker_path: str) -> None:
    im = Image.open(tex_path)
    colors = _opaque_colors(im)
    if len(colors) < 8:
        raise SystemExit(f"halo_sentinel texture only has {len(colors)} opaque colors (need >= 8)")
    if os.path.isfile(stalker_path):
        if open(tex_path, "rb").read() == open(stalker_path, "rb").read():
            raise SystemExit("halo_sentinel texture is byte-identical to hollow_stalker")


def main(argv=None) -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--root", default=ROOT)
    ap.add_argument("--install", action="store_true")
    args = ap.parse_args(argv)
    root = args.root
    spec_path = os.path.join(root, "content/specs/mobs/halo_sentinel.yaml")
    if not os.path.isfile(spec_path):
        raise SystemExit(spec_path)
    spec = load_yaml(spec_path)
    arts = require_art_bases(spec, root)
    out = os.path.join(root, OUT)
    os.makedirs(out, exist_ok=True)

    mob_build.main([spec_path, "--out", out])

    concept = Image.open(arts["concept"])
    texture_ref = Image.open(arts["palette"])
    tex_path = os.path.join(out, "halo_sentinel.png")
    tex = Image.open(tex_path).convert("RGBA")
    tex = stylize_from_art(tex, concept, texture_ref, spec)
    glow = build_emissive(tex)
    tex.save(tex_path)
    glow.save(os.path.join(out, "halo_sentinel_glowmask.png"))

    stalker_tex = os.path.join(root, "src/main/resources/assets/voidarsenal/textures/entity/hollow_stalker.png")
    preview = os.path.join(out, "preview/halo_sentinel_views.png")
    build_model_preview_sheet(spec, tex, preview)
    contact = os.path.join(root, "art/halo_sentinel_contact_sheet.png")
    build_contact_sheet(arts["concept"], tex, contact, preview)

    gate_texture(tex_path, stalker_tex)

    if args.install:
        assets = spec["assets"]
        install_file(tex_path, assets["texture"], root)
        install_file(os.path.join(out, "halo_sentinel_glowmask.png"), assets["emissive_texture"], root)
        install_file(os.path.join(out, "halo_sentinel.geo.json"), assets["geo"], root)
        install_file(os.path.join(out, "halo_sentinel.animation.json"), assets["animation_file"], root)
        print("installed halo_sentinel mob assets")

    digest = hashlib.md5(open(tex_path, "rb").read()).hexdigest()[:8]
    print(f"halo_sentinel: texture colors={len(_opaque_colors(tex))} md5={digest} contact={contact}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())