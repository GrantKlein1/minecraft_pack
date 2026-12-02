#!/usr/bin/env python3
"""Build a before/after 8x contact sheet for a fixed set of item icons."""
from __future__ import annotations

import argparse
import os

from PIL import Image, ImageDraw, ImageFont

LABELS = [
    ("void_shard", "Void Shard"),
    ("voidsteel_ingot", "Voidsteel Ingot"),
    ("voidsteel_helmet", "Voidsteel Helmet"),
    ("voidsteel_chestplate", "Voidsteel Chest"),
    ("voidsteel_leggings", "Voidsteel Leggings"),
    ("voidsteel_boots", "Voidsteel Boots"),
    ("voidheart_core", "Voidheart Core"),
    ("voidheart_helmet", "Voidheart Helmet"),
    ("voidheart_chestplate", "Voidheart Chest"),
    ("voidheart_leggings", "Voidheart Leggings"),
    ("voidheart_boots", "Voidheart Boots"),
]

SCALE = 16


def load_icon(path: str) -> Image.Image:
    im = Image.open(path).convert("RGBA")
    if im.size != (16, 16):
        im = im.resize((16, 16), Image.NEAREST)
    return im


def cell(bg: Image.Image, im: Image.Image, label: str, sub: str) -> Image.Image:
    w, h = 16 * SCALE + 24, 16 * SCALE + 52
    out = Image.new("RGBA", (w, h), (34, 34, 40, 255))
    checker = Image.new("RGBA", (16 * SCALE, 16 * SCALE), (150, 150, 150, 255))
    d = ImageDraw.Draw(checker)
    for yy in range(0, 16 * SCALE, SCALE):
        for xx in range(0, 16 * SCALE, SCALE):
            if (xx // SCALE + yy // SCALE) % 2:
                d.rectangle((xx, yy, xx + SCALE - 1, yy + SCALE - 1), fill=(190, 190, 190, 255))
    up = im.resize((16 * SCALE, 16 * SCALE), Image.NEAREST)
    checker.alpha_composite(up)
    out.paste(checker, (12, 28))
    t = ImageDraw.Draw(out)
    t.text((12, 6), label, fill=(220, 220, 220, 255))
    t.text((12, 16 * SCALE + 32), sub, fill=(160, 160, 170, 255))
    return out


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--before-dir", required=True)
    ap.add_argument("--after-dir", required=True)
    ap.add_argument("-o", "--out", required=True)
    args = ap.parse_args()
    rows = []
    for stem, title in LABELS:
        b = os.path.join(args.before_dir, f"{stem}.png")
        a = os.path.join(args.after_dir, f"{stem}.png")
        if not os.path.isfile(b) or not os.path.isfile(a):
            raise SystemExit(f"missing icon for {stem}")
        rows.append((title, load_icon(b), load_icon(a)))
    cw = (16 * SCALE + 24) * 2 + 16
    ch = (16 * SCALE + 52) * len(rows) + 40
    sheet = Image.new("RGBA", (cw, ch), (28, 28, 32, 255))
    d = ImageDraw.Draw(sheet)
    d.text((12, 10), "Before (shape-only placeholders)", fill=(240, 180, 120, 255))
    d.text((12 + (16 * SCALE + 24) + 16, 10), "After (full pipeline picks)", fill=(120, 230, 160, 255))
    y = 36
    for title, before, after in rows:
        left = cell(sheet, before, title, "before")
        right = cell(sheet, after, title, "after")
        sheet.paste(left, (8, y))
        sheet.paste(right, (8 + left.size[0] + 8, y))
        y += left.size[1] + 8
    os.makedirs(os.path.dirname(args.out) or ".", exist_ok=True)
    sheet.save(args.out)
    print(args.out)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())