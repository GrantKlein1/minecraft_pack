#!/usr/bin/env python3
"""Procedural Void Sword / rift VFX textures, charge hum, and review contact sheet."""
from __future__ import annotations

import json
import math
import os
import subprocess
import wave
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "src" / "main" / "resources" / "assets" / "voidarsenal"
ITEM_TEX = ASSETS / "textures" / "item" / "void_sword.png"
ITEM_MCETA = ASSETS / "textures" / "item" / "void_sword.png.mcmeta"
RIFT_SWIRL = ASSETS / "textures" / "entity" / "void_rift_swirl.png"
RIFT_CORE = ASSETS / "textures" / "entity" / "void_rift_core.png"
SOUND_PATH = ASSETS / "sounds" / "item" / "void_sword" / "charge.ogg"
FRAMES_DIR = ROOT / "art" / "void_sword_vfx_frames"
SHEET_PATH = ROOT / "art" / "void_sword_vfx_contact_sheet.png"

TEAL = (16, 212, 198)
VOID = (24, 18, 38)
EDGE = (140, 72, 220)
DARK = (12, 10, 22)
SAMPLE_RATE = 22050


def lerp(a: float, b: float, t: float) -> float:
    return a + (b - a) * t


def void_sword_frame(frame: int, size: int = 16) -> Image.Image:
    im = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    phase = frame / 8.0 * math.pi * 2.0
    shimmer = int(40 + 35 * math.sin(phase))
    grip = (VOID[0], VOID[1], VOID[2], 255)
    blade = (DARK[0], DARK[1], DARK[2], 255)
    # hilt
    for y in range(11, 16):
        for x in range(6, 10):
            im.putpixel((x, y), grip)
    d.line((7, 10, 8, 6), fill=(TEAL[0], TEAL[1], TEAL[2], 180), width=1)
    # blade body with diagonal shading
    for y in range(1, 12):
        height = 12 - y
        for x in range(3, 3 + height):
            t = (x - 3) / max(height - 1, 1)
            base = (
                int(lerp(blade[0], VOID[0], t * 0.5)),
                int(lerp(blade[1], VOID[1], t * 0.5)),
                int(lerp(blade[2], VOID[2], t * 0.5)),
                255,
            )
            im.putpixel((x, y), base)
    # void edge highlight (animated)
    edge_alpha = int(160 + shimmer)
    for y in range(1, 11):
        x = 3
        im.putpixel((x, y), (EDGE[0], EDGE[1], EDGE[2], edge_alpha))
        if y % 3 == frame % 3:
            im.putpixel((x + 1, y), (TEAL[0], TEAL[1], TEAL[2], edge_alpha // 2 + 40))
    im.putpixel((5, 2), (TEAL[0], TEAL[1], TEAL[2], 220))
    return im


def build_void_sword_strip() -> None:
    frames = [void_sword_frame(i) for i in range(8)]
    strip = Image.new("RGBA", (16 * 8, 16), (0, 0, 0, 0))
    for i, frame in enumerate(frames):
        strip.paste(frame, (i * 16, 0))
    strip.save(ITEM_TEX)
    mcmeta = {
        "animation": {
            "frametime": 4,
            "frames": list(range(8)),
            "interpolate": True,
        }
    }
    ITEM_MCETA.write_text(json.dumps(mcmeta, indent=2) + "\n", encoding="utf-8")
    FRAMES_DIR.mkdir(parents=True, exist_ok=True)
    for i, frame in enumerate(frames):
        frame.save(FRAMES_DIR / f"void_sword_frame_{i:02d}.png")


def swirl_frame(frame: int, size: int = 64) -> Image.Image:
    im = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    cx, cy = size // 2, size // 2
    angle_offset = frame / 8.0 * math.pi * 2.0
    for ring in range(8, 28, 3):
        for step in range(36):
            a = step / 36.0 * math.pi * 2.0 + angle_offset - ring * 0.05
            r = ring + 2 * math.sin(a * 3.0 + frame * 0.4)
            x = int(cx + math.cos(a) * r)
            y = int(cy + math.sin(a) * r * 0.65)
            if 0 <= x < size and 0 <= y < size:
                t = ring / 28.0
                col = (
                    int(lerp(EDGE[0], TEAL[0], t)),
                    int(lerp(EDGE[1], TEAL[1], t)),
                    int(lerp(EDGE[2], TEAL[2], t)),
                    int(lerp(40, 200, 1.0 - t)),
                )
                im.putpixel((x, y), col)
    d = ImageDraw.Draw(im)
    d.ellipse((cx - 26, cy - 16, cx + 26, cy + 16), outline=(TEAL[0], TEAL[1], TEAL[2], 90), width=1)
    return im


def rift_core(size: int = 32) -> Image.Image:
    im = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    cx, cy = size // 2, size // 2
    for y in range(size):
        for x in range(size):
            dx = (x - cx) / size
            dy = (y - cy) / size
            dist = math.sqrt(dx * dx + dy * dy)
            if dist > 0.48:
                continue
            t = 1.0 - dist / 0.48
            col = (
                int(lerp(8, EDGE[0], t * 0.55)),
                int(lerp(6, EDGE[1], t * 0.35)),
                int(lerp(18, EDGE[2], t * 0.65)),
                int(lerp(80, 230, t)),
            )
            im.putpixel((x, y), col)
    return im


def build_rift_textures() -> list[Image.Image]:
    frames = [swirl_frame(i) for i in range(8)]
    strip = Image.new("RGBA", (64, 64 * 8), (0, 0, 0, 0))
    for i, frame in enumerate(frames):
        strip.paste(frame, (0, i * 64))
    RIFT_SWIRL.parent.mkdir(parents=True, exist_ok=True)
    strip.save(RIFT_SWIRL)
    core = rift_core()
    core.save(RIFT_CORE)
    FRAMES_DIR.mkdir(parents=True, exist_ok=True)
    for i, frame in enumerate(frames):
        frame.save(FRAMES_DIR / f"void_rift_swirl_{i:02d}.png")
    core.save(FRAMES_DIR / "void_rift_core.png")
    return frames


def synth_charge(duration_s: float = 1.6) -> np.ndarray:
    n = int(SAMPLE_RATE * duration_s)
    t = np.linspace(0, duration_s, n, endpoint=False)
    out = np.zeros(n, dtype=np.float64)
    for base in (55, 110, 165):
        out += 0.22 * np.sin(2 * math.pi * base * t) * t / duration_s
        out += 0.1 * np.sin(2 * math.pi * (base * 1.5) * t) * (t / duration_s) ** 2
    out += 0.06 * np.sin(2 * math.pi * 520 * t) * np.sin(2 * math.pi * 4 * t) * t / duration_s
    peak = np.max(np.abs(out)) or 1.0
    return (out / peak * 0.82).astype(np.float32)


def write_ogg(samples: np.ndarray, path: Path) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    tmp = path.with_suffix(".wav")
    pcm = (samples * 32767.0).astype(np.int16)
    with wave.open(str(tmp), "w") as wav:
        wav.setnchannels(1)
        wav.setsampwidth(2)
        wav.setframerate(SAMPLE_RATE)
        wav.writeframes(pcm.tobytes())
    subprocess.run(
        ["ffmpeg", "-y", "-i", str(tmp), "-c:a", "libvorbis", "-q:a", "5", str(path)],
        check=True,
        capture_output=True,
    )
    tmp.unlink(missing_ok=True)


def contact_sheet(sword_frames: list[Image.Image], rift_frames: list[Image.Image], core: Image.Image) -> None:
    pad = 12
    lw, lh = 96, 96
    cols = 8
    rows = 3
    sheet_w = pad * 2 + cols * (lw + pad)
    sheet_h = pad * 2 + 28 + rows * (lh + pad)
    sheet = Image.new("RGBA", (sheet_w, sheet_h), (18, 18, 24, 255))
    d = ImageDraw.Draw(sheet)
    d.text((pad, 8), "Void Sword visual overhaul — texture & effect frames", fill=(220, 225, 235, 255))
    y = pad + 28
    labels = ["Void Sword shimmer (item strip)", "Void Rift swirl frames", "Rift core pulse"]
    groups = [sword_frames, rift_frames, [core]]
    for row, (label, frames) in enumerate(zip(labels, groups)):
        d.text((pad, y - 6), label, fill=(160, 170, 185, 255))
        x = pad
        for i, frame in enumerate(frames[:cols]):
            preview = frame.resize((lw, lh), Image.Resampling.NEAREST)
            sheet.paste(preview, (x, y + 10), preview)
            d.text((x, y + lh + 12), f"f{i}", fill=(130, 140, 155, 255))
            x += lw + pad
        y += lh + pad + 22
    SHEET_PATH.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(SHEET_PATH)


def main() -> None:
    build_void_sword_strip()
    rift_frames = build_rift_textures()
    core = Image.open(RIFT_CORE)
    sword_frames = [Image.open(FRAMES_DIR / f"void_sword_frame_{i:02d}.png") for i in range(8)]
    write_ogg(synth_charge(), SOUND_PATH)
    contact_sheet(sword_frames, rift_frames, core)
    print(ITEM_TEX)
    print(SHEET_PATH)


if __name__ == "__main__":
    main()