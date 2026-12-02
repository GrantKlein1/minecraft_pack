#!/usr/bin/env python3
"""
check_specs.py - validate content specs, check balance against vanilla, check texture files,
and print a SHORT brief for Cursor (the only thing Cursor needs besides the spec path).

  pip install pillow pyyaml
  py pipeline\\tools\\check_specs.py pipeline\\specs\\examples\\void_sword.yaml
  py pipeline\\tools\\check_specs.py content\\specs\\*.yaml --modid voidcraft --root .
  py pipeline\\tools\\check_specs.py content\\specs\\void_sword.yaml --modid voidcraft --brief > docs\\plans\\void_sword.brief.txt

Exit code 1 if there are ERRORs (missing fields, wrong texture size, bad ids). WARNs are balance hints.
Vanilla numbers below are Java Edition 26.3 values from minecraft.wiki (see BALANCE.md for sources).
"""
from __future__ import annotations

import argparse
import glob
import os
import re
import sys

try:
    import yaml
except ImportError:
    sys.exit("PyYAML missing:  pip install pyyaml")
try:
    from PIL import Image
except ImportError:
    Image = None

# ---------------------------------------------------------------- vanilla reference (BALANCE.md)
SWORD = {  # total damage, attack speed, durability, enchantability
    "wood": (4, 1.6, 59, 15), "stone": (5, 1.6, 131, 5), "copper": (5, 1.6, 190, 13),
    "iron": (6, 1.6, 250, 14), "diamond": (7, 1.6, 1561, 10), "netherite": (8, 1.6, 2031, 15),
}
AXE = {
    "wood": (7, 0.8, 59), "stone": (9, 0.8, 131), "copper": (9, 0.8, 190),
    "iron": (9, 0.9, 250), "diamond": (9, 1.0, 1561), "netherite": (10, 1.0, 2031),
}
ARMOR = {  # total armor, total toughness, total kb resistance, base durability
    "leather": (7, 0, 0.0, 5), "copper": (10, 0, 0.0, 11), "gold": (11, 0, 0.0, 7), "chain": (12, 0, 0.0, 15),
    "iron": (15, 0, 0.0, 15), "diamond": (20, 8, 0.0, 33), "netherite": (20, 12, 0.4, 37),
}
DUR_MULT = {"helmet": 11, "chestplate": 16, "leggings": 15, "boots": 13}
ARMOR_TAG = {"helmet": "head_armor", "chestplate": "chest_armor", "leggings": "leg_armor", "boots": "foot_armor"}
TIER_ORDER = ["wood", "stone", "iron", "diamond", "netherite", "beyond"]
MOBS = {"zombie": (20, 3, 2, 0.23), "skeleton": (20, None, 0, 0.25), "enderman": (40, 7, 0, 0.3), "iron_golem": (100, 15, 0, 0.25)}
# Grant's heuristic mob threat bands: hp * (1 + 0.04*armor) * damage
THREAT = {"wood": (0, 60), "stone": (30, 90), "iron": (50, 160), "diamond": (120, 400), "netherite": (300, 900), "beyond": (800, 10**9)}

ID_RE = re.compile(r"^[a-z0-9_]+$")
REQUIRED = {
    "weapon": ["id", "display_name", "tier", "weapon_type", "material", "stats", "recipe", "assets", "tests"],
    "armor_set": ["id", "display_name", "tier", "pieces", "material", "recipe", "assets", "tests"],
    "item": ["id", "display_name", "item_type", "stack_size", "assets", "tests"],
    "mob": ["id", "display_name", "category", "base_class", "hitbox", "attributes", "behavior", "spawn", "loot", "assets", "animations", "tests"],
}


class Report:
    def __init__(self):
        self.errors, self.warns, self.infos = [], [], []

    def e(self, m): self.errors.append(m)
    def w(self, m): self.warns.append(m)
    def i(self, m): self.infos.append(m)


def tier_band(tier: str):
    """'diamond' -> (diamond, diamond); 'diamond_plus' -> (diamond, netherite)."""
    t = tier.replace("_plus", "")
    if t not in TIER_ORDER:
        return None
    if tier.endswith("_plus"):
        i = TIER_ORDER.index(t)
        return t, TIER_ORDER[min(i + 1, len(TIER_ORDER) - 1)]
    return t, t


def fmt(x):
    return f"{x:g}" if isinstance(x, (int, float)) else str(x)


def sub(s, modid):
    return s.replace("<modid>", modid) if isinstance(s, str) else s


def check_png(path, size, r: Report, root, max_colours=None, label="texture"):
    full = os.path.join(root, path)
    if not os.path.exists(full):
        r.w(f"{label} not created yet: {path}")
        return
    if Image is None:
        r.w("Pillow missing, cannot check image sizes (pip install pillow)")
        return
    im = Image.open(full)
    if tuple(im.size) != tuple(size):
        r.e(f"{label} {path} is {im.size[0]}x{im.size[1]}, expected {size[0]}x{size[1]}")
    im = im.convert("RGBA")
    data = list(im.get_flattened_data()) if hasattr(im, "get_flattened_data") else list(im.getdata())
    semi = sum(1 for p in data if 0 < p[3] < 255)
    if semi:
        r.w(f"{label} {path} has {semi} semi-transparent px (items/armor should be 0 or 255 alpha)")
    cols = {p[:3] for p in data if p[3] > 0}
    if max_colours and len(cols) > max_colours:
        r.w(f"{label} {path} uses {len(cols)} colours (aim <= {max_colours} at this size)")
    if not cols:
        r.e(f"{label} {path} is empty")
    else:
        r.i(f"{label} ok: {path} {im.size[0]}x{im.size[1]}, {len(cols)} colours")


# ---------------------------------------------------------------- per kind
def check_weapon(s, r, root, modid, brief):
    m, st = s["material"], s["stats"]
    wt = s["weapon_type"]
    bonus = float(m["attack_damage_bonus"])
    dmg, spd = float(st["attack_damage"]), float(st["attack_speed"])
    dps = dmg * spd
    arg_d, arg_s = dmg - 1 - bonus, spd - 4
    r.i(f"DPS {dps:.2f} (damage {fmt(dmg)} x speed {fmt(spd)}), crit DPS {dps*1.5:.2f}")
    if st.get("durability") != m.get("durability"):
        r.w("stats.durability differs from material.durability; the ToolMaterial value wins in game")
    band = tier_band(s["tier"])
    ref = SWORD if wt == "sword" else AXE if wt == "axe" else None
    if band and ref:
        lo_t, hi_t = band
        if lo_t == "beyond":
            cap = ref["netherite"]
            if dmg > cap[0] + 1 or dps > cap[0] * cap[1] * 1.125:
                r.w(f"'beyond' {wt}: damage {dmg} / DPS {dps:.1f} is over the soft cap (netherite +1 dmg, +12.5% DPS)")
        else:
            lo = ref.get(lo_t)
            hi = ref.get(hi_t if hi_t != "beyond" else "netherite")
            if lo and hi:
                lo_dps, hi_dps = lo[0] * lo[1], hi[0] * hi[1]
                if dps < lo_dps * 0.95 or dps > hi_dps * 1.05:
                    r.w(f"DPS {dps:.2f} outside tier {s['tier']} band {lo_dps:.1f}-{hi_dps:.1f} ({wt})")
                if not (lo[2] * 0.8 <= int(m["durability"]) <= hi[2] * 1.2):
                    r.w(f"durability {m['durability']} outside tier band {lo[2]}-{hi[2]} (+-20%)")
                r.i(f"vanilla {lo_t} {wt}: dmg {lo[0]} spd {lo[1]} DPS {lo[0]*lo[1]:.1f} dur {lo[2]}"
                    + (f" | {hi_t} : dmg {hi[0]} DPS {hi[0]*hi[1]:.1f} dur {hi[2]}" if hi_t != lo_t else ""))
    elif wt not in ("sword", "axe"):
        r.w(f"no automatic DPS band for weapon_type '{wt}'; compare against BALANCE.md")
    if spd > 4 or spd <= 0:
        r.e("attack_speed must be between 0 and 4")
    if st.get("special", "none") not in ("none", "", None):
        r.i("special needs code: one Item subclass override; verify the 26.3 method name in genSources")
    if brief is not None:
        mat = m["id"].upper()
        props = {"sword": "sword", "axe": "axe", "spear": "spear"}.get(wt, wt)
        brief += [
            f"REGISTER item {modid}:{s['id']} = new Item.Properties().{props}({mat}_MATERIAL, {arg_d:g}F, {arg_s:g}F)"
            + ("  [+ .fireResistant()]" if st.get("fire_resistant") else ""),
            f"  (tooltip check: damage 1 + {bonus:g} + {arg_d:g} = {dmg:g}; speed 4 + ({arg_s:g}) = {spd:g})",
            f"MATERIAL {mat}_MATERIAL = new ToolMaterial(INCORRECT_FOR_{mat}_TOOL, {m['durability']}, {float(m['mining_speed']):g}F, {bonus:g}F, {m['enchantability']}, REPAIRS_{mat})",
            f"TAGS block {modid}:incorrect_for_{m['id']}_tool = values [#minecraft:incorrect_for_{m.get('mines_like','diamond')}_tool]; "
            f"item {modid}:repairs_{m['id']} = {[sub(x, modid) for x in m['repair_items']]}; item #minecraft:{wt}s += {s['id']}",
        ]


def check_armor(s, r, root, modid, brief):
    m = s["material"]
    base = int(m["base_durability"])
    pieces = s["pieces"]
    arm = sum(int(m["defense"][p]) for p in pieces)
    tough = float(m["toughness"]) * len(pieces)
    kb = float(m["knockback_resistance"]) * len(pieces)
    durs = {p: base * DUR_MULT[p] for p in pieces}
    r.i(f"set totals: armor {arm}, toughness {tough:g}, kb {kb:g}, durability {durs}")
    tot = s.get("totals") or {}
    if tot:
        if tot.get("armor") not in (None, arm):
            r.e(f"totals.armor says {tot.get('armor')} but pieces add to {arm}")
        if tot.get("toughness") not in (None, tough) and abs(float(tot["toughness"]) - tough) > 1e-6:
            r.e(f"totals.toughness says {tot.get('toughness')} but pieces add to {tough:g}")
        for p, d in (tot.get("durability") or {}).items():
            if p in durs and int(d) != durs[p]:
                r.e(f"totals.durability.{p} says {d} but base {base} x {DUR_MULT[p]} = {durs[p]}")
    if arm > 20:
        r.w(f"armor {arm} > 20 (diamond/netherite max). Armor is capped at 30 by the attribute; keep <= 20 unless 'beyond'")
    band = tier_band(s["tier"])
    if band and band[0] != "beyond":
        lo, hi = ARMOR.get(band[0]), ARMOR.get(band[1] if band[1] != "beyond" else "netherite")
        if lo and hi:
            if not (lo[0] <= arm <= hi[0]) or not (lo[1] - 0.01 <= tough <= hi[1] + 0.01):
                r.w(f"armor {arm}/toughness {tough:g} outside tier {s['tier']} band {lo[0]}-{hi[0]} / {lo[1]}-{hi[1]}")
            if not (lo[3] <= base <= hi[3] * 1.1):
                r.w(f"base durability {base} outside tier band {lo[3]}-{hi[3]}")
            r.i(f"vanilla {band[0]}: armor {lo[0]} tough {lo[1]} kb {lo[2]} base dur {lo[3]}"
                + (f" | {band[1]}: armor {hi[0]} tough {hi[1]} kb {hi[2]} base dur {hi[3]}" if band[1] != band[0] else ""))
    a = s["assets"]
    for p, path in (a.get("item_textures") or {}).items():
        check_png(sub(path, modid), (16, 16), r, root, 16, f"{p} icon")
    wt = a.get("worn_textures") or {}
    for layer, size in (("humanoid", (64, 32)), ("humanoid_leggings", (64, 32)), ("humanoid_baby", (64, 64))):
        if layer in wt:
            check_png(sub(wt[layer], modid), size, r, root, 32, f"{layer} layer")
        else:
            r.w(f"no worn texture for layer {layer}" + (" - optional: omit it from the equipment JSON and baby mobs show no armor (layout [UNVERIFIED])" if layer == "humanoid_baby" else ""))
    if brief is not None:
        mid = s["id"].upper()
        d = m["defense"]
        brief += [
            f"MATERIAL {mid}_ARMOR = new ArmorMaterial({base}, Map.of(ArmorType.HELMET, {d.get('helmet',0)}, ArmorType.CHESTPLATE, {d.get('chestplate',0)}, "
            f"ArmorType.LEGGINGS, {d.get('leggings',0)}, ArmorType.BOOTS, {d.get('boots',0)}), {m['enchantability']}, "
            f"SoundEvents.{m['equip_sound'].split(':')[-1].removeprefix('item.').upper().replace('.', '_')}, {float(m['toughness']):g}F, {float(m['knockback_resistance']):g}F, "
            f"REPAIRS_{mid}_ARMOR, ResourceKey.create(EquipmentAssets.ROOT_ID, id(\"{s['id']}\")))",
        ]
        for p in pieces:
            brief.append(f"REGISTER item {modid}:{s['id']}_{p} = new Item.Properties().humanoidArmor({mid}_ARMOR, ArmorType.{p.upper()})"
                         f".durability(ArmorType.{p.upper()}.getDurability({base}))  -> {durs[p]}; tag #minecraft:{ARMOR_TAG[p]}")
        layers = "/".join(l for l in ("humanoid", "humanoid_leggings", "humanoid_baby") if l in wt)
        brief.append(f"EQUIPMENT assets/{modid}/equipment/{s['id']}.json layers {layers} -> texture \"{modid}:{s['id']}\" (only these layers; textures from armor_texture.py)")
        brief.append(f"TAGS item {modid}:repairs_{s['id']}_armor = {[sub(x, modid) for x in m['repair_items']]}")


def check_item(s, r, root, modid, brief):
    if s.get("food") and s["stack_size"] > 64:
        r.e("stack_size > 64")
    if s.get("food"):
        f = s["food"]
        r.i(f"food: nutrition {f.get('nutrition')} saturation {f.get('saturation')} (bread 5/6.0, cooked beef 8/12.8, golden carrot 6/14.4)")
    if brief is not None:
        brief.append(f"REGISTER item {modid}:{s['id']} = new Item.Properties()" + (f".stacksTo({s['stack_size']})" if s["stack_size"] != 64 else "")
                     + (".fireResistant()" if s.get("fire_resistant") else "") + f"; rarity {s.get('rarity','common')}")
        for x in s.get("extra_recipes") or []:
            brief.append(f"RECIPE {x['id']}: {x['type']} {[sub(i, modid) for i in x.get('ingredients', [])]} -> {sub(x['result'], modid)}  ({x.get('note','')})")


def check_mob(s, r, root, modid, brief):
    at = s["attributes"]
    hp, dmg, arm, spd = float(at["max_health"]), float(at.get("attack_damage", 0)), float(at.get("armor", 0)), float(at["movement_speed"])
    threat = hp * (1 + 0.04 * arm) * dmg
    easy, hard = min(dmg / 2 + 1, dmg), dmg * 1.5
    r.i(f"damage by difficulty: easy {easy:g}, normal {dmg:g}, hard {hard:g}; threat score {threat:.0f}")
    band = tier_band(s["tier"])
    if band:
        lo = THREAT[band[0]][0]
        hi = THREAT[band[1]][1]
        if not lo <= threat <= hi:
            r.w(f"threat {threat:.0f} outside tier {s['tier']} band {lo}-{hi} (heuristic, BALANCE.md)")
    if spd > 0.35:
        r.w(f"movement_speed {spd} is faster than an enderman (0.3); players cannot outrun it on foot")
    if s["category"] == "misc" and s["spawn"].get("natural"):
        r.e("category misc cannot natural-spawn (Fabric BiomeModifications.addSpawn rejects MISC)")
    r.i("vanilla: zombie 20hp/3dmg/2arm/0.23 | skeleton 20hp/bow/0arm/0.25 | enderman 40hp/7dmg/0arm/0.3")
    a = s["assets"]
    m = s.get("model")
    size = tuple((m or {}).get("texture_size") or a.get("texture_size", (64, 64)))
    if not m:
        r.w("no model: section - add one (bones/cubes) so mob_build.py can generate the model, texture and animations")
    else:
        bones = m.get("bones", [])
        names = {b.get("name") for b in bones}
        for b in bones:
            if b.get("parent") and b["parent"] not in names:
                r.e(f"model bone {b.get('name')}: parent {b['parent']} does not exist")
            for c in b.get("cubes", []):
                if any(abs(v - round(v)) > 1e-6 or v <= 0 for v in c.get("size", [0])):
                    r.e(f"model bone {b.get('name')}: cube size {c.get('size')} must be positive whole numbers (box UV)")
                if c.get("material", "skin") not in m.get("palette", {}):
                    r.e(f"model bone {b.get('name')}: material {c.get('material', 'skin')} not in model.palette")
        tops = [max(c["from"][1] + c["size"][1] for c in b.get("cubes", [])) for b in bones if b.get("cubes")]
        hb_px = s["hitbox"]["height"] * 16
        if tops and not 0.8 * hb_px <= max(tops) <= 1.1 * hb_px:
            r.w(f"model is {max(tops):g}px tall but the hitbox is {hb_px:g}px ({s['hitbox']['height']} blocks) - make them match (rotations ignored)")
    check_png(sub(a["texture"], modid), size, r, root, None, "entity texture")
    if s.get("spawn_egg") and a.get("spawn_egg_texture"):
        check_png(sub(a["spawn_egg_texture"], modid), (16, 16), r, root, 16, "spawn egg icon")
    for k in ("geo", "animation_file"):
        if a.get(k) and not os.path.exists(os.path.join(root, sub(a[k], modid))):
            r.w(f"{k} not created yet: {a[k]}")
    names = [x["name"] for x in s.get("animations", [])]
    if "walk" not in names:
        r.w("no walk animation listed")
    if brief is not None:
        cls = "".join(w.capitalize() for w in s["id"].split("_"))
        hb = s["hitbox"]
        sp = s["spawn"]
        brief += [
            f"ENTITY {modid}:{s['id']} class {cls}Entity extends {s['base_class']}; EntityType.Builder.of({cls}Entity::new, MobCategory.{s['category'].upper()}).sized({hb['width']}f, {hb['height']}f)",
            "ATTRIBUTES " + ", ".join(f"{k.upper()}={fmt(v)}" for k, v in at.items()) + f"; xp {s.get('xp_reward', 5)}",
            "GOALS " + "; ".join(f"{g[0]}:{g[1]}" + (f"{g[2]}" if len(g) > 2 else "") for g in s["behavior"]["goals"]),
            "TARGETS " + "; ".join(f"{g[0]}:{g[1]}" + (f"{g[2]}" if len(g) > 2 else "") for g in s["behavior"].get("targets", [])),
            f"SPAWN BiomeModifications.addSpawn(tag {sp['biomes']}, MobCategory.{s['category'].upper()}, type, {sp['weight']}, {sp['group'][0]}, {sp['group'][1]}); "
            f"placement {sp['placement']} / rule {sp['rule']}" + (f" / extra: {sp['extra']}" if sp.get("extra", "none") != "none" else ""),
            "LOOT entities/" + s["id"] + ": " + "; ".join(f"{sub(l['item'], modid)} {l['count']} looting+{l.get('looting_bonus',0)}"
                                                         + (" player-kill" if l.get("killed_by_player") else "") for l in s["loot"]),
            f"CLIENT {a.get('animation_system', 'geckolib')}: run tools/mob_build.py -> copy from {a.get('build_dir', 'build-art/' + s['id'])} "
            f"(geo/animation json, texture {size[0]}x{size[1]}, java/{cls}Model.java + {cls}Animations.java); shadow {a.get('shadow_radius', 0.5)}",
            f"SPAWN_EGG item {modid}:{s['id']}_spawn_egg = new Item.Properties().spawnEgg(type); icon {sub(a.get('spawn_egg_texture', ''), modid)}" if s.get("spawn_egg") else "SPAWN_EGG none",
            "ANIMS " + "; ".join(f"{x['name']} {x['length']}s{' loop' if x.get('loop') else ''} ({x.get('trigger','')})" for x in s.get("animations", [])),
        ]


def main(argv=None):
    ap = argparse.ArgumentParser(description="Validate content specs and print a short Cursor brief")
    ap.add_argument("specs", nargs="+")
    ap.add_argument("--modid", default="<modid>")
    ap.add_argument("--root", default=".", help="repo root that asset paths are relative to")
    ap.add_argument("--brief", action="store_true", help="print the compact brief for Cursor (stdout)")
    a = ap.parse_args(argv)

    files = []
    for p in a.specs:
        files += sorted(glob.glob(p)) or [p]
    bad = 0
    for path in files:
        r = Report()
        try:
            with open(path, encoding="utf-8") as f:
                s = yaml.safe_load(f)
        except Exception as ex:  # noqa: BLE001
            print(f"ERROR {path}: cannot parse YAML: {ex}")
            bad += 1
            continue
        kind = s.get("kind")
        if kind not in REQUIRED:
            print(f"ERROR {path}: kind must be one of {list(REQUIRED)}")
            bad += 1
            continue
        for k in REQUIRED[kind]:
            if k not in s:
                r.e(f"missing field: {k}")
        if r.errors:
            pass
        else:
            if not ID_RE.match(str(s["id"])):
                r.e(f"id '{s['id']}' must be lower_snake_case [a-z0-9_]")
            if tier_band(str(s.get("tier", "iron"))) is None:
                r.w(f"unknown tier '{s.get('tier')}' (use {TIER_ORDER} or <tier>_plus)")
            brief = [] if a.brief else None
            if brief is not None:
                brief.append(f"SPEC {path} | {kind} {modid_id(a.modid, s['id'])} \"{s['display_name']}\" tier {s.get('tier')}")
            {"weapon": check_weapon, "armor_set": check_armor, "item": check_item, "mob": check_mob}[kind](s, r, a.root, a.modid, brief)
            if kind in ("weapon", "item"):
                ap_ = s["assets"]
                check_png(sub(ap_["texture"], a.modid), (16, 16), r, a.root, 16, "icon")
            if brief is not None:
                assets = s["assets"]
                if kind in ("weapon", "item"):
                    tpl = "FLAT_HANDHELD_ITEM" if assets.get("model_parent") == "handheld" else "FLAT_ITEM"
                    brief.append(f"MODEL datagen itemModelGenerator.generateFlatItem(item, ModelTemplates.{tpl}); texture {sub(assets['texture'], a.modid)}")
                rec = s.get("recipe") or {}
                if rec.get("type") not in (None, "none"):
                    brief.append("RECIPE " + ", ".join(f"{k}={sub(str(v), a.modid)}" for k, v in rec.items()))
                for l in s.get("loot") or []:
                    if "table" in l:
                        brief.append(f"LOOT add to {sub(l['table'], a.modid)}: {l}")
                if kind == "armor_set":
                    for p_ in s["pieces"]:
                        brief.append(f"LANG item.{a.modid}.{s['id']}_{p_} = \"{s['display_name']} {p_.capitalize()}\"")
                else:
                    brief.append(f"LANG {'entity' if kind == 'mob' else 'item'}.{a.modid}.{s['id']} = \"{s['display_name']}\"")
                if s.get("lore"):
                    brief.append(f"LORE {s['lore']}")
                brief.append("TESTS " + " | ".join(sub(t if isinstance(t, str) else " ".join(f"{k}: {v}" for k, v in t.items()), a.modid) for t in s.get("tests", [])))
        status = "FAIL" if r.errors else "OK"
        print(f"== {status} {path}")
        for m in r.errors:
            print("  ERROR " + m)
        for m in r.warns:
            print("  WARN  " + m)
        if not a.brief:
            for m in r.infos:
                print("  info  " + m)
        if a.brief and not r.errors:
            print("---- BRIEF (paste this, not the images) ----")
            print("\n".join(sub(x, a.modid) for x in brief))
        bad += bool(r.errors)
    return 1 if bad else 0


def modid_id(modid, i):
    return f"{modid}:{i}"


if __name__ == "__main__":
    raise SystemExit(main())
