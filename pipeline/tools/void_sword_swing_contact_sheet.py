#!/usr/bin/env python3
"""Contact sheet for Void Sword first-person swing keyframes (keep in sync with VoidSwordSwingKeyframes.java)."""
from __future__ import annotations

import math
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "art" / "void_sword_swing_contact_sheet.png"

DURATION_TICKS = 9
KEYFRAMES = [
    (0.00, 0.0, 0.0, 0.0),
    (0.12, -6.0, 14.0, -8.0),
    (0.30, -18.0, 32.0, -22.0),
    (0.50, -28.0, 24.0, -30.0),
    (0.68, -14.0, -6.0, 12.0),
    (0.85, -4.0, -10.0, 6.0),
    (1.00, 0.0, 0.0, 0.0),
]

TEAL = (16, 212, 198, 255)
VOID = (36, 28, 52, 255)
PANEL = (42, 40, 52, 255)
LABEL = (220, 225, 235, 255)
MUTED = (150, 158, 175, 255)


def lerp(a: float, b: float, t: float) -> float:
    return a + (b - a) * t


def sample(progress: float) -> tuple[float, float, float]:
    if progress <= KEYFRAMES[0][0]:
        return KEYFRAMES[0][1:]
    if progress >= KEYFRAMES[-1][0]:
        return KEYFRAMES[-1][1:]
    for i in range(len(KEYFRAMES) - 1):
        t0, px0, py0, rz0 = KEYFRAMES[i]
        t1, px1, py1, rz1 = KEYFRAMES[i + 1]
        if t0 <= progress <= t1:
            span = t1 - t0
            u = 0.0 if span <= 0 else (progress - t0) / span
            return lerp(px0, px1, u), lerp(py0, py1, u), lerp(rz0, rz1, u)
    return (0.0, 0.0, 0.0)


def draw_sword_arm(d: ImageDraw.Draw, cx: int, cy: int, pitch: float, yaw: float, roll: float) -> None:
    length = 52
    rad = math.radians(yaw + roll * 0.35)
    tip_x = cx + int(math.sin(rad) * length)
    tip_y = cy - int(math.cos(rad) * length) + int(pitch * 0.6)
    d.rounded_rectangle((cx - 18, cy + 8, cx + 18, cy + 22), radius=6, fill=VOID, outline=TEAL, width=2)
    d.line((cx, cy, tip_x, tip_y), fill=TEAL, width=5)
    d.ellipse((tip_x - 4, tip_y - 4, tip_x + 4, tip_y + 4), fill=(220, 220, 230, 255))


def panel(progress: float, tick: int) -> Image.Image:
    w, h = 200, 180
    im = Image.new("RGBA", (w, h), PANEL)
    d = ImageDraw.Draw(im)
    pitch, yaw, roll = sample(progress)
    d.text((10, 8), f"t={tick}/{DURATION_TICKS}  p={progress:.2f}", fill=LABEL)
    d.text((10, 26), f"X{pitch:.0f} Y{yaw:.0f} Z{roll:.0f}°", fill=MUTED)
    draw_sword_arm(d, w // 2, h // 2 + 22, pitch, yaw, roll)
    d.text((10, h - 22), "stab + overlay", fill=MUTED)
    return im


def main() -> None:
    cols = 5
    pad = 14
    header = 56
    pw, ph = 200, 180
    rows = math.ceil((DURATION_TICKS + 1) / cols)
    sheet_w = pad * 2 + cols * pw + (cols - 1) * pad
    sheet_h = header + pad + rows * ph + (rows - 1) * pad + pad
    sheet = Image.new("RGBA", (sheet_w, sheet_h), (18, 18, 24, 255))
    draw = ImageDraw.Draw(sheet)
    draw.text(
        (pad, 12),
        "Void Sword — first-person swing keyframes (attack_animation: stab, 9 ticks)",
        fill=LABEL,
    )
    draw.text(
        (pad, 32),
        "Extra PoseStack rotation layered in client; values in VoidSwordSwingKeyframes",
        fill=MUTED,
    )
    x0 = pad
    y0 = header
    for tick in range(DURATION_TICKS + 1):
        progress = min(1.0, tick / DURATION_TICKS)
        col = tick % cols
        row = tick // cols
        x = x0 + col * (pw + pad)
        y = y0 + row * (ph + pad)
        sheet.alpha_composite(panel(progress, tick), (x, y))
    OUT.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(OUT)
    print(OUT)


if __name__ == "__main__":
    main()