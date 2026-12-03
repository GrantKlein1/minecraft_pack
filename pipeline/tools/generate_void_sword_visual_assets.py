#!/usr/bin/env python3
"""Regenerate void_sword item strip, mcmeta, and review contact sheet (sword only)."""
from __future__ import annotations

import json
import subprocess
import sys
from io import BytesIO
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "src" / "main" / "resources" / "assets" / "voidarsenal"
ITEM_TEX = ASSETS / "textures" / "item" / "void_sword.png"
ITEM_MCETA = ASSETS / "textures" / "item" / "void_sword.png.mcmeta"
FRAMES_DIR = ROOT / "art" / "void_sword_vfx_frames"
SHEET_PATH = ROOT / "art" / "void_sword_vfx_contact_sheet.png"
MAIN_ITEM_PATH = "src/main/resources/assets/voidarsenal/textures/item/void_sword.png"

# main palette (Mojang-free procedural match)
VOID_DARK = (12, 8, 28, 255)
VOID_BASE = (20, 13, 46, 255)
PURPLE_MID = (65, 34, 101, 255)
TEAL_DEEP = (5, 126, 134, 255)
TEAL_MID = (4, 173, 170, 255)
TEAL_BRIGHT = (16, 212, 198, 255)
TEAL_GLOW = (72, 240, 225, 255)
GOLD_DARK = (150, 98, 14, 255)
GOLD_MID = (219, 162, 21, 255)
GOLD_BRIGHT = (249, 212, 61, 255)
HANDLE = (55, 26, 8, 255)
CRACK = (110, 48, 160, 255)

SIZE = 16
FRAME_COUNT = 8


def load_main_sword_from_git() -> Image.Image:
    data = subprocess.check_output(
        ["git", "show", f"origin/main:{MAIN_ITEM_PATH}"],
        cwd=ROOT,
    )
    return Image.open(BytesIO(data)).convert("RGBA")


def opaque_pixels(im: Image.Image) -> set[tuple[int, int]]:
    return {(x, y) for y in range(SIZE) for x in range(SIZE) if im.getpixel((x, y))[3] > 0}


def is_blade(x: int, y: int) -> bool:
    return y <= 10 and x >= 6


def diag_index(x: int, y: int) -> int:
    return (14 - x) + y


def neighbor_transparent(im: Image.Image, x: int, y: int, opa: set[tuple[int, int]]) -> bool:
    for dx, dy in ((0, -1), (0, 1), (-1, 0), (1, 0)):
        nx, ny = x + dx, y + dy
        if nx < 0 or ny < 0 or nx >= SIZE or ny >= SIZE:
            return True
        if (nx, ny) not in opa:
            return True
    return False


def deepen(color: tuple[int, int, int, int], amount: int = 18) -> tuple[int, int, int, int]:
    r, g, b, a = color
    return (max(0, r - amount), max(0, g - amount), max(0, b - amount), a)


def static_enhance(base: Image.Image) -> Image.Image:
    im = base.copy()
    opa = opaque_pixels(im)
    crack_coords = {(11, 4), (9, 6), (7, 7), (13, 2)}
    for x, y in sorted(opa):
        color = im.getpixel((x, y))
        if is_blade(x, y) and neighbor_transparent(im, x, y, opa):
            im.putpixel((x, y), VOID_DARK if color != PURPLE_MID else deepen(PURPLE_MID, 24))
        elif is_blade(x, y) and color == VOID_BASE:
            im.putpixel((x, y), deepen(VOID_BASE, 6))
        elif is_blade(x, y) and color in (TEAL_DEEP, TEAL_MID) and (x + y) % 3 == 0:
            im.putpixel((x, y), TEAL_BRIGHT)
        elif (x, y) in crack_coords and is_blade(x, y):
            im.putpixel((x, y), CRACK)
        elif color in (TEAL_DEEP, TEAL_MID) and y >= 5:
            im.putpixel((x, y), TEAL_BRIGHT if (x + y) % 2 == 0 else TEAL_MID)
    # bevel line along inner blade edge
    bevel = {(10, 3), (10, 4), (9, 5), (8, 6), (7, 7), (8, 8), (7, 9)}
    for x, y in bevel:
        if (x, y) in opa and is_blade(x, y):
            im.putpixel((x, y), TEAL_MID)
    return im


def apply_shimmer(im: Image.Image, frame: int, opa: set[tuple[int, int]]) -> None:
    band = (diag_index(14, 0) - frame) % FRAME_COUNT
    for x, y in opa:
        if not is_blade(x, y):
            continue
        d = diag_index(x, y)
        if d % FRAME_COUNT == band:
            im.putpixel((x, y), TEAL_GLOW)
        elif (d + 1) % FRAME_COUNT == band:
            im.putpixel((x, y), TEAL_BRIGHT)


def void_sword_frame(main: Image.Image, frame: int) -> Image.Image:
    im = static_enhance(main)
    opa = opaque_pixels(im)
    apply_shimmer(im, frame, opa)
    return im


def build_void_sword_strip(main: Image.Image) -> list[Image.Image]:
    frames = [void_sword_frame(main, i) for i in range(FRAME_COUNT)]
    strip = Image.new("RGBA", (SIZE, SIZE * FRAME_COUNT), (0, 0, 0, 0))
    for i, frame in enumerate(frames):
        strip.paste(frame, (0, i * SIZE))
    strip.save(ITEM_TEX)
    mcmeta = {
        "animation": {
            "frametime": 4,
            "frames": list(range(FRAME_COUNT)),
            "interpolate": True,
        }
    }
    ITEM_MCETA.write_text(json.dumps(mcmeta, indent=2) + "\n", encoding="utf-8")
    FRAMES_DIR.mkdir(parents=True, exist_ok=True)
    for i, frame in enumerate(frames):
        frame.save(FRAMES_DIR / f"void_sword_frame_{i:02d}.png")
    return frames


def scale_nn(im: Image.Image, factor: int) -> Image.Image:
    return im.resize((im.width * factor, im.height * factor), Image.Resampling.NEAREST)


def build_sword_contact_sheet(main: Image.Image, frames: list[Image.Image]) -> None:
    pad = 16
    compare = scale_nn(main, 20)
    compare_new = scale_nn(frames[0], 20)
    row_h = compare.height + 40
    compare_w = compare.width + compare_new.width + pad * 3
    frame_cell = scale_nn(frames[0], 10)
    frame_w = FRAME_COUNT * (frame_cell.width + pad) + pad
    sheet_w = max(compare_w, frame_w)
    sheet_h = pad + 28 + row_h + pad + frame_cell.height + 32 + pad
    sheet = Image.new("RGBA", (sheet_w, sheet_h), (18, 18, 24, 255))
    draw = ImageDraw.Draw(sheet)
    draw.text((pad, 10), "Void Sword — main vs enhanced frame 0 (20× NN)", fill=(220, 225, 235, 255))
    y = pad + 28
    draw.text((pad, y), "main", fill=(160, 170, 185, 255))
    sheet.paste(compare, (pad, y + 16), compare)
    nx = pad * 2 + compare.width
    draw.text((nx, y), "new f0", fill=(160, 170, 185, 255))
    sheet.paste(compare_new, (nx, y + 16), compare_new)
    y += row_h + pad
    draw.text((pad, y), "All 8 frames (10× NN)", fill=(220, 225, 235, 255))
    y += 22
    x = pad
    for i, frame in enumerate(frames):
        cell = scale_nn(frame, 10)
        sheet.paste(cell, (x, y), cell)
        draw.text((x, y + cell.height + 4), f"f{i}", fill=(140, 150, 165, 255))
        x += cell.width + pad
    SHEET_PATH.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(SHEET_PATH)


def main() -> None:
    main_sword = load_main_sword_from_git()
    frames = build_void_sword_strip(main_sword)
    build_sword_contact_sheet(main_sword, frames)
    print(ITEM_TEX)
    print(SHEET_PATH)


if __name__ == "__main__":
    try:
        main()
    except subprocess.CalledProcessError as exc:
        print(exc, file=sys.stderr)
        sys.exit(1)