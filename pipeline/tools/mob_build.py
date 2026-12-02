#!/usr/bin/env python3
"""
mob_build.py - build a whole Minecraft mob from the `model:` + `animations:` sections of a mob spec.
No Blockbench and no hand modelling needed.

Outputs (in --out):
  <id>.geo.json            GeckoLib / Bedrock geometry (format 1.12.0)
  <id>.animation.json      GeckoLib / Bedrock animations (format 1.8.0)
  <id>.png                 box-UV texture, painted procedurally from palette + per-cube style
  <id>.bbmodel             same model as a Blockbench project (optional preview/edit; never required)
  java/<Id>Model.java      vanilla 26.3 LayerDefinition (createBodyLayer) - for the no-GeckoLib route
  java/<Id>Animations.java vanilla AnimationDefinition constants (KeyframeAnimations.degreeVec ...)
  preview/<id>_views.png   textured orthographic renders (front-left, front, side, back) at rest
  preview/<id>_<anim>.png  pose strip for each animation (6 frames)
  preview/<id>_texture8x.png

Coordinates in the spec are Blockbench/"global" model units: Y up, feet at y=0, 16 units = 1 block,
the mob faces NORTH (-Z), its right side is +X. Conversions to Bedrock and Java follow Blockbench's own
exporters (bedrock.js compileCube/compileGroup and modded_entity.ts, checked Dec 1 2026).

  pip install pillow pyyaml
  py pipeline\\tools\\mob_build.py content\\specs\\mobs\\hollow_stalker.yaml --out build-art\\hollow_stalker
"""
from __future__ import annotations

import argparse
import base64
import io
import json
import math
import os
import sys
import uuid as uuidlib

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from PIL import Image, ImageDraw  # noqa: E402

from mclib import load_yaml, parse_hex, ramp, rng_for, shade  # noqa: E402

FACES = ("north", "south", "east", "west", "up", "down")


# ------------------------------------------------------------------ model
class Cube:
    def __init__(self, bone, d, idx):
        self.bone = bone
        self.frm = [float(v) for v in d["from"]]
        self.size = [int(round(v)) for v in d["size"]]
        self.to = [self.frm[i] + self.size[i] for i in range(3)]
        self.material = d.get("material", "skin")
        self.pattern = d.get("pattern", "none")
        self.details = d.get("details", [])
        self.mirror = bool(d.get("mirror", False))
        self.inflate = float(d.get("inflate", 0))
        self.glow = float(d.get("glow", 1.0))  # crack density multiplier
        self.uv = d.get("uv")  # optional fixed [u, v]
        self.name = d.get("name", f"{bone.name}_{idx}")
        self.uuid = str(uuidlib.uuid5(uuidlib.NAMESPACE_URL, f"cube/{bone.name}/{idx}"))

    def uv_rects(self):
        w, h, d = self.size
        u, v = self.uv
        return {
            "up": (u + d, v, w, d), "down": (u + d + w, v, w, d),
            "east": (u, v + d, d, h), "north": (u + d, v + d, w, h),
            "west": (u + d + w, v + d, d, h), "south": (u + 2 * d + w, v + d, w, h),
        }

    def footprint(self):
        w, h, d = self.size
        return 2 * (d + w), d + h


class Bone:
    def __init__(self, d):
        self.name = d["name"]
        self.parent = d.get("parent")
        self.pivot = [float(v) for v in d.get("pivot", [0, 0, 0])]
        self.rotation = [float(v) for v in d.get("rotation", [0, 0, 0])]  # Blockbench group rotation, degrees
        self.cubes = [Cube(self, c, i) for i, c in enumerate(d.get("cubes", []))]
        self.uuid = str(uuidlib.uuid5(uuidlib.NAMESPACE_URL, f"bone/{self.name}"))
        self.children = []


def load_model(spec):
    m = spec["model"]
    bones = [Bone(b) for b in m["bones"]]
    by = {b.name: b for b in bones}
    for b in bones:
        if b.parent:
            if b.parent not in by:
                sys.exit(f"bone {b.name}: unknown parent {b.parent}")
            by[b.parent].children.append(b)
    tw, th = m.get("texture_size", [64, 64])
    pack_uvs(bones, tw, th)
    return bones, by, int(tw), int(th)


def pack_uvs(bones, tw, th):
    """Shelf-pack every box-UV net without overlap (cubes with explicit uv keep it)."""
    cubes = [c for b in bones for c in b.cubes if c.uv is None]
    cubes.sort(key=lambda c: -c.footprint()[1])
    x = y = row_h = 0
    for c in cubes:
        fw, fh = c.footprint()
        if x + fw > tw:
            x, y, row_h = 0, y + row_h, 0
        c.uv = [x, y]
        x += fw
        row_h = max(row_h, fh)
    if y + row_h > th:
        sys.exit(f"UV nets need {tw}x{y + row_h}; raise model.texture_size (e.g. [{tw}, {max(th * 2, y + row_h)}])")


# --------------------------------------------------------------- texture
def paint_texture(spec, bones, tw, th):
    m = spec["model"]
    pal = {k: parse_hex(v) for k, v in m["palette"].items()}
    img = Image.new("RGBA", (tw, th), (0, 0, 0, 0))
    px = img.load()
    seed = spec["id"]
    for b in bones:
        for c in b.cubes:
            base = pal.get(c.material) or pal[next(iter(pal))]
            r = ramp(base)
            for face, (u, v, w, h) in c.uv_rects().items():
                rnd = rng_for(seed, c.name, face)
                tone = {"up": 2, "down": 0}.get(face, 1)
                for yy in range(h):
                    for xx in range(w):
                        t = tone
                        if face not in ("up", "down"):
                            if yy == h - 1 and h > 2:
                                t = 0  # darker bottom edge
                            elif yy == 0 and h > 3:
                                t = 2  # light top lip (top-down light)
                        n = rnd.random()
                        if n < 0.10:
                            t = max(0, t - 1)
                        elif n > 0.93:
                            t = min(3, t + 1)
                        px[u + xx, v + yy] = r[t] + (255,)
                apply_pattern(px, c, face, (u, v, w, h), pal, rnd)
                for det in c.details:
                    apply_detail(px, det, face, (u, v, w, h), pal)
    return img


def _glow(pal):
    return pal.get("glow", (16, 212, 198))


def apply_pattern(px, c, face, rect, pal, rnd):
    u, v, w, h = rect
    p = c.pattern
    if p in ("none", None) or w < 2 or h < 2:
        return
    if p == "cracks" and face in ("north", "south", "east", "west") and not any(d.get("face", "north") == face for d in c.details):
        g = _glow(pal)
        g_dark = shade(g, 0.55)
        density = float(c.__dict__.get("glow", 1.0))
        chance = (0.35 if w <= 3 else 0.7) * density
        n_lines = 2 if (w * h >= 80 and rnd.random() < 0.4 * density) else 1
        for _ in range(n_lines):
            if rnd.random() > chance:
                continue
            x = rnd.randrange(w)
            y = rnd.randrange(max(1, h - 4))
            length = rnd.randint(3, max(3, min(7, h - y - 1)))
            for yy in range(y, min(h - 1, y + length)):
                if rnd.random() < 0.4:
                    x = min(w - 1, max(0, x + rnd.choice((-1, 1))))
                core = yy not in (y, y + length - 1)
                px[u + x, v + yy] = (g if core else g_dark) + (255,)
    elif p == "plates" and face != "down":
        line = shade(px[u, v][:3], 0.7)
        for yy in range(3, h, 4):
            for xx in range(w):
                px[u + xx, v + yy] = line + (255,)
    elif p == "stripes" and face in ("north", "south", "east", "west"):
        s = pal.get("accent", shade(px[u, v][:3], 0.6))
        for yy in range(1, h, 3):
            for xx in range(w):
                px[u + xx, v + yy] = s + (255,)


def apply_detail(px, det, face, rect, pal):
    """details: [{face: north, kind: eyes|mouth|rect|pixels, color: glow, ...}]"""
    if det.get("face", "north") != face:
        return
    u, v, w, h = rect
    col = pal.get(det.get("color", "glow"), parse_hex(det["color"]) if str(det.get("color", "")).startswith("#") else (255, 255, 255))
    k = det.get("kind")
    if k == "eyes":
        y = int(det.get("y", h // 2 - 1))
        gap = int(det.get("gap", 2))
        cx = w // 2
        for x in (cx - gap // 2 - 1 - (1 if w % 2 == 0 else 0) + 1, cx + gap // 2):
            if 0 <= x < w and 0 <= y < h:
                px[u + x, v + y] = col + (255,)
                if det.get("size", 1) > 1 and x + 1 < w:
                    px[u + x + (1 if x >= cx else -1), v + y] = col + (255,)
    elif k == "mouth":
        y = int(det.get("y", h - 2))
        for x in range(w // 2 - int(det.get("width", 2)) // 2, w // 2 + (int(det.get("width", 2)) + 1) // 2):
            px[u + x, v + y] = col + (255,)
    elif k == "rect":
        x0, y0, rw, rh = det["rect"]
        for yy in range(y0, min(h, y0 + rh)):
            for xx in range(x0, min(w, x0 + rw)):
                px[u + xx, v + yy] = col + (255,)
    elif k == "pixels":
        for x, y in det["at"]:
            if 0 <= x < w and 0 <= y < h:
                px[u + x, v + y] = col + (255,)


# -------------------------------------------------------------- exports
def r6(x):
    x = round(float(x), 4)
    return int(x) if x == int(x) else x


def export_geo(spec, bones, tw, th):
    out_bones = []
    for b in bones:
        bone = {"name": b.name}
        if b.parent:
            bone["parent"] = b.parent
        bone["pivot"] = [r6(-b.pivot[0]), r6(b.pivot[1]), r6(b.pivot[2])]
        if any(b.rotation):
            bone["rotation"] = [r6(-b.rotation[0]), r6(-b.rotation[1]), r6(b.rotation[2])]
        cubes = []
        for c in b.cubes:
            cube = {"origin": [r6(-(c.frm[0] + c.size[0])), r6(c.frm[1]), r6(c.frm[2])], "size": c.size, "uv": c.uv}
            if c.inflate:
                cube["inflate"] = c.inflate
            if c.mirror:
                cube["mirror"] = True
            cubes.append(cube)
        if cubes:
            bone["cubes"] = cubes
        out_bones.append(bone)
    hb = spec.get("hitbox", {"width": 1, "height": 2})
    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": f"geometry.{spec['id']}", "texture_width": tw, "texture_height": th,
                "visible_bounds_width": math.ceil(hb["width"] + 1), "visible_bounds_height": math.ceil(hb["height"] + 1),
                "visible_bounds_offset": [0, round(hb["height"] / 2 + 0.5, 2), 0],
            },
            "bones": out_bones,
        }],
    }


def gen_animations(spec, bones):
    """Return {name: {'length','loop','bones':{bone:{'rotation':{t:[x,y,z]}, 'position':{...}}}}}.
    Values use the Bedrock/Blockbench animation convention (what both GeckoLib JSON and the
    Java KeyframeAnimations.degreeVec export use). Negative X rotation on an arm = swing forward."""
    names = [b.name for b in bones]
    role = lambda key: [n for n in names if key in n]  # noqa: E731
    legs_r = [n for n in role("leg") if "right" in n]
    legs_l = [n for n in role("leg") if "left" in n]
    arms_r = [n for n in role("arm") if "right" in n]
    arms_l = [n for n in role("arm") if "left" in n]
    heads = role("head")
    bodies = [n for n in role("body")]
    out = {}
    for a in spec.get("animations", []):
        L = float(a["length"])
        amp = float(a.get("amp", 1.0))
        preset = a.get("preset", a["name"])
        bones_k = {}

        def key(bone, ch, t, vec):
            bones_k.setdefault(bone, {}).setdefault(ch, {})[f"{round(t, 4)}"] = [r6(x) for x in vec]

        if "keys" in a:  # explicit keyframes win
            for bone, chans in a["keys"].items():
                for ch, frames in chans.items():
                    for t, vec in frames.items():
                        key(bone, ch, float(t), vec)
        elif preset == "walk":
            leg, arm = 32 * amp, 22 * amp
            for t, s in ((0, 1), (L / 2, -1), (L, 1)):
                for n in legs_r: key(n, "rotation", t, [leg * s, 0, 0])
                for n in legs_l: key(n, "rotation", t, [-leg * s, 0, 0])
                for n in arms_r: key(n, "rotation", t, [-arm * s, 0, 0])
                for n in arms_l: key(n, "rotation", t, [arm * s, 0, 0])
            for n in bodies[:1]:
                for t, yb in ((0, 0), (L / 4, -0.5), (L / 2, 0), (3 * L / 4, -0.5), (L, 0)):
                    key(n, "position", t, [0, yb * amp, 0])
        elif preset == "idle":
            for n in heads:
                for t, yaw in ((0, 0), (L / 4, 6 * amp), (3 * L / 4, -6 * amp), (L, 0)):
                    key(n, "rotation", t, [0, yaw, 0])
            for n in arms_r + arms_l:
                sgn = 1 if n in arms_r else -1
                for t, z in ((0, 0), (L / 2, 3 * amp * sgn), (L, 0)):
                    key(n, "rotation", t, [0, 0, z])
            for n in bodies[:1]:
                for t, x in ((0, 0), (L / 2, 2 * amp), (L, 0)):
                    key(n, "rotation", t, [x, 0, 0])
        elif preset == "attack":
            hit = float(a.get("hit_time", 0.4 * L))
            for n in arms_r + arms_l:
                key(n, "rotation", 0, [0, 0, 0])
                key(n, "rotation", hit * 0.5, [-150 * amp, 0, 0])   # wind up: arms raised high in front
                key(n, "rotation", hit, [-40 * amp, 0, 0])          # strike down
                key(n, "rotation", L, [0, 0, 0])
            for n in bodies[:1]:
                key(n, "rotation", 0, [0, 0, 0])
                key(n, "rotation", hit, [12 * amp, 0, 0])
                key(n, "rotation", L, [0, 0, 0])
        else:
            print(f"WARN animation {a['name']}: unknown preset '{preset}' and no keys; skipped")
            continue
        out[a["name"]] = {"length": L, "loop": bool(a.get("loop", False)), "bones": bones_k}
    return out


def export_anim_json(spec, anims):
    res = {"format_version": "1.8.0", "animations": {}}
    for name, a in anims.items():
        bones = {}
        for b, chans in a["bones"].items():
            bones[b] = {ch: {t: v for t, v in frames.items()} for ch, frames in chans.items()}
        entry = {"animation_length": a["length"], "bones": bones}
        if a["loop"]:
            entry = {"loop": True, **entry}
        res["animations"][f"animation.{spec['id']}.{name}"] = entry
    return res


def java_class(spec):
    return "".join(p.capitalize() for p in spec["id"].split("_"))


def F(x):
    s = f"{float(x):.4f}".rstrip("0").rstrip(".")
    if s in ("-0", ""):
        s = "0"
    return s + "F"


def export_java_model(spec, bones, by, tw, th):
    cls = java_class(spec)
    lines = []
    fields, ctor = [], []

    def emit(b, parent_var):
        var = b.name
        origin = b.pivot[:]
        if b.parent:
            p = by[b.parent].pivot
            origin = [origin[i] - p[i] for i in range(3)]
        ox, oy, oz = -origin[0], -origin[1] + (0 if b.parent else 24), origin[2]
        cubes = []
        for c in b.cubes:
            x = b.pivot[0] - c.to[0]
            y = -c.frm[1] - c.size[1] + b.pivot[1]
            z = c.frm[2] - b.pivot[2]
            mir = ".mirror()" if c.mirror else ""
            cubes.append(f".texOffs({c.uv[0]}, {c.uv[1]}){mir}.addBox({F(x)}, {F(y)}, {F(z)}, {F(c.size[0])}, {F(c.size[1])}, {F(c.size[2])}"
                         + (f", new CubeDeformation({F(c.inflate)}))" if c.inflate else ")"))
        rx, ry, rz = (math.radians(-b.rotation[0]), math.radians(-b.rotation[1]), math.radians(b.rotation[2]))
        pose = (f"PartPose.offsetAndRotation({F(ox)}, {F(oy)}, {F(oz)}, {F(rx)}, {F(ry)}, {F(rz)})" if any(b.rotation)
                else f"PartPose.offset({F(ox)}, {F(oy)}, {F(oz)})")
        lines.append(f"        PartDefinition {var} = {parent_var}.addOrReplaceChild(\"{b.name}\", CubeListBuilder.create()"
                     + "".join(f"\n                {c}" for c in cubes) + f",\n                {pose});")
        fields.append(f"    private final ModelPart {var};")
        getter = f"root.getChild(\"{b.name}\")" if not b.parent else f"this.{b.parent}.getChild(\"{b.name}\")"
        ctor.append(f"        this.{var} = {getter};")
        for ch in b.children:
            emit(ch, var)

    for b in bones:
        if not b.parent:
            emit(b, "root")
    anims = [a["name"] for a in spec.get("animations", [])]
    anim_fields = "\n".join(f"    private final KeyframeAnimation {n}Animation;" for n in anims)
    anim_ctor = "\n".join(f"        this.{n}Animation = {cls}Animations.{n.upper()}.bake(root);" for n in anims)
    walk = "walk" in anims
    body = f"""// GENERATED by pipeline/tools/mob_build.py from {spec['id']}.yaml - do not hand-edit; change the spec and rebuild.
// Target: Minecraft 26.3 Mojang names. Composer: fix imports/package; VERIFY items are listed at the bottom.
package {{PACKAGE}}.client.entity;

public class {cls}Model extends EntityModel<{cls}RenderState> {{
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath("{{MODID}}", "{spec['id']}"), "main");
{chr(10).join(fields)}
{anim_fields}

    public {cls}Model(ModelPart root) {{
        super(root);
{chr(10).join(ctor)}
{anim_ctor}
    }}

    public static LayerDefinition createBodyLayer() {{
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
{chr(10).join(lines)}
        return LayerDefinition.create(mesh, {tw}, {th});
    }}

    @Override
    public void setupAnim({cls}RenderState state) {{
        super.setupAnim(state);
""" + ("".join(f"        this.{n}Animation.apply(state.{n}AnimationState, state.ageInTicks);\n" for n in anims if n != "walk"))
    if walk:
        body += "        // VERIFY 26.3: KeyframeAnimation#applyWalk(walkAnimationPos, walkAnimationSpeed, speedMultiplier, scale)\n"
        body += "        this.walkAnimation.applyWalk(state.walkAnimationPos, state.walkAnimationSpeed, 2.0F, 2.5F);\n"
    body += """    }
}
// VERIFY list: EntityModel<S>(ModelPart) ctor, KeyframeAnimation.bake/apply/applyWalk names, AnimationState fields
// on the RenderState (copied in Renderer#extractRenderState as in the Fabric 26.3 'first entity' docs).
"""
    return body


def export_java_anims(spec, anims):
    cls = java_class(spec)
    out = [f"// GENERATED by pipeline/tools/mob_build.py - Mojang-mapped AnimationDefinition (same template Blockbench uses).",
           "package {PACKAGE}.client.entity;", "", f"public final class {cls}Animations {{"]
    for name, a in anims.items():
        s = f"    public static final AnimationDefinition {name.upper()} = AnimationDefinition.Builder.withLength({F(a['length'])})"
        if a["loop"]:
            s += ".looping()"
        for b, chans in a["bones"].items():
            for ch, frames in chans.items():
                tgt = "ROTATION" if ch == "rotation" else "POSITION"
                fn = "degreeVec" if ch == "rotation" else "posVec"
                kfs = ",\n                ".join(
                    f"new Keyframe({F(t)}, KeyframeAnimations.{fn}({F(v[0])}, {F(v[1])}, {F(v[2])}), AnimationChannel.Interpolations.LINEAR)"
                    for t, v in sorted(frames.items(), key=lambda kv: float(kv[0])))
                s += f"\n            .addAnimation(\"{b}\", new AnimationChannel(AnimationChannel.Targets.{tgt},\n                {kfs}))"
        s += "\n            .build();"
        out.append(s)
    out.append(f"    private {cls}Animations() {{}}\n}}")
    return "\n".join(out) + "\n"


def export_bbmodel(spec, bones, tw, th, tex, anims):
    buf = io.BytesIO()
    tex.save(buf, "PNG")
    tex_uuid = str(uuidlib.uuid5(uuidlib.NAMESPACE_URL, f"tex/{spec['id']}"))
    elements = []
    for b in bones:
        for c in b.cubes:
            faces = {}
            for f, (u, v, w, h) in c.uv_rects().items():
                faces[f] = {"uv": [u, v, u + w, v + h], "texture": 0}
            elements.append({
                "name": c.name, "box_uv": True, "rescale": False, "locked": False, "render_order": "default",
                "allow_mirror_modeling": True, "from": c.frm, "to": c.to, "autouv": 0, "color": 0,
                "origin": b.pivot, "uv_offset": c.uv, "mirror_uv": c.mirror, "inflate": c.inflate,
                "faces": faces, "type": "cube", "uuid": c.uuid,
            })

    groups = [{"name": b.name, "origin": b.pivot, "rotation": b.rotation, "color": 0, "uuid": b.uuid,
               "export": True, "mirror_uv": False, "locked": False, "visibility": True, "autouv": 0}
              for b in bones]

    def outl(b):  # Blockbench 5.0 layout: group definitions in groups[], outliner holds references
        return {"uuid": b.uuid, "isOpen": True,
                "children": [c.uuid for c in b.cubes] + [outl(ch) for ch in b.children]}

    by = {b.name: b for b in bones}
    bb_anims = []
    for name, a in anims.items():
        animators = {}
        for bn, chans in a["bones"].items():
            kfs = []
            for ch, frames in chans.items():
                for t, vec in frames.items():
                    # bbmodel 5.0 stores X/Y rotation and X position with the opposite sign to Bedrock/Java
                    bx = -vec[0]
                    by_ = -vec[1] if ch == "rotation" else vec[1]
                    kfs.append({"channel": ch, "data_points": [{"x": bx, "y": by_, "z": vec[2]}],
                                "uuid": str(uuidlib.uuid5(uuidlib.NAMESPACE_URL, f"kf/{name}/{bn}/{ch}/{t}")),
                                "time": float(t), "color": -1, "interpolation": "linear"})
            animators[by[bn].uuid] = {"name": bn, "type": "bone", "keyframes": kfs}
        bb_anims.append({"uuid": str(uuidlib.uuid5(uuidlib.NAMESPACE_URL, f"anim/{name}")),
                         "name": f"animation.{spec['id']}.{name}", "loop": "loop" if a["loop"] else "once",
                         "override": False, "length": a["length"], "snapping": 20, "selected": False,
                         "anim_time_update": "", "blend_weight": "", "start_delay": "", "loop_delay": "",
                         "animators": animators})
    return {
        "meta": {"format_version": "5.0", "model_format": "modded_entity", "box_uv": True},
        "name": spec["id"], "model_identifier": spec["id"], "modded_entity_entity_class": "",
        "modded_entity_version": "1.17", "modded_entity_flip_y": True,
        "visible_box": [1, 1, 0], "variable_placeholders": "", "variable_placeholder_buttons": [],
        "timeline_setups": [], "unhandled_root_fields": {},
        "resolution": {"width": tw, "height": th},
        "elements": elements,
        "groups": groups,
        "outliner": [outl(b) for b in bones if not b.parent],
        "textures": [{"path": "", "name": f"{spec['id']}.png", "folder": "", "namespace": "", "id": "0",
                      "width": tw, "height": th, "uv_width": tw, "uv_height": th, "particle": False,
                      "use_as_default": False, "layers_enabled": False, "sync_to_project": "", "render_mode": "default",
                      "render_sides": "auto", "frame_time": 1, "frame_order_type": "loop", "frame_order": "",
                      "frame_interpolate": False, "visible": True, "internal": True, "saved": False,
                      "uuid": tex_uuid, "source": "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode()}],
        "animations": bb_anims,
    }


# ---------------------------------------------------------------- render
def rot_matrix(rx, ry, rz):
    """Blockbench-style group rotation (degrees), applied Z then Y then X."""
    ax, ay, az = (math.radians(v) for v in (rx, ry, rz))
    cx, sx, cy, sy, cz, sz = math.cos(ax), math.sin(ax), math.cos(ay), math.sin(ay), math.cos(az), math.sin(az)
    Rx = [[1, 0, 0], [0, cx, -sx], [0, sx, cx]]
    Ry = [[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]
    Rz = [[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]
    return mm(Rx, mm(Ry, Rz))


def mm(A, B):
    return [[sum(A[i][k] * B[k][j] for k in range(3)) for j in range(3)] for i in range(3)]


def mv(A, v):
    return [sum(A[i][k] * v[k] for k in range(3)) for i in range(3)]


def sample(frames, t):
    ks = sorted((float(k), v) for k, v in frames.items())
    if not ks:
        return [0, 0, 0]
    if t <= ks[0][0]:
        return ks[0][1]
    for (t0, v0), (t1, v1) in zip(ks, ks[1:]):
        if t0 <= t <= t1:
            f = 0 if t1 == t0 else (t - t0) / (t1 - t0)
            return [v0[i] + (v1[i] - v0[i]) * f for i in range(3)]
    return ks[-1][1]


def bone_transforms(bones, by, anim=None, t=0.0):
    """world transform per bone as (R, T): p_world = R p + T."""
    out = {}

    def solve(b):
        if b.name in out:
            return out[b.name]
        rot = b.rotation[:]
        pos = [0, 0, 0]
        if anim and b.name in anim["bones"]:
            ch = anim["bones"][b.name]
            if "rotation" in ch:
                ar = sample(ch["rotation"], t)
                rot = [rot[0] - ar[0], rot[1] - ar[1], rot[2] + ar[2]]  # animation -> Blockbench group convention
            if "position" in ch:
                ap = sample(ch["position"], t)
                pos = [-ap[0], ap[1], ap[2]]
        R = rot_matrix(*rot)
        local_T = [b.pivot[i] - mv(R, b.pivot)[i] + pos[i] for i in range(3)]
        if b.parent:
            PR, PT = solve(by[b.parent])
            Rw = mm(PR, R)
            Tw = [mv(PR, local_T)[i] + PT[i] for i in range(3)]
        else:
            Rw, Tw = R, local_T
        out[b.name] = (Rw, Tw)
        return out[b.name]

    for b in bones:
        solve(b)
    return out


def face_corners(c):
    x0, y0, z0 = c.frm
    x1, y1, z1 = c.to
    return {  # (top-left, top-right, bottom-left) of the texture rect, in model space
        "north": ((x1, y1, z0), (x0, y1, z0), (x1, y0, z0)),
        "south": ((x0, y1, z1), (x1, y1, z1), (x0, y0, z1)),
        "east": ((x1, y1, z1), (x1, y1, z0), (x1, y0, z1)),
        "west": ((x0, y1, z0), (x0, y1, z1), (x0, y0, z0)),
        "up": ((x1, y1, z1), (x0, y1, z1), (x1, y1, z0)),
        "down": ((x1, y0, z0), (x0, y0, z0), (x1, y0, z1)),
    }


def render(bones, by, tex, yaw=-35.0, pitch=25.0, scale=8, size=(360, 420), anim=None, t=0.0, bg=(46, 48, 56)):
    """Orthographic textured render with painter's sort. yaw 0 = looking at the mob's front."""
    tfm = bone_transforms(bones, by, anim, t)
    cyw, syw, cp, sp = math.cos(math.radians(yaw)), math.sin(math.radians(yaw)), math.cos(math.radians(pitch)), math.sin(math.radians(pitch))
    # camera basis: start looking along +Z (from the north, at the mob's face), then yaw/pitch
    fwd = [syw * cp, -sp, cyw * cp]
    up = [syw * sp, cp, cyw * sp]
    right = [fwd[1] * up[2] - fwd[2] * up[1], fwd[2] * up[0] - fwd[0] * up[2], fwd[0] * up[1] - fwd[1] * up[0]]
    W, H = size
    polys = []
    for b in bones:
        R, T = tfm[b.name]
        for c in b.cubes:
            rects = c.uv_rects()
            for face, (a, bb, cc) in face_corners(c).items():
                pts = [[mv(R, p)[i] + T[i] for i in range(3)] for p in (a, bb, cc)]
                e1 = [pts[1][i] - pts[0][i] for i in range(3)]
                e2 = [pts[2][i] - pts[0][i] for i in range(3)]
                n = [e1[1] * e2[2] - e1[2] * e2[1], e1[2] * e2[0] - e1[0] * e2[2], e1[0] * e2[1] - e1[1] * e2[0]]
                n = [-v for v in n]  # (tl,tr,bl) winding gives the inward normal; flip to outward
                facing = -sum(n[i] * fwd[i] for i in range(3))
                if facing <= 1e-6:
                    continue
                p3 = [pts[1][i] + pts[2][i] - pts[0][i] for i in range(3)]
                depth = sum(sum(p[i] for p in pts + [p3]) / 4 * fwd[i] for i in range(3))
                scr = [(W / 2 + scale * sum(p[i] * right[i] for i in range(3)),
                        H - 40 - scale * sum(p[i] * up[i] for i in range(3))) for p in pts]
                nl = math.sqrt(sum(v * v for v in n)) or 1
                light = 0.62 + 0.38 * max(0.0, (0.35 * n[0] + 0.85 * n[1] - 0.4 * n[2]) / nl)
                polys.append((depth, scr, rects[face], light))
    canvas = Image.new("RGBA", (W, H), bg + (255,))
    for depth, scr, (u, v, w, h), light in sorted(polys, key=lambda p: -p[0]):
        if w <= 0 or h <= 0:
            continue
        face_img = tex.crop((u, v, u + w, v + h)).convert("RGBA")
        if light < 0.999:
            r_, g_, b_, a_ = face_img.split()
            r_, g_, b_ = (ch.point(lambda x, L=light: int(x * L)) for ch in (r_, g_, b_))
            face_img = Image.merge("RGBA", (r_, g_, b_, a_))
        (x0, y0), (x1, y1), (x2, y2) = scr
        ax, ay, bx, by_ = (x1 - x0) / w, (y1 - y0) / w, (x2 - x0) / h, (y2 - y0) / h
        det = ax * by_ - bx * ay
        if abs(det) < 1e-9:
            continue
        ia, ib, id_, ie = by_ / det, -bx / det, -ay / det, ax / det
        coeffs = (ia, ib, -(ia * x0 + ib * y0), id_, ie, -(id_ * x0 + ie * y0))
        layer = face_img.transform((W, H), Image.AFFINE, coeffs, resample=Image.NEAREST)
        mask = Image.new("L", (W, H), 0)
        x3, y3 = x1 + x2 - x0, y1 + y2 - y0
        ImageDraw.Draw(mask).polygon([(x0, y0), (x1, y1), (x3, y3), (x2, y2)], fill=255)
        alpha = Image.composite(layer.getchannel("A"), Image.new("L", (W, H), 0), mask)
        layer.putalpha(alpha)
        canvas.alpha_composite(layer)
    return canvas


def label(im, text):
    d = ImageDraw.Draw(im)
    d.text((6, 6), text, fill=(235, 235, 235, 255))
    return im


# ------------------------------------------------------------------ main
def main(argv=None):
    ap = argparse.ArgumentParser(description="Build a mob (geo.json, animation.json, texture, bbmodel, Java, previews) from a YAML spec")
    ap.add_argument("spec")
    ap.add_argument("--out", required=True)
    ap.add_argument("--no-preview", action="store_true")
    a = ap.parse_args(argv)

    spec = load_yaml(a.spec)
    if "model" not in spec:
        sys.exit("spec has no model: section (see pipeline/specs/templates/mob.yaml)")
    bones, by, tw, th = load_model(spec)
    tex = paint_texture(spec, bones, tw, th)
    anims = gen_animations(spec, bones)
    sid = spec["id"]
    os.makedirs(os.path.join(a.out, "java"), exist_ok=True)
    os.makedirs(os.path.join(a.out, "preview"), exist_ok=True)

    tex.save(os.path.join(a.out, f"{sid}.png"))
    with open(os.path.join(a.out, f"{sid}.geo.json"), "w", encoding="utf-8") as f:
        json.dump(export_geo(spec, bones, tw, th), f, indent=1)
    with open(os.path.join(a.out, f"{sid}.animation.json"), "w", encoding="utf-8") as f:
        json.dump(export_anim_json(spec, anims), f, indent=1)
    with open(os.path.join(a.out, f"{sid}.bbmodel"), "w", encoding="utf-8") as f:
        json.dump(export_bbmodel(spec, bones, tw, th, tex, anims), f)
    cls = java_class(spec)
    with open(os.path.join(a.out, "java", f"{cls}Model.java"), "w", encoding="utf-8") as f:
        f.write(export_java_model(spec, bones, by, tw, th))
    with open(os.path.join(a.out, "java", f"{cls}Animations.java"), "w", encoding="utf-8") as f:
        f.write(export_java_anims(spec, anims))

    n_cubes = sum(len(b.cubes) for b in bones)
    print(f"{sid}: {len(bones)} bones, {n_cubes} cubes, texture {tw}x{th}, animations {list(anims)}")
    if not a.no_preview:
        views = [("front-right", -35, 20), ("front", 0, 8), ("right side", -90, 8), ("back-left", 145, 20)]
        tiles = [label(render(bones, by, tex, yaw=y, pitch=p), n) for n, y, p in views]
        sheet = Image.new("RGBA", (sum(t.width for t in tiles), tiles[0].height))
        x = 0
        for t_ in tiles:
            sheet.paste(t_, (x, 0)); x += t_.width
        sheet.save(os.path.join(a.out, "preview", f"{sid}_views.png"))
        tex.resize((tw * 8, th * 8), Image.NEAREST).save(os.path.join(a.out, "preview", f"{sid}_texture8x.png"))
        for name, an in anims.items():
            frames = [label(render(bones, by, tex, yaw=-60, pitch=12, anim=an, t=an["length"] * i / 5, size=(300, 380), scale=7),
                            f"{name} t={an['length'] * i / 5:.2f}s") for i in range(6)]
            strip = Image.new("RGBA", (300 * 6, 380))
            for i, fr in enumerate(frames):
                strip.paste(fr, (300 * i, 0))
            strip.save(os.path.join(a.out, "preview", f"{sid}_{name}.png"))
        print(f"previews -> {os.path.join(a.out, 'preview')}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
