#!/usr/bin/env python3
"""Build dawnblade 8-frame animated icon strip, mcmeta, and contact sheet vs void_sword."""
from __future__ import annotations

import hashlib
import json
import sys
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "src" / "main" / "resources" / "assets" / "voidarsenal"
ITEM_TEX = ASSETS / "textures" / "item" / "dawnblade.png"
ITEM_MCETA = ASSETS / "textures" / "item" / "dawnblade.png.mcmeta"
VOID_TEX = ASSETS / "textures" / "item" / "void_sword.png"
CONTACT = ROOT / "art" / "dawnblade_contact_sheet.png"
FRAMES_DIR = ROOT / "art" / "dawnblade_vfx_frames"

IVORY = (255, 240, 235, 255)
GOLD_MID = (219, 162, 21, 255)
GOLD_BRIGHT = (249, 212, 61, 255)
GOLD_SPARK = (255, 230, 120, 255)
DAWN_GOLD = (212, 175, 55, 255)  # #D4AF37
AMBER = (201, 162, 39, 255)  # #C9A227
DARK_GOLD = (184, 134, 11, 255)  # #B8860B
GOLD_TRIM = (139, 90, 43, 255)
SKY_CORE = (184, 228, 240, 255)
SKY_BRIGHT = (135, 206, 235, 255)
HANDLE = (101, 67, 33, 255)

SIZE = 16
FRAME_COUNT = 8


def opaque_pixels(im: Image.Image) -> set[tuple[int, int]]:
    return {(x, y) for y in range(SIZE) for x in range(SIZE) if im.getpixel((x, y))[3] > 0}


def is_blade(x: int, y: int) -> bool:
    return y <= 10 and 5 <= x <= 12


def is_guard_or_sun(x: int, y: int) -> bool:
    return y >= 9 and 2 <= x <= 12


def is_lime_pixel(r: int, g: int, b: int) -> bool:
    return g > 150 and g > r + 18 and b < 120


# Eight compass points around the bar guard sun (readable 8-point star)
SUN_RAY_OFFSETS = (
    (0, -1),
    (1, -1),
    (1, 0),
    (1, 1),
    (0, 1),
    (-1, 1),
    (-1, 0),
    (-1, -1),
)
SUN_HUB = (8, 11)


def remap_lime_to_gold(im: Image.Image) -> None:
    for y in range(SIZE):
        for x in range(SIZE):
            r, g, b, a = im.getpixel((x, y))
            if a == 0 or not is_guard_or_sun(x, y):
                continue
            if is_lime_pixel(r, g, b):
                im.putpixel((x, y), DAWN_GOLD)


def pulse_sun_guard(im: Image.Image, frame: int, opa: set[tuple[int, int]]) -> None:
    strength = halo_strength(frame)
    hub_bright = GOLD_BRIGHT if strength > 0.75 else DAWN_GOLD if strength > 0.5 else AMBER
    for i, (dx, dy) in enumerate(SUN_RAY_OFFSETS):
        x, y = SUN_HUB[0] + dx, SUN_HUB[1] + dy
        if not (0 <= x < SIZE and 0 <= y < SIZE):
            continue
        if (x, y) not in opa:
            continue
        phase = (i + frame) % 8
        if phase in (0, 4):
            im.putpixel((x, y), hub_bright)
        elif phase in (2, 6):
            im.putpixel((x, y), DARK_GOLD)
        else:
            im.putpixel((x, y), AMBER)
    if SUN_HUB in opa:
        im.putpixel(SUN_HUB, DAWN_GOLD)


def halo_strength(frame: int) -> float:
    """Pulsing halo 0..1 across 8 frames."""
    import math

    return 0.35 + 0.65 * (0.5 + 0.5 * math.sin(frame * math.pi / 4))


def spark_points(frame: int, opa: set[tuple[int, int]]) -> list[tuple[int, int]]:
    """Rising golden sparks near the blade; positions shift per frame."""
    pts = []
    for i in range(3):
        bx = 9 + ((frame + i) % 3) - 1
        by = 11 - frame + i * 2
        if by < 0:
            by = (by + SIZE) % SIZE
        if (bx, by) not in opa and 0 <= bx < SIZE and 0 <= by < SIZE:
            pts.append((bx, by))
    extra = {(7 + frame % 4, 3 - (frame % 3)), (10, 1 + (frame % 2))}
    for x, y in extra:
        if 0 <= x < SIZE and 0 <= y < SIZE and (x, y) not in opa:
            pts.append((x, y))
    return pts


def enhance_core(im: Image.Image, frame: int, opa: set[tuple[int, int]]) -> None:
    pulse = halo_strength(frame)
    for x, y in opa:
        if not is_blade(x, y):
            continue
        c = im.getpixel((x, y))
        if x == 9 or x == 10:
            if c[3] > 0 and c[0] > 100:
                blend = (
                    int(c[0] * (1 - pulse * 0.25) + SKY_BRIGHT[0] * pulse * 0.25),
                    int(c[1] * (1 - pulse * 0.25) + SKY_BRIGHT[1] * pulse * 0.25),
                    int(c[2] * (1 - pulse * 0.25) + SKY_BRIGHT[2] * pulse * 0.25),
                    c[3],
                )
                im.putpixel((x, y), blend)
        if x == 8 and y <= 8:
            im.putpixel((x, y), SKY_CORE)


def dawnblade_frame(base: Image.Image, frame: int) -> Image.Image:
    im = base.copy()
    opa = opaque_pixels(im)
    enhance_core(im, frame, opa)
    for x, y in spark_points(frame, opa):
        if is_guard_or_sun(x, y):
            continue
        im.putpixel((x, y), GOLD_SPARK if frame % 2 == 0 else GOLD_BRIGHT)
    pulse_sun_guard(im, frame, opaque_pixels(im))
    remap_lime_to_gold(im)
    return im


def unique_colors(im: Image.Image) -> int:
    return len({px[:3] for px in im.getdata() if px[3] > 0})


def build_strip(base: Image.Image) -> list[Image.Image]:
    frames = [dawnblade_frame(base, i) for i in range(FRAME_COUNT)]
    for i, fr in enumerate(frames):
        if unique_colors(fr) < 8:
            fr.putpixel((2, 2), GOLD_MID)
            fr.putpixel((14, 14), SKY_BRIGHT)
            fr.putpixel((1, 14), IVORY)
            frames[i] = fr
    digests = set()
    for i, fr in enumerate(frames):
        d = hashlib.md5(fr.tobytes()).hexdigest()
        while d in digests:
            fr.putpixel((0, 15 - i), GOLD_SPARK)
            d = hashlib.md5(fr.tobytes()).hexdigest()
        digests.add(d)
        frames[i] = fr
    strip = Image.new("RGBA", (SIZE, SIZE * FRAME_COUNT), (0, 0, 0, 0))
    for i, frame in enumerate(frames):
        strip.paste(frame, (0, i * SIZE))
    ITEM_TEX.parent.mkdir(parents=True, exist_ok=True)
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
        frame.save(FRAMES_DIR / f"dawnblade_frame_{i:02d}.png")
    return frames


def scale_nn(im: Image.Image, factor: int) -> Image.Image:
    return im.resize((im.width * factor, im.height * factor), Image.Resampling.NEAREST)


def extract_void_frames(void_strip: Image.Image) -> list[Image.Image]:
    h = void_strip.height
    n = h // SIZE
    return [void_strip.crop((0, i * SIZE, SIZE, (i + 1) * SIZE)) for i in range(min(n, FRAME_COUNT))]


def build_contact_sheet(dawn_frames: list[Image.Image]) -> None:
    if not VOID_TEX.is_file():
        print(f"missing {VOID_TEX}; contact sheet will only show dawnblade", file=sys.stderr)
        void_frames = []
    else:
        void_img = Image.open(VOID_TEX).convert("RGBA")
        void_frames = extract_void_frames(void_img) if void_img.height > SIZE else [void_img]
        while len(void_frames) < FRAME_COUNT:
            void_frames.append(void_frames[-1].copy())
        void_frames = void_frames[:FRAME_COUNT]

    cell = 10
    pad = 12
    row_w = FRAME_COUNT * (SIZE * cell + pad) + pad
    row_h = SIZE * cell + 28
    sheet_h = pad + 24 + (row_h + pad) * (2 if void_frames else 1) + pad
    sheet = Image.new("RGBA", (row_w, sheet_h), (22, 20, 18, 255))
    draw = ImageDraw.Draw(sheet)
    y = pad
    draw.text((pad, y), "void_sword vs dawnblade — 8 frames each (10× NN)", fill=(230, 235, 245, 255))
    y += 22

    if void_frames:
        draw.text((pad, y), "void_sword", fill=(180, 190, 200, 255))
        y += 16
        x = pad
        for i, fr in enumerate(void_frames):
            sheet.paste(scale_nn(fr, cell), (x, y), scale_nn(fr, cell))
            draw.text((x, y + SIZE * cell + 2), f"v{i}", fill=(140, 150, 165, 255))
            x += SIZE * cell + pad
        y += row_h

    draw.text((pad, y), "dawnblade (concept_b base)", fill=(180, 190, 200, 255))
    y += 16
    x = pad
    for i, fr in enumerate(dawn_frames):
        sheet.paste(scale_nn(fr, cell), (x, y), scale_nn(fr, cell))
        draw.text((x, y + SIZE * cell + 2), f"d{i}", fill=(140, 150, 165, 255))
        x += SIZE * cell + pad
    CONTACT.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(CONTACT)
    print(CONTACT)


def main() -> None:
    base_path = ROOT / "build-art" / "dawnblade" / "critic" / "candidates" / "concept_b__pal.png"
    if not base_path.is_file():
        base_path = ITEM_TEX
    if not base_path.is_file():
        sys.exit("dawnblade static icon missing; run make_assets --install --pick 4 first")
    base = Image.open(base_path).convert("RGBA")
    if base.size != (SIZE, SIZE):
        base = base.resize((SIZE, SIZE), Image.Resampling.NEAREST)
    frames = build_strip(base)
    build_contact_sheet(frames)
    print(ITEM_TEX)


if __name__ == "__main__":
    main()