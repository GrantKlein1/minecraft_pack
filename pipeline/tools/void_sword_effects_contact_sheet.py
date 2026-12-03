#!/usr/bin/env python3
"""Reference contact sheet for void sword dash + rift VFX (procedural, no Mojang assets)."""
from __future__ import annotations

from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "art" / "void_sword_effects_contact_sheet.png"

TEAL = (16, 212, 198, 255)
VOID = (36, 28, 52, 255)
PANEL = (48, 44, 58, 255)
LABEL = (220, 225, 235, 255)


def panel(title: str, draw_fn) -> Image.Image:
    w, h = 280, 200
    im = Image.new("RGBA", (w, h), PANEL)
    d = ImageDraw.Draw(im)
    d.text((12, 8), title, fill=LABEL)
    draw_fn(d, w, h)
    return im


def draw_dash(d: ImageDraw.Draw, w: int, h: int) -> None:
    y = 110
    for i in range(12):
        x = 40 + i * 18
        alpha = 200 - i * 12
        d.ellipse((x - 4, y - 4, x + 4, y + 4), fill=(*TEAL[:3], alpha))
    d.line((36, y, 250, y - 30), fill=TEAL, width=3)
    d.text((12, h - 28), "void_mote trail + void_dash", fill=(160, 170, 185, 255))


def draw_rift(d: ImageDraw.Draw, w: int, h: int) -> None:
    cx, cy = 150, 115
    d.ellipse((cx - 70, cy - 45, cx + 70, cy + 45), outline=TEAL, width=2)
    for _ in range(40):
        import random

        rx = random.randint(cx - 60, cx + 60)
        ry = random.randint(cy - 35, cy + 35)
        d.point((rx, ry), fill=TEAL)
    d.text((12, h - 28), "charged rift, 40 ticks", fill=(160, 170, 185, 255))


def draw_proc(d: ImageDraw.Draw, w: int, h: int) -> None:
    d.ellipse((60, 90, 100, 130), fill=VOID, outline=TEAL)
    d.ellipse((180, 75, 230, 125), fill=VOID, outline=TEAL)
    for i in range(8):
        d.line((100, 110, 120 + i * 8, 100 - i * 3), fill=TEAL, width=2)
    d.text((12, h - 28), "proc: weakness / levitation", fill=(160, 170, 185, 255))


def main() -> None:
    cols = 3
    pad = 16
    panels = [
        ("Tap right-click / R — Void Dash", draw_dash),
        ("Hold release — Void Rift", draw_rift),
        ("Hit / rift tick — Sword Proc", draw_proc),
    ]
    pw, ph = 280, 200
    header = 48
    sheet_w = pad * 2 + cols * pw + (cols - 1) * pad
    sheet_h = header + pad + ph + pad
    sheet = Image.new("RGBA", (sheet_w, sheet_h), (22, 22, 28, 255))
    draw = ImageDraw.Draw(sheet)
    draw.text((pad, 14), "Void Sword — effects reference (PR B)", fill=LABEL)
    x = pad
    for title, fn in panels:
        sheet.alpha_composite(panel(title, fn), (x, header))
        x += pw + pad
    OUT.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(OUT)
    print(OUT)


if __name__ == "__main__":
    main()