# Prompts for Cursor (Grok 4.7 plans, Composer 2.5 codes)

## What to send, and what not to send
**Send:** the spec path (`@content/specs/.../<id>.yaml`), the brief (`@docs/plans/<id>.brief.txt` from `check_specs.py --brief`), the plan path, and the exact files to touch.
**Art is a Cursor job too.** Composer runs the art scripts (§7-§10) and reads only their text reports. For a texture pick, a Cursor agent opens the review packet only (§11): one contact sheet plus `review.md`. Grant never cleans up, paints or models. His only jobs are writing or pasting prompts, approving the final pick, and play-testing.
**Don't send:**
- concept images, Blockbench screenshots, or the `.bbmodel`
- videos or video frames, raw Gemini images, or the individual critic candidates (use the contact sheet)
- long descriptions of how a thing looks or moves
- whole folders (`@src`), full Gradle logs, or the wiki

Cursor doesn't need art to write Java. The spec has every number and the brief has every Java argument. Images cost about 1,000+ tokens each **[UNVERIFIED for Grok 4.7 / Composer 2.5]** and invite guessing.
**The one exception:** a client gametest screenshot that shows a rendering bug, sent with one line saying what's wrong.

Model and effort:

| Task | Model | Effort |
|---|---|---|
| Plan a weapon, item or armor set (after the first of its kind) | Grok 4.7 | low |
| Plan the first armor set, the first mob, or any mob with special AI | Grok 4.7 | high |
| Every coding task | Composer 2.5 | default; Fast mode off |

Thinking levels depend on your plan, so check `AGENT_BRIEFING.md` §0.2 **[UNVERIFIED]**.

Before you start, copy `pipeline/cursor/content.mdc` to `.cursor/rules/content.mdc`. It only loads when content files are touched, so it doesn't cost tokens on other chats.

---

## 1. Planner prompt (Grok 4.7, new chat)
```
Plan implementing spec @content/specs/{kind}/{id}.yaml for Minecraft 26.3 Fabric.
Brief (exact Java args, tags, lang, tests): @docs/plans/{id}.brief.txt
Rules: @.cursor/rules/minecraft.mdc @.cursor/rules/content.mdc. Check @docs/API_NOTES.md before looking anything up.
Existing helpers to reuse (do not recreate): {ModItems.java, ModItemIds.java, ModToolMaterials.java, ModArmorMaterials.java, ModTags.java, datagen providers — list what exists}.

Write docs/plans/{id}.md containing:
1. Composer tasks (max 4), each with: goal (1 line), EXACT file list (create/edit), and acceptance checks.
2. Any 26.3 API name you are not sure of, marked VERIFY with where to check (genSources class name).
3. Gametests: one test class src/gametest/java/{pkg}/test/{Id}GameTest.java covering every spec `tests:` line.
4. One Gradle command per task (cheapest first: compileJava -> runDatagen -> build -q).
Do not write implementation code. Do not open images, art/, or videos. Keep the plan under 60 lines.
```

## 2. Composer task prompt (Composer 2.5, new chat per task)
```
Task {N} of @docs/plans/{id}.md. Spec: @content/specs/{kind}/{id}.yaml. Brief: @docs/plans/{id}.brief.txt
Touch ONLY these files:
- {path 1}
- {path 2}
Do: {one-line goal copied from the plan}.
Use the exact numbers/args from the brief. Don't change the spec or textures. Don't add dependencies.
Acceptance (run and report each):
- {e.g. .\gradlew.bat runDatagen  -> generated items/{id}.json, models/item/{id}.json, recipe, lang key present}
- {e.g. .\gradlew.bat build -q    -> passes, {Id}GameTest green}
If the build fails twice, or a VERIFY name doesn't exist, stop, write the problem in docs/STATUS.md, and hand back to the planner.
Finish with: files changed, checks run with results, anything VERIFY you confirmed (add it to docs/API_NOTES.md).
```

## 3. Standard file lists by kind
`{pkg}` = your Java package, `{modid}` = your mod id. These assume split sources, with datagen in `src/client`.

**Weapon** (first one; later weapons only touch the files marked *)
- `src/main/java/{pkg}/item/ModToolMaterials.java` (add material)
- `src/main/java/{pkg}/item/ModItemIds.java`* and `ModItems.java`* (register, creative tab)
- `src/main/java/{pkg}/tag/ModTags.java` (`repairs_<mat>`, `incorrect_for_<mat>_tool`)
- `src/client/java/{pkg}/datagen/ModItemTagProvider.java`* · `ModBlockTagProvider.java` · `ModModelProvider.java`* · `ModRecipeProvider.java`* · `ModEnglishLangProvider.java`*
- If the spec has a `special`: `src/main/java/{pkg}/item/{Id}Item.java` (on-hit override, **VERIFY the 26.3 method name** in genSources `Item`)
- `src/gametest/java/{pkg}/test/{Id}GameTest.java`*
- The texture is installed by `make_assets.py --install` (§7): `src/main/resources/assets/{modid}/textures/item/{id}.png`

**Armor set**
- `src/main/java/{pkg}/item/ModArmorMaterials.java` (the `ArmorMaterial` from the brief, the `ResourceKey<EquipmentAsset>`, the repair tag)
- `ModItemIds.java`, `ModItems.java` (4 × `humanoidArmor(...).durability(...)`)
- `src/main/resources/assets/{modid}/equipment/{id}.json` (hand-written, 3 layers)
- Datagen providers: item tags (`head_armor`, `chest_armor`, `leg_armor`, `foot_armor`, repairs), models (FLAT_ITEM × 4), recipes (4 vanilla patterns), lang × 4
- `src/gametest/java/{pkg}/test/{Id}ArmorGameTest.java`; client test in `src/gametest/java/{pkg}/test/client/ContentScreenshotTest.java`

**Item:** `ModItemIds.java`, `ModItems.java`, model, recipe, lang and loot providers, plus the gametest.

**Mob** (split into 4 tasks)
0. Art (§8): write or adjust the spec's `model:` section, run `make_assets.py`, and Grant approves the preview.
1. Common: `src/main/java/{pkg}/entity/{Id}Entity.java` (attributes, goals, `AnimationState`s or GeckoLib controllers, spawn predicate), `ModEntityTypeIds.java`, `ModEntityTypes.java`, `ModSpawns.java` (`BiomeModifications.addSpawn` + spawn placement), spawn egg in `ModItems.java`
2. Client:
   - **GeckoLib route** (default in the examples): `{Id}Renderer` extending GeckoLib 5.5.7 `GeoEntityRenderer` with a `DefaultedEntityGeoModel` (class names VERIFY in the GeckoLib 5 wiki or sources), pointing at the installed `geckolib/models/{id}.geo.json`, `geckolib/animations/{id}.animation.json` and `textures/entity/{id}.png`. Animation names are `animation.{id}.idle|walk|attack`.
   - **Vanilla route:** move `build-art/{id}/java/{Id}Model.java` and `{Id}Animations.java` into `src/client/java/{pkg}/client/entity/`, fix the package and imports, then add `{Id}RenderState.java`, `{Id}Renderer.java`, `ModEntityModelLayers.java`, and register them in the client initializer. Check the VERIFY lines at the bottom of the generated model.
3. Data: entity loot provider (`entities/{id}`), lang (`entity.{modid}.{id}`, spawn egg), spawn egg model
4. Tests: `{Id}GameTest.java` (attributes, loot table exists, spawn predicate rejects y ≥ 0) and the client screenshot test, then `runServer` smoke test

For task 2, `@`-mention the generated `.java` files (vanilla route) or nothing (GeckoLib route: the JSON assets never need reading).

## 4. Change prompt (after you tune a spec)
```
Spec @content/specs/{kind}/{id}.yaml changed. New brief: @docs/plans/{id}.brief.txt
Update only the values that differ, in: {ModToolMaterials.java / ModItems.java / {Id}Entity.java}, and the matching asserts in {Id}GameTest.java.
Run .\gradlew.bat runDatagen and .\gradlew.bat build -q. Report the diffs in one line each.
```

## 5. Rendering bug prompt (the one time an image is OK)
```
@{screenshot.png} {one line: "the sword is held upside down" / "mob texture is stretched on the arms"}.
Files: @src/client/java/{pkg}/client/entity/{Id}Model.java @{texture path}. Texture is {64x64}; LayerDefinition must match.
Find the cause and fix it in the listed files only.
```

## 6. Filled example: void_sword
Planner:
```
Plan implementing spec @content/specs/weapons/void_sword.yaml for Minecraft 26.3 Fabric.
Brief: @docs/plans/void_sword.brief.txt
...(rest of §1 unchanged)
```
The brief it uses (generated by `check_specs.py --modid voidcraft --brief`):
```
REGISTER item voidcraft:void_sword = new Item.Properties().sword(VOIDSTEEL_MATERIAL, 3F, -2.4F)
  (tooltip check: damage 1 + 3.5 + 3 = 7.5; speed 4 + (-2.4) = 1.6)
MATERIAL VOIDSTEEL_MATERIAL = new ToolMaterial(INCORRECT_FOR_VOIDSTEEL_TOOL, 1800, 8.5F, 3.5F, 12, REPAIRS_VOIDSTEEL)
TAGS block voidcraft:incorrect_for_voidsteel_tool = values [#minecraft:incorrect_for_diamond_tool]; item voidcraft:repairs_voidsteel = ['voidcraft:voidsteel_ingot']; item #minecraft:swords += void_sword
MODEL datagen itemModelGenerator.generateFlatItem(item, ModelTemplates.FLAT_HANDHELD_ITEM)
RECIPE shaped [' V ',' V ',' S '] V=voidcraft:voidsteel_ingot S=minecraft:stick
LANG item.voidcraft.void_sword = "Void Sword"
TESTS main-hand attack damage == 7.5 and speed == 1.6 | durability 1800 ... | special: Slowness 25%, 40 ticks
```
Composer task 1:
```
Task 1 of @docs/plans/void_sword.md. Spec: @content/specs/weapons/void_sword.yaml. Brief: @docs/plans/void_sword.brief.txt
Touch ONLY: src/main/java/com/grantklein/voidcraft/item/ModToolMaterials.java, src/main/java/com/grantklein/voidcraft/tag/ModTags.java,
src/main/java/com/grantklein/voidcraft/item/ModItemIds.java, src/main/java/com/grantklein/voidcraft/item/ModItems.java
Do: add VOIDSTEEL_MATERIAL and register void_sword with the brief's exact args.
Acceptance: .\gradlew.bat compileJava passes.
```
(The package and mod id are placeholders until you pick them, per briefing §10.)


---

## 7. Composer: run the art for an item, weapon or armor set (no hand edits)
```
Art task for @content/specs/{kind}/{id}.yaml. Raw AI images are in art/{id}/gen/ (armor icons: art/{id}/gen/<piece>/). Do not open the raw images.
Run: py pipeline\tools\make_assets.py content\specs\{kind}\{id}.yaml --modid {modid} --palette {palette.gpl or omit} --expect "{#accent or omit}"
Do not install yet. Then go to §11 and review the packet it printed (contact_sheet.png + review.md).
For armor worn textures (no contact sheet): report the preview path and wait for Grant to approve or request a style: change.
```

## 8. Composer: mob model, texture and animations from the spec (no Blockbench needed)
```
Mob art task for @content/specs/mobs/{id}.yaml.
1. If the spec has no model: section, write one from the lore and this description: "{Grant's one-line look, or Gemini's text from PROMPTS_IMAGE_AI §H2}".
   Rules: copy the format of pipeline/specs/templates/mob.yaml model:. 16 units = 1 block, Y up, feet at y=0, faces -Z, right = +X,
   height = hitbox.height*16, 6-12 boxes, whole-number sizes, bone names head/body/right_arm/left_arm/right_leg/left_leg (+extras).
2. Run: py pipeline\tools\make_assets.py content\specs\mobs\{id}.yaml --modid {modid}
3. Run: py pipeline\tools\check_specs.py content\specs\mobs\{id}.yaml --modid {modid}  (fix any model ERROR by editing the spec, not the outputs)
4. Report the preview paths: build-art/{id}/preview/{id}_views.png and {id}_walk.png / _attack.png. Do not open them yourself.
Change requests from Grant ("arms longer", "more cracks", "slower walk") = edit only the spec's model:/animations: and re-run.
After approval: re-run make_assets.py with --install.
```
Optional check (needs bun): this uses the headless Blockbench MCP server (jasonjgardner/blockbench-mcp-plugin, "blockbench-mcp-headless" v1.10.1). Its `bbmodel_validate` and `bbmodel_validate_animations` tools check the generated `.bbmodel` without the Blockbench app. On Dec 1 2026 the Hollow Stalker passed both, with 0 errors. There was 1 warning, that the head overlaps the body, which is intended. Its Bedrock and Java exports also matched ours exactly. Run once per mob:
```
git clone --depth 1 https://github.com/jasonjgardner/blockbench-mcp-plugin tools-ext\bbmcp && cd tools-ext\bbmcp && bun install
bun run headless/call.ts --root ..\..\build-art\{id} bbmodel_validate "{\"file\":\"{id}.bbmodel\"}"
bun run headless/call.ts --root ..\..\build-art\{id} bbmodel_validate_animations "{\"file\":\"{id}.bbmodel\"}"
```
On the box it was tested through the `npx` copy, not this clone-and-`bun install` route, so treat the exact Windows commands as [UNVERIFIED]. Add `tools-ext/` to `.gitignore`, because the plugin is GPL-3 and should stay out of the mod repo.

## 9. Composer: custom animation from a short text spec
```
Add animation "{name}" to @content/specs/mobs/{id}.yaml animations: using explicit keys (degrees, Bedrock/GeckoLib sign: -X swings a limb forward/up).
Description: "{e.g. roar: 1.2 s, once; head tilts up 30 at 0.3 s, both arms spread out 60 on Z at 0.4 s, back to rest by 1.2 s}".
Format:  - {name: roar, length: 1.2, loop: false, keys: {head: {rotation: {"0.0": [0,0,0], "0.3": [-30,0,0], "1.2": [0,0,0]}}, right_arm: {rotation: {...}}}}
Then run make_assets.py (no --install) and report build-art/{id}/preview/{id}_{name}.png. The same keys are written to animation.json (GeckoLib) and {Id}Animations.java (vanilla).
```

## 10. Composer: icon for anything (spawn egg, extra item) when the spec has no `gen/` images yet
```
Write 1 image prompt for {spawn egg of {id} / {item}} using pipeline/PROMPTS_IMAGE_AI.md §0 + §A + §I with the spec's palette. Output only the prompt.
```
Grant pastes it into Gemini, saves 4 images to `art/{id}/gen/...`, and runs §7.

## 11. Texture review by Cursor (one image, then Grant approves)
This replaces a Gemini API vision score. The script already ranked the candidates locally. The agent looks at **one** contact sheet, not every candidate, so the token cost stays low.

**Model (pick one; both are [UNVERIFIED] for image input in Cursor as of Dec 1 2026):**
- Prefer **Grok 4.7, low thinking**, if this chat can open an image. The task is a short pick, not a coding job.
- If Grok 4.7 cannot take an image here, use **Composer 2.5** instead, again only if it accepts image input.
- If neither can open the contact sheet, stop and ask Grant to pick from the sheet himself. Do not invent a pick from `review.md` scores alone (several can tie at 100).

```
Texture review for @content/specs/{kind}/{id}.yaml.
Open ONLY these two files, nothing else in build-art/ or art/{id}/gen/:
- @build-art/{id}/critic/contact_sheet.png
- @build-art/{id}/critic/review.md
Do not open the individual candidate PNGs or the raw Gemini images.

Using the numbered 8x sheet and the auto-scores in review.md, judge the visual checklist:
- silhouette reads at 16px (would still be recognisable in a hotbar)
- palette matches the spec / locked palette
- no stray pixels, holes, or noisy speckles
- outline is consistent (dark, closed, not doubled or missing)
- matches the concept (same object, same materials, same pose)

Write art/{id}/review_decision.md with one of:
  pick: N
  why: {one line}
  checklist: {pass/fail for each of the five points}
or
  reject: all
  fixes: {specific additions for the next Gemini prompt}

Do not install yet. Tell Grant the pick (or the reject + fixes) in one short paragraph and wait for "approve".
```
After Grant says "approve" (or "use #3" instead):
```
Re-run: py pipeline\tools\make_assets.py content\specs\{kind}\{id}.yaml --modid {modid} --palette {palette.gpl or omit} --expect "{#accent or omit}" --install --pick {N}
Then: py pipeline\tools\check_specs.py content\specs\{kind}\{id}.yaml --modid {modid}
Report the "icon ok / layer ok" lines only. If you wrote a reject, do not install; Grant will generate 4 new images.
```
