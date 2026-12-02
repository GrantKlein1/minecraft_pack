#!/usr/bin/env python3
"""
armor_template.py - draw paint-over guides for Minecraft humanoid armor textures (64x32).

Makes, in the output folder:
  humanoid_template.png           64x32  helmet + chestplate + boots layer guide
  humanoid_leggings_template.png  64x32  leggings layer guide
  *_guide8x.png                   512x256 labelled versions to read while painting

Each cube face gets its own tint so you can see where the front, sides, top and back go.
DEBUG ONLY since pipeline v2: worn armor is painted automatically by armor_texture.py.
Use these guides only to check where each UV face lands.

Box-UV rule (texOffs u,v; box w x h x d):
  row 1 (y = v .. v+d):     top at x = u+d (w wide), bottom at x = u+d+w (w wide)
  row 2 (y = v+d .. v+d+h): right side x = u (d wide), front x = u+d (w), left side x = u+d+w (d), back x = u+2d+w (w)

Part offsets are the vanilla HumanoidModel ones (head 0,0 8x8x8; hat 32,0; body 16,16 8x12x4;
arm 40,16 4x12x4; leg 0,16 4x12x4). [Verify once in 26.3 with genSources: HumanoidModel.createMesh.]
Baby humanoid armor (since 26.1) is a separate 64x64 texture with a different layout - this tool does
NOT draw it; copy the layout from the baby model in genSources or Blockbench instead.

Usage:  py tools\\armor_template.py -o art\\templates
"""
import argparse
import os

from PIL import Image, ImageDraw

FACE_TINT = {
    "top": (120, 200, 255), "bottom": (60, 110, 170), "right": (255, 170, 90),
    "front": (110, 230, 120), "left": (240, 220, 90), "back": (200, 120, 230),
}
PARTS = {
    # name: (u, v, w, h, d)
    "head": (0, 0, 8, 8, 8),
    "hat (outer helmet)": (32, 0, 8, 8, 8),
    "body": (16, 16, 8, 12, 4),
    "arm": (40, 16, 4, 12, 4),
    "leg": (0, 16, 4, 12, 4),
}
LAYERS = {
    "humanoid": {"parts": ["head", "hat (outer helmet)", "body", "arm", "leg"],
                 "note": "helmet=head+hat, chestplate=body+arms, boots=legs (paint the lower ~4-5 px of the leg faces)"},
    "humanoid_leggings": {"parts": ["body", "leg"],
                          "note": "leggings=waist (lower part of body faces) + legs"},
}


def faces(u, v, w, h, d):
    return {
        "top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
        "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h),
    }


def draw(layer):
    small = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    big = Image.new("RGBA", (512, 256), (40, 40, 40, 255))
    sd, bd = ImageDraw.Draw(small), ImageDraw.Draw(big)
    for gx in range(0, 512, 8):  # 1 texture pixel = 8x8 grid cell
        bd.line([(gx, 0), (gx, 255)], fill=(60, 60, 60, 255))
    for gy in range(0, 256, 8):
        bd.line([(0, gy), (511, gy)], fill=(60, 60, 60, 255))
    for part in LAYERS[layer]["parts"]:
        for face, (x, y, w, h) in faces(*PARTS[part]).items():
            r, g, b = FACE_TINT[face]
            alpha = 90 if part.startswith("hat") else 140
            sd.rectangle([x, y, x + w - 1, y + h - 1], fill=(r, g, b, alpha))
            bd.rectangle([x * 8, y * 8, (x + w) * 8 - 1, (y + h) * 8 - 1], fill=(r, g, b, 255), outline=(0, 0, 0, 255))
            label = f"{part.split(' ')[0]}\n{face}"
            bd.multiline_text((x * 8 + 2, y * 8 + 2), label, fill=(0, 0, 0, 255), spacing=0)
    return small, big


def main(argv=None):
    ap = argparse.ArgumentParser(description="Draw 64x32 humanoid armor paint-over templates")
    ap.add_argument("-o", "--out", default="templates", help="output folder")
    a = ap.parse_args(argv)
    os.makedirs(a.out, exist_ok=True)
    for layer, info in LAYERS.items():
        s, b = draw(layer)
        s.save(os.path.join(a.out, f"{layer}_template.png"))
        b.save(os.path.join(a.out, f"{layer}_guide8x.png"))
        print(f"{layer}: {info['note']}")
    print(f"wrote templates to {a.out}")


if __name__ == "__main__":
    main()
