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
import shutil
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


MATERIAL_ICON_RAMPS = {
    "voidsteel": {
        "outline": "#0A0618",
        "shadow": "#140D2E",
        "mid": "#412265",
        "light": "#553080",
        "spec": "#7050A5",
    },
    "voidheart": {
        "outline": "#0A0618",
        "shadow": "#140D2E",
        "mid": "#2D1045",
        "light": "#3E1862",
        "spec": "#55287E",
    },
    "dawnsteel": {
        "outline": "#412D1C",
        "shadow": "#8B5A2B",
        "mid": "#B8860B",
        "light": "#D4AF37",
        "spec": "#FFF0F0",
    },
    "sunheart": {
        "outline": "#412D1C",
        "shadow": "#8B5A2B",
        "mid": "#C9A227",
        "light": "#F5EBDC",
        "spec": "#FFF0F0",
    },
}

# Worn-layer ramps: gold fills the face; brown is outline / seams only (not icon ramps).
MATERIAL_WORN_RAMPS = {
    "dawnsteel": {
        "outline": "#412D1C",
        "shadow": "#B8860B",
        "mid": "#C9A227",
        "light": "#D4AF37",
        "spec": "#F5EBDC",
    },
    "sunheart": {
        "outline": "#412D1C",
        "shadow": "#C9A227",
        "mid": "#D4AF37",
        "light": "#F5EBDC",
        "spec": "#F5EBDC",
    },
}

DAWN_SKY = parse_hex("#87CEEB")


class Painter:
    def __init__(self, style, seed, material_id: str = "voidsteel"):
        self.material_id = material_id
        self.base = ramp(style.get("base", "#7A7A82"))
        if style.get("depth_ramp", True):
            if material_id in MATERIAL_WORN_RAMPS:
                ramp_def = MATERIAL_WORN_RAMPS[material_id]
            else:
                ramp_def = MATERIAL_ICON_RAMPS.get(material_id, MATERIAL_ICON_RAMPS["voidsteel"])
            self.base = [parse_hex(ramp_def[k]) for k in ("outline", "shadow", "mid", "light", "spec")]
        self.trim = parse_hex(style.get("trim", "#1B1426"))
        self.rim = parse_hex(style.get("rim", "#000000")) if style.get("rim") else shade(self.base[-1], 1.12)
        self.accent = parse_hex(style.get("accent", "#F9D43D"))
        self.pattern = style.get("pattern", "plates")
        self.every = int(style.get("plate_every", 4))
        self.rivets = bool(style.get("rivets", True))
        self.noise = float(style.get("noise", 0.1))
        if style.get("depth_ramp", True):
            self.noise = min(self.noise, 0.05)
        self.void_cracks = bool(style.get("void_cracks", False))
        self.seed = seed
        self.dawn_worn = material_id in MATERIAL_WORN_RAMPS

    def face(self, px, rect, face, part, rows=None, from_bottom=False, open_rows=None):
        """Paint one face. rows: number of covered rows (None = all). open_rows: transparent rows (visor)."""
        if self.dawn_worn:
            self._dawn_worn_face(px, rect, face, part, rows=rows, from_bottom=from_bottom, open_rows=open_rows)
            return
        u, v, w, h = rect
        rnd = rng_for(self.seed, part, face)
        tone = {"up": 4, "north": 3, "south": 1, "east": 0, "west": 2, "down": 0}[face]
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
                    if y == y0:
                        t = min(4, t + 1)
                    if x == 0 and face in ("north", "west"):
                        t = min(4, t + 1)
                    if x == w - 1 or y == y1:
                        t = max(0, t - 1)
                    if x == w - 1 and y == y1:
                        t = 0
                    if rim_face and x == 0 and y == y0:
                        t = 4
                    if self.pattern in ("plates", "ridges") and (y - y0) % self.every == self.every - 1:
                        t = 0
                    if self.pattern in ("plates", "ridges") and (y - y0) % self.every == 0:
                        t = 3
                n = rnd.random()
                if n < self.noise:
                    t = max(0, t - 1)
                elif n > 1 - self.noise * 0.6:
                    t = min(len(self.base) - 1, t + 1)
                col = self.base[min(t, len(self.base) - 1)]
                # trim on the edges of the covered region
                edge = face not in ("up", "down") and (
                    y == y1 or y == y0 or x == 0 or x == w - 1
                )
                if edge:
                    col = self.base[0]
                elif face == "north" and part == "body" and w >= 5 and abs(x - w // 2) <= 0:
                    col = self.base[4]
                px[u + x, v + y] = col + (255,)
        if self.rivets and face == "north" and w >= 4 and len(ys) >= 5:
            for rx in (1, w - 2):
                px[u + rx, v + ys[2]] = shade(self.accent, 1.2) + (255,)
                px[u + rx, v + ys[-3]] = shade(self.accent, 1.05) + (255,)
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
        if open_rows:
            for y in open_rows:
                for x in range(1, w - 1):
                    px[u + x, v + y] = (0, 0, 0, 0)

    def _dawn_worn_face(self, px, rect, face, part, rows=None, from_bottom=False, open_rows=None):
        """Gold-forward worn faces; brown only on bottom shadow row, plate seam rows, and corner outlines."""
        u, v, w, h = rect
        rnd = rng_for(self.seed, part, face, "dawn_v3")
        outline = self.base[0]
        y_range = range(h)
        if rows is not None and face not in ("up", "down"):
            y_range = range(h - rows, h) if from_bottom else range(0, rows)
        ys = list(y_range)
        if not ys:
            return
        y0, y1 = ys[0], ys[-1]

        def _speckle(col: tuple[int, int, int]) -> tuple[int, int, int]:
            if rnd.random() < self.noise:
                return shade(col, 0.93 if rnd.random() < 0.5 else 1.06)
            if rnd.random() < self.noise * 0.4:
                return self.base[min(4, 2 + rnd.randint(0, 2))]
            return col

        if face == "up":
            for y in ys:
                for x in range(w):
                    ty = y / max(1, h - 1)
                    tx = x / max(1, w - 1)
                    blend = tx * 0.38 + ty * 0.62
                    if blend < 0.3:
                        col = self.base[4]
                    elif blend < 0.58:
                        col = self.base[3]
                    else:
                        col = self.base[2]
                    col = _speckle(col)
                    if y == y1 and (x == 0 or x == w - 1):
                        col = outline
                    elif y == y1:
                        col = self.base[1]
                    elif (x == 0 or x == w - 1) and y == y0:
                        col = outline
                    elif x == 0 or y == y0:
                        col = shade(self.base[4], 1.02)
                    px[u + x, v + y] = col + (255,)
            return

        tone = {"up": 4, "north": 3, "south": 2, "east": 1, "west": 3, "down": 1}[face]
        side_dark = face in ("east", "south")
        for y in ys:
            for x in range(w):
                t = max(1, min(4, tone))
                if side_dark and t > 1 and (x + y) % 7 == 0:
                    t -= 1
                if face not in ("up", "down"):
                    if y == y0:
                        t = min(4, t + 1)
                    if x == 0 and face in ("north", "west"):
                        t = min(4, t + 1)
                    if x == w - 1:
                        t = max(1, t - 1)
                    if y == y1 and t > 1:
                        t -= 1
                    if self.pattern in ("plates", "ridges") and (y - y0) % self.every == 0:
                        t = min(4, t + 1)
                t = max(1, min(4, t))
                col = _speckle(self.base[t])
                seam_row = (
                    face not in ("up", "down")
                    and self.pattern in ("plates", "ridges")
                    and (y - y0) % self.every == self.every - 1
                )
                if seam_row and (x % 2 == 0 or x == 0 or x == w - 1):
                    col = outline
                elif y == y1 and (x == 0 or x == w - 1):
                    col = outline
                elif y == y1:
                    col = self.base[1]
                elif (x == 0 or x == w - 1) and (y == y0 or y == y1):
                    col = outline
                elif x == 0 and face in ("north", "west"):
                    col = self.base[4]
                elif y == y0 and face in ("north", "west", "up"):
                    col = shade(self.base[4], 0.98)
                if face == "north" and part == "body" and w >= 5 and x == w // 2:
                    col = self.base[4]
                px[u + x, v + y] = col + (255,)

        if self.rivets and face == "north" and w >= 4 and len(ys) >= 5:
            accent = self.accent if self.material_id == "sunheart" else shade(self.accent, 0.95)
            for rx in (1, w - 2):
                px[u + rx, v + ys[2]] = shade(accent, 1.15) + (255,)
                px[u + rx, v + ys[-3]] = shade(self.base[3], 1.05) + (255,)
        if open_rows:
            for y in open_rows:
                for x in range(1, w - 1):
                    px[u + x, v + y] = (0, 0, 0, 0)


def _paint_sun_chest_emblem(hum, seed: str) -> None:
    """Small sun on chest front (body north UV) for Sunheart."""
    u, v, w, h = rects(BODY)["north"]
    px = hum.load()
    rnd = rng_for(seed, "chest_sun")
    cx, cy = u + w // 2, v + h // 2 + 1
    gold = parse_hex("#D4AF37")
    ivory = parse_hex("#FFF0F0")
    sky = DAWN_SKY
    for dx, dy in ((0, 0), (-1, 0), (1, 0), (0, -1), (0, 1)):
        x, y = cx + dx, cy + dy
        if px[x, y][3] > 0:
            px[x, y] = gold + (255,)
    if px[cx, cy][3] > 0:
        px[cx, cy] = ivory + (255,)
    for dx, dy in ((-2, 0), (2, 0), (0, -2), (0, 2)):
        x, y = cx + dx, cy + dy
        if 0 <= x < hum.width and 0 <= y < hum.height and px[x, y][3] > 0 and rnd.random() < 0.85:
            px[x, y] = sky + (255,)


def paint(spec):
    st = spec.get("style", {})
    cov = st.get("coverage", {})
    seed = st.get("seed", spec["id"])
    P = Painter(st, seed, material_id=spec.get("id", "voidsteel"))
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
        _apply_void_cracks(hum, leg, seed, material_id=spec.get("id", "voidheart"))
    if spec.get("id") == "sunheart":
        _paint_sun_chest_emblem(hum, seed)
    return hum, leg


def _crack_colors(material_id: str) -> tuple[tuple[int, int, int], tuple[int, int, int]]:
    if material_id == "sunheart":
        core = parse_hex("#87CEEB")
        dim = parse_hex("#60A0C8")
    else:
        core = MAGENTA_CORE
        dim = MAGENTA_DIM
    return core, dim


def _apply_void_cracks(hum, leg, seed, material_id: str = "voidheart"):
    """Subtle emissive cracks on north-facing armor panels (Voidheart / Sunheart)."""
    rnd = rng_for(seed, "void_cracks")
    targets = (
        (hum, rects(HEAD)["north"]),
        (hum, rects(BODY)["north"]),
        (hum, rects(ARM)["north"]),
        (leg, rects(LEG)["north"]),
    )
    crack, dim = _crack_colors(material_id)
    crack = shade(crack, 0.92)
    dim = shade(dim, 0.92)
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
                col = shade(crack, 1.35) if dy == length // 2 else dim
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
TEAL_RIVET = parse_hex("#20E8D8")
MAGENTA = parse_hex("#E83A8C")
MAGENTA_CORE = parse_hex("#FF6BB8")
MAGENTA_DIM = parse_hex("#8E2458")
INGOT_TOP = parse_hex("#7050A5")
INGOT_FRONT = parse_hex("#412265")
INGOT_SIDE = parse_hex("#140D2E")
INGOT_OUTLINE = parse_hex("#0A0618")
INGOT_EDGE = parse_hex("#8868C0")

DAWN_RIVET = parse_hex("#C9A227")
DAWN_GLOW = parse_hex("#B8E4F0")
DAWN_GLOW_BRIGHT = parse_hex("#87CEEB")
SUN_GOLD = parse_hex("#FFF0F0")

INGOT_BY_MATERIAL = {
    "voidsteel": {
        "top": INGOT_TOP,
        "front": INGOT_FRONT,
        "side": INGOT_SIDE,
        "outline": INGOT_OUTLINE,
        "edge": INGOT_EDGE,
        "stamp": TEAL_BRIGHT,
    },
    "dawnsteel": {
        "top": parse_hex("#FFF0F0"),
        "front": parse_hex("#D4AF37"),
        "side": parse_hex("#8B5A2B"),
        "outline": parse_hex("#412D1C"),
        "edge": parse_hex("#C9A227"),
        "stamp": DAWN_GLOW_BRIGHT,
    },
}


def _opaque_pixels(im: Image.Image) -> set[tuple[int, int]]:
    return {(x, y) for y in range(im.height) for x in range(im.width) if im.getpixel((x, y))[3] > 0}


def _bbox(opa: set[tuple[int, int]]) -> tuple[int, int, int, int]:
    xs = [x for x, _ in opa]
    ys = [y for _, y in opa]
    return min(xs), min(ys), max(xs), max(ys)


def _four_neighbor_outside(opa: set[tuple[int, int]], x: int, y: int) -> bool:
    for dx, dy in ((0, -1), (0, 1), (-1, 0), (1, 0)):
        nx, ny = x + dx, y + dy
        if nx < 0 or ny < 0 or nx > 15 or ny > 15 or (nx, ny) not in opa:
            return True
    return False


def _accent_mask_from_main(base: Image.Image, opa: set[tuple[int, int]]) -> set[tuple[int, int]]:
    tealish = set()
    for x, y in opa:
        r, g, b = base.getpixel((x, y))[:3]
        if g > 120 and b > 100 and r < 80:
            tealish.add((x, y))
        if r > 160 and g < 100 and b > 80:
            tealish.add((x, y))
        if b > 160 and g > 150 and r > 120:
            tealish.add((x, y))
    return tealish


def _ramp_dict(material_id: str) -> dict[str, tuple[int, int, int]]:
    d = MATERIAL_ICON_RAMPS[material_id]
    return {k: parse_hex(v) for k, v in d.items()}


def _classify_icon_pixel(
    x: int, y: int, opa: set[tuple[int, int]], bx0: int, by0: int, bx1: int, by1: int
) -> str:
    if _four_neighbor_outside(opa, x, y):
        return "outline"
    if ((x, y - 1) in opa and (x - 1, y) in opa) and ((x + 1, y) not in opa or (x, y + 1) not in opa):
        return "spec"
    if (x, y + 1) not in opa and (x + 1, y) not in opa and (x, y - 1) in opa:
        return "bevel"
    nx = (x - bx0) / max(1, bx1 - bx0)
    ny = (y - by0) / max(1, by1 - by0)
    if nx > 0.62 and ny > 0.55:
        return "shadow"
    if nx < 0.35 and ny < 0.4:
        return "light"
    if nx < 0.22 and ny < 0.28:
        return "spec"
    return "mid"


def _crack_map(piece: str, opa: set[tuple[int, int]]) -> dict[tuple[int, int], str]:
    """Crack pixel -> 'core' | 'wing'."""
    rnd = rng_for(piece, "void_icon_cracks_v2")
    out: dict[tuple[int, int], str] = {}
    bx0, by0, bx1, by1 = _bbox(opa)
    starts = [
        (bx0 + (bx1 - bx0) // 3, by0 + 2),
        (bx0 + 2 * (bx1 - bx0) // 3, by0 + 3),
        ((bx0 + bx1) // 2, by1 - 2),
    ]
    for sx, sy in starts:
        if (sx, sy) not in opa:
            continue
        x, y = sx, sy
        length = rnd.randint(4, 8)
        for i in range(length):
            if (x, y) not in opa:
                break
            out[(x, y)] = "core" if i == length // 2 else "wing"
            y += 1
            if rnd.random() < 0.35:
                x += rnd.choice((-1, 1))
                x = max(bx0 + 1, min(bx1 - 1, x))
    return out


def _material_glow(material_id: str) -> tuple[tuple[int, int, int], tuple[int, int, int]]:
    if material_id in ("dawnsteel", "sunheart"):
        return DAWN_GLOW_BRIGHT, DAWN_RIVET
    return TEAL_BRIGHT, TEAL_RIVET


def _sun_halo_pixels(piece: str, opa: set[tuple[int, int]]) -> set[tuple[int, int]]:
    if piece not in ("helmet", "core"):
        return set()
    bx0, by0, bx1, _by1 = _bbox(opa)
    rnd = rng_for(piece, "sun_halo_v1")
    halo: set[tuple[int, int]] = set()
    for x in range(bx0 + 1, bx1):
        y = by0 + 1
        if (x, y) in opa and rnd.random() < 0.55:
            halo.add((x, y))
        if piece == "helmet" and (x, by0 + 2) in opa and rnd.random() < 0.25:
            halo.add((x, by0 + 2))
    return halo


def paint_item_icon(
    base: Image.Image,
    *,
    material_id: str,
    piece: str,
    void_cracks: bool = False,
) -> Image.Image:
    opa = _opaque_pixels(base)
    bx0, by0, bx1, by1 = _bbox(opa)
    ramp = _ramp_dict(material_id)
    out = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    teal_slots = _accent_mask_from_main(base, opa)
    cracks = _crack_map(piece, opa) if void_cracks else {}
    glow_bright, rivet = _material_glow(material_id)
    crack_core, crack_dim = _crack_colors(material_id)

    for x, y in opa:
        kind = _classify_icon_pixel(x, y, opa, bx0, by0, bx1, by1)
        out.putpixel((x, y), ramp[kind if kind != "bevel" else "shadow"] + (255,))

    # chestplate center ridge
    if piece == "chestplate":
        cx = (bx0 + bx1) // 2
        for y in range(by0 + 2, by1 - 1):
            if (cx, y) in opa:
                out.putpixel((cx, y), ramp["light"] + (255,))
            if (cx + 1, y) in opa and piece == "chestplate" and cx + 1 <= bx1:
                out.putpixel((cx + 1, y), ramp["mid"] + (255,))

    # plate bevel: lighten top-left interior edge one pixel in from outline
    for x, y in opa:
        if (x, y - 1) not in opa and (x - 1, y) not in opa and (x, y) in opa:
            if _classify_icon_pixel(x, y, opa, bx0, by0, bx1, by1) not in ("outline",):
                if (x + 1, y) in opa and (x, y + 1) in opa:
                    out.putpixel((x, y), ramp["light"] + (255,))

    # rivets / seam accents
    rnd = rng_for(piece, "icon_rivets")
    interior = [(x, y) for x, y in opa if not _four_neighbor_outside(opa, x, y)]
    for _ in range(4 if material_id == "sunheart" else 3):
        if not interior:
            break
        rx, ry = interior[rnd.randrange(len(interior))]
        out.putpixel((rx, ry), rivet + (255,))

    # restore visor / glow slots from main
    for pt in teal_slots:
        out.putpixel(pt, glow_bright + (255,))

    # tier-up cracks (magenta voidheart / sky sunheart)
    for pt, role in cracks.items():
        col = crack_core if role == "core" else crack_dim
        out.putpixel(pt, col + (255,))

    # sunheart halo / crown highlights
    if material_id == "sunheart":
        for pt in _sun_halo_pixels(piece, opa):
            out.putpixel(pt, SUN_GOLD + (255,))

    _bump_colour_depth(out, opa, ramp, min_n=8, material_id=material_id)
    return out


def _bump_colour_depth(
    out: Image.Image,
    opa: set[tuple[int, int]],
    ramp: dict[str, tuple[int, int, int]],
    *,
    min_n: int,
    material_id: str,
) -> None:
    """Place one interior pixel per missing ramp/accent colour (no flat floods)."""
    extras = [DAWN_GLOW_BRIGHT, DAWN_RIVET, parse_hex("#FFFAF0")]
    if material_id == "sunheart":
        extras += [parse_hex("#C9A227"), parse_hex("#60A0C8")]
    want = [ramp[k] for k in ("outline", "shadow", "mid", "light", "spec")] + extras
    used = {out.getpixel(p)[:3] for p in opa}
    if len(used) >= min_n:
        return
    interior = sorted(p for p in opa if not _four_neighbor_outside(opa, p[0], p[1]))
    if not interior:
        return
    i = 0
    for col in want:
        if len(used) >= min_n:
            break
        if col in used:
            continue
        x, y = interior[i % len(interior)]
        i += 1
        out.putpixel((x, y), col + (255,))
        used.add(col)
    attempt = 0
    while len(used) < min_n and attempt < 32:
        x, y = interior[i % len(interior)]
        i += 1
        attempt += 1
        col = shade(ramp["mid"], 0.72 + 0.04 * len(used))
        if col in used:
            col = shade(ramp["light"], 0.88 + 0.02 * attempt)
        if col in used:
            continue
        out.putpixel((x, y), col + (255,))
        used.add(col)


def paint_ingot_icon(base: Image.Image, material_id: str = "voidsteel") -> Image.Image:
    opa = _opaque_pixels(base)
    bx0, by0, bx1, by1 = _bbox(opa)
    cx = (bx0 + bx1) // 2
    top_end = by0 + max(2, (by1 - by0) // 4)
    mats = INGOT_BY_MATERIAL.get(material_id, INGOT_BY_MATERIAL["voidsteel"])
    out = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for x, y in opa:
        if _four_neighbor_outside(opa, x, y):
            out.putpixel((x, y), mats["outline"] + (255,))
            continue
        if y <= top_end:
            col = mats["top"]
            if y == by0 and (x, y - 1) not in opa:
                col = mats["edge"]
        elif x < cx - 1:
            col = mats["side"]
        else:
            col = mats["front"]
        if y == by0 and (x, y - 1) not in opa:
            col = mats["edge"]
        out.putpixel((x, y), col + (255,))
    stamp = mats["stamp"]
    for x, y in opa:
        r, g, b = base.getpixel((x, y))[:3]
        if g > 100 and b > 90 and (r < 90 or material_id == "dawnsteel"):
            out.putpixel((x, y), stamp + (255,))
    return out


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


def _pixel_lum(c: tuple[int, ...]) -> float:
    return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


def _is_worn_accent(c: tuple[int, int, int]) -> bool:
    if c[1] > 115 and c[2] > 95 and c[0] < 100:
        return True
    if c[0] > 155 and c[1] < 110 and c[2] > 75:
        return True
    if c[2] > 160 and c[1] > 140 and c[0] > 100:
        return True
    if c[0] > 200 and c[1] > 160 and c[2] < 100:
        return True
    return False


def _locate_uv_face(x: int, y: int) -> tuple[str, str, int, int, int, int, int, int] | None:
    for part, box in (("head", HEAD), ("body", BODY), ("arm", ARM), ("leg", LEG), ("boot", LEG)):
        for fname, (u, v, w, h) in rects(box).items():
            if u <= x < u + w and v <= y < v + h:
                return fname, part, u, v, w, h, x - u, y - v
    return None


def _face_luminance_stats(main: Image.Image) -> dict[tuple[str, str, int, int, int, int], tuple[float, float]]:
    buckets: dict[tuple, list[float]] = {}
    for y in range(main.height):
        for x in range(main.width):
            r, g, b, a = main.getpixel((x, y))
            if a < 16:
                continue
            loc = _locate_uv_face(x, y)
            if not loc:
                continue
            key = loc[:6]
            buckets.setdefault(key, []).append(_pixel_lum((r, g, b)))
    return {k: (min(v), max(v)) for k, v in buckets.items()}


def _add_worn_plate_rivets(im: Image.Image, main: Image.Image) -> None:
    px = im.load()
    mp = main.load()
    accent = TEAL_RIVET
    for part, box in (("head", HEAD), ("body", BODY), ("arm", ARM), ("leg", LEG)):
        u, v, w, h = rects(box)["north"]
        if w < 3 or h < 4:
            continue
        for rx in (1, w - 2):
            if w > 3:
                for ly in (min(2, h // 3), max(h - 3, h // 2)):
                    gx, gy = u + rx, v + ly
                    if mp[gx, gy][3] > 16:
                        px[gx, gy] = accent + (255,)


def _apply_worn_icon_cracks(im: Image.Image, main: Image.Image, material_id: str) -> None:
    """Match Voidheart item icon crack style on north-facing UV panels."""
    px = im.load()
    mp = main.load()
    for part, box in (("head", HEAD), ("body", BODY), ("arm", ARM), ("leg", LEG)):
        u, v, w, h = rects(box)["north"]
        opa = {
            (x, y)
            for y in range(h)
            for x in range(w)
            if mp[u + x, v + y][3] > 16 and px[u + x, v + y][3] > 16
        }
        if not opa:
            continue
        cracks = _crack_map(f"{material_id}_{part}", opa)
        core, dim = _crack_colors(material_id)
        for (lx, ly), role in cracks.items():
            col = core if role == "core" else dim
            px[u + lx, v + ly] = col + (255,)


def enhance_worn_layer(
    main: Image.Image,
    material_id: str,
    *,
    void_cracks: bool = False,
    plate_every: int = 3,
) -> Image.Image:
    """Remap main's speckled metal onto the icon material ramp without losing per-pixel variation."""
    ramp = [parse_hex(MATERIAL_ICON_RAMPS[material_id][k]) for k in ("outline", "shadow", "mid", "light", "spec")]
    stats = _face_luminance_stats(main)
    out = Image.new("RGBA", main.size, (0, 0, 0, 0))
    for y in range(main.height):
        for x in range(main.width):
            r, g, b, a = main.getpixel((x, y))
            if a < 16:
                continue
            if _is_worn_accent((r, g, b)):
                out.putpixel((x, y), (r, g, b, a))
                continue
            loc = _locate_uv_face(x, y)
            lmain = _pixel_lum((r, g, b))
            if loc:
                fname, _part, u, v, w, h, lx, ly = loc
                key = loc[:6]
                lmin, lmax = stats.get(key, (lmain, lmain))
                span = max(4.0, lmax - lmin)
                t = (lmain - lmin) / span
                if ly == 0:
                    t = min(1.0, t + 0.18)
                if ly == h - 1:
                    t = max(0.0, t - 0.18)
                if fname in ("north", "west", "up") and lx == 0:
                    t = min(1.0, t + 0.12)
                if fname in ("south", "east") and lx == w - 1:
                    t = max(0.0, t - 0.12)
                if plate_every > 0 and h > 2:
                    if ly > 0 and (ly % plate_every) == plate_every - 1:
                        t = 0.0
                    elif (ly % plate_every) == 0:
                        t = min(1.0, t + 0.1)
                t = max(0.0, min(1.0, t))
                idx = t * 4.0
                i0 = max(0, min(4, int(idx)))
                i1 = min(4, i0 + 1)
                frac = idx - i0
                col = tuple(
                    int(ramp[i0][c] * (1.0 - frac) + ramp[i1][c] * frac) for c in range(3)
                )
            else:
                t = max(0.0, min(1.0, lmain / max(lmain, 80)))
                idx = t * 4.0
                i0, i1 = min(4, int(idx)), min(4, int(idx) + 1)
                frac = idx - int(idx)
                col = tuple(int(ramp[i0][c] * (1 - frac) + ramp[i1][c] * frac) for c in range(3))
            out.putpixel((x, y), col + (a,))
    _add_worn_plate_rivets(out, main)
    if void_cracks:
        _apply_worn_icon_cracks(out, main, material_id)
    return out


def alpha_mask_ok(before: Image.Image, after: Image.Image) -> bool:
    for y in range(before.height):
        for x in range(before.width):
            if (before.getpixel((x, y))[3] > 0) != (after.getpixel((x, y))[3] > 0):
                return False
    return True


def paint_ore_block(seed: str = "dawnstone_ore_v3") -> Image.Image:
    """16x16 grey cobble stone (~70%) with a few gold / sky crystal clusters."""
    stone = [
        parse_hex("#5C5A56"),
        parse_hex("#6B6965"),
        parse_hex("#7A7872"),
        parse_hex("#898680"),
    ]
    gold = [parse_hex("#D4AF37"), parse_hex("#C9A227"), parse_hex("#B8860B")]
    crystal = [parse_hex("#B8E4F0"), parse_hex("#87CEEB")]
    rnd = rng_for(seed, "ore")
    out = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = out.load()
    for y in range(16):
        for x in range(16):
            band = (x // 4 + y // 4 + (x + y) % 3) % 4
            shade_n = (x + y * 2) % 3
            col = stone[(band + shade_n) % len(stone)]
            if shade_n == 0 and x % 5 == y % 4:
                col = stone[max(0, band - 1)]
            px[x, y] = col + (255,)

    gold_clusters = [(rnd.randrange(2, 14), rnd.randrange(2, 14)) for _ in range(3)]
    for cx, cy in gold_clusters:
        core = gold[rnd.randrange(len(gold))]
        for dx in range(-1, 2):
            for dy in range(-1, 2):
                nx, ny = cx + dx, cy + dy
                if 0 <= nx < 16 and 0 <= ny < 16:
                    if dx == 0 and dy == 0:
                        px[nx, ny] = core + (255,)
                    elif rnd.random() < 0.75:
                        px[nx, ny] = gold[rnd.randrange(len(gold))] + (255,)
    sky_cx, sky_cy = rnd.randrange(3, 13), rnd.randrange(3, 13)
    sky = parse_hex("#87CEEB")
    sky_bright = parse_hex("#B8E4F0")
    for dx, dy in ((0, 0), (-1, 0), (1, 0), (0, -1), (0, 1), (-1, -1), (1, 1)):
        nx, ny = sky_cx + dx, sky_cy + dy
        if 0 <= nx < 16 and 0 <= ny < 16:
            px[nx, ny] = (sky if dx == 0 and dy == 0 else sky_bright) + (255,)
    return out


def _count_opaque_colors(im: Image.Image) -> int:
    return len({px[:3] for px in im.getdata() if px[3] > 0})


def _rgb_hsv(r: int, g: int, b: int) -> tuple[float, float, float]:
    rn, gn, bn = r / 255.0, g / 255.0, b / 255.0
    mx, mn = max(rn, gn, bn), min(rn, gn, bn)
    diff = mx - mn
    v = mx
    s = 0.0 if mx == 0 else diff / mx
    if diff == 0:
        h = 0.0
    elif mx == rn:
        h = (60 * ((gn - bn) / diff) + 360) % 360
    elif mx == gn:
        h = (60 * ((bn - rn) / diff) + 120) % 360
    else:
        h = (60 * ((rn - gn) / diff) + 240) % 360
    return h, s, v


def _face_mean_hsv(layer: Image.Image, face_rect: tuple[int, int, int, int]) -> tuple[float, float, float, int]:
    u, v, w, h = face_rect
    hs: list[float] = []
    ss: list[float] = []
    vs: list[float] = []
    px = layer.load()
    brown = parse_hex("#412D1C")
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[u + x, v + y]
            if a < 16:
                continue
            if (r, g, b) == brown:
                continue
            h_deg, s, val = _rgb_hsv(r, g, b)
            hs.append(h_deg)
            ss.append(s)
            vs.append(val)
    n = len(hs)
    if not hs:
        return 0.0, 0.0, 0.0, 0
    return sum(hs) / n, sum(ss) / n, sum(vs) / n, n


def _layer_mean_hsv(layer: Image.Image) -> tuple[float, float, float]:
    """Mean hue/value over all opaque pixels (matches Grant's hue/value audit)."""
    hs: list[float] = []
    vs: list[float] = []
    brown = parse_hex("#412D1C")
    n_brown = 0
    n_all = 0
    for y in range(layer.height):
        for x in range(layer.width):
            r, g, b, a = layer.getpixel((x, y))
            if a < 16:
                continue
            n_all += 1
            if (r, g, b) == brown:
                n_brown += 1
            h_deg, _s, val = _rgb_hsv(r, g, b)
            hs.append(h_deg)
            vs.append(val)
    if not hs:
        return 0.0, 0.0, 0.0
    return sum(hs) / len(hs), sum(vs) / len(vs), n_brown / n_all


def _dawn_gold_selfcheck(root: Path, dawn_id: str, layer: Image.Image) -> None:
    """Fail if the full worn layer does not read as gold (hue 40–50°, value > 55%)."""
    h_deg, val, brown_frac = _layer_mean_hsv(layer)
    if not (40.0 <= h_deg <= 50.0) or val <= 0.55:
        raise SystemExit(
            f"{dawn_id} humanoid worn self-check failed: mean hue={h_deg:.1f}° value={val:.1%} "
            f"brown={brown_frac:.1%} (want hue 40–50° and value > 55%)"
        )


def _worn_reference_contact_sheet(root: Path, pairs: list[tuple[str, Image.Image]]) -> Path:
    """Render dawn worn layers at 5× beside main voidsteel/voidheart references."""
    scale = 5
    pad, gap, label_h = 8, 10, 16
    refs = [
        ("voidsteel ref", load_git_texture(root, "src/main/resources/assets/voidarsenal/textures/entity/equipment/humanoid/voidsteel.png")),
        ("voidheart ref", load_git_texture(root, "src/main/resources/assets/voidarsenal/textures/entity/equipment/humanoid/voidheart.png")),
    ]
    rows: list[Image.Image] = []
    tw, th = 64 * scale, 32 * scale
    for label, im in refs + pairs:
        up = im.resize((tw, th), Image.NEAREST)
        cw = tw + pad * 2
        ch = th + pad * 2 + label_h
        cell = Image.new("RGBA", (cw, ch), (28, 22, 18, 255))
        ImageDraw.Draw(cell).text((pad, 2), label, fill=(240, 232, 210, 255))
        cell.paste(up, (pad, pad + label_h), up)
        rows.append(cell)
    sheet_w = max(c.size[0] for c in rows) + 16
    sheet_h = sum(c.size[1] for c in rows) + 24
    sheet = Image.new("RGBA", (sheet_w, sheet_h), (18, 14, 12, 255))
    y = 8
    ImageDraw.Draw(sheet).text((10, y), "Dawn worn @5× vs main void refs", fill=(250, 240, 220, 255))
    y += 22
    for c in rows:
        sheet.paste(c, ((sheet_w - c.size[0]) // 2, y), c)
        y += c.size[1] + 6
    out = root / "art/dawn_worn_gold_selfcheck.png"
    out.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(out)
    return out


def _vanilla_silhouette(root: Path, recipe_rel: str) -> Image.Image:
    import vanilla_icon_remap

    recipe = vanilla_icon_remap.load_recipe(str(root / recipe_rel))
    vanilla_path = vanilla_icon_remap.ensure_vanilla_texture(recipe, str(root))
    base = Image.open(vanilla_path).convert("RGBA")
    if base.size != (16, 16):
        base = base.resize((16, 16), Image.NEAREST)
    return base


def _load_remap_base(root: Path, recipe_rel: str, fallback_git: str) -> tuple[Image.Image, Image.Image]:
    """Return (vanilla silhouette mask, remapped colour base for paint_item_icon)."""
    import vanilla_icon_remap

    strict = os.environ.get("ART_STRICT_VANILLA", "").lower() in ("1", "true", "yes")
    recipe = vanilla_icon_remap.load_recipe(str(root / recipe_rel))
    try:
        vanilla_mask = _vanilla_silhouette(root, recipe_rel)
        remapped, _ = vanilla_icon_remap.remap_icon(recipe, str(root))
        return vanilla_mask, remapped
    except SystemExit as exc:
        if strict:
            raise
        print(f"  vanilla remap unavailable for {recipe_rel} ({exc}); using {fallback_git} silhouette surrogate")
        surrogate = load_git_texture(root, fallback_git, ref="origin/main")
        return surrogate, surrogate.copy()


def _install_armor_icon_from_recipe(
    root: Path,
    recipe_rel: str,
    *,
    material_id: str,
    piece: str,
    void_cracks: bool,
    dest_rel: str,
    fallback_git: str,
) -> None:
    vanilla_mask, remapped = _load_remap_base(root, recipe_rel, fallback_git)
    new = paint_item_icon(remapped, material_id=material_id, piece=piece, void_cracks=void_cracks)
    if not silhouette_ok(vanilla_mask, new):
        raise SystemExit(f"silhouette changed for {dest_rel} (recipe {recipe_rel})")
    dest = root / dest_rel
    dest.parent.mkdir(parents=True, exist_ok=True)
    new.save(dest)
    print(f"wrote {dest_rel}")


def publish_dawnforged_p1(root: Path) -> Path:
    """Dawnforged P1: vanilla-base armor icons, worn layers, and concept-driven items when present."""
    import vanilla_icon_remap

    vanilla_icon_remap.prefetch_dawnforged_vanilla_bases(str(root))

    emissive_cfg = _dawn_emissive_cfg()
    item_base = "src/main/resources/assets/voidarsenal/textures/item"
    recipes = [
        ("pipeline/recipes/icons/dawnsteel_helmet.yaml", "dawnsteel", "helmet", False, f"{item_base}/voidsteel_helmet.png"),
        ("pipeline/recipes/icons/dawnsteel_chestplate.yaml", "dawnsteel", "chestplate", False, f"{item_base}/voidsteel_chestplate.png"),
        ("pipeline/recipes/icons/dawnsteel_leggings.yaml", "dawnsteel", "leggings", False, f"{item_base}/voidsteel_leggings.png"),
        ("pipeline/recipes/icons/dawnsteel_boots.yaml", "dawnsteel", "boots", False, f"{item_base}/voidsteel_boots.png"),
        ("pipeline/recipes/icons/sunheart_helmet.yaml", "sunheart", "helmet", True, f"{item_base}/voidheart_helmet.png"),
        ("pipeline/recipes/icons/sunheart_chestplate.yaml", "sunheart", "chestplate", True, f"{item_base}/voidheart_chestplate.png"),
        ("pipeline/recipes/icons/sunheart_leggings.yaml", "sunheart", "leggings", True, f"{item_base}/voidheart_leggings.png"),
        ("pipeline/recipes/icons/sunheart_boots.yaml", "sunheart", "boots", True, f"{item_base}/voidheart_boots.png"),
    ]
    for recipe_rel, mat, piece, cracks, fallback in recipes:
        dest = f"{item_base}/{mat}_{piece}.png"
        _install_armor_icon_from_recipe(
            root,
            recipe_rel,
            material_id=mat,
            piece=piece,
            void_cracks=cracks,
            dest_rel=dest,
            fallback_git=fallback,
        )

    ai_concepts = root / "art/sun_shard/gen/concept_a.png"
    if ai_concepts.is_file():
        subprocess.run(
            [sys.executable, str(root / "pipeline/tools/install_dawnforged_concepts.py")],
            cwd=root,
            check=True,
        )
    else:
        raise SystemExit("missing AI concepts under art/*/gen/concept_*.png")

    ore = paint_ore_block("dawnstone_ore_v3")
    if _count_opaque_colors(ore) < 8:
        raise SystemExit("dawnstone_ore has fewer than 8 opaque colors")
    ore_dest = root / "src/main/resources/assets/voidarsenal/textures/block/dawnstone_ore.png"
    ore_dest.parent.mkdir(parents=True, exist_ok=True)
    ore.save(ore_dest)
    print(f"wrote {ore_dest.relative_to(root)}")

    armor_specs = [
        ("dawnsteel", root / "content/specs/armor/dawnsteel.yaml", False),
        ("sunheart", root / "content/specs/armor/sunheart.yaml", True),
    ]
    eq_base = "src/main/resources/assets/voidarsenal/textures/entity/equipment"
    for set_id, spec_path, void_cracks in armor_specs:
        spec = load_yaml(str(spec_path))
        st = spec.setdefault("style", {})
        st["depth_ramp"] = True
        st["void_cracks"] = void_cracks
        st["seed"] = f"{set_id}_worn_v6"
        st["plate_every"] = 5
        hum, leg = paint(spec)
        for kind, im in (("humanoid", hum), ("humanoid_leggings", leg)):
            rel = f"{eq_base}/{kind}/{set_id}.png"
            dest = root / rel
            dest.parent.mkdir(parents=True, exist_ok=True)
            im.save(dest)
            em = emissive_mask_from_layer(im, emissive_cfg[set_id])
            em.save(root / f"{eq_base}/{kind}/{set_id}_emissive.png")
            print(f"wrote {rel}")

    return root / "art/dawnforged_p1_contact_sheet.png"


def _dawn_emissive_cfg() -> dict[str, list[tuple[int, int, int]]]:
    return {
        "dawnsteel": [(0xB8, 0xE4, 0xF0), (0x87, 0xCE, 0xEB)],
        "sunheart": [(0x87, 0xCE, 0xEB)],
    }


def publish_dawn_worn_and_ore(root: Path) -> Path:
    """Repaint dawnsteel/sunheart worn layers + emissive, and dawnstone_ore only (no item icons)."""
    emissive_cfg = _dawn_emissive_cfg()
    eq_base = "src/main/resources/assets/voidarsenal/textures/entity/equipment"
    sheet_pairs: list[tuple[str, Image.Image]] = []
    for set_id, spec_path, void_cracks in (
        ("dawnsteel", root / "content/specs/armor/dawnsteel.yaml", False),
        ("sunheart", root / "content/specs/armor/sunheart.yaml", True),
    ):
        spec = load_yaml(str(spec_path))
        st = spec.setdefault("style", {})
        st["depth_ramp"] = True
        st["void_cracks"] = void_cracks
        st["seed"] = f"{set_id}_worn_v6"
        st["plate_every"] = 5
        hum, leg = paint(spec)
        _dawn_gold_selfcheck(root, set_id, hum)
        for kind, im in (("humanoid", hum), ("humanoid_leggings", leg)):
            rel = f"{eq_base}/{kind}/{set_id}.png"
            dest = root / rel
            dest.parent.mkdir(parents=True, exist_ok=True)
            im.save(dest)
            em = emissive_mask_from_layer(im, emissive_cfg[set_id])
            em.save(root / f"{eq_base}/{kind}/{set_id}_emissive.png")
            print(f"wrote {rel}")
            if kind == "humanoid":
                sheet_pairs.append((f"{set_id} new", im))

    ore = paint_ore_block("dawnstone_ore_v3")
    if _count_opaque_colors(ore) < 8:
        raise SystemExit("dawnstone_ore has fewer than 8 opaque colors")
    ore_path = root / "src/main/resources/assets/voidarsenal/textures/block/dawnstone_ore.png"
    ore_path.parent.mkdir(parents=True, exist_ok=True)
    ore.save(ore_path)
    print(f"wrote {ore_path.relative_to(root)}")

    return _worn_reference_contact_sheet(root, sheet_pairs)


def publish_void_arsenal_depth(root: Path) -> Path:
    """Enhance worn equipment layers from main; leaves item icons and ingot unchanged."""
    worn_sets = [
        ("voidsteel", False),
        ("voidheart", True),
    ]
    emissive_cfg = {
        "voidsteel": [(0x10, 0xD4, 0xC6), (0x41, 0x22, 0x65)],
        "voidheart": [(0xFF, 0x6B, 0xB8), (0xE8, 0x3A, 0x8C), (0x10, 0xD4, 0xC6), (0x8E, 0x24, 0x58)],
    }
    rows: list[tuple[str, Image.Image, Image.Image, int]] = []
    base = "src/main/resources/assets/voidarsenal/textures/entity/equipment"

    for set_id, void_cracks in worn_sets:
        display = "Voidheart" if void_cracks else "Voidsteel"
        for kind, label in (("humanoid", "body"), ("humanoid_leggings", "leggings")):
            rel = f"{base}/{kind}/{set_id}.png"
            old = load_git_texture(root, rel)
            new = enhance_worn_layer(old, set_id, void_cracks=void_cracks)
            if not alpha_mask_ok(old, new):
                raise SystemExit(f"alpha layout changed for {rel}")
            dest = root / rel
            dest.parent.mkdir(parents=True, exist_ok=True)
            new.save(dest)
            rows.append((f"{display} {label}", old, new, 4))
            em = emissive_mask_from_layer(new, emissive_cfg[set_id])
            em_rel = f"{base}/{kind}/{set_id}_emissive.png"
            em.save(root / em_rel)
            print(f"wrote {rel}")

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
    ap.add_argument(
        "--publish-dawnforged-p1",
        action="store_true",
        help="Repaint Dawnforged P1 icons, ore, worn layers, and emissive masks (art-only).",
    )
    ap.add_argument(
        "--publish-dawn-worn-only",
        action="store_true",
        help="Repaint dawnsteel/sunheart worn + emissive and dawnstone_ore only; leaves item icons untouched.",
    )
    ap.add_argument("--root", default=".", help="Repo root for publish passes")
    a = ap.parse_args(argv)
    if a.publish_void_arsenal_depth:
        root = Path(a.root).resolve()
        publish_void_arsenal_depth(root)
        return 0
    if a.publish_dawn_worn_only:
        root = Path(a.root).resolve()
        publish_dawn_worn_and_ore(root)
        return 0
    if a.publish_dawnforged_p1:
        root = Path(a.root).resolve()
        publish_dawnforged_p1(root)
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
