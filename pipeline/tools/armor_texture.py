#!/usr/bin/env python3
"""
armor_texture.py - paint worn-armor textures (no hand painting) from the `style:` section of an armor spec.

Writes:
  <out>/humanoid/<id>.png           64x32  helmet + chestplate + boots layer (vanilla HumanoidModel UVs)
  <out>/humanoid_leggings/<id>.png  64x32  leggings layer
  <out>/preview/<id>_worn.png       textured renders on a mannequin (front-left, front, back)
  <out>/preview/<id>_layers8x.png   both layers at 8x with the UV guide overlaid

humanoid_baby (64x64, new in 26.1) is NOT generated: its UV layout is [UNVERIFIED]; until checked, point the
equipment JSON's humanoid_baby layer at nothing or reuse a scaled copy - see PIPELINE.md.

  py pipeline\\tools\\armor_texture.py content\\specs\\armor\\voidsteel_armor.yaml --out build-art\\voidsteel
"""
from __future__ import annotations

import argparse
import os
import subprocess
import sys
from io import BytesIO
from pathlib import Path

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from PIL import Image, ImageDraw  # noqa: E402

from mclib import load_yaml, parse_hex, ramp, rng_for, shade  # noqa: E402

# HumanoidModel box-UV origins (u, v, w, h, d) on the 64x32 equipment textures
HEAD = (0, 0, 8, 8, 8)
BODY = (16, 16, 8, 12, 4)
ARM = (40, 16, 4, 12, 4)
LEG = (0, 16, 4, 12, 4)


def rects(box):
    u, v, w, h, d = box
    return {
        "up": (u + d, v, w, d), "down": (u + d + w, v, w, d),
        "east": (u, v + d, d, h), "north": (u + d, v + d, w, h),
        "west": (u + d + w, v + d, d, h), "south": (u + 2 * d + w, v + d, w, h),
    }


class Painter:
    def __init__(self, style, seed):
        self.base = ramp(style.get("base", "#7A7A82"))
        if style.get("depth_ramp", True):
            b = parse_hex(style.get("base", "#7A7A82"))
            self.base = [shade(b, 0.52), shade(b, 0.78), b, shade(b, 1.15), shade(b, 1.35)]
        self.trim = parse_hex(style.get("trim", "#1B1426"))
        self.rim = parse_hex(style.get("rim", "#000000")) if style.get("rim") else shade(self.base[-1], 1.12)
        self.accent = parse_hex(style.get("accent", "#F9D43D"))
        self.pattern = style.get("pattern", "plates")
        self.every = int(style.get("plate_every", 4))
        self.rivets = bool(style.get("rivets", True))
        self.noise = float(style.get("noise", 0.1))
        self.void_cracks = bool(style.get("void_cracks", False))
        self.seed = seed

    def face(self, px, rect, face, part, rows=None, from_bottom=False, open_rows=None):
        """Paint one face. rows: number of covered rows (None = all). open_rows: transparent rows (visor)."""
        u, v, w, h = rect
        rnd = rng_for(self.seed, part, face)
        tone = {"up": 4, "north": 2, "south": 1, "east": 1, "west": 2, "down": 0}[face]
        side_dark = face in ("east", "south")
        rim_face = face in ("north", "west", "up")
        y_range = range(h)
        if rows is not None and face not in ("up", "down"):
            y_range = range(h - rows, h) if from_bottom else range(0, rows)
        ys = list(y_range)
        if not ys:
            return
        y0, y1 = ys[0], ys[-1]
        for y in ys:
            for x in range(w):
                t = tone
                if side_dark and t > 0 and (x + y) % 7 == 0:
                    t -= 1
                if face not in ("up", "down"):
                    if y == y0 and h > 3:
                        t = min(len(self.base) - 1, t + 1)  # lit top edge
                    if x == 0 and face in ("north", "west"):
                        t = min(len(self.base) - 1, t + 1)
                    if (x == w - 1 or y == y1) and face in ("south", "east"):
                        t = max(0, t - 1)
                    if rim_face and (x == 0 or y == y0):
                        t = min(len(self.base) - 1, t + 1)
                    if self.pattern in ("plates", "ridges") and (y - y0) % self.every == self.every - 1:
                        t = 0  # seam
                    if self.pattern == "ridges" and (y - y0) % self.every == 0:
                        t = len(self.base) - 1
                n = rnd.random()
                if n < self.noise:
                    t = max(0, t - 1)
                elif n > 1 - self.noise * 0.6:
                    t = min(len(self.base) - 1, t + 1)
                col = self.base[min(t, len(self.base) - 1)]
                # trim on the edges of the covered region
                edge = face not in ("up", "down") and (y == y1 or (x in (0, w - 1) and face in ("north", "south") and w >= 6))
                if face not in ("up", "down") and rows is not None and not from_bottom and y == y1:
                    edge = True
                if face not in ("up", "down") and rows is not None and from_bottom and y == y0:
                    edge = True
                if edge:
                    col = self.trim
                if rim_face and (x == 0 or y == y0) and not edge and face not in ("up", "down"):
                    col = shade(col, 1.08)
                px[u + x, v + y] = col + (255,)
        if face == "north" and self.pattern == "glow_lines" and part in ("body", "head", "leg") and w >= 4:
            cx = w // 2
            for y in ys[1:-1]:
                if part == "head" and open_rows and y in open_rows:
                    continue
                px[u + cx - (1 if w % 2 == 0 else 0), v + y] = self.accent + (255,)
                if part == "body" and w % 2 == 0:
                    px[u + cx, v + y] = shade(self.accent, 0.6) + (255,)
        if self.pattern == "glow_lines" and face in ("east", "west", "south") and len(ys) >= 5:
            x = rnd.randrange(w)
            for y in ys[1:-2]:
                if rnd.random() < 0.3:
                    x = max(0, min(w - 1, x + rnd.choice((-1, 1))))
                if rnd.random() < 0.55:
                    px[u + x, v + y] = shade(self.accent, 0.75) + (255,)
        if self.rivets and face in ("north", "south") and w >= 4 and len(ys) >= 4:
            for x in (1, w - 2):
                px[u + x, v + ys[1]] = shade(self.accent, 1.15) + (255,)
        if open_rows:
            for y in open_rows:
                for x in range(1, w - 1):
                    px[u + x, v + y] = (0, 0, 0, 0)


def paint(spec):
    st = spec.get("style", {})
    cov = st.get("coverage", {})
    seed = st.get("seed", spec["id"])
    P = Painter(st, seed)
    hum = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    leg = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    hp, lp = hum.load(), leg.load()
    visor = st.get("visor", "slit")
    open_rows = {"slit": [3, 4], "open": [2, 3, 4, 5, 6, 7], "closed": []}.get(visor, [3, 4])
    # helmet: whole head box (bottom face left empty like vanilla)
    for f, r in rects(HEAD).items():
        if f == "down":
            continue
        P.face(hp, r, f, "head", open_rows=open_rows if f == "north" else None)
    # chestplate: body + sleeves
    for f, r in rects(BODY).items():
        P.face(hp, r, f, "body")
    for f, r in rects(ARM).items():
        if f == "down":
            continue
        P.face(hp, r, f, "arm", rows=int(cov.get("arm_rows", 9)))
    # boots: bottom rows of the legs
    for f, r in rects(LEG).items():
        if f == "up":
            continue
        P.face(hp, r, f, "boot", rows=int(cov.get("boots_rows", 5)), from_bottom=True)
    # leggings layer: belt + upper legs
    for f, r in rects(BODY).items():
        if f in ("up",):
            continue
        if f == "down":
            P.face(lp, r, f, "belt")
            continue
        P.face(lp, r, f, "belt", rows=int(cov.get("belt_rows", 4)), from_bottom=True)
    for f, r in rects(LEG).items():
        if f == "down":
            continue
        P.face(lp, r, f, "leg", rows=int(cov.get("leggings_rows", 9)))
    if st.get("void_cracks"):
        _apply_void_cracks(hum, leg, seed)
    return hum, leg


def _apply_void_cracks(hum, leg, seed):
    """Subtle emissive void cracks on north-facing armor panels (Voidheart only)."""
    rnd = rng_for(seed, "void_cracks")
    targets = (
        (hum, rects(HEAD)["north"]),
        (hum, rects(BODY)["north"]),
        (hum, rects(ARM)["north"]),
        (leg, rects(LEG)["north"]),
    )
    crack = parse_hex("#E83A8C")
    dim = shade(crack, 0.55)
    for layer, (u, v, w, h) in targets:
        px = layer.load()
        for y in range(2, h - 2):
            if rnd.random() > 0.42:
                continue
            x = rnd.randrange(1, w - 1)
            length = rnd.randint(2, min(5, h - y - 1))
            for dy in range(length):
                yy = y + dy
                if rnd.random() < 0.25:
                    x = max(1, min(w - 2, x + rnd.choice((-1, 0, 1))))
                col = crack if dy == 0 else dim
                if px[u + x, v + yy][3] > 0:
                    px[u + x, v + yy] = col + (255,)


def preview(hum, leg, out_png):
    import mob_build as mb  # reuse the box renderer
    tex = Image.new("RGBA", (128, 64), (0, 0, 0, 0))
    tex.paste(hum, (0, 0))
    tex.paste(leg, (64, 0))
    skin = Image.new("RGBA", (64, 32), (150, 132, 118, 255))
    sd = ImageDraw.Draw(skin)
    sd.rectangle((8, 8, 15, 15), fill=(170, 150, 134, 255))
    tex.paste(skin, (0, 32))

    def bone(name, pivot, cubes):
        b = mb.Bone({"name": name, "pivot": pivot})
        for frm, size, uv, infl in cubes:
            c = mb.Cube(b, {"from": frm, "size": size, "uv": uv}, len(b.cubes))
            c.frm = [frm[i] - infl for i in range(3)]
            c.to = [frm[i] + size[i] + infl for i in range(3)]
            b.cubes.append(c)
        return b

    S = 32  # mannequin uv row
    bones = [
        bone("head", [0, 24, 0], [([-4, 24, -4], [8, 8, 8], [0, S], 0), ([-4, 24, -4], [8, 8, 8], [0, 0], 1.0)]),
        bone("body", [0, 24, 0], [([-4, 12, -2], [8, 12, 4], [16, S + 16], 0), ([-4, 12, -2], [8, 12, 4], [16, 16], 1.0),
                                   ([-4, 12, -2], [8, 12, 4], [64 + 16, 16], 0.5)]),
        bone("right_arm", [5, 22, 0], [([4, 12, -2], [4, 12, 4], [40, S + 16], 0), ([4, 12, -2], [4, 12, 4], [40, 16], 1.0)]),
        bone("left_arm", [-5, 22, 0], [([-8, 12, -2], [4, 12, 4], [40, S + 16], 0), ([-8, 12, -2], [4, 12, 4], [40, 16], 1.0)]),
        bone("right_leg", [2, 12, 0], [([0, 0, -2], [4, 12, 4], [0, S + 16], 0), ([0, 0, -2], [4, 12, 4], [64, 16], 0.5),
                                       ([0, 0, -2], [4, 12, 4], [0, 16], 1.0)]),
        bone("left_leg", [-2, 12, 0], [([-4, 0, -2], [4, 12, 4], [0, S + 16], 0), ([-4, 0, -2], [4, 12, 4], [64, 16], 0.5),
                                        ([-4, 0, -2], [4, 12, 4], [0, 16], 1.0)]),
    ]
    by = {b.name: b for b in bones}
    views = [("front-right", -35, 18), ("front", 0, 6), ("back", 180, 6)]
    tiles = [mb.label(mb.render(bones, by, tex, yaw=y, pitch=p, scale=8, size=(300, 340)), n) for n, y, p in views]
    sheet = Image.new("RGBA", (300 * len(tiles), 340))
    for i, t in enumerate(tiles):
        sheet.paste(t, (300 * i, 0))
    sheet.save(out_png)


# --- 16x16 item icon depth (silhouette-preserving) ---------------------------------

TEAL_MID = parse_hex("#10D4C6")
TEAL_BRIGHT = parse_hex("#5CE8DC")
VOID_DARK = parse_hex("#0A0618")
VOID_DEEP = parse_hex("#140D2E")
VOID_BASE = parse_hex("#2D1045")
VOID_MID = parse_hex("#412265")
MAGENTA = parse_hex("#E83A8C")
MAGENTA_DIM = parse_hex("#A82868")


def _opaque_pixels(im: Image.Image) -> set[tuple[int, int]]:
    return {(x, y) for y in range(im.height) for x in range(im.width) if im.getpixel((x, y))[3] > 0}


def _neighbor_transparent(im: Image.Image, x: int, y: int, opa: set[tuple[int, int]]) -> bool:
    for dx, dy in ((0, -1), (0, 1), (-1, 0), (1, 0)):
        nx, ny = x + dx, y + dy
        if nx < 0 or ny < 0 or nx >= im.width or ny >= im.height:
            return True
        if (nx, ny) not in opa:
            return True
    return False


def _exposed_side(im: Image.Image, x: int, y: int, opa: set[tuple[int, int]]) -> tuple[bool, bool, bool, bool]:
    def empty(nx: int, ny: int) -> bool:
        return nx < 0 or ny < 0 or nx >= im.width or ny >= im.height or (nx, ny) not in opa

    return empty(x, y - 1), empty(x + 1, y), empty(x, y + 1), empty(x - 1, y)


def _lum(c: tuple[int, ...]) -> float:
    return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


def _is_accent(c: tuple[int, ...], accents: tuple[tuple[int, int, int], ...]) -> bool:
    return any(abs(c[i] - a[i]) <= 28 for a in accents for i in range(3))


def _icon_crack_coords(piece: str, opa: set[tuple[int, int]]) -> set[tuple[int, int]]:
    rnd = rng_for(piece, "void_icon_cracks")
    coords: set[tuple[int, int]] = set()
    picks = sorted(opa)
    if not picks:
        return coords
    for _ in range(4):
        x, y = picks[rnd.randrange(len(picks))]
        length = rnd.randint(2, 4)
        for dy in range(length):
            yy = y + dy
            if (x, yy) in opa:
                coords.add((x, yy))
            if rnd.random() < 0.3:
                x = max(0, min(15, x + rnd.choice((-1, 1))))
    return coords


def deepen_item_icon(
    base: Image.Image,
    *,
    accents: tuple[tuple[int, int, int], ...] = (TEAL_MID,),
    void_cracks: bool = False,
    piece: str = "icon",
) -> Image.Image:
    im = base.copy()
    opa = _opaque_pixels(im)
    crack_coords = _icon_crack_coords(piece, opa) if void_cracks else set()

    for x, y in sorted(opa):
        color = im.getpixel((x, y))[:3]
        if _is_accent(color, accents + (MAGENTA, MAGENTA_DIM, TEAL_BRIGHT)):
            if void_cracks and (x, y) in crack_coords:
                im.putpixel((x, y), MAGENTA_DIM + (255,))
            continue
        up, right, down, left = _exposed_side(im, x, y, opa)
        rim = up or left
        bevel_dark = down or right
        if _neighbor_transparent(im, x, y, opa):
            im.putpixel((x, y), VOID_DARK + (255,))
        elif bevel_dark and not rim:
            im.putpixel((x, y), shade(color, 0.72))
        elif rim and not bevel_dark:
            im.putpixel((x, y), shade(color, 1.22))
        elif rim and bevel_dark:
            im.putpixel((x, y), shade(color, 1.05))
        elif _lum(color) < 40:
            im.putpixel((x, y), VOID_DEEP)
        elif _lum(color) < 75:
            im.putpixel((x, y), shade(VOID_BASE if color != VOID_MID else VOID_MID, 0.92 if (x + y) % 2 else 1.06))

    for x, y in opa:
        color = im.getpixel((x, y))[:3]
        if _is_accent(color, accents):
            continue
        up, right, down, left = _exposed_side(im, x, y, opa)
        if not up and not left and (right or down):
            im.putpixel((x, y), shade(color, 1.1))
        if void_cracks and (x, y) in crack_coords:
            im.putpixel((x, y), MAGENTA if (x + y) % 2 else MAGENTA_DIM)

    # rivet glints (single pixels, inside silhouette)
    rnd = rng_for(piece, "rivets")
    interior = [(x, y) for x, y in opa if not _neighbor_transparent(im, x, y, opa)]
    for _ in range(3):
        if not interior:
            break
        x, y = interior[rnd.randrange(len(interior))]
        if not _is_accent(im.getpixel((x, y))[:3], accents + (MAGENTA,)):
            im.putpixel((x, y), shade(TEAL_MID, 1.2) + (255,))
    return im


def deepen_ingot_icon(base: Image.Image) -> Image.Image:
    im = base.copy()
    opa = _opaque_pixels(im)
    accent = {TEAL_MID, parse_hex("#057E86"), parse_hex("#04ADAA"), TEAL_BRIGHT}

    for x, y in sorted(opa):
        color = im.getpixel((x, y))[:3]
        up, right, down, left = _exposed_side(im, x, y, opa)
        if color in accent:
            if (x + y) % 2 == 0:
                im.putpixel((x, y), TEAL_BRIGHT + (255,))
            continue
        if _neighbor_transparent(im, x, y, opa):
            im.putpixel((x, y), VOID_DARK + (255,))
        elif down or right:
            im.putpixel((x, y), shade(color, 0.76))
        elif up or left:
            im.putpixel((x, y), shade(color, 1.22))
        else:
            im.putpixel((x, y), shade(color, 0.95 if (x + y) % 2 else 1.08))

    top = min(y for _, y in opa)
    for x, y in opa:
        if y == top:
            c = im.getpixel((x, y))[:3]
            if c not in accent:
                im.putpixel((x, y), shade(c, 1.3))
    return im


def silhouette_ok(before: Image.Image, after: Image.Image) -> bool:
    return _opaque_pixels(before) == _opaque_pixels(after)


def _color_dist(c1: tuple[int, int, int], c2: tuple[int, int, int]) -> int:
    return abs(c1[0] - c2[0]) + abs(c1[1] - c2[1]) + abs(c1[2] - c2[2])


def emissive_mask_from_layer(layer: Image.Image, accents: list[tuple[int, int, int]], threshold: int = 72) -> Image.Image:
    src = layer.convert("RGBA")
    out = Image.new("RGBA", src.size, (0, 0, 0, 0))
    sp, dp = src.load(), out.load()
    for y in range(src.height):
        for x in range(src.width):
            r, g, b, a = sp[x, y]
            if a < 16:
                continue
            if min(_color_dist((r, g, b), acc) for acc in accents) <= threshold:
                dp[x, y] = (r, g, b, 225)
    return out


def load_git_texture(root: Path, rel: str, ref: str = "origin/main") -> Image.Image:
    data = subprocess.check_output(["git", "show", f"{ref}:{rel}"], cwd=root)
    return Image.open(BytesIO(data)).convert("RGBA")


def publish_void_arsenal_depth(root: Path) -> Path:
    """Repaint worn layers, deepen item icons + ingot, rebuild emissive masks, write contact sheet."""
    specs = [
        ("voidsteel", root / "content/specs/armor/voidsteel.yaml", False),
        ("voidheart", root / "content/specs/armor/voidheart.yaml", True),
    ]
    emissive_cfg = {
        "voidsteel": [(0x10, 0xD4, 0xC6), (0x41, 0x22, 0x65)],
        "voidheart": [(0xE8, 0x3A, 0x8C), (0x10, 0xD4, 0xC6), (0xA8, 0x28, 0x68)],
    }
    rows: list[tuple[str, Image.Image, Image.Image, int]] = []

    for set_id, spec_path, void_cracks in specs:
        spec = load_yaml(str(spec_path))
        st = spec.setdefault("style", {})
        st["depth_ramp"] = True
        st["void_cracks"] = void_cracks
        st["seed"] = "voidheart_worn_v2" if void_cracks else "voidsteel_worn_v3"
        hum, leg = paint(spec)
        assets = spec.get("assets", {})
        worn = assets.get("worn_textures", {})
        hum_rel = worn.get("humanoid", "").replace("\\", "/")
        leg_rel = worn.get("humanoid_leggings", "").replace("\\", "/")
        for rel, im, label in (
            (hum_rel, hum, f"Void{'heart' if void_cracks else 'steel'} body"),
            (leg_rel, leg, f"Void{'heart' if void_cracks else 'steel'} leggings"),
        ):
            if not rel:
                continue
            old = load_git_texture(root, rel)
            dest = root / rel
            dest.parent.mkdir(parents=True, exist_ok=True)
            im.save(dest)
            rows.append((label, old, im, 4))
            em = emissive_mask_from_layer(im, emissive_cfg[set_id])
            em_rel = rel.replace(f"/{set_id}.png", f"/{set_id}_emissive.png")
            em.save(root / em_rel)

        items = assets.get("item_textures", {})
        accent = (TEAL_MID, TEAL_BRIGHT) if not void_cracks else (TEAL_MID, MAGENTA, MAGENTA_DIM)
        for piece, rel in items.items():
            rel = rel.replace("\\", "/")
            old = load_git_texture(root, rel)
            new = deepen_item_icon(old, accents=accent, void_cracks=void_cracks, piece=f"{set_id}_{piece}")
            if not silhouette_ok(old, new):
                raise SystemExit(f"silhouette changed for {rel}")
            dest = root / rel
            dest.parent.mkdir(parents=True, exist_ok=True)
            new.save(dest)
            title = f"Void{'heart' if void_cracks else 'steel'} {piece}"
            rows.append((title, old, new, 16))

    ingot_rel = "src/main/resources/assets/voidarsenal/textures/item/voidsteel_ingot.png"
    old_ingot = load_git_texture(root, ingot_rel)
    new_ingot = deepen_ingot_icon(old_ingot)
    if not silhouette_ok(old_ingot, new_ingot):
        raise SystemExit("silhouette changed for voidsteel_ingot")
    (root / ingot_rel).parent.mkdir(parents=True, exist_ok=True)
    new_ingot.save(root / ingot_rel)
    rows.append(("Voidsteel ingot", old_ingot, new_ingot, 16))

    contact = root / "art/void_armor_depth_contact_sheet.png"
    _depth_contact_sheet(rows, contact)
    print(f"wrote contact sheet -> {contact}")
    return contact


def _depth_contact_sheet(rows: list[tuple[str, Image.Image, Image.Image, int]], out: Path) -> None:
    pad, label_h, gap = 12, 18, 8
    icon_scale, worn_scale = 16, 4

    def cell(label: str, before: Image.Image, after: Image.Image, scale: int) -> Image.Image:
        w, h = before.size
        tw, th = w * scale, h * scale
        cw, ch = tw * 2 + gap + pad * 2, th + pad * 2 + label_h
        cell_im = Image.new("RGBA", (cw, ch), (24, 18, 36, 255))
        d = ImageDraw.Draw(cell_im)
        d.text((pad, 4), label, fill=(230, 224, 210, 255))
        d.text((pad, th + pad + 2), "main", fill=(180, 170, 160, 255))
        d.text((pad + tw + gap, th + pad + 2), "new", fill=(140, 220, 170, 255))
        for i, src in enumerate((before, after)):
            up = src.resize((tw, th), Image.NEAREST)
            cell_im.paste(up, (pad + i * (tw + gap), pad + label_h), up)
        return cell_im

    cells = [cell(*r) for r in rows]
    max_w = max(c.size[0] for c in cells)
    y = 8
    sheet_w = max_w + 16
    sheet_h = sum(c.size[1] + 8 for c in cells) + 16
    sheet = Image.new("RGBA", (sheet_w, sheet_h), (16, 12, 28, 255))
    ImageDraw.Draw(sheet).text((12, 4), "Void arsenal armor depth pass (main | new)", fill=(245, 230, 200, 255))
    y = 28
    for c in cells:
        sheet.paste(c, ((sheet_w - c.size[0]) // 2, y), c)
        y += c.size[1] + 8
    out.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(out)


def layers_sheet(hum, leg, out_png):
    s = 8
    sheet = Image.new("RGBA", (64 * s * 2 + 16, 32 * s + 20), (40, 40, 46, 255))
    for i, (im, name) in enumerate(((hum, "humanoid"), (leg, "humanoid_leggings"))):
        big = im.resize((64 * s, 32 * s), Image.NEAREST)
        x0 = i * (64 * s + 16)
        checker = Image.new("RGBA", big.size, (70, 70, 78, 255))
        cd = ImageDraw.Draw(checker)
        for yy in range(0, big.height, s):
            for xx in range(0, big.width, s):
                if (xx // s + yy // s) % 2:
                    cd.rectangle((xx, yy, xx + s - 1, yy + s - 1), fill=(90, 90, 98, 255))
        checker.alpha_composite(big)
        d = ImageDraw.Draw(checker)
        for box in (HEAD, BODY, ARM, LEG):
            for (u, v, w, h) in rects(box).values():
                d.rectangle((u * s, v * s, (u + w) * s - 1, (v + h) * s - 1), outline=(255, 255, 255, 70))
        sheet.paste(checker, (x0, 20))
        ImageDraw.Draw(sheet).text((x0 + 4, 4), name, fill=(230, 230, 230, 255))
    sheet.save(out_png)


def main(argv=None):
    ap = argparse.ArgumentParser(description="Paint 64x32 worn-armor textures from an armor spec's style: section")
    ap.add_argument("spec", nargs="?")
    ap.add_argument("--out")
    ap.add_argument("--no-preview", action="store_true")
    ap.add_argument(
        "--publish-void-arsenal-depth",
        action="store_true",
        help="Repaint voidsteel/voidheart worn + item icons, emissive masks, and art/void_armor_depth_contact_sheet.png",
    )
    ap.add_argument("--root", default=".", help="Repo root for --publish-void-arsenal-depth")
    a = ap.parse_args(argv)
    if a.publish_void_arsenal_depth:
        root = Path(a.root).resolve()
        publish_void_arsenal_depth(root)
        return 0
    if not a.spec or not a.out:
        ap.error("spec and --out are required unless using --publish-void-arsenal-depth")
    spec = load_yaml(a.spec)
    if "style" not in spec:
        print("WARN: no style: section; using grey defaults")
    hum, leg = paint(spec)
    sid = spec["id"]
    for sub, im in (("humanoid", hum), ("humanoid_leggings", leg)):
        os.makedirs(os.path.join(a.out, sub), exist_ok=True)
        im.save(os.path.join(a.out, sub, f"{sid}.png"))
    print(f"{sid}: wrote humanoid/{sid}.png and humanoid_leggings/{sid}.png (64x32)")
    if not a.no_preview:
        os.makedirs(os.path.join(a.out, "preview"), exist_ok=True)
        preview(hum, leg, os.path.join(a.out, "preview", f"{sid}_worn.png"))
        layers_sheet(hum, leg, os.path.join(a.out, "preview", f"{sid}_layers8x.png"))
        print(f"previews -> {os.path.join(a.out, 'preview')}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
