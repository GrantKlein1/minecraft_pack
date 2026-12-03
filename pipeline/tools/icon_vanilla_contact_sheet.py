#!/usr/bin/env python3
"""Three-column contact sheet: vanilla base | current icon | new icon (8x and 16x scale rows)."""
from __future__ import annotations

import argparse
import os

from PIL import Image, ImageDraw

SCALE = 8


def load16(path: str) -> Image.Image:
    im = Image.open(path).convert("RGBA")
    if im.size != (16, 16):
        im = im.resize((16, 16), Image.NEAREST)
    return im


def upscale(im: Image.Image, scale: int) -> Image.Image:
    w, h = im.size
    big = im.resize((w * scale, h * scale), Image.NEAREST)
    bg = Image.new("RGBA", big.size, (150, 150, 150, 255))
    d = ImageDraw.Draw(bg)
    for yy in range(0, big.height, scale):
        for xx in range(0, big.width, scale):
            if (xx // scale + yy // scale) % 2:
                d.rectangle((xx, yy, xx + scale - 1, yy + scale - 1), fill=(190, 190, 190, 255))
    bg.alpha_composite(big)
    return bg


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--rows", nargs="+", required=True, help="rows as id:vanilla:current:new")
    ap.add_argument("-o", "--out", required=True)
    ap.add_argument("--scale", type=int, default=8)
    args = ap.parse_args()
    pad = 12
    cell = 16 * args.scale + pad * 2
    header_h = 28
    row_h = cell * 2 + 36 + pad
    cw = cell * 3 + pad * 4
    ch = header_h + len(args.rows) * row_h + pad
    sheet = Image.new("RGBA", (cw, ch), (28, 28, 32, 255))
    d = ImageDraw.Draw(sheet)
    labels = ("Vanilla base", "Current icon", "New icon")
    x0 = pad
    for i, lab in enumerate(labels):
        d.text((x0 + i * (cell + pad) + pad, 8), lab, fill=(200, 200, 210, 255))
    y = header_h
    for row in args.rows:
        parts = row.split(":")
        if len(parts) != 4:
            raise SystemExit(f"bad row {row!r}, want id:vanilla:current:new")
        title, vp, cp, np = parts
        d.text((pad, y), title, fill=(240, 220, 160, 255))
        imgs = [load16(vp), load16(cp), load16(np)]
        for scale, sub in ((args.scale, f"{args.scale}x"), (16, "16x")):
            yy = y + 18 + (0 if scale == args.scale else cell + 8)
            d.text((pad, yy - 14), sub, fill=(140, 140, 150, 255))
            for col, im in enumerate(imgs):
                up = upscale(im, scale)
                xx = pad + col * (cell + pad)
                sheet.paste(up, (xx + pad, yy))
        y += row_h
    os.makedirs(os.path.dirname(os.path.abspath(args.out)) or ".", exist_ok=True)
    sheet.save(args.out)
    print(args.out)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())