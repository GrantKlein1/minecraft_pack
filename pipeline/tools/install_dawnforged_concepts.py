#!/usr/bin/env python3
"""Install Dawnforged item/block textures from Grant's AI concept picks (#FF00FF backgrounds)."""
from __future__ import annotations

import os
import subprocess
import sys

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
PY = sys.executable
PIX = os.path.join(ROOT, "pipeline/tools/pixelize.py")
PAL = os.path.join(ROOT, "pipeline/palettes/dawnforged.gpl")

INSTALLS = [
    (
        "art/sun_shard/gen/concept_a.png",
        "src/main/resources/assets/voidarsenal/textures/item/sun_shard.png",
        ["--size", "16"],
    ),
    (
        "art/dawnsteel_ingot/gen/concept_a.png",
        "src/main/resources/assets/voidarsenal/textures/item/dawnsteel_ingot.png",
        ["--size", "16"],
    ),
    (
        "art/sunheart_core/gen/concept_b.png",
        "src/main/resources/assets/voidarsenal/textures/item/sunheart_core.png",
        ["--size", "16"],
    ),
    (
        "art/dawnstone_ore/gen/concept_a.png",
        "src/main/resources/assets/voidarsenal/textures/block/dawnstone_ore.png",
        ["--size", "16", "--no-crop"],
    ),
]

COMMON = ["--palette", PAL, "--bg", "#FF00FF", "--bg-tol", "80", "--margin", "0"]


def run_pixelize(src: str, dst: str, extra: list[str]) -> None:
    out = os.path.join(ROOT, dst)
    os.makedirs(os.path.dirname(out), exist_ok=True)
    cmd = [PY, PIX, os.path.join(ROOT, src), "-o", out] + COMMON + extra
    print(" ".join(os.path.basename(c) for c in cmd[:6]), "...")
    subprocess.run(cmd, cwd=ROOT, check=True)
    print(f"installed {dst}")


def main() -> int:
    for src, dst, extra in INSTALLS:
        if not os.path.isfile(os.path.join(ROOT, src)):
            raise SystemExit(f"missing concept: {src}")
        run_pixelize(src, dst, extra)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())