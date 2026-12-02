#!/usr/bin/env python3
"""Self-test for pixelize.py. Run:  py tools\\test_pixelize.py   (needs Pillow only)

1. Round trip: a known 16x16 sprite is upscaled 40x, pasted off-centre on a magenta
   background, saved as a noisy JPEG, then pixelized back. The result must match the
   original pixel for pixel (shape) and use only 4 colours.
2. Palette lock: the same input with a .hex palette file must only use palette colours.
3. No-crop layout mode: a 64x32 layout keeps its exact size and region positions.
4. Native-grid mode: a 16x16 sprite drawn as a noisy 512x512 grid comes back pixel-exact.
5. Auto-clean: a lone pixel is removed and a 1px hole is filled.
6. --symmetric x mirrors the left half; 7. auto outline only adds palette colours around the silhouette.
"""
import os
import random
import sys
import tempfile

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import pixelize  # noqa: E402

COL = {".": None, "o": (27, 20, 38), "b": (70, 40, 120), "g": (230, 190, 50), "t": (20, 210, 200)}
SPRITE = [
    "..............oo",
    ".............obo",
    "............obbo",
    "...........obbo.",
    "..........obto..",
    ".........obbo...",
    "........obto....",
    "..oo...obbo.....",
    "..ogo.obto......",
    "...oggbbo.......",
    "....oggo........",
    "...obogo........",
    "..obo.ogo.......",
    ".obo...oo.......",
    "obo.............",
    "oo..............",
]


def make_input(path):
    s = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(SPRITE):
        for x, ch in enumerate(row):
            if COL[ch]:
                s.putpixel((x, y), COL[ch] + (255,))
    big = s.resize((640, 640), Image.NEAREST)
    canvas = Image.new("RGB", (1000, 900), (236, 6, 150))
    canvas.paste(big, (210, 120), big)
    rnd = random.Random(1)
    px = canvas.load()
    for _ in range(40000):  # sensor-style noise
        x, y = rnd.randrange(1000), rnd.randrange(900)
        r, g, b = px[x, y]
        px[x, y] = tuple(max(0, min(255, v + rnd.randint(-12, 12))) for v in (r, g, b))
    canvas.save(path, quality=85)
    return s


def main():
    ok = True
    with tempfile.TemporaryDirectory() as d:
        src = os.path.join(d, "concept.jpg")
        ref = make_input(src)
        out = os.path.join(d, "out.png")
        pixelize.main([src, "-o", out, "--colors", "4", "--accent", "0", "--outline", "none"])
        res = Image.open(out).convert("RGBA")
        shape_ref = [ref.getpixel((x, y))[3] > 0 for y in range(16) for x in range(16)]
        shape_res = [res.getpixel((x, y))[3] > 0 for y in range(16) for x in range(16)]
        diff = sum(a != b for a, b in zip(shape_ref, shape_res))
        cols = {res.getpixel((x, y))[:3] for y in range(16) for x in range(16) if res.getpixel((x, y))[3]}
        print(f"[1] round trip: {diff} silhouette px differ, {len(cols)} colours")
        ok &= diff == 0 and len(cols) <= 4
        alphas = {res.getpixel((x, y))[3] for y in range(16) for x in range(16)}
        ok &= alphas <= {0, 255}
        assert os.path.exists(os.path.join(d, "out_preview.png"))

        pal = os.path.join(d, "pal.hex")
        with open(pal, "w") as f:
            f.write("#1B1426\n#462878\n#E6BE32\n#14D2C8\n")
        out2 = os.path.join(d, "out2.png")
        pixelize.main([src, "-o", out2, "--palette", pal, "--outline", "none"])
        res2 = Image.open(out2).convert("RGBA")
        allowed = {(0x1B, 0x14, 0x26), (0x46, 0x28, 0x78), (0xE6, 0xBE, 0x32), (0x14, 0xD2, 0xC8)}
        used = {res2.getpixel((x, y))[:3] for y in range(16) for x in range(16) if res2.getpixel((x, y))[3]}
        print(f"[2] palette lock: used {len(used)} colours, all in palette: {used <= allowed}")
        ok &= used <= allowed

        lay = Image.new("RGB", (640, 320), (255, 255, 255))
        lay.paste((200, 30, 30), (0, 0, 320, 160))     # head block 0,0 -> 32x16 at 10x
        lay.paste((30, 30, 200), (160, 160, 400, 320))  # body block 16,16 -> 40x32
        lp = os.path.join(d, "layout.png")
        lay.save(lp)
        out3 = os.path.join(d, "armor.png")
        pixelize.main([lp, "-o", out3, "--size", "64x32", "--no-crop", "--bg", "#FFFFFF", "--colors", "4"])
        res3 = Image.open(out3).convert("RGBA")
        good = res3.size == (64, 32) and res3.getpixel((5, 5))[:3] == (200, 30, 30) and res3.getpixel((20, 20))[:3] == (30, 30, 200) and res3.getpixel((60, 2))[3] == 0
        print(f"[3] no-crop 64x32 layout: size {res3.size}, regions in place: {good}")
        ok &= good

        # 4 native grid
        big = ref.resize((512, 512), Image.NEAREST)
        g = Image.new("RGB", (512, 512), (255, 0, 255))
        g.paste(big, (0, 0), big)
        rnd = random.Random(2)
        gp = g.load()
        for _ in range(30000):
            x, y = rnd.randrange(512), rnd.randrange(512)
            gp[x, y] = tuple(max(0, min(255, v + rnd.randint(-20, 20))) for v in gp[x, y])
        gpath = os.path.join(d, "grid.jpg")
        g.save(gpath, quality=80)
        out4 = os.path.join(d, "grid.png")
        pixelize.main([gpath, "-o", out4, "--grid", "16", "--colors", "4", "--bg", "#FF00FF", "--bg-mode", "key", "--outline", "none", "--no-clean"])
        r4 = Image.open(out4).convert("RGBA")
        d4 = sum((r4.getpixel((x, y))[3] > 0) != (ref.getpixel((x, y))[3] > 0) for y in range(16) for x in range(16))
        print(f"[4] native grid: {d4} silhouette px differ")
        ok &= d4 == 0

        # 5 auto clean
        im = Image.new("RGBA", (8, 8), (0, 0, 0, 0))
        for y in range(2, 7):
            for x in range(2, 7):
                im.putpixel((x, y), (100, 50, 200, 255))
        im.putpixel((4, 4), (0, 0, 0, 0))      # hole
        im.putpixel((0, 7), (255, 255, 0, 255))  # orphan
        st = pixelize.auto_clean(im)
        good5 = im.getpixel((4, 4))[3] == 255 and im.getpixel((0, 7))[3] == 0
        print(f"[5] auto-clean: {st}, fixed: {good5}")
        ok &= good5

        # 6 symmetry
        im = Image.new("RGBA", (4, 2), (0, 0, 0, 0))
        im.putpixel((0, 0), (1, 2, 3, 255))
        pixelize.mirror(im, "x")
        good6 = im.getpixel((3, 0)) == (1, 2, 3, 255)
        print(f"[6] symmetric x: {good6}")
        ok &= good6

        # 7 auto outline
        im = Image.new("RGBA", (6, 6), (0, 0, 0, 0))
        for y in range(2, 4):
            for x in range(2, 4):
                im.putpixel((x, y), (200, 180, 60, 255))
        palx = [(200, 180, 60), (60, 50, 20), (10, 10, 10)]
        n = pixelize.add_auto_outline(im, palx)
        cols7 = {im.getpixel((x, y))[:3] for y in range(6) for x in range(6) if im.getpixel((x, y))[3]}
        good7 = n == 8 and cols7 <= set(palx)
        print(f"[7] auto outline: {n} px, colours {sorted(cols7)}: {good7}")
        ok &= good7
    print("PASS" if ok else "FAIL")
    return 0 if ok else 1


if __name__ == "__main__":
    raise SystemExit(main())
