#!/usr/bin/env python3
"""Build Halo Sentinel mob assets from hand-authored YAML + concept art bases."""
from __future__ import annotations

import argparse
import hashlib
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from PIL import Image  # noqa: E402

import math

from PIL import ImageDraw

import mob_build  # noqa: E402
from mclib import load_yaml, parse_hex, shade  # noqa: E402

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
SPEC = os.path.join(ROOT, "content/specs/mobs/halo_sentinel.yaml")
OUT = os.path.join(ROOT, "build-art/halo_sentinel")

SKY_BLUE = (126, 200, 232)
HIGHLIGHT = (240, 250, 255)
GOLD = (212, 175, 55)


def require_art_bases(spec: dict, root: str) -> dict[str, str]:
    assets = spec.get("assets", {})
    art = assets.get("art_base", {})
    paths = {
        "concept": os.path.join(root, art.get("concept", "art/halo_sentinel_v2/gen/concept_a.png")),
        "shape": os.path.join(root, art.get("shape", "art/halo_sentinel_v2/gen/turnaround_ref.png")),
    }
    missing = [k + ": " + v for k, v in paths.items() if not os.path.isfile(v)]
    if missing:
        raise SystemExit("missing art base(s) for halo_sentinel:\n  " + "\n  ".join(missing))
    return paths


def _opaque_colors(im: Image.Image) -> set[tuple[int, int, int]]:
    return {px[:3] for px in im.convert("RGBA").getdata() if px[3] > 64}


def is_glow_pixel(rgb: tuple[int, int, int]) -> bool:
    r, g, b = rgb
    return b > 145 and g > 140 and (b - r) > 20


def glow_uv_regions(bones) -> list[tuple[int, int, int, int]]:
    rects: list[tuple[int, int, int, int]] = []
    for b in bones:
        for c in b.cubes:
            if c.material != "glow":
                continue
            for u, v, w, h in c.uv_rects().values():
                rects.append((u, v, u + w, v + h))
    return rects


def paint_glow_uv(tex: Image.Image, bones, spec: dict) -> Image.Image:
    """Core emissive: entire glow-material UV nets are sky-blue (game + contact sheet)."""
    m = spec["model"]
    pal = {k: parse_hex(v) for k, v in m["palette"].items()}
    glow = pal.get("glow", SKY_BLUE)
    hi = pal.get("highlight", HIGHLIGHT)
    out = tex.copy()
    px = out.load()
    for u0, v0, u1, v1 in glow_uv_regions(bones):
        for y in range(v0, v1):
            for x in range(u0, u1):
                t = ((x - u0) + (y - v0)) % 7 / 14.0
                base = shade(glow, t * 0.22 - 0.08)
                if (x - u0) in (1, 2) and (y - v0) in (1, 2):
                    base = hi
                px[x, y] = base + (255,)
    return out


def refine_painted_texture(tex: Image.Image, spec: dict, bones) -> Image.Image:
    """Nudge mob_build box UV output toward concept colors without per-texel scatter."""
    m = spec["model"]
    pal = {k: parse_hex(v) for k, v in m["palette"].items()}
    glow = pal.get("glow", SKY_BLUE)
    hi = pal.get("highlight", HIGHLIGHT)
    gold = pal.get("gold", GOLD)
    ivory = pal.get("ivory", (242, 232, 216))
    tex = paint_glow_uv(tex, bones, spec)
    glow_rects = {(a, b, c, d) for a, b, c, d in glow_uv_regions(bones)}
    out = tex.copy()
    px = out.load()
    for y in range(tex.height):
        for x in range(tex.width):
            r, g, b, a = px[x, y]
            if a < 16:
                continue
            in_glow = any(u0 <= x < u1 and v0 <= y < v1 for u0, v0, u1, v1 in glow_rects)
            if in_glow:
                continue
            if is_glow_pixel((r, g, b)):
                t = ((x + y) % 7) / 14.0
                base = shade(glow, t * 0.35 - 0.12)
                if (x % 11 == 0 and y % 13 == 0) or (x + y) % 19 == 0:
                    base = hi
                px[x, y] = base + (255,)
            elif (
                (int(r) - gold[0]) ** 2 + (int(g) - gold[1]) ** 2 + (int(b) - gold[2]) ** 2
            ) ** 0.5 < 70:
                px[x, y] = shade(gold, ((x % 5) - 2) * 0.04) + (255,)
            elif r > 180 and g > 170:
                px[x, y] = shade(ivory, ((y % 5) - 2) * 0.05) + (255,)
            elif r > 150 and g > 140 and b > 120:
                px[x, y] = shade(pal.get("feather", ivory), ((x % 7) - 3) * 0.04) + (255,)
    return out


def build_emissive(tex: Image.Image, bones) -> Image.Image:
    glow = Image.new("RGBA", tex.size, (0, 0, 0, 0))
    src = tex.load()
    dst = glow.load()
    glow_rects = glow_uv_regions(bones)
    for u0, v0, u1, v1 in glow_rects:
        for y in range(v0, v1):
            for x in range(u0, u1):
                r, g, b, a = src[x, y]
                if a < 16:
                    continue
                dst[x, y] = (r, g, b, 255)
    for y in range(tex.height):
        for x in range(tex.width):
            if any(u0 <= x < u1 and v0 <= y < v1 for u0, v0, u1, v1 in glow_rects):
                continue
            r, g, b, a = src[x, y]
            if a < 16:
                continue
            if is_glow_pixel((r, g, b)):
                dst[x, y] = (r, g, b, 255)
    return glow


def render_preview(bones, by, tex, yaw: float, pitch: float, scale: float, size: tuple[int, int], bg: tuple[int, int, int]):
    """mob_build.render with emissive core faces kept bright (contact-sheet readability)."""
    tfm = mob_build.bone_transforms(bones, by)
    cyw, syw, cp, sp = (
        math.cos(math.radians(yaw)),
        math.sin(math.radians(yaw)),
        math.cos(math.radians(pitch)),
        math.sin(math.radians(pitch)),
    )
    fwd = [syw * cp, -sp, cyw * cp]
    up = [syw * sp, cp, cyw * sp]
    right = [
        fwd[1] * up[2] - fwd[2] * up[1],
        fwd[2] * up[0] - fwd[0] * up[2],
        fwd[0] * up[1] - fwd[1] * up[0],
    ]
    w, h = size
    polys = []
    for b in bones:
        r, t = tfm[b.name]
        for c in b.cubes:
            rects = c.uv_rects()
            for face, (a, bb, cc) in mob_build.face_corners(c).items():
                pts = [[mob_build.mv(r, p)[i] + t[i] for i in range(3)] for p in (a, bb, cc)]
                e1 = [pts[1][i] - pts[0][i] for i in range(3)]
                e2 = [pts[2][i] - pts[0][i] for i in range(3)]
                n = [
                    e1[1] * e2[2] - e1[2] * e2[1],
                    e1[2] * e2[0] - e1[0] * e2[2],
                    e1[0] * e2[1] - e1[1] * e2[0],
                ]
                n = [-v for v in n]
                facing = -sum(n[i] * fwd[i] for i in range(3))
                if facing <= 1e-6:
                    continue
                p3 = [pts[1][i] + pts[2][i] - pts[0][i] for i in range(3)]
                depth = sum(sum(p[i] for p in pts + [p3]) / 4 * fwd[i] for i in range(3))
                scr = [
                    (
                        w / 2 + scale * sum(p[i] * right[i] for i in range(3)),
                        h - 40 - scale * sum(p[i] * up[i] for i in range(3)),
                    )
                    for p in pts
                ]
                nl = math.sqrt(sum(v * v for v in n)) or 1
                light = 0.62 + 0.38 * max(0.0, (0.35 * n[0] + 0.85 * n[1] - 0.4 * n[2]) / nl)
                if c.material == "glow":
                    light = 1.0
                polys.append((depth, scr, rects[face], light))
    canvas = Image.new("RGBA", (w, h), bg + (255,))
    for depth, scr, (u, v, fw, fh), light in sorted(polys, key=lambda p: -p[0]):
        if fw <= 0 or fh <= 0:
            continue
        face_img = tex.crop((u, v, u + fw, v + fh)).convert("RGBA")
        if light < 0.999:
            r_, g_, b_, a_ = face_img.split()
            r_, g_, b_ = (ch.point(lambda x, L=light: int(x * L)) for ch in (r_, g_, b_))
            face_img = Image.merge("RGBA", (r_, g_, b_, a_))
        (x0, y0), (x1, y1), (x2, y2) = scr
        ax, ay, bx, by_ = (x1 - x0) / fw, (y1 - y0) / fw, (x2 - x0) / fh, (y2 - y0) / fh
        det = ax * by_ - bx * ay
        if abs(det) < 1e-9:
            continue
        ia, ib, id_, ie = by_ / det, -bx / det, -ay / det, ax / det
        coeffs = (ia, ib, -(ia * x0 + ib * y0), id_, ie, -(id_ * x0 + ie * y0))
        layer = face_img.transform((w, h), Image.AFFINE, coeffs, resample=Image.NEAREST)
        mask = Image.new("L", (w, h), 0)
        x3, y3 = x1 + x2 - x0, y1 + y2 - y0
        ImageDraw.Draw(mask).polygon([(x0, y0), (x1, y1), (x3, y3), (x2, y2)], fill=255)
        alpha = Image.composite(layer.getchannel("A"), Image.new("L", (w, h), 0), mask)
        layer.putalpha(alpha)
        canvas.alpha_composite(layer)
    return canvas


def _fit_scale(bones, by, tex, yaw: float, pitch: float, size: tuple[int, int], margin: float = 0.88) -> float:
    """Pick orthographic scale so the rest pose fills the frame with margin."""
    import math

    def project(scale: float) -> tuple[float, float, float, float]:
        tfm = mob_build.bone_transforms(bones, by)
        cyw, syw, cp, sp = (
            math.cos(math.radians(yaw)),
            math.sin(math.radians(yaw)),
            math.cos(math.radians(pitch)),
            math.sin(math.radians(pitch)),
        )
        fwd = [syw * cp, -sp, cyw * cp]
        up = [syw * sp, cp, cyw * sp]
        right = [
            fwd[1] * up[2] - fwd[2] * up[1],
            fwd[2] * up[0] - fwd[0] * up[2],
            fwd[0] * up[1] - fwd[1] * up[0],
        ]
        w, h = size
        xs, ys = [], []
        for b in bones:
            r, t = tfm[b.name]
            for c in b.cubes:
                x0, y0, z0 = c.frm
                x1, y1, z1 = c.to
                for p in (
                    (x0, y0, z0),
                    (x1, y0, z0),
                    (x0, y1, z0),
                    (x1, y1, z0),
                    (x0, y0, z1),
                    (x1, y0, z1),
                    (x0, y1, z1),
                    (x1, y1, z1),
                ):
                    pw = [mob_build.mv(r, p)[i] + t[i] for i in range(3)]
                    xs.append(w / 2 + scale * sum(pw[i] * right[i] for i in range(3)))
                    ys.append(h - 40 - scale * sum(pw[i] * up[i] for i in range(3)))
        return min(xs), min(ys), max(xs), max(ys)

    w, h = size
    lo, hi = 1.0, 40.0
    for _ in range(24):
        mid = (lo + hi) / 2
        x0, y0, x1, y1 = project(mid)
        if (x1 - x0) > w * margin or (y1 - y0) > h * margin:
            hi = mid
        else:
            lo = mid
    return lo * 0.98


def build_model_preview_sheet(spec: dict, tex: Image.Image, out_path: str) -> None:
    bones, by, tw, th = mob_build.load_model(spec)
    size = (500, 560)
    bg = (32, 34, 38)
    # Slight downward pitch so core, cage, wings, and halo read at game scale
    views = [("front", 0, 10), ("3/4", -35, 12), ("side", -90, 10)]
    tiles = []
    for label, yaw, pitch in views:
        scale = _fit_scale(bones, by, tex, yaw, pitch, size)
        tiles.append(mob_build.label(render_preview(bones, by, tex, yaw, pitch, scale, size, bg), label))
    sheet = Image.new("RGBA", (sum(t.width for t in tiles), tiles[0].height), (32, 34, 38, 255))
    x = 0
    for tile in tiles:
        sheet.paste(tile, (x, 0))
        x += tile.width
    os.makedirs(os.path.dirname(out_path), exist_ok=True)
    sheet.save(out_path)


def build_contact_sheet(concept_path: str, out_path: str, preview_views: str) -> None:
    from PIL import ImageDraw

    concept = Image.open(concept_path).convert("RGBA")
    views = Image.open(preview_views).convert("RGBA")
    concept_h = views.height
    concept_thumb = concept.copy()
    cw, ch = concept_thumb.size
    scale = concept_h / ch
    concept_thumb = concept_thumb.resize((int(cw * scale), concept_h), Image.LANCZOS)

    pad = 16
    w = pad * 3 + concept_thumb.width + views.width
    h = pad * 2 + concept_h + 28
    sheet = Image.new("RGBA", (w, h), (32, 34, 38, 255))
    draw = ImageDraw.Draw(sheet)
    y0 = pad + 22
    draw.text((pad, pad), "Concept A (floating seraph reference)", fill=(220, 225, 230))
    sheet.paste(concept_thumb, (pad, y0))
    x2 = pad + concept_thumb.width + pad
    draw.text((x2, pad), "Geo + texture: front / 3-4 / side (full frame)", fill=(220, 225, 230))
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
    if len(colors) < 16:
        raise SystemExit(f"halo_sentinel texture only has {len(colors)} opaque colors (need >= 16)")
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

    bones, by, tw, th = mob_build.load_model(spec)
    tex_path = os.path.join(out, "halo_sentinel.png")
    tex = Image.open(tex_path).convert("RGBA")
    tex = refine_painted_texture(tex, spec, bones)
    glow = build_emissive(tex, bones)
    tex.save(tex_path)
    glow.save(os.path.join(out, "halo_sentinel_glowmask.png"))

    stalker_tex = os.path.join(root, "src/main/resources/assets/voidarsenal/textures/entity/hollow_stalker.png")
    preview = os.path.join(out, "preview/halo_sentinel_views.png")
    build_model_preview_sheet(spec, tex, preview)  # uses refreshed bones from spec
    contact = os.path.join(root, "art/halo_sentinel_contact_sheet.png")
    build_contact_sheet(arts["concept"], contact, preview)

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