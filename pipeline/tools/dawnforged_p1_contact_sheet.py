#!/usr/bin/env python3
"""Dawnforged P1 contact sheet: each new icon beside its Void counterpart at 8x."""
from __future__ import annotations

import os
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "src/main/resources/assets/voidarsenal/textures"
OUT = ROOT / "art/dawnforged_p1_contact_sheet.png"
SCALE = 8
PAD = 12
LABEL_H = 22
GAP = 8


def load16(path: Path) -> Image.Image:
    im = Image.open(path).convert("RGBA")
    if im.size != (16, 16):
        im = im.resize((16, 16), Image.NEAREST)
    return im


def load_layer(path: Path) -> Image.Image:
    return Image.open(path).convert("RGBA")


def upscale(im: Image.Image, scale: int) -> Image.Image:
    w, h = im.size
    up = im.resize((w * scale, h * scale), Image.NEAREST)
    return up


def pair_row(title: str, void_path: Path, dawn_path: Path, *, layer: bool = False) -> Image.Image:
    left = load_layer(void_path) if layer else load16(void_path)
    right = load_layer(dawn_path) if layer else load16(dawn_path)
    sw = max(left.width, right.width) * SCALE
    sh = max(left.height, right.height) * SCALE
    cell_w = sw + PAD * 2
    cell_h = sh + PAD * 2 + LABEL_H
    row_w = cell_w * 2 + GAP
    row_h = cell_h
    out = Image.new("RGBA", (row_w, row_h), (28, 28, 34, 255))
    d = ImageDraw.Draw(out)
    d.text((PAD, 4), title, fill=(235, 225, 200, 255))
    for col, (label, im) in enumerate((("Void ref", left), ("Dawnforged", right))):
        x0 = col * (cell_w + GAP)
        d.text((x0 + PAD, LABEL_H - 2), label, fill=(160, 165, 175, 255))
        up = upscale(im, SCALE)
        out.alpha_composite(up, (x0 + PAD, LABEL_H + PAD - 4))
    return out


def main() -> int:
    rows: list[Image.Image] = []
    pairs = [
        ("Sun Shard", ASSETS / "item/void_shard.png", ASSETS / "item/sun_shard.png"),
        ("Dawnsteel Ingot", ASSETS / "item/voidsteel_ingot.png", ASSETS / "item/dawnsteel_ingot.png"),
        ("Sunheart Core", ASSETS / "item/voidheart_core.png", ASSETS / "item/sunheart_core.png"),
        (
            "Dawnsteel Helmet",
            ASSETS / "item/voidsteel_helmet.png",
            ASSETS / "item/dawnsteel_helmet.png",
        ),
        (
            "Dawnsteel Chest",
            ASSETS / "item/voidsteel_chestplate.png",
            ASSETS / "item/dawnsteel_chestplate.png",
        ),
        (
            "Dawnsteel Leggings",
            ASSETS / "item/voidsteel_leggings.png",
            ASSETS / "item/dawnsteel_leggings.png",
        ),
        (
            "Dawnsteel Boots",
            ASSETS / "item/voidsteel_boots.png",
            ASSETS / "item/dawnsteel_boots.png",
        ),
        (
            "Sunheart Helmet",
            ASSETS / "item/voidheart_helmet.png",
            ASSETS / "item/sunheart_helmet.png",
        ),
        (
            "Sunheart Chest",
            ASSETS / "item/voidheart_chestplate.png",
            ASSETS / "item/sunheart_chestplate.png",
        ),
        (
            "Sunheart Leggings",
            ASSETS / "item/voidheart_leggings.png",
            ASSETS / "item/sunheart_leggings.png",
        ),
        (
            "Sunheart Boots",
            ASSETS / "item/voidheart_boots.png",
            ASSETS / "item/sunheart_boots.png",
        ),
    ]
    for title, void_p, dawn_p in pairs:
        rows.append(pair_row(title, void_p, dawn_p))
    layer_pairs = [
        (
            "Worn dawnsteel (body)",
            ASSETS / "entity/equipment/humanoid/voidsteel.png",
            ASSETS / "entity/equipment/humanoid/dawnsteel.png",
        ),
        (
            "Worn dawnsteel (legs)",
            ASSETS / "entity/equipment/humanoid_leggings/voidsteel.png",
            ASSETS / "entity/equipment/humanoid_leggings/dawnsteel.png",
        ),
        (
            "Worn sunheart (body)",
            ASSETS / "entity/equipment/humanoid/voidheart.png",
            ASSETS / "entity/equipment/humanoid/sunheart.png",
        ),
        (
            "Worn sunheart (legs)",
            ASSETS / "entity/equipment/humanoid_leggings/voidheart.png",
            ASSETS / "entity/equipment/humanoid_leggings/sunheart.png",
        ),
        ("Dawnstone Ore (16px)", ASSETS / "block/dawnstone_ore.png", ASSETS / "block/dawnstone_ore.png"),
    ]
    for title, void_p, dawn_p in layer_pairs:
        if title.startswith("Dawnstone"):
            im = load16(dawn_p)
            tile = Image.new("RGBA", (im.width * SCALE + PAD * 2, im.height * SCALE + PAD * 2 + LABEL_H), (28, 28, 34, 255))
            ImageDraw.Draw(tile).text((PAD, 4), title, fill=(235, 225, 200, 255))
            tile.alpha_composite(upscale(im, SCALE), (PAD, LABEL_H + PAD - 4))
            rows.append(tile)
        else:
            rows.append(pair_row(title, void_p, dawn_p, layer=True))

    cw = max(r.size[0] for r in rows) + PAD
    ch = sum(r.size[1] for r in rows) + PAD * (len(rows) + 1)
    sheet = Image.new("RGBA", (cw, ch), (20, 20, 24, 255))
    y = PAD
    for r in rows:
        sheet.paste(r, ((cw - r.size[0]) // 2, y))
        y += r.size[1] + PAD
    os.makedirs(OUT.parent, exist_ok=True)
    sheet.save(OUT)
    print(OUT)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())