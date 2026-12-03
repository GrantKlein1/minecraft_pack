#!/usr/bin/env python3
"""
texture_critic.py - score pixel-art candidates against a local checklist, rank them, and write a review
packet so a Cursor agent (not Grant, and not a Gemini API call) can pick one image.

Two ways to use it:
  A) score finished candidates:
       py pipeline\\tools\\texture_critic.py build-art\\void_sword\\candidates\\*.png --kind sword --out build-art\\void_sword\\critic
  B) give it the raw Gemini images; it runs pixelize.py with several settings per image, then scores everything:
       py pipeline\\tools\\texture_critic.py art\\void_sword\\gen\\*.png --from-concepts --kind sword ^
          --palette pipeline\\palettes\\voidsteel.gpl --expect "#10D4C6" --out build-art\\void_sword\\critic

Outputs:
  <out>/contact_sheet.png   numbered candidates at 8x (the only image the Cursor reviewer should open)
  <out>/review.md           auto-scores plus a short visual checklist
  <out>/report.json         same scores as JSON
  <out>/best.png            the auto-rank #1 (a starting suggestion; the agent may pick another)

Exit code: 0 = best auto-score >= --pass; 2 = nothing passed. In either case the agent still does the visual
review (PROMPTS_CURSOR.md §11). A local PASS is a floor, not a taste judgement.
"""
from __future__ import annotations

import argparse
import glob
import json
import os
import sys
from collections import Counter

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from PIL import Image, ImageDraw  # noqa: E402

import pixelize  # noqa: E402

KIND_FILL = {  # expected opaque fraction on the canvas
    "sword": (0.18, 0.45), "tool": (0.15, 0.45), "item": (0.25, 0.75), "gem": (0.25, 0.7),
    "armor_icon": (0.3, 0.75), "food": (0.3, 0.8), "egg": (0.3, 0.7), "block": (0.95, 1.0), "any": (0.1, 1.0),
}


def lum(c):
    return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


def silhouette_vs_vanilla(cand_path, vanilla_path, size) -> dict:
    """Opaque mask must match the vanilla base exactly (16x16 item icons)."""
    base = Image.open(vanilla_path).convert("RGBA").resize(size, Image.NEAREST)
    cand = Image.open(cand_path).convert("RGBA").resize(size, Image.NEAREST)
    miss = extra = 0
    for y in range(size[1]):
        for x in range(size[0]):
            b = base.getpixel((x, y))[3] > 0
            c = cand.getpixel((x, y))[3] > 0
            if b and not c:
                miss += 1
            elif c and not b:
                extra += 1
    return {"missing": miss, "extra": extra, "match": miss == 0 and extra == 0}


def analyse(path, size, kind, palette=None, expect=None, vanilla_base=None):
    im = Image.open(path).convert("RGBA")
    w, h = im.size
    px = im.load()
    issues, fixes = [], []
    score = 100.0
    if (w, h) != size:
        return {"path": path, "score": 0, "issues": [f"size {w}x{h}, expected {size[0]}x{size[1]}"], "fixes": ["re-run pixelize with --size"]}
    alphas = {px[x, y][3] for y in range(h) for x in range(w)}
    if not alphas <= {0, 255}:
        score -= 25; issues.append("semi-transparent pixels"); fixes.append("re-run pixelize (binary alpha)")
    opaque = [(x, y) for y in range(h) for x in range(w) if px[x, y][3] == 255]
    n = len(opaque)
    fill = n / (w * h)
    lo, hi = KIND_FILL.get(kind, KIND_FILL["any"])
    if fill < lo:
        score -= min(30, (lo - fill) * 150); issues.append(f"too thin/small ({fill:.0%} filled)")
        fixes.append("prompt: bigger, chunkier object filling the frame; thick shapes")
    elif fill > hi:
        score -= min(30, (fill - hi) * 150); issues.append(f"too bulky ({fill:.0%} filled)")
        fixes.append("prompt: more empty background around the object")
    cols = Counter(px[x, y][:3] for x, y in opaque)
    nc = len(cols)
    max_c = 16 if max(w, h) <= 16 else 32
    if nc > max_c:
        score -= min(20, (nc - max_c) * 2); issues.append(f"{nc} colours (busy)"); fixes.append("lock a palette (--palette) or lower --colors")
    if nc < 4 and kind != "block":
        score -= 10; issues.append(f"only {nc} colours (flat)"); fixes.append("prompt: clear light/mid/dark shading")
    if kind == "armor_icon" and nc < 8:
        score = 0
        issues.append(f"only {nc} opaque colours (need >= 8 for installed armor icons)")
        fixes.append("use vanilla_icon_remap + paint_item_icon depth pass, not flat polygon concepts")
    if palette:
        off = sum(k for c, k in cols.items() if c not in palette)
        if off:
            score -= min(20, off / max(1, n) * 60); issues.append(f"{off}px off-palette")
    # orphans / speckle
    orph = 0
    for x, y in opaque:
        if not any(0 <= x + dx < w and 0 <= y + dy < h and px[x + dx, y + dy][3] == 255 for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
            orph += 1
    if orph:
        score -= orph * 4; issues.append(f"{orph} lone pixels")
    lonely = 0
    for x, y in opaque:
        c = px[x, y][:3]
        nb = [px[x + dx, y + dy][:3] for dx in (-1, 0, 1) for dy in (-1, 0, 1) if (dx or dy) and 0 <= x + dx < w and 0 <= y + dy < h and px[x + dx, y + dy][3] == 255]
        if len(nb) >= 6 and c not in nb:
            lonely += 1
    if n and lonely / n > 0.18:
        score -= min(15, (lonely / n - 0.18) * 100); issues.append(f"noisy ({lonely} isolated colours)")
        fixes.append("prompt: fewer, larger flat colour areas; no texture noise")
    # silhouette outline / contrast
    edge = [px[x, y][:3] for x, y in opaque if any(
        not (0 <= x + dx < w and 0 <= y + dy < h) or px[x + dx, y + dy][3] == 0 for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))]
    if edge:
        inner = [px[x, y][:3] for x, y in opaque]
        e_l = sum(lum(c) for c in edge) / len(edge)
        i_l = sum(lum(c) for c in inner) / len(inner)
        if e_l > i_l - 5 and kind != "block":
            score -= 10; issues.append("edge not darker than inside (weak silhouette)")
            fixes.append("prompt: dark 1-pixel outline around the whole object")
    lums = [lum(px[x, y]) for x, y in opaque]
    if lums:
        rng = max(lums) - min(lums)
        if rng < 90:
            score -= 12; issues.append(f"low contrast (luma range {rng:.0f})"); fixes.append("prompt: strong highlight and dark shadow")
    # edge touching (items should not be clipped except swords/tools that run corner to corner)
    touching = sum(1 for x, y in opaque if x in (0, w - 1) or y in (0, h - 1))
    if kind in ("item", "gem", "food", "egg", "armor_icon") and touching > 2:
        score -= 6; issues.append("touches the canvas edge"); fixes.append("pixelize --margin 1")
    if kind == "sword":
        bb = im.getbbox()
        diag = bb and (bb[2] - bb[0]) >= w * 0.75 and (bb[3] - bb[1]) >= h * 0.75
        tr = any(px[x, y][3] for x in range(w // 2, w) for y in range(0, h // 4))
        bl = any(px[x, y][3] for x in range(0, w // 3) for y in range(h * 3 // 4, h))
        if not (diag and tr and bl):
            score -= 20; issues.append("not a corner-to-corner diagonal (tip top-right, handle bottom-left)")
            fixes.append("prompt: sword diagonal from bottom-left handle to top-right tip, like vanilla")
    if expect:
        for hx in expect:
            want = pixelize.parse_hex(hx)
            near = sum(k for c, k in cols.items() if pixelize.dist2(c, want) < 45 * 45 * 3)
            if near < 2:
                score -= 12; issues.append(f"expected accent {hx} missing"); fixes.append(f"pixelize --dilate 0.15 or prompt: bolder {hx} details")
    if vanilla_base and os.path.isfile(vanilla_base):
        sil = silhouette_vs_vanilla(path, vanilla_base, size)
        if not sil["match"]:
            score = 0
            issues.append(f"silhouette differs from vanilla ({sil['missing']} missing, {sil['extra']} extra opaque px)")
            fixes.append("re-run vanilla_icon_remap.py from the same vanilla base; do not add pixels outside the mask")
    return {"path": path, "score": round(max(0.0, score), 1), "colours": nc, "fill": round(fill, 3),
            "issues": issues, "fixes": sorted(set(fixes))}


def run_variants(concepts, out_dir, size, palette_path, grid):
    """Pixelize each concept with a few settings; returns candidate paths."""
    cand_dir = os.path.join(out_dir, "candidates")
    os.makedirs(cand_dir, exist_ok=True)
    variants = [("base", []), ("dilate", ["--dilate", "0.15"]), ("avg", ["--method", "average"])]
    if palette_path:
        variants += [("pal", ["--palette", palette_path]), ("pal_dilate", ["--palette", palette_path, "--dilate", "0.15"])]
    variants.append(("gridauto", ["--grid", "auto", "--bg-mode", "key"] + (["--palette", palette_path] if palette_path else [])))
    grid_ok = {}
    if grid:
        for c in concepts:
            grid_ok[c] = pixelize.grid_misfit(Image.open(c).convert("RGBA"), grid, grid) <= 0.35
        variants += [("grid", ["--grid", str(grid)] + (["--palette", palette_path] if palette_path else []))]
    paths = []
    devnull = open(os.devnull, "w")
    for c in concepts:
        stem = os.path.splitext(os.path.basename(c))[0]
        for name, args in variants:
            if name == "grid" and not grid_ok.get(c):
                print(f"  skip grid variant for {os.path.basename(c)}: the image is not drawn on a {grid}x{grid} grid")
                continue
            o = os.path.join(cand_dir, f"{stem}__{name}.png")
            old = sys.stdout
            sys.stdout = devnull
            try:
                pixelize.main([c, "-o", o, "--size", f"{size[0]}x{size[1]}"] + args)
            except SystemExit:
                pass
            finally:
                sys.stdout = old
            if os.path.exists(o):
                paths.append(o)
    return paths



def write_review_md(results, path, *, kind, size, pass_score, palette, expect, sid):
    """Compact packet for a Cursor agent: auto-scores + a short visual checklist. One image, this file."""
    best = results[0]
    lines = [
        f"# Texture review packet: {sid or 'unnamed'}",
        "",
        f"Kind: `{kind}`  |  size: {size[0]}x{size[1]}  |  pass threshold: {pass_score:g}  |  {len(results)} candidates",
        f"Locked palette: {palette or '(none)'}  |  expected accents: {', '.join(expect) if expect else '(none)'}",
        "",
        "These auto-scores are a local floor (size, alpha, fill, colour count, lone pixels, noise, outline contrast, sword diagonal, accents).",
        "They are not a taste judgement. Several candidates can tie at 100. A Cursor agent does the visual pick from",
        "`contact_sheet.png` plus this file (PROMPTS_CURSOR.md §11). Open only those two files, not each candidate.",
        "",
        "## Auto-scores (ranked)",
        "",
        "| # | score | file | issues |",
        "|---|------:|------|--------|",
    ]
    for i, r in enumerate(results, 1):
        issues = "; ".join(r.get("issues") or []) or "clean"
        lines.append(f"| {i} | {r['score']:.1f} | `{os.path.basename(r['path'])}` | {issues} |")
    status = "PASS" if best["score"] >= pass_score else "NO PASS"
    lines += [
        "",
        f"Auto-rank #1 is `{os.path.basename(best['path'])}` at {best['score']:.1f} ({status} vs {pass_score:g}). Copied to `best.png`.",
        "",
        "## Visual checklist (fill these in the decision, looking at the contact sheet)",
        "",
        "- [ ] Silhouette reads at 16px (the tiny hotbar size would still be recognisable)",
        "- [ ] Palette matches the spec / locked palette (no off-brand colours)",
        "- [ ] No stray pixels, holes, or noisy speckles",
        "- [ ] Outline is consistent (dark, closed, not doubled or missing)",
        "- [ ] Matches the concept (same object, same materials, same pose)",
        "",
        "## Decision",
        "",
        f"Write `art/{sid or '<id>'}/review_decision.md` with either:",
        f"- `pick: N` and one line why (then Grant approves; Composer runs `make_assets.py --install --pick N`)",
        "- `reject: all` and specific prompt fixes (Grant generates 4 new images)",
        "",
    ]
    if status == "NO PASS":
        lines.append("Auto-score did not pass. Suggested prompt fixes:")
        for fx in best.get("fixes") or ["clearer, chunkier shapes"]:
            lines.append(f"- {fx}")
        lines.append("")
    with open(path, "w", encoding="utf-8") as f:
        f.write("\n".join(lines))
    return path


def contact_sheet(results, out_png, scale=8, cols=6):
    cell_w, cell_h = 16 * scale + 20, 16 * scale + 64
    sample = Image.open(results[0]["path"])
    sw, sh = sample.size
    cell_w, cell_h = sw * scale + 20, sh * scale + 64
    rows = (len(results) + cols - 1) // cols
    sheet = Image.new("RGBA", (cols * cell_w, rows * cell_h), (34, 34, 40, 255))
    d = ImageDraw.Draw(sheet)
    for i, r in enumerate(results):
        im = Image.open(r["path"]).convert("RGBA").resize((sw * scale, sh * scale), Image.NEAREST)
        bg = Image.new("RGBA", im.size, (150, 150, 150, 255))
        bd = ImageDraw.Draw(bg)
        for yy in range(0, im.height, scale):
            for xx in range(0, im.width, scale):
                if (xx // scale + yy // scale) % 2:
                    bd.rectangle((xx, yy, xx + scale - 1, yy + scale - 1), fill=(190, 190, 190, 255))
        bg.alpha_composite(im)
        x0, y0 = (i % cols) * cell_w + 10, (i // cols) * cell_h + 22
        sheet.paste(bg, (x0, y0))
        col = (120, 230, 140, 255) if r["score"] >= 75 else (240, 200, 90, 255) if r["score"] >= 55 else (240, 110, 100, 255)
        d.text((x0, y0 - 18), f"#{i + 1}  {r['score']:.0f}", fill=col)
        d.text((x0, y0 + im.height + 4), os.path.basename(r["path"])[:22], fill=(200, 200, 200, 255))
        if r["issues"]:
            d.text((x0, y0 + im.height + 18), r["issues"][0][:22], fill=(230, 160, 150, 255))
    sheet.save(out_png)


def main(argv=None):
    ap = argparse.ArgumentParser(description="Rank pixel-art candidates and build a pick-one contact sheet")
    ap.add_argument("inputs", nargs="+", help="PNG candidates, or concept images with --from-concepts (globs ok)")
    ap.add_argument("--out", required=True)
    ap.add_argument("--size", default="16")
    ap.add_argument("--kind", default="item", choices=sorted(KIND_FILL))
    ap.add_argument("--palette", help="palette file; candidates are checked against it (and used in variants)")
    ap.add_argument("--expect", action="append", help="accent colour that must survive, e.g. #10D4C6 (repeatable)")
    ap.add_argument("--from-concepts", action="store_true", help="inputs are raw AI images: pixelize them with several settings first")
    ap.add_argument("--grid", type=int, help="also try an exact N x N grid (the 'grid auto' variant is always tried)")
    ap.add_argument("--pass", dest="pass_score", type=float, default=75)
    ap.add_argument("--id", dest="sid", help="content id, used in review.md paths (defaults to the --out folder name)")
    ap.add_argument(
        "--vanilla-base",
        help="vanilla item PNG; candidate must match its opaque silhouette exactly (armor icons / shard)",
    )
    a = ap.parse_args(argv)
    size = pixelize.parse_size(a.size)
    files = []
    for p in a.inputs:
        files += sorted(glob.glob(p)) or [p]
    files = [f for f in files if os.path.isfile(f) and not f.endswith("_preview.png")]
    if not files:
        sys.exit("no input files")
    os.makedirs(a.out, exist_ok=True)
    if a.from_concepts:
        files = run_variants(files, a.out, size, a.palette, a.grid)
    pal = set(map(tuple, pixelize.load_palette(a.palette))) if a.palette else None
    results = [analyse(f, size, a.kind, pal, a.expect, a.vanilla_base) for f in files]
    results.sort(key=lambda r: -r["score"])
    contact_sheet(results, os.path.join(a.out, "contact_sheet.png"))
    with open(os.path.join(a.out, "report.json"), "w") as f:
        json.dump(results, f, indent=1)
    best = results[0]
    Image.open(best["path"]).save(os.path.join(a.out, "best.png"))
    sid = a.sid or os.path.basename(os.path.abspath(a.out).rstrip(os.sep))
    if sid == "critic":
        sid = os.path.basename(os.path.dirname(os.path.abspath(a.out)))
    review = write_review_md(
        results, os.path.join(a.out, "review.md"),
        kind=a.kind, size=size, pass_score=a.pass_score,
        palette=a.palette, expect=a.expect, sid=sid,
    )
    print(f"{len(results)} candidates ranked -> {os.path.join(a.out, 'contact_sheet.png')}")
    print(f"review packet: {review}")
    for i, r in enumerate(results[:8]):
        print(f"  #{i + 1} {r['score']:5.1f}  {os.path.basename(r['path'])}  {'; '.join(r['issues']) or 'clean'}")
    if best["score"] >= a.pass_score:
        print(f"PASS (auto): #1 = {best['path']} (copied to best.png). Cursor reviews the packet (PROMPTS_CURSOR.md §11); Grant approves the pick.")
        return 0
    print(f"NO PASS (best auto-score {best['score']} < {a.pass_score}). Cursor still reviews; if it rejects, add to the prompt:")
    for fx in best["fixes"] or ["clearer, chunkier shapes"]:
        print("  - " + fx)
    return 2


if __name__ == "__main__":
    raise SystemExit(main())
