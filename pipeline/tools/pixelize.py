#!/usr/bin/env python3
"""
pixelize.py - turn an AI concept image into a clean Minecraft-style texture.

Pipeline:  load -> remove background -> crop to the object -> pad to target aspect
           -> pick a limited palette (N colours, or a palette file) -> [dilate thin bright details]
           -> downsample cell by cell (majority colour, no blur) -> auto-clean (orphans, holes,
           near-duplicate speckles) -> [mirror symmetry] -> outline (auto by default)
           -> binary alpha -> PNG + 8x preview.  No hand clean-up step: if the result is bad,
           regenerate the image (or let texture_critic.py rank several and a Cursor agent pick).

Native-grid mode (--grid 16): for AI images that were prompted as "exactly a 16x16 grid of square
pixels filling the canvas" - every cell centre is sampled directly instead of voting. Much more faithful
when the AI obeys the grid; check the preview, and fall back to normal mode when it does not.

Only needs Pillow:   pip install pillow
Works on Windows, macOS and Linux (Python 3.9+).

Examples (PowerShell; use python or py):
  py tools\\pixelize.py concept.png -o out\\void_sword.png
  py tools\\pixelize.py concept.png -o out\\void_sword.png --size 16 --colors 10
  py tools\\pixelize.py concept.png -o out\\void_sword.png --palette palettes\\voidsteel.gpl
  py tools\\pixelize.py concept.png -o out\\gem.png --bg "#FF00FF" --bg-tol 60 --margin 1
  py tools\\pixelize.py mob_skin_paintover.png -o out\\ghoul.png --size 64x64 --no-crop --bg none
  py tools\\pixelize.py concept.png -o out\\x.png --palette-out palettes\\voidsteel.gpl   # save palette for the rest of the set
  py tools\\pixelize.py grid512.png -o out\\void_sword.png --grid 16 --palette palettes\\voidsteel.gpl
  py tools\\pixelize.py concept.png -o out\\void_sword.png --dilate 0.6     # keep thin glowing cracks
  py tools\\pixelize.py shield.png -o out\\shield.png --symmetric x          # mirror left half to the right

Outputs:  <output>.png (the game texture) and <output>_preview.png (nearest-neighbour
          upscale on a checkerboard, default 8x).  A short report is printed.
"""
from __future__ import annotations

import argparse
import os
import sys
from collections import Counter, deque


try:
    from PIL import Image, ImageFilter
except ImportError:  # pragma: no cover
    sys.exit("Pillow is missing. Install it with:  pip install pillow")

RESAMPLE_LANCZOS = getattr(Image, "Resampling", Image).LANCZOS
RESAMPLE_NEAREST = getattr(Image, "Resampling", Image).NEAREST
DITHER_NONE = getattr(Image, "Dither", Image).NONE


# ---------------------------------------------------------------- helpers
def parse_size(s: str) -> tuple[int, int]:
    s = s.lower().replace(" ", "")
    if "x" in s:
        w, h = s.split("x", 1)
        return int(w), int(h)
    n = int(s)
    return n, n


def parse_hex(s: str) -> tuple[int, int, int]:
    s = s.strip().lstrip("#")
    if len(s) == 3:
        s = "".join(c * 2 for c in s)
    if len(s) != 6:
        raise ValueError(f"bad hex colour: {s!r}")
    return int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16)


def pixels(im: Image.Image):
    """Flat pixel list; works on Pillow 9-14 (getdata is deprecated in newer Pillow)."""
    f = getattr(im, "get_flattened_data", None)
    return list(f()) if f else list(pixels(im))


def to_hex(c) -> str:
    return "#{:02X}{:02X}{:02X}".format(*c[:3])


def dist2(a, b) -> int:
    return (a[0] - b[0]) ** 2 + (a[1] - b[1]) ** 2 + (a[2] - b[2]) ** 2


def load_palette(path: str) -> list[tuple[int, int, int]]:
    """Accepts .gpl (GIMP/Aseprite/LibreSprite), .hex/.txt (one hex per line), or an image (every unique colour)."""
    ext = os.path.splitext(path)[1].lower()
    cols: list[tuple[int, int, int]] = []
    if ext in (".png", ".gif", ".bmp", ".jpg", ".jpeg", ".webp"):
        im = Image.open(path).convert("RGBA")
        for (r, g, b, a) in pixels(im):
            if a >= 128 and (r, g, b) not in cols:
                cols.append((r, g, b))
    else:
        with open(path, encoding="utf-8") as f:
            for raw in f:
                line = raw.strip()
                if not line or line.startswith(("GIMP", "Name:", "Columns:", ";", "//")):
                    continue
                parts = line.split()
                if ext == ".gpl":
                    # GIMP/Aseprite format: "R G B<tab>name"; lines starting with '#' are comments
                    if len(parts) >= 3 and all(p.isdigit() for p in parts[:3]):
                        cols.append(tuple(int(p) for p in parts[:3]))
                    continue
                try:  # .hex / .txt: one hex colour per line, '#' optional
                    cols.append(parse_hex(parts[0]))
                except ValueError:
                    pass
    if not cols:
        sys.exit(f"No colours found in palette file {path}")
    if len(cols) > 256:
        sys.exit(f"Palette {path} has {len(cols)} colours; the limit is 256")
    return cols


def save_palette(path: str, cols, name: str) -> None:
    ext = os.path.splitext(path)[1].lower()
    os.makedirs(os.path.dirname(os.path.abspath(path)), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        if ext == ".gpl":
            f.write(f"GIMP Palette\nName: {name}\nColumns: 8\n#\n")
            for c in cols:
                f.write(f"{c[0]:3d} {c[1]:3d} {c[2]:3d}\t{to_hex(c)}\n")
        else:
            for c in cols:
                f.write(to_hex(c) + "\n")


# ------------------------------------------------------- background removal
def border_colour(im: Image.Image) -> tuple[int, int, int]:
    w, h = im.size
    px = im.load()
    samples = []
    for x in range(w):
        samples += [px[x, 0][:3], px[x, h - 1][:3]]
    for y in range(h):
        samples += [px[0, y][:3], px[w - 1, y][:3]]
    # median per channel is robust to a few object pixels touching the edge
    return tuple(sorted(s[i] for s in samples)[len(samples) // 2] for i in range(3))


def remove_background(im: Image.Image, bg, tol: int, mode: str) -> Image.Image:
    """Make background pixels fully transparent.
    mode 'flood': only bg-coloured pixels connected to the image border (keeps bg-ish colours inside the object).
    mode 'key'  : every bg-coloured pixel (use for objects with holes, e.g. rings, chains)."""
    im = im.convert("RGBA")
    w, h = im.size
    px = im.load()
    t2 = tol * tol
    is_bg = lambda c: c[3] < 128 or dist2(c, bg) <= t2  # noqa: E731
    if mode == "key":
        for y in range(h):
            for x in range(w):
                if is_bg(px[x, y]):
                    px[x, y] = (0, 0, 0, 0)
        return im
    seen = bytearray(w * h)
    q = deque()
    for x in range(w):
        q.append((x, 0)); q.append((x, h - 1))
    for y in range(h):
        q.append((0, y)); q.append((w - 1, y))
    while q:
        x, y = q.popleft()
        i = y * w + x
        if seen[i]:
            continue
        seen[i] = 1
        if not is_bg(px[x, y]):
            continue
        px[x, y] = (0, 0, 0, 0)
        if x > 0: q.append((x - 1, y))
        if x < w - 1: q.append((x + 1, y))
        if y > 0: q.append((x, y - 1))
        if y < h - 1: q.append((x, y + 1))
    return im


def defringe(im: Image.Image, bg, tol: int) -> int:
    """Remove a 1px halo of near-background colour left by JPEG/anti-aliasing next to transparency."""
    w, h = im.size
    px = im.load()
    t2 = (tol * 2) ** 2
    kill = []
    for y in range(h):
        for x in range(w):
            c = px[x, y]
            if c[3] == 0:
                continue
            nb = [(x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)]
            touches = any(0 <= a < w and 0 <= b < h and px[a, b][3] == 0 for a, b in nb)
            if touches and dist2(c, bg) <= t2:
                kill.append((x, y))
    for x, y in kill:
        px[x, y] = (0, 0, 0, 0)
    return len(kill)


# ----------------------------------------------------------- crop and pad
def crop_and_pad(im: Image.Image, tw: int, th: int, margin_px: int) -> Image.Image:
    bbox = im.getchannel("A").point(lambda a: 255 if a >= 128 else 0).getbbox()
    if not bbox:
        sys.exit("Nothing left after background removal. Try --bg none, a different --bg colour, or a lower --bg-tol.")
    im = im.crop(bbox)
    w, h = im.size
    # pad so the object fits inside (tw-2m) x (th-2m) cells with the target aspect ratio
    inner_w, inner_h = max(1, tw - 2 * margin_px), max(1, th - 2 * margin_px)
    scale = max(w / inner_w, h / inner_h)
    canvas_w, canvas_h = round(tw * scale), round(th * scale)
    out = Image.new("RGBA", (canvas_w, canvas_h), (0, 0, 0, 0))
    out.paste(im, ((canvas_w - w) // 2, (canvas_h - h) // 2))
    return out


# ------------------------------------------------------------ quantizing
def build_palette(im: Image.Image, n: int, iters: int = 12) -> list[tuple[int, int, int]]:
    """Pick n colours from the opaque pixels with k-means.
    Seeds use farthest-point (maximin) so small accent colours such as a gold hilt or a
    glowing rune survive instead of being averaged away by a big dark blade.
    Each final colour is snapped to the closest real source colour, so no muddy in-between shades."""
    opaque = [p[:3] for p in pixels(im) if p[3] >= 128]
    if not opaque:
        return [(0, 0, 0)]
    step = max(1, len(opaque) // 6000)
    sample = opaque[::step]
    counts = Counter(sample)
    uniq = list(counts)
    if len(uniq) <= n:
        return uniq
    # maximin seeding, starting from the most common colour
    centres = [counts.most_common(1)[0][0]]
    dmin = [dist2(c, centres[0]) for c in uniq]
    while len(centres) < n:
        i = max(range(len(uniq)), key=lambda k: dmin[k])
        if dmin[i] == 0:
            break
        centres.append(uniq[i])
        dmin = [min(d, dist2(c, uniq[i])) for d, c in zip(dmin, uniq)]
    centres = [tuple(float(v) for v in c) for c in centres]
    for _ in range(iters):
        sums = [[0.0, 0.0, 0.0, 0] for _ in centres]
        for c in uniq:
            w = counts[c]
            j = min(range(len(centres)), key=lambda k: dist2(c, centres[k]))
            s_ = sums[j]
            s_[0] += c[0] * w; s_[1] += c[1] * w; s_[2] += c[2] * w; s_[3] += w
        new = [(s_[0] / s_[3], s_[1] / s_[3], s_[2] / s_[3]) if s_[3] else centres[j] for j, s_ in enumerate(sums)]
        if new == centres:
            break
        centres = new
    # snap each centre to the nearest colour that really exists in the image
    out = []
    for c in centres:
        real = min(uniq, key=lambda u: dist2(u, c))
        if real not in out:
            out.append(real)
    return out


def nearest_index(c, palette, cache):
    key = c[:3]
    if key not in cache:
        cache[key] = min(range(len(palette)), key=lambda i: dist2(key, palette[i]))
    return cache[key]


def downsample(im: Image.Image, tw: int, th: int, palette, method: str, alpha_cut: float, accent: float = 0.0):
    """Each target cell becomes transparent if < alpha_cut of it is opaque,
    otherwise the most common palette colour in that cell ('mode') or the
    palette colour nearest the cell average ('average').
    accent > 0 weights saturated colours up in the vote, so thin glowing lines,
    gems and trims are less likely to vanish under a big dull area."""
    chroma = [max(c) - min(c) for c in palette]
    w, h = im.size
    px = im.load()
    out = Image.new("RGBA", (tw, th), (0, 0, 0, 0))
    opx = out.load()
    cache: dict = {}
    for ty in range(th):
        y0, y1 = int(ty * h / th), max(int(ty * h / th) + 1, int((ty + 1) * h / th))
        for tx in range(tw):
            x0, x1 = int(tx * w / tw), max(int(tx * w / tw) + 1, int((tx + 1) * w / tw))
            # sample at most ~24x24 points per cell, centre-weighted by skipping the outer 15%
            sx0 = x0 + int((x1 - x0) * 0.15); sx1 = max(sx0 + 1, x1 - int((x1 - x0) * 0.15))
            sy0 = y0 + int((y1 - y0) * 0.15); sy1 = max(sy0 + 1, y1 - int((y1 - y0) * 0.15))
            stepx = max(1, (sx1 - sx0) // 24); stepy = max(1, (sy1 - sy0) // 24)
            total = 0
            votes: Counter = Counter()
            acc = [0, 0, 0]
            n_op = 0
            for y in range(sy0, sy1, stepy):
                for x in range(sx0, sx1, stepx):
                    total += 1
                    c = px[x, y]
                    if c[3] >= 128:
                        n_op += 1
                        k = nearest_index(c, palette, cache)
                        votes[k] += 1.0 + accent * chroma[k] / 255.0
                        acc[0] += c[0]; acc[1] += c[1]; acc[2] += c[2]
            if total == 0 or n_op / total < alpha_cut:
                continue
            if method == "average":
                avg = (acc[0] // n_op, acc[1] // n_op, acc[2] // n_op)
                idx = nearest_index(avg + (255,), palette, cache)
            else:
                idx = votes.most_common(1)[0][0]
            opx[tx, ty] = tuple(palette[idx]) + (255,)
    return out


def chroma_of(c) -> int:
    return max(c[:3]) - min(c[:3])


def dilate_details(im: Image.Image, palette, radius_px: int, min_chroma: int = 90) -> int:
    """Grow saturated/bright detail pixels (glow lines, gems, trims) by radius_px in the working image,
    so they still win a cell after downsampling. Returns pixels changed."""
    if radius_px < 1:
        return 0
    w, h = im.size
    px = im.load()
    cache: dict = {}
    hi = [i for i, c in enumerate(palette) if chroma_of(c) >= min_chroma]
    if not hi:
        return 0
    mask = Image.new("L", (w, h), 0)
    mp = mask.load()
    for y in range(h):
        for x in range(w):
            c = px[x, y]
            if c[3] >= 128 and nearest_index(c, palette, cache) in hi:
                mp[x, y] = 255
    grown = mask.filter(ImageFilter.MaxFilter(2 * radius_px + 1))
    gp = grown.load()
    src = im.copy()
    sp = src.load()
    changed = 0
    for y in range(h):
        for x in range(w):
            if gp[x, y] and not mp[x, y] and px[x, y][3] >= 128:
                # copy the nearest detail colour found in the window
                best = None
                for r in range(1, radius_px + 1):
                    for dy in (-r, 0, r):
                        for dx in (-r, 0, r):
                            xx, yy = x + dx, y + dy
                            if 0 <= xx < w and 0 <= yy < h and mp[xx, yy]:
                                best = sp[xx, yy]; break
                        if best: break
                    if best: break
                if best:
                    px[x, y] = best; changed += 1
    return changed


def grid_sample(im: Image.Image, n_w: int, n_h: int, palette, alpha_cut: float = 0.5):
    """Native-grid mode: the image IS an n_w x n_h pixel grid; take the median-ish colour of the
    middle 40% of each cell (robust to soft edges and JPEG noise)."""
    w, h = im.size
    px = im.load()
    out = Image.new("RGBA", (n_w, n_h), (0, 0, 0, 0))
    opx = out.load()
    cache: dict = {}
    for ty in range(n_h):
        for tx in range(n_w):
            cx0, cx1 = (tx + 0.3) * w / n_w, (tx + 0.7) * w / n_w
            cy0, cy1 = (ty + 0.3) * h / n_h, (ty + 0.7) * h / n_h
            votes: Counter = Counter()
            total = opaque = 0
            for y in range(int(cy0), max(int(cy0) + 1, int(cy1))):
                for x in range(int(cx0), max(int(cx0) + 1, int(cx1))):
                    total += 1
                    c = px[x, y]
                    if c[3] >= 128:
                        opaque += 1
                        votes[nearest_index(c, palette, cache)] += 1
            if total and opaque / total >= alpha_cut:
                opx[tx, ty] = tuple(palette[votes.most_common(1)[0][0]]) + (255,)
    return out


def grid_misfit(im: Image.Image, n_w: int, n_h: int) -> float:
    """0 = every object cell is one flat colour (the AI obeyed the grid), higher = the art ignores the grid.
    Cells that are plain background (border colour) are ignored."""
    w, h = im.size
    rgb = im.convert("RGB")
    px = rgb.load()
    bg = border_colour(rgb.convert("RGBA"))
    bad = cells = 0
    for ty in range(n_h):
        for tx in range(n_w):
            pts = [px[min(w - 1, int((tx + fx) * w / n_w)), min(h - 1, int((ty + fy) * h / n_h))]
                   for fx in (0.25, 0.5, 0.75) for fy in (0.25, 0.5, 0.75)]
            if all(dist2(p, bg) < 48 * 48 for p in pts):
                continue
            cells += 1
            if max(dist2(p, pts[4]) for p in pts) > 40 * 40 * 3:
                bad += 1
    return bad / max(1, cells)


def detect_native_grid(im: Image.Image, edge_tol: int = 50):
    """Find the AI's own pixel grid (cells may vary a few px in size) from colour-edge projections.
    Returns (xs, ys, pitch): cell boundary lists, or None if no clear grid."""
    from statistics import median
    rgb = im.convert("RGB")
    px = rgb.load()
    W, H = rgb.size
    t2 = edge_tol * edge_tol

    def prof(axis):
        n, m = (W, H) if axis == 0 else (H, W)
        pr, runs = [0] * n, []
        for j in range(0, m, 2):
            last = 0
            for i in range(1, n):
                a, b = (px[i, j], px[i - 1, j]) if axis == 0 else (px[j, i], px[j, i - 1])
                if dist2(a, b) > t2:
                    pr[i] += 1
                    if i - last >= 3:
                        runs.append(i - last)
                    last = i
        return pr, runs

    cp, rx = prof(0)
    rp, ry = prof(1)
    runs = sorted(rx + ry)
    if len(runs) < 20:
        return None
    p10 = runs[len(runs) // 10]
    pitch = median([r for r in runs if r <= p10 * 1.5])
    if pitch < 3:
        return None

    def bounds(pr, n):
        sm = [sum(pr[max(0, i - 1):i + 2]) for i in range(n)]
        thr = max(sm) * 0.05
        cand = sorted((i for i in range(1, n - 1) if sm[i] >= thr and sm[i] >= sm[i - 1] and sm[i] >= sm[i + 1]), key=lambda i: -sm[i])
        chosen = []
        for i in cand:
            if all(abs(i - c) >= pitch * 0.6 for c in chosen):
                chosen.append(i)
        pts = [0] + sorted(chosen) + [n]
        out = [0.0]
        for a, c in zip(pts, pts[1:]):
            k = max(1, round((c - a) / pitch))
            out += [a + (c - a) * t / k for t in range(1, k + 1)]
        out = sorted(set(round(v) for v in out))
        return [v for i, v in enumerate(out) if i == 0 or v - out[i - 1] >= pitch * 0.5]

    return bounds(cp, W), bounds(rp, H), pitch


def sample_cells(im: Image.Image, xs, ys) -> Image.Image:
    """One output pixel per detected cell: majority colour of the cell's middle 50%."""
    px = im.load()
    out = Image.new("RGBA", (len(xs) - 1, len(ys) - 1), (0, 0, 0, 0))
    opx = out.load()
    for j, (y0, y1) in enumerate(zip(ys, ys[1:])):
        for i, (x0, x1) in enumerate(zip(xs, xs[1:])):
            qx, qy = (x1 - x0) // 4, (y1 - y0) // 4
            votes = Counter()
            for y in range(y0 + qy, max(y0 + qy + 1, y1 - qy), 2):
                for x in range(x0 + qx, max(x0 + qx + 1, x1 - qx), 2):
                    votes[px[x, y]] += 1
            opx[i, j] = votes.most_common(1)[0][0]
    return out


def auto_clean(im: Image.Image, near: int = 28) -> dict:
    """Pixel-art clean-up that a human would otherwise do by hand:
    - remove lone opaque pixels (no opaque 4-neighbour)
    - fill 1px holes (transparent pixel with all 4 neighbours opaque)
    - flatten speckles: a pixel unlike all 8 neighbours but within `near` of their majority colour."""
    w, h = im.size
    px = im.load()
    stats = {"orphans": 0, "holes": 0, "speckles": 0}
    n4 = ((1, 0), (-1, 0), (0, 1), (0, -1))
    n8 = n4 + ((1, 1), (1, -1), (-1, 1), (-1, -1))
    for y in range(h):
        for x in range(w):
            c = px[x, y]
            nb = [px[x + dx, y + dy] for dx, dy in n4 if 0 <= x + dx < w and 0 <= y + dy < h]
            if c[3] == 255 and not any(n[3] == 255 for n in nb):
                px[x, y] = (0, 0, 0, 0); stats["orphans"] += 1
            elif c[3] == 0 and sum(1 for n in nb if n[3] == 255) == 4 and 0 < x < w - 1 and 0 < y < h - 1:
                cnt = Counter(n[:3] for n in nb if n[3] == 255)
                px[x, y] = cnt.most_common(1)[0][0] + (255,); stats["holes"] += 1
    snap = im.copy().load()
    for y in range(1, h - 1):
        for x in range(1, w - 1):
            c = snap[x, y]
            if c[3] != 255:
                continue
            nbs = [snap[x + dx, y + dy] for dx, dy in n8]
            ops = [n[:3] for n in nbs if n[3] == 255]
            if len(ops) < 6 or c[:3] in ops:
                continue
            maj, k = Counter(ops).most_common(1)[0]
            if k >= 4 and dist2(c, maj) <= near * near * 3:
                px[x, y] = maj + (255,); stats["speckles"] += 1
    return stats


def mirror(im: Image.Image, axis: str) -> None:
    w, h = im.size
    px = im.load()
    if axis == "x":
        for y in range(h):
            for x in range(w // 2):
                px[w - 1 - x, y] = px[x, y]
    elif axis == "y":
        for y in range(h // 2):
            for x in range(w):
                px[x, h - 1 - y] = px[x, y]


def add_auto_outline(im: Image.Image, palette) -> int:
    """Vanilla-style outline (only when the art does not already have one): each new edge pixel takes a darkened version of the colour it touches,
    snapped to the darkest palette colour that is close in hue (falls back to the darkest colour)."""
    w, h = im.size
    px = im.load()
    darkest = min(palette, key=lambda c: sum(c))
    # skip if the art already has a dark outline (most edge pixels are dark) - avoids a fat double outline
    edge = [px[x, y][:3] for y in range(h) for x in range(w) if px[x, y][3] == 255 and any(
        not (0 <= a < w and 0 <= b < h) or px[a, b][3] == 0 for a, b in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)))]
    if edge and sum(1 for c in edge if sum(c) < 3 * 70) / len(edge) >= 0.5:
        return 0
    targets = []
    for y in range(h):
        for x in range(w):
            if px[x, y][3] == 0:
                for a, b in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)):
                    if 0 <= a < w and 0 <= b < h and px[a, b][3] == 255:
                        targets.append((x, y, px[a, b][:3])); break
    for x, y, c in targets:
        want = tuple(int(v * 0.35) for v in c)
        cands = [p for p in palette if sum(p) < sum(c) * 0.7] or [darkest]
        px[x, y] = min(cands, key=lambda p: dist2(p, want)) + (255,)
    return len(targets)


def add_outline(im: Image.Image, colour) -> int:
    """Draw a 1px outline in transparent cells that touch the silhouette (stays inside the canvas)."""
    w, h = im.size
    px = im.load()
    targets = []
    for y in range(h):
        for x in range(w):
            if px[x, y][3] == 0:
                for a, b in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)):
                    if 0 <= a < w and 0 <= b < h and px[a, b][3] == 255:
                        targets.append((x, y)); break
    for x, y in targets:
        px[x, y] = tuple(colour) + (255,)
    return len(targets)


def make_preview(im: Image.Image, scale: int) -> Image.Image:
    w, h = im.size
    big = im.resize((w * scale, h * scale), RESAMPLE_NEAREST)
    bg = Image.new("RGBA", big.size, (200, 200, 200, 255))
    cpx = bg.load()
    cell = max(4, scale // 2)
    for y in range(big.size[1]):
        for x in range(big.size[0]):
            if ((x // cell) + (y // cell)) % 2:
                cpx[x, y] = (150, 150, 150, 255)
    bg.alpha_composite(big)
    return bg


# ------------------------------------------------------------------ main
def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description="AI concept image -> clean pixel-art game texture (Pillow only).")
    ap.add_argument("input", help="concept image (png/jpg/webp)")
    ap.add_argument("-o", "--output", required=True, help="output PNG path")
    ap.add_argument("--size", default="16", help="16, 32, 64 or WxH like 64x32 (default 16)")
    ap.add_argument("--colors", type=int, default=12, help="max colours when no --palette (default 12)")
    ap.add_argument("--palette", help="lock to a palette: .gpl, .hex/.txt or a swatch image")
    ap.add_argument("--palette-out", help="save the palette that was used (.gpl or .hex) to reuse on the rest of a set")
    ap.add_argument("--bg", default="auto", help="'auto' (sample image border), 'none', or a hex colour like #FF00FF")
    ap.add_argument("--bg-tol", type=int, default=48, help="background colour tolerance 0-441 (default 48)")
    ap.add_argument("--bg-mode", choices=["flood", "key"], default="flood", help="flood = only bg touching the border (default); key = all bg-coloured pixels")
    ap.add_argument("--no-crop", action="store_true", help="keep the full frame (use for UV-layout textures like armor 64x32 or mob skins)")
    ap.add_argument("--margin", type=int, default=0, help="empty pixels to keep around the object at target size (default 0)")
    ap.add_argument("--method", choices=["mode", "average"], default="mode", help="cell colour: majority vote (crisp, default) or average")
    ap.add_argument("--accent", type=float, default=1.5, help="boost saturated colours in the cell vote so thin glowing details survive (0 = off, default 1.5)")
    ap.add_argument("--alpha-cut", type=float, default=0.5, help="fraction of a cell that must be opaque to keep it (default 0.5)")
    ap.add_argument("--outline", default="auto", help="'auto' (default: darkened neighbour colour from the palette), 'none', or a hex colour like #1B1426")
    ap.add_argument("--grid", help="native-grid mode for AI pixel art: 'auto' detects the AI's own pixel grid (recommended); a number N assumes an exact N x N grid filling the canvas")
    ap.add_argument("--dilate", type=float, default=0.0, help="grow bright/saturated details by this many TARGET pixels before downsampling (try 0.5-1 for thin glow lines)")
    ap.add_argument("--no-clean", action="store_true", help="skip auto-clean (orphans, holes, speckles)")
    ap.add_argument("--symmetric", choices=["x", "y"], help="mirror the left (x) or top (y) half onto the other half")
    ap.add_argument("--preview-scale", type=int, default=8, help="preview upscale factor (default 8)")
    ap.add_argument("--work-size", type=int, default=384, help="longest side used internally for speed (default 384)")
    a = ap.parse_args(argv)

    tw, th = parse_size(a.size)
    if tw < 1 or th < 1 or tw > 512 or th > 512:
        sys.exit("--size must be between 1 and 512")
    if a.preview_scale < 1:
        sys.exit("--preview-scale must be a whole number >= 1")

    src = Image.open(a.input).convert("RGBA")
    # shrink once for speed with NEAREST so no new in-between colours are invented (majority vote handles noise)
    s = a.work_size / max(src.size)
    work = src.resize((max(1, round(src.width * s)), max(1, round(src.height * s))), RESAMPLE_NEAREST) if s < 1 else src.copy()

    notes = []
    native = None
    if a.grid and a.grid.lower() == "auto":
        g = detect_native_grid(src)
        if g:
            xs, ys, pitch = g
            native = sample_cells(src, xs, ys)
            work = native.copy()
            notes.append(f"grid auto: found {len(xs) - 1}x{len(ys) - 1} AI pixels (~{pitch:.0f}px each)")
        else:
            notes.append("grid auto: no pixel grid found -> normal mode")
            a.grid = None

    bg_desc = "none"
    if a.bg.lower() != "none":
        bg = border_colour(work) if a.bg.lower() == "auto" else parse_hex(a.bg)
        bg_desc = to_hex(bg)
        work = remove_background(work, bg, a.bg_tol, a.bg_mode)
        fr = defringe(work, bg, a.bg_tol)
        bg_desc += f" (tol {a.bg_tol}, {a.bg_mode}, defringed {fr}px)"

    if native is not None and not a.no_crop:
        bb = work.getchannel("A").point(lambda v: 255 if v >= 128 else 0).getbbox()
        if bb and bb[2] - bb[0] <= tw - 2 * a.margin and bb[3] - bb[1] <= th - 2 * a.margin:
            obj = work.crop(bb)
            fitted = Image.new("RGBA", (tw, th), (0, 0, 0, 0))
            fitted.paste(obj, ((tw - obj.width) // 2, (th - obj.height) // 2))
            work = fitted
            notes.append(f"grid auto: object is {obj.width}x{obj.height} AI pixels -> placed 1:1 (lossless)")
        elif bb:
            notes.append(f"grid auto: object is {bb[2] - bb[0]}x{bb[3] - bb[1]} AI pixels, bigger than {tw}x{th} -> majority-vote downscale (some detail lost; "
                         f"ask the AI for fewer, bigger pixels or use --size {max(bb[2] - bb[0], bb[3] - bb[1])})")
            work = crop_and_pad(work, tw, th, a.margin)
    elif not a.no_crop and not a.grid:
        cw, ch = tw - 2 * a.margin, th - 2 * a.margin
        if cw < 1 or ch < 1:
            sys.exit("--margin is too large for --size")
        work = crop_and_pad(work, tw, th, a.margin)

    if a.palette:
        palette = load_palette(a.palette)
        pal_desc = f"{len(palette)} colours from {a.palette}"
    else:
        palette = build_palette(work, max(2, min(256, a.colors)))
        pal_desc = f"{len(palette)} colours (auto, max {a.colors})"

    if native is not None:
        if work.size == (tw, th):
            out = downsample(work, tw, th, palette, "mode", 0.5, 0)
        else:
            out = downsample(work, tw, th, palette, a.method, a.alpha_cut, a.accent)
    elif a.grid:
        a.grid = int(a.grid)
        gw = a.grid
        gh = a.grid if th == tw else round(a.grid * th / tw)
        misfit = grid_misfit(src.convert("RGBA"), gw, gh)
        out = grid_sample(work, gw, gh, palette, a.alpha_cut)
        if (gw, gh) != (tw, th):
            out = out.resize((tw, th), RESAMPLE_NEAREST)
        notes.append(f"grid: {gw}x{gh} cell-centre sampling, {misfit:.0%} of cells are not flat"
                     + (" -> the AI ignored the grid; use normal mode or regenerate" if misfit > 0.35 else ""))
    else:
        if a.dilate > 0:
            radius = max(1, round(a.dilate * max(work.size) / max(tw, th)))
            n = dilate_details(work, palette, radius)
            notes.append(f"dilate: grew bright details by {radius}px work-space ({n}px changed)")
        out = downsample(work, tw, th, palette, a.method, a.alpha_cut, a.accent)
    if not a.no_clean and not a.no_crop:
        st = auto_clean(out)
        notes.append("clean: " + ", ".join(f"{k} {v}" for k, v in st.items()))
    if a.symmetric:
        mirror(out, a.symmetric)
        notes.append(f"symmetric: mirrored along {a.symmetric}")
    outlined = 0
    if a.outline and a.outline.lower() != "none" and not a.no_crop:
        if a.outline.lower() == "auto":
            outlined = add_auto_outline(out, palette)
        else:
            outlined = add_outline(out, parse_hex(a.outline))

    os.makedirs(os.path.dirname(os.path.abspath(a.output)), exist_ok=True)
    out.save(a.output, optimize=True)
    root, _ = os.path.splitext(a.output)
    prev_path = root + "_preview.png"
    make_preview(out, a.preview_scale).save(prev_path, optimize=True)

    used = Counter(p[:3] for p in pixels(out) if p[3] == 255)
    if a.palette_out:
        save_palette(a.palette_out, [c for c, _ in used.most_common()], os.path.splitext(os.path.basename(a.palette_out))[0])

    # report + warnings
    opaque = sum(used.values())
    bbox = out.getbbox()
    print(f"in : {a.input} {src.size[0]}x{src.size[1]}")
    print(f"bg : {bg_desc}")
    print(f"pal: {pal_desc}")
    print(f"out: {a.output} {tw}x{th}, {len(used)} colours used, {opaque}/{tw*th} opaque px, alpha is binary (0/255)")
    print(f"prv: {prev_path} ({a.preview_scale}x)")
    if outlined:
        print(f"outline: {outlined}px added ({a.outline})")
    for n_ in notes:
        print(n_)
    print("colours: " + " ".join(f"{to_hex(c)}x{n}" for c, n in used.most_common()))
    warn = []
    if opaque == 0:
        warn.append("output is empty - check --bg/--bg-tol/--alpha-cut")
    if bbox and not a.no_crop and a.margin == 0 and (bbox[0] == 0 or bbox[1] == 0 or bbox[2] == tw or bbox[3] == th):
        pass  # touching the edge is normal for items with --margin 0
    if len(used) > 16 and tw <= 16:
        warn.append(f"{len(used)} colours on a {tw}px sprite is busy; vanilla items use roughly 6-14. Try --colors 10")
    if opaque and opaque < (tw * th) * 0.12 and not a.no_crop:
        warn.append("very few opaque pixels - the object may be too thin to read at this size")
    for w_ in warn:
        print("WARN: " + w_)
    print("Next: run texture_critic.py to rank candidates and write the review packet; a Cursor agent picks (PROMPTS_CURSOR.md §11).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
