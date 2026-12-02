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
import sys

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
        self.trim = parse_hex(style.get("trim", "#1B1426"))
        self.accent = parse_hex(style.get("accent", "#F9D43D"))
        self.pattern = style.get("pattern", "plates")
        self.every = int(style.get("plate_every", 4))
        self.rivets = bool(style.get("rivets", True))
        self.noise = float(style.get("noise", 0.1))
        self.seed = seed

    def face(self, px, rect, face, part, rows=None, from_bottom=False, open_rows=None):
        """Paint one face. rows: number of covered rows (None = all). open_rows: transparent rows (visor)."""
        u, v, w, h = rect
        rnd = rng_for(self.seed, part, face)
        tone = {"up": 2, "north": 1, "south": 1, "east": 1, "west": 1, "down": 0}[face]
        side_dark = face in ("east", "west")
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
                        t = min(3, t + 1)  # lit top edge
                    if self.pattern in ("plates", "ridges") and (y - y0) % self.every == self.every - 1:
                        t = 0  # seam
                    if self.pattern == "ridges" and (y - y0) % self.every == 0:
                        t = 3
                n = rnd.random()
                if n < self.noise:
                    t = max(0, t - 1)
                elif n > 1 - self.noise * 0.6:
                    t = min(3, t + 1)
                col = self.base[t]
                # trim on the edges of the covered region
                edge = face not in ("up", "down") and (y == y1 or (x in (0, w - 1) and face in ("north", "south") and w >= 6))
                if face not in ("up", "down") and rows is not None and not from_bottom and y == y1:
                    edge = True
                if face not in ("up", "down") and rows is not None and from_bottom and y == y0:
                    edge = True
                if edge:
                    col = self.trim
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
    return hum, leg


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
    ap.add_argument("spec")
    ap.add_argument("--out", required=True)
    ap.add_argument("--no-preview", action="store_true")
    a = ap.parse_args(argv)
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
