#!/usr/bin/env python3
"""Synthetic multi-concept sheets for Dawnforged P1 (ivory, gold, amber, sky-blue palette)."""
from __future__ import annotations

import argparse
import os
import random

from PIL import Image, ImageDraw

IVORY = (255, 240, 230)
IVORY_MID = (245, 235, 220)
GOLD = (212, 175, 55)
GOLD_MID = (201, 162, 39)
AMBER = (184, 134, 11)
AMBER_DARK = (139, 90, 43)
SKY = (184, 228, 240)
SKY_CORE = (135, 206, 235)
OUTLINE = (65, 45, 28)
BG = (255, 0, 255)


def canvas(size: int) -> Image.Image:
    return Image.new("RGB", (size, size), BG)


def save(img: Image.Image, path: str) -> None:
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path, quality=95, subsampling=0)


def shard(out: str, size: int, seed: int) -> None:
    rng = random.Random(seed)
    img = canvas(size)
    d = ImageDraw.Draw(img)
    cx, cy = size // 2, size // 2 + rng.randint(-8, 8)
    r = size // 4 + rng.randint(-6, 6)
    pts = [(cx, cy - int(r * 1.2)), (cx + r, cy), (cx, cy + int(r * 1.2)), (cx - r, cy)]
    d.polygon(pts, fill=IVORY, outline=OUTLINE)
    d.polygon([(cx - r // 2, cy - r // 3), (cx, cy - r), (cx + 4, cy)], fill=GOLD)
    d.rectangle((cx - 10, cy - r // 2, cx + 10, cy + r // 2), fill=SKY_CORE)
    for _ in range(3):
        ox, oy = rng.randint(-r // 2, r // 2), rng.randint(-r // 3, r // 3)
        d.rectangle((cx + ox - 6, cy + oy - 6, cx + ox + 6, cy + oy + 6), fill=SKY)
    save(img, out)


def ingot(out: str, size: int, seed: int) -> None:
    rng = random.Random(seed)
    img = canvas(size)
    d = ImageDraw.Draw(img)
    w, h = int(size * 0.55), int(size * 0.22)
    x0, y0 = (size - w) // 2 + rng.randint(-6, 6), (size - h) // 2
    d.rounded_rectangle((x0, y0, x0 + w, y0 + h), radius=10, fill=IVORY, outline=OUTLINE, width=4)
    d.rectangle((x0 + 6, y0 + 6, x0 + w // 2, y0 + h - 6), fill=GOLD_MID)
    d.rectangle((x0 + w // 3, y0 + h // 4, x0 + 2 * w // 3, y0 + 3 * h // 4), fill=SKY)
    save(img, out)


def core(out: str, size: int, seed: int) -> None:
    rng = random.Random(seed)
    img = canvas(size)
    d = ImageDraw.Draw(img)
    cx, cy = size // 2, size // 2
    r = size // 4
    pts = [
        (cx, cy - r),
        (cx + r, cy - r // 3),
        (cx + r // 2, cy + r),
        (cx, cy + int(r * 1.2)),
        (cx - r // 2, cy + r),
        (cx - r, cy - r // 3),
    ]
    d.polygon(pts, fill=GOLD, outline=OUTLINE)
    d.ellipse((cx - r // 2, cy - r // 4, cx + r // 2, cy + r // 2), fill=IVORY_MID)
    d.ellipse((cx - r // 4, cy, cx + r // 4, cy + r // 3), fill=SKY_CORE)
    d.rectangle((cx - 10, cy - r // 2, cx + 10, cy - r // 2 + 20), fill=AMBER)
    save(img, out)


def ore_block(out: str, size: int, seed: int) -> None:
    rng = random.Random(seed)
    img = canvas(size)
    d = ImageDraw.Draw(img)
    stone = (140, 135, 128)
    d.rectangle((0, 0, size, size), fill=stone)
    for _ in range(80):
        x, y = rng.randint(0, size - 1), rng.randint(0, size - 1)
        col = rng.choice([IVORY, GOLD, AMBER, SKY, SKY_CORE])
        d.rectangle((x, y, x + rng.randint(8, 24), y + rng.randint(8, 24)), fill=col, outline=None)
    d.rectangle((size // 4, size // 4, 3 * size // 4, 3 * size // 4), outline=AMBER_DARK, width=6)
    save(img, out)


def armor_piece(out: str, piece: str, size: int, seed: int) -> None:
    rng = random.Random(seed)
    img = canvas(size)
    d = ImageDraw.Draw(img)
    cx, cy = size // 2, size // 2
    s = size // 3
    if piece == "helmet":
        d.chord((cx - s, cy - s, cx + s, cy + s // 2), 200, 340, fill=IVORY, outline=OUTLINE, width=4)
        d.rectangle((cx - s // 3, cy, cx + s // 3, cy + s // 5), fill=SKY_CORE)
    elif piece == "chestplate":
        d.rectangle((cx - s, cy - s, cx + s, cy + s), fill=GOLD_MID, outline=OUTLINE, width=4)
        d.line((cx, cy - s + 10, cx, cy + s - 16), fill=SKY, width=6)
    elif piece == "leggings":
        d.rectangle((cx - s, cy - s // 2, cx + s, cy + s), fill=IVORY, outline=OUTLINE, width=4)
        d.rectangle((cx - s + 20, cy, cx - 10, cy + s), fill=GOLD)
        d.rectangle((cx + 10, cy, cx + s - 20, cy + s), fill=GOLD)
        d.rectangle((cx - s // 2, cy - s // 2, cx + s // 2, cy - s // 2 + 24), fill=SKY)
    elif piece == "boots":
        d.rectangle((cx - s, cy, cx - 8, cy + s // 2), fill=GOLD, outline=OUTLINE, width=3)
        d.rectangle((cx + 8, cy, cx + s, cy + s // 2), fill=GOLD, outline=OUTLINE, width=3)
        d.rectangle((cx - s + 8, cy + s // 2, cx - 8, cy + s), fill=AMBER)
        d.rectangle((cx + 8, cy + s // 2, cx + s - 8, cy + s), fill=AMBER)
    save(img, out)


def write_pair(root: str, rel_dir: str, maker, size: int, base_seed: int) -> None:
    gen = os.path.join(root, rel_dir, "gen")
    maker(os.path.join(gen, "concept_a.jpg"), size, base_seed)
    maker(os.path.join(gen, "concept_b.jpg"), size, base_seed + 97)


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--root", default=".")
    ap.add_argument("--size", type=int, default=512)
    args = ap.parse_args()
    root = args.root
    write_pair(root, "art/sun_shard", shard, args.size, 11)
    write_pair(root, "art/dawnsteel_ingot", ingot, args.size, 23)
    write_pair(root, "art/sunheart_core", core, args.size, 37)
    write_pair(root, "art/dawnstone_ore", ore_block, args.size, 41)
    for piece in ("helmet", "chestplate", "leggings", "boots"):
        for arm, off in (("dawnsteel_armor", 100), ("sunheart_armor", 200)):
            gen = os.path.join(root, f"art/{arm}/gen/{piece}")
            os.makedirs(gen, exist_ok=True)
            armor_piece(os.path.join(gen, "concept_a.jpg"), piece, args.size, off + hash(piece) % 50)
            armor_piece(os.path.join(gen, "concept_b.jpg"), piece, args.size, off + 90 + hash(piece) % 50)
    print("wrote dawnforged concept pairs")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())