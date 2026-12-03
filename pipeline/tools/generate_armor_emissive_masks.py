#!/usr/bin/env python3
"""Build worn-layer emissive trim masks from void arsenal accent colors on existing 64x32 armor PNGs."""

from __future__ import annotations

from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]

SETS = {
    "voidsteel": {
        "accents": [(0x10, 0xD4, 0xC6), (0x41, 0x22, 0x65)],
        "base_humanoid": ROOT
        / "src/main/resources/assets/voidarsenal/textures/entity/equipment/humanoid/voidsteel.png",
        "base_leggings": ROOT
        / "src/main/resources/assets/voidarsenal/textures/entity/equipment/humanoid_leggings/voidsteel.png",
    },
    "voidheart": {
        "accents": [(0xE8, 0x3A, 0x8C), (0x10, 0xD4, 0xC6)],
        "base_humanoid": ROOT
        / "src/main/resources/assets/voidarsenal/textures/entity/equipment/humanoid/voidheart.png",
        "base_leggings": ROOT
        / "src/main/resources/assets/voidarsenal/textures/entity/equipment/humanoid_leggings/voidheart.png",
    },
}


def dist(c1: tuple[int, int, int], c2: tuple[int, int, int]) -> int:
    return abs(c1[0] - c2[0]) + abs(c1[1] - c2[1]) + abs(c1[2] - c2[2])


def mask_from_base(base: Path, accents: list[tuple[int, int, int]], threshold: int = 70) -> Image.Image:
    src = Image.open(base).convert("RGBA")
    out = Image.new("RGBA", src.size, (0, 0, 0, 0))
    px = src.load()
    dst = out.load()
    for y in range(src.height):
        for x in range(src.width):
            r, g, b, a = px[x, y]
            if a < 16:
                continue
            if min(dist((r, g, b), acc) for acc in accents) <= threshold:
                dst[x, y] = (r, g, b, 220)
    return out


def build_contact_sheet(out: Path, tiles: list[tuple[str, Path]]) -> None:
    scale = 6
    pad = 12
    cell_w = 64 * scale + pad * 2
    cell_h = 32 * scale + pad * 2 + 16
    sheet_w = cell_w * 2
    sheet_h = cell_h * 2
    sheet = Image.new("RGBA", (sheet_w, sheet_h), (18, 12, 30, 255))
    for idx, (_label, path) in enumerate(tiles):
        tile = Image.open(path).convert("RGBA").resize((64 * scale, 32 * scale), Image.NEAREST)
        cx = (idx % 2) * cell_w + pad
        cy = (idx // 2) * cell_h + pad + 12
        sheet.paste(tile, (cx, cy), tile)
    out.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(out)


def main() -> None:
    tiles: list[tuple[str, Path]] = []
    for set_id, cfg in SETS.items():
        accents = cfg["accents"]
        for kind, base in (("humanoid", cfg["base_humanoid"]), ("humanoid_leggings", cfg["base_leggings"])):
            out = (
                ROOT
                / f"src/main/resources/assets/voidarsenal/textures/entity/equipment/{kind}/{set_id}_emissive.png"
            )
            mask_from_base(base, accents).save(out)
            tiles.append((f"{set_id} {kind}", out))
            print(f"wrote {out.relative_to(ROOT)}")

    contact = ROOT / "art/void_armor_emissive_contact_sheet.png"
    build_contact_sheet(contact, tiles)
    print(f"wrote {contact.relative_to(ROOT)}")


if __name__ == "__main__":
    main()