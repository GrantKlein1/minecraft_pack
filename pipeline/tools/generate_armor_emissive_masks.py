#!/usr/bin/env python3
"""Build worn-layer emissive trim masks from void arsenal accent colors on existing 64x32 armor PNGs."""

from __future__ import annotations

from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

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
    "dawnsteel": {
        "accents": [(0xB8, 0xE4, 0xF0), (0x87, 0xCE, 0xEB), (0xD4, 0xAF, 0x37)],
        "base_humanoid": ROOT
        / "src/main/resources/assets/voidarsenal/textures/entity/equipment/humanoid/dawnsteel.png",
        "base_leggings": ROOT
        / "src/main/resources/assets/voidarsenal/textures/entity/equipment/humanoid_leggings/dawnsteel.png",
    },
    "sunheart": {
        "accents": [(0x87, 0xCE, 0xEB), (0xB8, 0xE4, 0xF0), (0xD4, 0xAF, 0x37)],
        "base_humanoid": ROOT
        / "src/main/resources/assets/voidarsenal/textures/entity/equipment/humanoid/sunheart.png",
        "base_leggings": ROOT
        / "src/main/resources/assets/voidarsenal/textures/entity/equipment/humanoid_leggings/sunheart.png",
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


def composite_trim(base: Image.Image, emissive: Image.Image) -> Image.Image:
    out = base.convert("RGBA").copy()
    e = emissive.convert("RGBA")
    blend = Image.new("RGBA", base.size, (0, 0, 0, 0))
    bp = out.load()
    ep = e.load()
    dp = blend.load()
    for y in range(base.height):
        for x in range(base.width):
            er, eg, eb, ea = ep[x, y]
            if ea < 8:
                continue
            br, bg, bb, ba = bp[x, y]
            if ba < 8:
                continue
            alpha = min(255, ea + 40)
            dp[x, y] = (
                min(255, (er + br) // 2 + 30),
                min(255, (eg + bg) // 2 + 30),
                min(255, (eb + bb) // 2 + 30),
                alpha,
            )
    out = Image.alpha_composite(out, blend)
    return out


def build_contact_sheet(out: Path, panels: list[tuple[str, Path, Path]]) -> None:
    scale = 6
    pad = 16
    label_h = 22
    tile_w = 64 * scale
    tile_h = 32 * scale
    cell_w = tile_w + pad * 2
    cell_h = tile_h + pad * 2 + label_h
    sheet_w = cell_w * 2
    sheet_h = cell_h * 2
    sheet = Image.new("RGBA", (sheet_w, sheet_h), (18, 12, 30, 255))
    draw = ImageDraw.Draw(sheet)

    for idx, (label, base_path, emissive_path) in enumerate(panels):
        base = Image.open(base_path).convert("RGBA").resize((tile_w, tile_h), Image.NEAREST)
        emissive = Image.open(emissive_path).convert("RGBA").resize((tile_w, tile_h), Image.NEAREST)
        tile = composite_trim(base, emissive)
        cx = (idx % 2) * cell_w + pad
        cy = (idx // 2) * cell_h + pad + label_h
        sheet.paste(tile, (cx, cy), tile)
        draw.text((cx, cy - label_h + 4), label, fill=(230, 220, 200, 255))

    out.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(out)


def main() -> None:
    panels: list[tuple[str, Path, Path]] = []
    for set_id, cfg in SETS.items():
        display = "Voidsteel" if set_id == "voidsteel" else "Voidheart"
        accents = cfg["accents"]
        for kind, kind_label, base in (
            ("humanoid", "body", cfg["base_humanoid"]),
            ("humanoid_leggings", "leggings", cfg["base_leggings"]),
        ):
            emissive = mask_from_base(base, accents)
            out = ROOT / f"src/main/resources/assets/voidarsenal/textures/entity/equipment/{kind}/{set_id}_emissive.png"
            emissive.save(out)
            panels.append((f"{display} {kind_label}", base, out))
            print(f"wrote {out.relative_to(ROOT)}")

    contact = ROOT / "art/void_armor_emissive_contact_sheet.png"
    build_contact_sheet(contact, panels)
    print(f"wrote {contact.relative_to(ROOT)}")


if __name__ == "__main__":
    main()