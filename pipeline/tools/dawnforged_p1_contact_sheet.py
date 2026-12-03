#!/usr/bin/env python3
"""Dawnforged P1 contact sheet: item icons, ore block, worn armor layers at 8x nearest-neighbor."""
from __future__ import annotations

import os
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "src/main/resources/assets/voidarsenal/textures"
OUT = ROOT / "art/dawnforged_p1_contact_sheet.png"
SCALE = 8
PAD = 12
LABEL_H = 18


def load16(path: Path) -> Image.Image:
    im = Image.open(path).convert("RGBA")
    if im.size != (16, 16):
        im = im.resize((16, 16), Image.NEAREST)
    return im


def load_layer(path: Path) -> Image.Image:
    im = Image.open(path).convert("RGBA")
    return im


def tile(im: Image.Image, label: str) -> Image.Image:
    w, h = im.size
    cw, ch = w * SCALE + PAD * 2, h * SCALE + PAD * 2 + LABEL_H
    out = Image.new("RGBA", (cw, ch), (32, 32, 38, 255))
    up = im.resize((w * SCALE, h * SCALE), Image.NEAREST)
    out.alpha_composite(up, (PAD, PAD + LABEL_H))
    d = ImageDraw.Draw(out)
    d.text((PAD, 4), label, fill=(230, 230, 235, 255))
    return out


def main() -> int:
    rows: list[tuple[str, Image.Image]] = []
    icons = [
        ("Sun Shard", ASSETS / "item/sun_shard.png"),
        ("Dawnsteel Ingot", ASSETS / "item/dawnsteel_ingot.png"),
        ("Sunheart Core", ASSETS / "item/sunheart_core.png"),
        ("Dawnstone Ore", ASSETS / "block/dawnstone_ore.png"),
        ("Dawnsteel Helmet", ASSETS / "item/dawnsteel_helmet.png"),
        ("Dawnsteel Chest", ASSETS / "item/dawnsteel_chestplate.png"),
        ("Dawnsteel Leggings", ASSETS / "item/dawnsteel_leggings.png"),
        ("Dawnsteel Boots", ASSETS / "item/dawnsteel_boots.png"),
        ("Sunheart Helmet", ASSETS / "item/sunheart_helmet.png"),
        ("Sunheart Chest", ASSETS / "item/sunheart_chestplate.png"),
        ("Sunheart Leggings", ASSETS / "item/sunheart_leggings.png"),
        ("Sunheart Boots", ASSETS / "item/sunheart_boots.png"),
    ]
    for label, path in icons:
        rows.append((label, load16(path)))
    layers = [
        ("Worn dawnsteel (body)", ASSETS / "entity/equipment/humanoid/dawnsteel.png"),
        ("Worn dawnsteel (legs)", ASSETS / "entity/equipment/humanoid_leggings/dawnsteel.png"),
        ("Worn sunheart (body)", ASSETS / "entity/equipment/humanoid/sunheart.png"),
        ("Worn sunheart (legs)", ASSETS / "entity/equipment/humanoid_leggings/sunheart.png"),
    ]
    for label, path in layers:
        rows.append((label, load_layer(path)))

    tiles = [tile(im, label) for label, im in rows]
    cw = max(t.size[0] for t in tiles) + PAD
    ch = sum(t.size[1] for t in tiles) + PAD * (len(tiles) + 1)
    sheet = Image.new("RGBA", (cw, ch), (24, 24, 28, 255))
    y = PAD
    for t in tiles:
        sheet.paste(t, (PAD, y))
        y += t.size[1] + PAD
    os.makedirs(OUT.parent, exist_ok=True)
    sheet.save(OUT)
    print(OUT)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())