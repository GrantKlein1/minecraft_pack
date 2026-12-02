#!/usr/bin/env python3
"""
Synthetic flat concept sheets for local smoke tests only — NOT the production art path.

Production icons: AI images in art/<id>/gen/ -> make_assets.py -> pixelize.py + texture_critic.py
(see pipeline/README.md). make_assets.py refuses --install when gen/ only has concept.jpg from this script.
"""
from __future__ import annotations

import argparse
import os

from PIL import Image, ImageDraw

BASE = (65, 34, 101)  # #412265
MID = (48, 28, 78)
TRIM = (20, 13, 46)  # #140D2E
ACCENT = (16, 212, 198)  # #10D4C6
HIGH = (120, 80, 160)
# Magenta chroma key: pixelize flood-bg must not confuse object purples with the backdrop.
BG = (255, 0, 255)


def canvas(size: int = 512) -> Image.Image:
    return Image.new("RGB", (size, size), BG)


def outline(draw: ImageDraw.ImageDraw, shape, outline_w: int = 4) -> None:
    if shape == "poly":
        return
    draw.rectangle(shape, outline=TRIM, width=outline_w)


def save(img: Image.Image, path: str) -> None:
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path, quality=95, subsampling=0)


def shard(out: str, size: int) -> None:
    img = canvas(size)
    d = ImageDraw.Draw(img)
    cx, cy = size // 2, size // 2
    r = size // 4
    pts = [(cx, cy - int(r * 1.2)), (cx + r, cy), (cx, cy + int(r * 1.2)), (cx - r, cy)]
    d.polygon(pts, fill=BASE, outline=TRIM)
    d.polygon([(cx - r // 2, cy - r // 3), (cx, cy - r), (cx + 4, cy)], fill=HIGH)
    d.rectangle((cx - 8, cy - r // 2, cx + 8, cy + r // 2), fill=ACCENT)
    for ox, oy in [(-r // 3, r // 6), (r // 4, -r // 8)]:
        d.rectangle((cx + ox - 6, cy + oy - 6, cx + ox + 6, cy + oy + 6), fill=ACCENT)
    save(img, out)


def ingot(out: str, size: int) -> None:
    img = canvas(size)
    d = ImageDraw.Draw(img)
    w, h = int(size * 0.55), int(size * 0.22)
    x0, y0 = (size - w) // 2, (size - h) // 2
    d.rounded_rectangle((x0, y0, x0 + w, y0 + h), radius=10, fill=BASE, outline=TRIM, width=4)
    d.rectangle((x0 + 6, y0 + 6, x0 + w // 2, y0 + h - 6), fill=MID)
    d.rectangle((x0 + w // 3, y0 + h // 4, x0 + 2 * w // 3, y0 + 3 * h // 4), fill=ACCENT)
    save(img, out)


def armor_icon(out: str, piece: str, size: int) -> None:
    img = canvas(size)
    d = ImageDraw.Draw(img)
    cx, cy = size // 2, size // 2
    s = size // 3
    margin = size // 8
    if piece == "helmet":
        d.chord((cx - s, cy - s, cx + s, cy + s // 2), 200, 340, fill=BASE, outline=TRIM, width=4)
        d.rectangle((cx - s // 2, cy - s // 4, cx + s // 2, cy + s // 3), fill=MID, outline=TRIM, width=2)
        d.rectangle((cx - s // 3, cy, cx + s // 3, cy + s // 5), fill=ACCENT)
    elif piece == "chestplate":
        pad = size // 6
        top, bot = cy - int(s * 0.75) + pad, cy + int(s * 0.65) - pad
        side = int(s * 0.72)
        d.rectangle((cx - side, top, cx + side, bot), fill=BASE, outline=TRIM, width=4)
        inset = max(12, margin // 2)
        d.rectangle((cx - side + inset, top + inset, cx - inset * 2, cy), fill=HIGH)
        d.rectangle((cx + inset * 2, top + inset, cx + side - inset, cy), fill=HIGH)
        sh = side // 2
        d.rectangle((cx - sh // 2, top + margin, cx + sh // 2, top + margin + 24), fill=ACCENT)
        d.line((cx, top + 10, cx, bot - 16), fill=ACCENT, width=5)
    elif piece == "leggings":
        waist = cy - s // 2
        hem = cy + s // 2
        d.rectangle((cx - s, waist, cx + s, hem), fill=BASE, outline=TRIM, width=4)
        leg_w = s // 2 + margin // 2
        d.rectangle((cx - s + margin, cy - margin // 2, cx - margin, hem), fill=MID, outline=TRIM, width=3)
        d.rectangle((cx + margin, cy - margin // 2, cx + s - margin, hem), fill=MID, outline=TRIM, width=3)
        d.rectangle((cx - leg_w, waist + 8, cx + leg_w, waist + 24), fill=ACCENT)
        d.line((cx - s + margin, waist + 12, cx - margin, hem - 8), fill=ACCENT, width=5)
        d.line((cx + margin, waist + 12, cx + s - margin, hem - 8), fill=ACCENT, width=5)
    elif piece == "boots":
        leg_h = int(size * 0.22)
        foot_h = int(size * 0.14)
        gap = size // 12
        top = cy - leg_h // 2
        mid = top + leg_h
        bot = mid + foot_h
        lx0, lx1 = cx - s, cx - gap
        rx0, rx1 = cx + gap, cx + s
        d.rectangle((lx0, top, lx1, mid), fill=BASE, outline=TRIM, width=4)
        d.rectangle((rx0, top, rx1, mid), fill=BASE, outline=TRIM, width=4)
        d.rectangle((lx0, mid, lx1, bot), fill=MID, outline=TRIM, width=3)
        d.rectangle((rx0, mid, rx1, bot), fill=MID, outline=TRIM, width=3)
        d.rectangle((lx0 + 8, top + 8, lx1 - 8, top + 28), fill=ACCENT)
        d.rectangle((rx0 + 8, top + 8, rx1 - 8, top + 28), fill=ACCENT)
    else:
        raise ValueError(piece)
    save(img, out)


HEART = (45, 26, 72)  # #2D1045
HEART_MID = (32, 18, 52)
HEART_ACCENT = (232, 58, 140)  # #E83A8C


def voidheart_core(out: str, size: int) -> None:
    img = canvas(size)
    d = ImageDraw.Draw(img)
    cx, cy = size // 2, size // 2
    r = size // 4
    pts = [(cx, cy - r), (cx + r, cy - r // 3), (cx + r // 2, cy + r), (cx, cy + int(r * 1.2)), (cx - r // 2, cy + r), (cx - r, cy - r // 3)]
    d.polygon(pts, fill=HEART, outline=TRIM)
    d.ellipse((cx - r // 2, cy - r // 4, cx + r // 2, cy + r // 2), fill=HEART_MID)
    d.ellipse((cx - r // 4, cy, cx + r // 4, cy + r // 3), fill=HEART_ACCENT)
    d.rectangle((cx - 10, cy - r // 2, cx + 10, cy - r // 2 + 20), fill=ACCENT)
    save(img, out)


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--root", default=".")
    ap.add_argument("--size", type=int, default=512)
    args = ap.parse_args()
    root = args.root
    shard(os.path.join(root, "art/void_shard/gen/concept.jpg"), args.size)
    ingot(os.path.join(root, "art/voidsteel_ingot/gen/concept.jpg"), args.size)
    voidheart_core(os.path.join(root, "art/voidheart_core/gen/concept.jpg"), args.size)
    for piece in ("helmet", "chestplate", "leggings", "boots"):
        armor_icon(os.path.join(root, f"art/voidsteel_armor/gen/{piece}/concept.jpg"), piece, args.size)
        armor_icon(os.path.join(root, f"art/voidheart_armor/gen/{piece}/concept.jpg"), piece, args.size)
    print("wrote concept sheets for shard, ingot, voidheart, and armor icons")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())