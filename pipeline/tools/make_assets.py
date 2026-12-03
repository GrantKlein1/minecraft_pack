#!/usr/bin/env python3
"""
make_assets.py - one command per spec that runs every art step, so Composer (or Grant) never edits pixels.

  py pipeline\\tools\\make_assets.py content\\specs\\weapons\\void_sword.yaml --modid voidmod            # build + rank, no copy
  py pipeline\\tools\\make_assets.py content\\specs\\weapons\\void_sword.yaml --modid voidmod --install  # copy approved pick into src/
  py pipeline\\tools\\make_assets.py ... --install --pick 3      # after Cursor review + Grant approves #3

By kind:
  weapon / item : Gemini images in <concept_dir>/gen/  -> texture_critic (pixelize variants) -> best/picked 16x16 icon
  armor_set     : armor_texture.py -> worn 64x32 layers; icons from <concept_dir>/gen/<piece>/
  mob           : mob_build.py -> geo.json, animation.json, texture, Java; spawn egg icon from <concept_dir>/gen/spawn_egg/
Outputs go to build-art/<id>/ (rebuildable). --install copies into the spec's asset paths.
Generated Java (mobs) is NOT copied: Composer moves it into the right package (see PROMPTS_CURSOR.md §8).
"""
from __future__ import annotations

import argparse
import glob
import hashlib
import json
import os
import shutil
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from mclib import load_yaml  # noqa: E402

IMG = ("*.png", "*.jpg", "*.jpeg", "*.webp")


def sub(p, modid):
    return p.replace("<modid>", modid)


def images(d):
    out = []
    for pat in IMG:
        out += glob.glob(os.path.join(d, pat))
    return sorted(out)


def concept_batch_ok(gen_dir):
    """True when gen/ looks like a real AI concept batch (not a single shape-only placeholder)."""
    imgs = images(gen_dir)
    if len(imgs) >= 2:
        return True, imgs
    if len(imgs) == 1:
        base = os.path.basename(imgs[0]).lower()
        if base in ("concept.jpg", "concept.jpeg", "concept.png", "concept.webp"):
            return False, imgs
    return bool(imgs), imgs


def guard_concepts(gen_dir, *, install, allow_shape_fallback):
    ok, imgs = concept_batch_ok(gen_dir)
    if not imgs:
        print(f"  no images in {gen_dir} -> generate them with PROMPTS_IMAGE_AI.md, save there, re-run")
        return False
    by_md5: dict[str, str] = {}
    for path in imgs:
        digest = hashlib.md5(open(path, "rb").read()).hexdigest()
        if digest in by_md5:
            msg = f"duplicate concept md5 in {gen_dir}: {os.path.basename(path)} == {by_md5[digest]}"
            print(f"  {msg}")
            if install:
                sys.exit(msg)
            sys.exit(3)
        by_md5[digest] = os.path.basename(path)
    if ok:
        return True
    msg = (
        f"  SHAPE-ONLY FALLBACK: {gen_dir} has only {os.path.basename(imgs[0])!r} "
        "(typically from generate_item_concepts.py). "
        "The default path is: AI concepts -> pixelize.py -> texture_critic.py (see pipeline/README.md)."
    )
    print(msg)
    if install:
        sys.exit("refusing --install with a shape-only concept placeholder; add 2+ AI concepts and re-run")
    if not allow_shape_fallback:
        sys.exit(3)
    print("  continuing because --allow-shape-fallback was set (not for production)")
    return True


def run_critic(gen_dir, out_dir, kind, palette, expect, sid=None):
    import texture_critic
    imgs = images(gen_dir)
    if not imgs:
        return None
    args = imgs + ["--from-concepts", "--kind", kind, "--out", out_dir]
    if sid:
        args += ["--id", sid]
    if palette:
        args += ["--palette", palette]
    for e in expect or []:
        args += ["--expect", e]
    code = texture_critic.main(args)
    with open(os.path.join(out_dir, "report.json")) as f:
        return {"code": code, "ranked": json.load(f)}


def choose(res, pick):
    if not res:
        return None
    ranked = res["ranked"]
    if pick:
        return ranked[pick - 1]["path"]
    return ranked[0]["path"] if res["code"] == 0 else None


def install(src, dst, root, dry):
    dst = os.path.join(root, dst)
    if dry:
        print(f"  would copy {src} -> {dst}  (add --install)")
        return
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    shutil.copyfile(src, dst)
    print(f"  installed {dst}")


def main(argv=None):
    ap = argparse.ArgumentParser(description="Run all art steps for one spec")
    ap.add_argument("spec")
    ap.add_argument("--modid", required=True)
    ap.add_argument("--root", default=".", help="mod repo root")
    ap.add_argument("--out", help="default build-art/<id>")
    ap.add_argument("--palette", help="palette file for the set (locks colours)")
    ap.add_argument("--expect", action="append", help="accent colour that must survive in icons")
    ap.add_argument("--pick", type=int, help="use this rank from the contact sheet instead of #1")
    ap.add_argument("--install", action="store_true")
    ap.add_argument(
        "--allow-shape-fallback",
        action="store_true",
        help="allow a lone concept.jpg placeholder (generate_item_concepts.py); refused with --install",
    )
    a = ap.parse_args(argv)
    s = load_yaml(a.spec)
    sid, kind, assets = s["id"], s["kind"], s.get("assets", {})
    out = a.out or os.path.join(a.root, "build-art", sid)
    os.makedirs(out, exist_ok=True)
    concept = os.path.join(a.root, assets.get("concept_dir", f"art/{sid}/"))
    dry = not a.install
    print(f"== {sid} ({kind}) -> {out}")

    if kind in ("weapon", "item"):
        ck = "sword" if kind == "weapon" and ("sword" in sid or s.get("weapon_type") == "sword") else ("tool" if kind == "weapon" else "item")
        gen = os.path.join(concept, "gen")
        if not guard_concepts(gen, install=a.install, allow_shape_fallback=a.allow_shape_fallback):
            return 1
        res = run_critic(gen, os.path.join(out, "critic"), ck, a.palette, a.expect, sid)
        best = choose(res, a.pick)
        if best:
            install(best, sub(assets["texture"], a.modid), a.root, dry)
    elif kind == "armor_set":
        import armor_texture
        armor_texture.main([a.spec, "--out", out])
        for layer in ("humanoid", "humanoid_leggings"):
            dst = assets.get("worn_textures", {}).get(layer)
            if dst:
                install(os.path.join(out, layer, f"{sid}.png"), sub(dst, a.modid), a.root, dry)
        print("  humanoid_baby: not generated ([UNVERIFIED] layout) - leave the layer out of equipment JSON; babies then show no armor")
        for piece, dst in assets.get("item_textures", {}).items():
            print(f"  icon {piece}:")
            gen = os.path.join(concept, "gen", piece)
            if not guard_concepts(gen, install=a.install, allow_shape_fallback=a.allow_shape_fallback):
                continue
            res = run_critic(gen, os.path.join(out, "critic", piece), "armor_icon", a.palette, a.expect, f"{sid}_{piece}")
            best = choose(res, a.pick)
            if best:
                install(best, sub(dst, a.modid), a.root, dry)
    elif kind == "mob":
        import mob_build
        mob_build.main([a.spec, "--out", out])
        if assets.get("geo"):
            install(os.path.join(out, f"{sid}.geo.json"), sub(assets["geo"], a.modid), a.root, dry)
        if assets.get("animation_file"):
            install(os.path.join(out, f"{sid}.animation.json"), sub(assets["animation_file"], a.modid), a.root, dry)
        install(os.path.join(out, f"{sid}.png"), sub(assets["texture"], a.modid), a.root, dry)
        print(f"  Java (vanilla route): {os.path.join(out, 'java')} - Composer moves it into the client package")
        if s.get("spawn_egg") and assets.get("spawn_egg_texture"):
            print("  spawn egg icon:")
            res = run_critic(os.path.join(concept, "gen", "spawn_egg"), os.path.join(out, "critic", "spawn_egg"), "egg", a.palette, a.expect, f"{sid}_spawn_egg")
            best = choose(res, a.pick)
            if best:
                install(best, sub(assets["spawn_egg_texture"], a.modid), a.root, dry)
    else:
        sys.exit(f"unknown kind {kind}")
    print(f"Review packet: {out}/**/contact_sheet.png and */review.md (PROMPTS_CURSOR.md §11). After Grant approves the pick, re-run with --install --pick N.")
    if a.install:
        import art_quality_gates

        code = art_quality_gates.run_all(a.root, check_vanilla=False)
        if code != 0:
            sys.exit("refusing install: art quality gates failed (see above)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
