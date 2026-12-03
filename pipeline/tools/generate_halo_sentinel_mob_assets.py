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
from mclib import load_yaml  # noqa: E402

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
SPEC = os.path.join(ROOT, "content/specs/mobs/halo_sentinel.yaml")
OUT = os.path.join(ROOT, "build-art/halo_sentinel")

IVORY = (242, 232, 216)
FEATHER = (232, 223, 208)
GOLD_LO = (212, 175, 55)
GOLD_HI = (240, 205, 90)
SKY_LO = (120, 200, 255)
SKY_HI = (180, 230, 255)
CORE_HI = (240, 250, 255)  # albedo highlight only (not in glowmask)

FACE_BRIGHT = {"up": 1.08, "down": 0.92, "north": 1.0, "south": 0.96, "east": 0.98, "west": 0.98}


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


def _lerp(a: tuple[int, int, int], b: tuple[int, int, int], t: float) -> tuple[int, int, int]:
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def _clamp_rgb(rgb: tuple[int, int, int]) -> tuple[int, int, int]:
    return tuple(min(255, max(1, int(c))) for c in rgb)


def _luminance(rgb: tuple[int, int, int]) -> float:
    r, g, b = rgb
    return 0.299 * r + 0.587 * g + 0.114 * b


def _detail_color(name: str) -> tuple[int, int, int]:
    if name == "gold":
        return GOLD_LO
    if name == "highlight":
        return CORE_HI
    if name == "glow":
        return SKY_HI
    return IVORY


def _apply_detail(px, det, face: str, rect: tuple[int, int, int, int]) -> None:
    if det.get("face", "north") != face:
        return
    u, v, w, h = rect
    col = _detail_color(str(det.get("color", "glow")))
    k = det.get("kind")
    if k != "rect":
        return
    x0, y0, rw, rh = det["rect"]
    for yy in range(y0, min(h, y0 + rh)):
        for xx in range(x0, min(w, x0 + rw)):
            px[u + xx, v + yy] = col + (255,)


def paint_halo_sentinel_texture(bones, tw: int, th: int) -> Image.Image:
    """Paint every box-UV face the geo references (no mob_build ramp / black fill)."""
    img = Image.new("RGBA", (tw, th), (0, 0, 0, 0))
    px = img.load()
    for bone in bones:
        for cube in bone.cubes:
            material = cube.material
            for face, (u, v, w, h) in cube.uv_rects().items():
                if w <= 0 or h <= 0:
                    continue
                face_mul = FACE_BRIGHT.get(face, 1.0)
                for yy in range(h):
                    row_mul = 1.0 + ((yy / max(1, h - 1)) - 0.5) * 0.16
                    for xx in range(w):
                        if material == "glow":
                            t = (xx + yy) / max(1, w + h - 2)
                            rgb = _lerp(SKY_LO, SKY_HI, t)
                        elif material == "gold":
                            t = xx / max(1, w - 1)
                            rgb = _lerp(GOLD_LO, GOLD_HI, t)
                        elif material == "feather":
                            base = FEATHER
                            rgb = _clamp_rgb(tuple(int(c * face_mul * row_mul) for c in base))
                        else:
                            rgb = _clamp_rgb(tuple(int(c * face_mul * row_mul) for c in IVORY))
                        px[u + xx, v + yy] = rgb + (255,)
                for det in cube.details:
                    _apply_detail(px, det, face, (u, v, w, h))
    return img


def build_emissive(tex: Image.Image, bones) -> Image.Image:
    """Glowmask: core (glow material) UV only; sky-blue, no white highlight."""
    glow = Image.new("RGBA", tex.size, (0, 0, 0, 0))
    src = tex.load()
    dst = glow.load()
    for bone in bones:
        for cube in bone.cubes:
            if cube.material != "glow":
                continue
            for u, v, w, h in cube.uv_rects().values():
                for y in range(v, v + h):
                    for x in range(u, u + w):
                        r, g, b, a = src[x, y]
                        if a < 16:
                            continue
                        if r > 235 and g > 245 and b > 250:
                            dst[x, y] = SKY_HI + (255,)
                        else:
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
    im = Image.open(tex_path).convert("RGBA")
    opaque_rgb = [px[:3] for px in im.getdata() if px[3] > 64]
    if not opaque_rgb:
        raise SystemExit("halo_sentinel texture has no opaque pixels")
    colors = set(opaque_rgb)
    if (0, 0, 0) in colors:
        raise SystemExit("halo_sentinel texture contains pure black (0,0,0)")
    dark = sum(1 for rgb in opaque_rgb if _luminance(rgb) < 60)
    if dark / len(opaque_rgb) >= 0.05:
        raise SystemExit(f"halo_sentinel texture: {100 * dark / len(opaque_rgb):.1f}% pixels under luminance 60 (need <5%)")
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

    mob_build.main([spec_path, "--out", out, "--no-preview"])

    bones, by, tw, th = mob_build.load_model(spec)
    tex_path = os.path.join(out, "halo_sentinel.png")
    tex = paint_halo_sentinel_texture(bones, tw, th)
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
        print("installed halo_sentinel texture + glowmask (geo/animations unchanged)")

    digest = hashlib.md5(open(tex_path, "rb").read()).hexdigest()[:8]
    print(f"halo_sentinel: texture colors={len(_opaque_colors(tex))} md5={digest} contact={contact}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())