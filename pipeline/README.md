# Content pipeline (unzip this folder into the mod repo)

This is the art-and-spec pipeline for the Fabric 26.3 mod: YAML specs, Gemini image prompts, and scripts that turn those images into game files. Cursor (Grok 4.7 / Composer 2.5) runs the scripts. Grant prompts, approves, and play-tests. Nobody paints, cleans up pixels, or models by hand.

Full detail is in `PIPELINE.md`. Day-to-day prompts are in `PROMPTS_IMAGE_AI.md` and `PROMPTS_CURSOR.md`. Vanilla numbers are in `BALANCE.md`.

## Where the files go

Unzip this archive at the **mod project root** so it lands as `pipeline/`:

```
<mod-repo>/
  pipeline/                 this folder (PIPELINE.md, tools/, specs/, palettes/, ...)
  content/specs/            one YAML per weapon, armor set, item or mob (you create this)
  art/<id>/gen/             raw Gemini images (you create this as you go)
  build-art/<id>/           script output (rebuildable; created by the tools)
  src/                      the Fabric sources the scripts install into
```

Copy the Cursor rule into the project:

```
copy pipeline\cursor\content.mdc .cursor\rules\content.mdc
```

From the **first zip** (the project briefing pack), put these at the project root, not inside `pipeline/`:

- `AGENT_BRIEFING.md`
- `.cursorignore`
- `.cursorindexingignore`
- `docs/API_NOTES.md`

Add these lines to `.cursorignore` if they are not already there, so Cursor does not index source art or sample binaries:

```
art/
build-art/**/*.png
**/*.mp4
**/*.mov
**/*.webm
**/*.bbmodel
pipeline/samples/
```

`pipeline/samples/` is only example output from the Void set. You can leave it in the repo for reference, but it does not need to be in Cursor's context.

## Once, on the PC that runs the tools

```
py -m pip install pillow pyyaml
```

Python 3.9 or newer. No GPU is required.

## Armor item icons (vanilla-base method — required)

For **armor piece item icons** (helmet, chestplate, leggings, boots) and the **Void Shard**, start from the matching vanilla `textures/item/*.png` in the **Loom-cached client jar**. `vanilla_icon_remap.py` extracts them at runtime into `build-art/vanilla_bases/` (gitignored). Do not commit vanilla pixels. Keep the vanilla silhouette and pixel layout: same opaque pixels, no pixels outside the shape.

1. Run `.\gradlew.bat compileJava` once if the Loom client jar is not cached yet.
2. Edit or add a recipe in `pipeline/recipes/icons/<id>.yaml`: `vanilla` (jar item name), `palette: pipeline/palettes/voidsteel.gpl`, `remap_subset` (purple/black body colours only — no brown/gold/teal in the lum remap), and a short `details` list (cyan/magenta accent pixels only).
3. Run `py pipeline/tools/vanilla_icon_remap.py pipeline/recipes/icons/<id>.yaml` → `build-art/vanilla_icons/<id>.png`.
4. Run the critic with the extracted vanilla file:  
   `py pipeline/tools/texture_critic.py build-art/vanilla_icons/<id>.png --kind armor_icon --vanilla-base build-art/vanilla_bases/<vanilla>.png --out build-art/vanilla_icons/critic/<id> --id <id>`  
   The critic **rejects** any icon whose opaque mask differs from the vanilla base (compare at 16× and 8× on the contact sheet).
5. Copy the approved PNG into `src/main/resources/assets/<modid>/textures/item/`.
6. Commit a two-column contact sheet under `art/` (current on main | new):  
   `py pipeline/tools/icon_vanilla_contact_sheet.py --rows Title:old.png:new.png -o art/<sheet>.png`

AI concept → pixelize is still valid for swords, ingots, cores, and mob art; armor **item** icons and Void Shard use the vanilla-base path above instead.

## Day-to-day (AI concept path)

Other **item and weapon** icons use the Void Sword pipeline:

1. **AI concepts:** Grant pastes that item's prompt from `content/specs/...` (`concept_prompt:`) or `pipeline/PROMPTS_IMAGE_AI.md` into Gemini (or another image model) and saves **at least 2–4** images to `art/<id>/gen/` (armor worn layers: `art/<id>/gen/<piece>/`). Never install from a single `concept.jpg` placeholder alone.
2. **Pixelize + critic:** Composer runs  
   `py pipeline\tools\make_assets.py content\specs\<kind>\<id>.yaml --modid <modid> --palette pipeline\palettes\voidsteel.gpl --expect "#10D4C6"`  
   That runs `pixelize.py` (several variants per concept) then `texture_critic.py`, and writes `build-art/<id>/critic/contact_sheet.png` and `review.md`.
3. A Cursor agent reviews those two files only (`PROMPTS_CURSOR.md` §11) and writes `art/<id>/review_decision.md`.
4. Grant approves the pick (or asks for a different number, or a new batch of images).
5. Composer re-runs the same command with `--install --pick N`. That copies the approved files into `src/main/resources/assets/<modid>/...`.
6. Grok plans the Java, Composer codes it, Grant play-tests.

Armor **worn** `humanoid` / `humanoid_leggings` layers skip the icon contact sheet; `armor_texture.py` paints them from the spec `style:` when you run `make_assets.py` on the armor set. Mob models use `mob_build.py` the same way.

`pipeline/tools/generate_item_concepts.py` is **dev-only** (flat shape placeholders). `make_assets.py` **refuses `--install`** when `gen/` only has a lone `concept.jpg`, and exits unless you pass `--allow-shape-fallback` (still no install). Do not ship textures built that way.
