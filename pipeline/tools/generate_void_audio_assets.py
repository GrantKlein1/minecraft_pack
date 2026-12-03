#!/usr/bin/env python3
"""Procedural void mod .ogg files and void_mote particle texture (no Mojang assets)."""
from __future__ import annotations

import json
import math
import os
import subprocess
import wave

import numpy as np
from PIL import Image, ImageDraw

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
SOUNDS_ROOT = os.path.join(ROOT, "src", "main", "resources", "assets", "voidarsenal", "sounds")
PARTICLE_PATH = os.path.join(
    ROOT, "src", "main", "resources", "assets", "voidarsenal", "textures", "particle", "void_mote.png"
)
SHEET_PATH = os.path.join(ROOT, "art", "void_mote_particle_contact_sheet.png")

SOUND_SPECS: list[tuple[str, float, str]] = [
    ("entity/hollow_stalker/ambient", 1.4, "low_pulse"),
    ("entity/hollow_stalker/hurt", 0.35, "scrape"),
    ("entity/hollow_stalker/death", 0.9, "falloff"),
    ("entity/hollow_stalker/attack", 0.28, "swipe"),
    ("entity/void_dash", 0.45, "whoosh"),
    ("item/void_sword/proc", 0.5, "chime"),
    ("item/armor/equip_voidsteel", 0.55, "clang"),
    ("item/armor/equip_voidheart", 0.55, "clang_high"),
    ("item/armor/voidsteel_effect", 0.7, "shimmer"),
    ("item/armor/voidheart_effect", 0.7, "shimmer_high"),
]

SAMPLE_RATE = 22050


def synth(kind: str, duration_s: float, rng: np.random.Generator) -> np.ndarray:
    n = int(SAMPLE_RATE * duration_s)
    t = np.linspace(0, duration_s, n, endpoint=False)
    out = np.zeros(n, dtype=np.float64)
    if kind == "low_pulse":
        for f in (58, 92, 140):
            out += 0.22 * np.sin(2 * math.pi * f * t) * np.exp(-1.2 * t)
        out += 0.04 * rng.standard_normal(n)
    elif kind == "scrape":
        tone = np.sin(2 * math.pi * 220 * t + np.cumsum(rng.standard_normal(n) * 0.02))
        out = tone * np.exp(-6 * t) * 0.35
    elif kind == "falloff":
        out = np.sin(2 * math.pi * 90 * t) * np.exp(-2.5 * t) * 0.45
        out += np.sin(2 * math.pi * 55 * t) * np.exp(-1.8 * t) * 0.3
    elif kind == "swipe":
        sweep = np.linspace(900, 180, n)
        phase = 2 * math.pi * np.cumsum(sweep) / SAMPLE_RATE
        out = np.sin(phase) * np.exp(-8 * t) * 0.4
    elif kind == "whoosh":
        noise = rng.standard_normal(n)
        noise = np.convolve(noise, np.ones(40) / 40, mode="same")
        out = noise * np.exp(-5 * t) * 0.25
        out += np.sin(2 * math.pi * 320 * t) * np.exp(-7 * t) * 0.15
    elif kind == "chime":
        for f, a in ((880, 0.2), (1320, 0.12), (1760, 0.08)):
            out += a * np.sin(2 * math.pi * f * t) * np.exp(-4 * t)
    elif kind == "clang":
        out = np.sin(2 * math.pi * 180 * t) * np.exp(-9 * t) * 0.5
        out += np.sin(2 * math.pi * 360 * t) * np.exp(-12 * t) * 0.2
    elif kind == "clang_high":
        out = np.sin(2 * math.pi * 260 * t) * np.exp(-10 * t) * 0.5
        out += np.sin(2 * math.pi * 520 * t) * np.exp(-14 * t) * 0.22
    elif kind == "shimmer":
        for f in (520, 780, 1040):
            out += 0.12 * np.sin(2 * math.pi * f * t) * (0.6 + 0.4 * np.sin(2 * math.pi * 6 * t)) * np.exp(-2 * t)
    elif kind == "shimmer_high":
        for f in (620, 930, 1240):
            out += 0.12 * np.sin(2 * math.pi * f * t) * (0.6 + 0.4 * np.sin(2 * math.pi * 7 * t)) * np.exp(-2.2 * t)
    else:
        raise ValueError(kind)
    peak = np.max(np.abs(out)) or 1.0
    return (out / peak * 0.85).astype(np.float32)


def write_wav(path: str, samples: np.ndarray) -> None:
    os.makedirs(os.path.dirname(path), exist_ok=True)
    pcm = (samples * 32767).astype(np.int16)
    with wave.open(path, "wb") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(SAMPLE_RATE)
        wf.writeframes(pcm.tobytes())


def wav_to_ogg(wav_path: str, ogg_path: str) -> None:
    os.makedirs(os.path.dirname(ogg_path), exist_ok=True)
    subprocess.run(
        [
            "ffmpeg",
            "-y",
            "-i",
            wav_path,
            "-c:a",
            "libvorbis",
            "-q:a",
            "5",
            ogg_path,
        ],
        check=True,
        stdout=subprocess.DEVNULL,
        stderr=subprocess.DEVNULL,
    )


def make_particle_texture() -> Image.Image:
    # 8x8 teal void speck with soft core (#10D4C6) and purple rim (#2D1045).
    px = {
        (3, 2): (0x2D, 0x10, 0x45, 0),
        (4, 2): (0x2D, 0x10, 0x45, 180),
        (3, 3): (0x10, 0xD4, 0xC6, 220),
        (4, 3): (0x10, 0xD4, 0xC6, 255),
        (2, 3): (0x2D, 0x10, 0x45, 140),
        (5, 3): (0x2D, 0x10, 0x45, 140),
        (3, 4): (0x41, 0x22, 0x65, 200),
        (4, 4): (0x41, 0x22, 0x65, 180),
    }
    im = Image.new("RGBA", (8, 8), (0, 0, 0, 0))
    for (x, y), color in px.items():
        im.putpixel((x, y), color)
    return im


def upscale(im: Image.Image, scale: int) -> Image.Image:
    big = im.resize((im.width * scale, im.height * scale), Image.NEAREST)
    bg = Image.new("RGBA", big.size, (150, 150, 150, 255))
    d = ImageDraw.Draw(bg)
    for yy in range(0, big.height, scale):
        for xx in range(0, big.width, scale):
            if (xx // scale + yy // scale) % 2:
                d.rectangle((xx, yy, xx + scale - 1, yy + scale - 1), fill=(190, 190, 190, 255))
    bg.alpha_composite(big)
    return bg


def contact_sheet(im: Image.Image, out_path: str) -> None:
    pad = 12
    cell = 8 * 16 + pad * 2
    header = 28
    row_h = cell * 2 + 36 + pad
    sheet = Image.new("RGBA", (cell + pad * 2, header + row_h + pad), (28, 28, 32, 255))
    d = ImageDraw.Draw(sheet)
    d.text((pad, 8), "void_mote particle texture", fill=(200, 200, 210, 255))
    y = header
    for scale, sub in ((8, "8x"), (16, "16x")):
        yy = y + 18 + (0 if scale == 8 else cell + 8)
        d.text((pad, yy - 14), sub, fill=(140, 140, 150, 255))
        up = upscale(im, scale)
        sheet.paste(up, (pad + pad, yy))
    os.makedirs(os.path.dirname(out_path), exist_ok=True)
    sheet.save(out_path)


def write_sounds_json() -> None:
    fixed: dict[str, dict] = {}
    for rel, _dur, _kind in SOUND_SPECS:
        if rel.startswith("entity/"):
            event_id = "entity." + rel[len("entity/") :].replace("/", ".")
        else:
            event_id = "item." + rel[len("item/") :].replace("/", ".")
        fixed[event_id] = {
            "sounds": [f"voidarsenal:{rel}"],
            "subtitle": f"subtitles.voidarsenal.{event_id}",
        }
    path = os.path.join(ROOT, "src", "main", "resources", "assets", "voidarsenal", "sounds.json")
    with open(path, "w", encoding="utf-8") as f:
        json.dump(fixed, f, indent=2)
        f.write("\n")


def main() -> int:
    rng = np.random.default_rng(1349)
    tmp = os.path.join(ROOT, "build-art", "sound_gen")
    os.makedirs(tmp, exist_ok=True)
    for rel, duration, kind in SOUND_SPECS:
        samples = synth(kind, duration, rng)
        wav_path = os.path.join(tmp, rel.replace("/", "_") + ".wav")
        ogg_path = os.path.join(SOUNDS_ROOT, rel + ".ogg")
        write_wav(wav_path, samples)
        wav_to_ogg(wav_path, ogg_path)
        print(ogg_path)
    write_sounds_json()
    particle = make_particle_texture()
    os.makedirs(os.path.dirname(PARTICLE_PATH), exist_ok=True)
    particle.save(PARTICLE_PATH)
    contact_sheet(particle, SHEET_PATH)
    print(PARTICLE_PATH)
    print(SHEET_PATH)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())