# Content pipeline: AI art -> Minecraft weapons, armor, items and mobs (fully automated art)

For Grant's Fabric mod (Minecraft Java **26.3**, Java 25). Version 2, Dec 1 2026.
This version replaces every hand step (clean-up, painting, Blockbench modelling) with scripts that Cursor runs.

## Grant's only jobs
1. **Prompt:** paste a prompt from `PROMPTS_IMAGE_AI.md` into Gemini and save the 4 images to `art/<id>/gen/`. Or just describe the idea in one line and let Gemini or Composer write the spec.
2. **Approve:** Cursor reviews the contact sheet and writes a pick to `art/<id>/review_decision.md` (or a reject with prompt fixes). Grant says "approve", or asks for a change in plain words ("use #3", "arms longer", "more teal").
3. **Play-test:** run `runClient`, try it out, and say what feels off ("too strong", "too slow").

Grant never paints, cleans up pixels, models, or opens Blockbench. If something looks bad, the fix is a new prompt or a spec change, never a hand edit.

## The three rules
1. **One spec file per thing is the truth.** It holds:
   - the numbers
   - the art style (`style:` for armor)
   - the mob's model (`model:`)
   - the animations (`animations:`)

   Every art file and every Java value is generated from it. To change anything, you change the spec and re-run.
2. **AI makes pictures, scripts make game files.** Image AI can't make exact 16x16 sprites or UV layouts, so the scripts do that part:
   - they pixelize icons and rank several candidates
   - they paint armor layers procedurally
   - they build mobs (model, texture and animations) from a short box list in the spec

   Video is optional, and the pipeline works without it.
3. **Cursor gets text, and for icons one contact sheet.** Composer runs the scripts and reads their text reports. For a texture pick it opens only `contact_sheet.png` plus `review.md` (PROMPTS_CURSOR.md §11), not every candidate. Grant approves the final pick, and looks at mob and armor previews when he wants a change.

## Diagram

```mermaid
flowchart LR
  A["1 SPEC<br/>Gemini writes YAML<br/>(Grant: idea + approve)"] --> B["check_specs.py<br/>balance + fields"]
  B --> C["2 IMAGES<br/>Gemini, 4 per prompt<br/>(Grant: paste prompt)"]
  C --> D["3 ART BUILD (Composer runs make_assets.py)<br/>icons: pixelize variants -> texture_critic packet<br/>armor: armor_texture paints 64x32<br/>mobs: mob_build -> geo/anim JSON, texture, Java, previews"]
  D --> R{"Cursor reviews<br/>contact_sheet.png + review.md<br/>writes art/id/review_decision.md"}
  R -- "reject / change" --> X["edit prompt or spec<br/>(Composer/Gemini)"] --> C
  R -- "picks #N" --> P{"Grant approves the pick"}
  P -- "change" --> X
  P -- "approve" --> E["install into src/<br/>make_assets --install --pick N"]
  E --> F["4 CODE<br/>Grok 4.7 plan -> Composer 2.5<br/>spec + brief + paths"]
  F --> G["5 VERIFY<br/>build + gametests + screenshots"]
  G --> H["6 PLAY-TEST (Grant)"]
  H -- "numbers off" --> A
  H -- "looks off" --> X
```

Plain-text version: `idea -> spec (Gemini) -> check -> 4 Gemini images -> make_assets (pixelize + critic packet / armor_texture / mob_build) -> Cursor reviews contact_sheet + review.md and writes a pick -> Grant approves -> install -> Grok plan -> Composer code -> build + gametests -> Grant plays`.

## Folder layout (in the mod repo)
```
<repo>/
  content/specs/            weapons/, armor/, items/, mobs/  -> one YAML each (Cursor reads these)
  art/<id>/gen/             raw Gemini images (gen/<piece>/ for armor icons, gen/spawn_egg/ for mobs)
  build-art/<id>/           script output: candidates, contact sheets, previews, geo/anim JSON, Java (rebuildable)
  pipeline/                 this folder: tools/, specs/templates/, palettes/, docs
  src/main/resources/assets/<modid>/textures/item/<id>.png                       16x16 icons (installed)
  src/main/resources/assets/<modid>/textures/entity/equipment/<layer>/<id>.png    worn armor (installed)
  src/main/resources/assets/<modid>/textures/entity/<mob>.png                     mob texture (installed)
  src/main/resources/assets/<modid>/geckolib/models|animations/<mob>.*.json       mob model + animations (GeckoLib route)
  docs/plans/<id>.md        Grok's plan
```
`.cursorignore` additions keep the images out of every chat:
```
art/
build-art/**/*.png
**/*.mp4
**/*.mov
**/*.webm
**/*.bbmodel
pipeline/samples/
```

Setup, done once on Grant's PC by Composer: `py -m pip install pillow pyyaml`. Everything runs on Windows with Python 3.9 or newer, and nothing needs a GPU.

---

## Stage 1. Spec (Gemini writes it, Grant approves)
1. Grant gives a one-line idea. Gemini, using `PROMPTS_IMAGE_AI.md` §H, or Composer fills in the template from `pipeline/specs/templates/` and saves it to `content/specs/<kind>/<id>.yaml`. The templates are `weapon.yaml`, `armor_set.yaml`, `item.yaml` and `mob.yaml`.
2. `py pipeline\tools\check_specs.py content\specs\...\<id>.yaml --modid <modid>` checks:
   - DPS, armor totals and durability against `BALANCE.md`
   - for mobs, that the `model:` section is valid (parents exist, box sizes are whole numbers, materials are in the palette, and the height matches the hitbox)

   An **ERROR** means the spec is wrong and has to be fixed. A **WARN** means review it.
3. Mob specs also get a `model:` section (boxes and colours) and armor specs a `style:` section (colours and pattern). Gemini writes these from the picked concept image (§H2), or Composer writes them from the lore (`PROMPTS_CURSOR.md` §8).

**Done when:** the checker says OK and Grant has said yes to the numbers.

## Stage 2. Images (Gemini, Grant pastes the prompt)
- **Icons** (weapons, items, armor-piece icons, spawn eggs): use the native-grid prompt, `PROMPTS_IMAGE_AI.md` §A. Make 4 images and save them all.
- **Armor:** one look sheet (§C) to choose colours. The worn textures are **not** drawn by AI.
- **Mobs:** one turnaround (§E), used as the reference for `model:`. The texture and model are **not** drawn by AI.

## Stage 3. Art build (Composer runs one command, Cursor reviews, Grant approves)
```powershell
py pipeline\tools\make_assets.py content\specs\weapons\void_sword.yaml --modid <modid> --palette pipeline\palettes\voidsteel.gpl --expect "#10D4C6"
```
What it does for each kind:

| Kind | Steps (all automatic) | Who reviews |
|---|---|---|
| weapon / item / armor icon / spawn egg | Every image goes through `pixelize.py` with 5-7 settings: normal, `--dilate` for thin glow lines, average, palette-locked, and `--grid auto`. That gives auto-clean, an auto outline, binary alpha and a fixed palette. Then `texture_critic.py` scores every candidate against a checklist (size, alpha, fill, colour count, lone pixels, noise, outline, contrast, sword diagonal, expected accent colour) and ranks them | Cursor opens `contact_sheet.png` + `review.md` only (§11), writes `art/<id>/review_decision.md`; Grant approves |
| armor set (worn) | `armor_texture.py` paints `humanoid` and `humanoid_leggings` (64x32) from `style:` using vanilla HumanoidModel UVs, then renders them on a mannequin | Cursor reports the path; Grant approves or asks for a style change |
| mob | `mob_build.py` takes `model:` + `animations:` and produces: GeckoLib `geo.json` + `animation.json`, a box-UV texture packed and painted automatically, vanilla 26.3 Java (`createBodyLayer` + `AnimationDefinition`), a `.bbmodel`, and textured preview renders (4 views + 6-frame strips per animation) | Cursor reports the paths; Grant approves or asks for a model change |

- `texture_critic.py` writes a review packet (`contact_sheet.png` + `review.md`). A Cursor agent then does the visual review (PROMPTS_CURSOR.md §11) and writes `art/<id>/review_decision.md`. If it rejects, or the auto-score is **NO PASS** and the agent agrees, Grant makes 4 new images from the prompt fixes.
- After Grant approves the pick, Composer runs `make_assets.py --install --pick N`, which copies the files into `src/`.

### The Blockbench question: can Cursor just drive Blockbench?
Yes, but it doesn't need to. Here's how the options compare (researched Dec 1 2026):

| Route | How it works | Token cost / reliability | Verdict |
|---|---|---|---|
| **Spec -> `mob_build.py` (recommended)** | Composer writes or edits about 40 lines of YAML (bones, boxes, colours, animation presets). The script writes every file | Lowest. Composer never reads or writes big JSON. Output is checked: the headless Blockbench MCP validator passed it (0 errors), and its Bedrock export matched ours value for value | **Use this** |
| Headless Blockbench MCP (`jasonjgardner/blockbench-mcp-plugin`, GPL-3, v1.10.1 "blockbench-mcp-headless", runs with `npx`/`bun`, no Blockbench app) | Edits and validates `.bbmodel` files directly. Exports Bedrock geo/animations and old-style Java. Its renders need WebGPU (a GPU) | Good as a **checker** (§8 in PROMPTS_CURSOR). Building through it costs many tool calls | Optional validator |
| Live-editor MCPs (sosadly/blockbench-mcp, MIT, 86 tools; RenasDemirbas/BlockBenchMCP; ItsAshn/blockbench-mcp-plus) | Blockbench runs on the PC, and Cursor moves cubes and paints through the plugin | Highest token use (every cube is a tool call, screenshots), needs the app open, and results vary **[UNVERIFIED in this pipeline]** | Only for a showcase mob that needs curves or fine shaping |
| Blockbench's own "Export Java Entity" | Pre-26 template (`EntityModel<T extends Entity>`, `ResourceLocation`) | Needs a rewrite | Replaced by `mob_build.py`'s 26.3 Java |

The `.bbmodel` that `mob_build.py` writes opens in Blockbench 5.x (format 5.0, groups and outliner). It's there in case someone *wants* to look at it, and nobody has to.

### GeckoLib or vanilla animations?
`mob_build.py` writes both, so the choice is just a line in the spec (`assets.animation_system`).

| | GeckoLib 5.5.7 (Fabric 26.3, MIT, Maven `com.geckolib:geckolib-fabric-26.3:5.5.7` at `https://dl.cloudsmith.io/public/geckolib3/geckolib/maven/`, confirmed it resolves) | Vanilla `AnimationDefinition` |
|---|---|---|
| Files | `geo.json` + `animation.json`, validated by the Blockbench MCP | `{Id}Model.java` + `{Id}Animations.java` |
| Extra for players | GeckoLib must be installed | Nothing |
| Cursor work | Small renderer glue. It never reads the JSON | Move the 2 files, add RenderState and Renderer. The generated Java has VERIFY notes (`KeyframeAnimation.applyWalk` and the `bake` signature), **[UNVERIFIED until the first compile]** |
| Use when | You want the safest automated route, or more than 6 animations | You want no dependency |

Build note: the GeckoLib wiki says to use `modImplementation`, but on 26.x Loom you should use plain `implementation` **[UNVERIFIED until a first build passes]**.

### Animations
These are written in the spec, with no video and no keyframing by hand:
```yaml
animations:
  - {name: walk, preset: walk, length: 1.0, loop: true, amp: 0.9}      # legs ±32°*amp, arms opposite, body bob
  - {name: idle, preset: idle, length: 2.0, loop: true}                # head sway, arm drift, breathing tilt
  - {name: attack, preset: attack, length: 0.5, hit_time: 0.2}         # arms wind up then slash down at hit_time
  - {name: roar, length: 1.2, keys: {head: {rotation: {"0.0": [0,0,0], "0.3": [-30,0,0], "1.2": [0,0,0]}}}}
```
- The presets key bones by name: `head`, `body`, `right_arm`, `left_arm`, `right_leg`, `left_leg`.
- `keys:` covers anything custom. Composer writes those from a one-line description (`PROMPTS_CURSOR.md` §9).
- Gemini video is optional. If it's used, Gemini describes the clip as angles in text first.

## Stage 4. Cursor builds the code (Grok 4.7 plans, Composer 2.5 codes)
1. Make the brief: `py pipeline\tools\check_specs.py <spec> --modid <modid> --brief > docs\plans\<id>.brief.txt`. It has the exact Java args, tags, lang, loot, spawn and tests, and for mobs it adds where the generated model and animation files are.
2. Grok 4.7 writes `docs/plans/<id>.md` using the planner prompt (`PROMPTS_CURSOR.md` §1).
3. Composer 2.5 runs each task in a fresh chat using the task prompt (§2). File lists for each kind are in §3.
4. If the build fails twice, Composer hands the work back to Grok.

The first item of each kind sets up the helpers (registration, tags, datagen providers, materials). After that, a new sword is roughly a 5-file task.

## Stage 5. Verify (automatic)
| Check | How |
|---|---|
| Spec fields, balance, texture sizes, alpha, colour count, model sanity | `check_specs.py` |
| Art quality floor | `texture_critic.py` auto-score of 75 or more, then a Cursor visual review of the packet (§11) |
| Model and animation files are valid | Optional `bbmodel_validate` / `bbmodel_validate_animations` (headless Blockbench MCP) |
| Compiles, datagen up to date | `.\gradlew.bat runDatagen`, then `.\gradlew.bat build -q` |
| Stats match the spec, tags, recipe and loot exist | Server gametests (one class per spec) |
| Renders: icon in hand, armor on a stand, mob next to a zombie | Client gametest screenshots (`build/run/clientGameTest/screenshots`). Composer gives Grant the paths |
| Server-safe | `.\gradlew.bat runServer` starts |

## Stage 6. Play-test (Grant)
- Run `.\gradlew.bat runClient`, then `/give @s <modid>:void_sword` and `/summon <modid>:hollow_stalker`. Press F3+B to see hitboxes.
- Fight a zombie and an enderman for comparison.
- Tell Composer what feels off in plain words. Composer changes the spec and re-runs everything (§4 change prompt).

---

## Automated vs Grant
| Step | Grant | Automated (Composer / Gemini / scripts) |
|---|---|---|
| Idea and spec | One-line idea, approve numbers | Gemini YAML, balance checks |
| Images | Paste prompt, save 4 images | Prompt text written by Composer if wanted (§10) |
| 16x16 icons | Approve Cursor's pick (or ask for a different number) | Pixelize variants, auto-clean, outline, palette lock, scoring, review packet, Cursor visual pick (§11), install |
| Armor worn textures | Approve the mannequin preview | `armor_texture.py` paints both 64x32 layers |
| Mob model, texture, animations | Approve the previews ("arms longer") | `model:` written by Composer or Gemini, `mob_build.py` builds everything |
| Java, JSON, datagen, tests | Nothing (optionally skim the diff) | Grok plan, Composer code |
| Feel | Play-test | Gametests, screenshots |

## Quality: honest expectations
- **Procedural textures are simpler than hand-made ones.** Armor and mob textures come from colour ramps, noise, seams, rivets and glow-crack random walks. They read clearly and match vanilla's blocky look, but they won't have hand-placed highlights, faces with character, or deliberate wear. See `samples/armor/voidsteel/preview/voidsteel_worn.png` and `samples/mobs/hollow_stalker/preview/hollow_stalker_views.png`.
  - Accepted fixes: richer `pattern`, `details` (eyes, mouth, rect, pixels), more boxes, a different palette.
  - Not accepted: a hand repaint.
- **AI icons rely on the AI drawing a decent sprite.**
  - The critic filters out bad candidates, but its scoring is a floor, not taste. Several candidates can score 100, so a Cursor agent still does a visual review of the one contact sheet (PROMPTS_CURSOR.md §11). Grant only approves the final pick.
  - Thin details smaller than one 16x16 pixel need `--dilate`, which the critic tries automatically.
  - Gemini drew about 26x26 "pixels" when asked for 16x16. `--grid auto` reads that perfectly at 32x32, but at 16x16 it has to shrink with some loss.
- **Baby armor layer** (`humanoid_baby`, 64x64, added in 26.1): its UV layout is **[UNVERIFIED]**, so `armor_texture.py` doesn't paint it. minecraft.wiki says that if a layer is left out of the equipment JSON, that piece simply doesn't render, so baby zombies would show no Voidsteel armor. To add it later, Composer can read the baby humanoid model's `createBodyLayer` in genSources and add the UVs to `armor_texture.py`.
- **Mob-spec conventions verified against Blockbench's source** (`bedrock.js`, `modded_entity.ts`, Nov 30 2026):
  - Bedrock mirrors X.
  - Java flips Y and adds 24 at the root.
  - Animation X/Y rotation sign is the same in Bedrock and Java exports and flipped inside `.bbmodel` 5.0.
  - The Java numbers for the Hollow Stalker matched the headless MCP's own Java export exactly.
  - The orientation of the down-face texture is **[UNVERIFIED]**.

## Asset specs (sizes and naming)
| Asset | Canvas | Where | Made by |
|---|---|---|---|
| Item or weapon icon | **16x16** RGBA, alpha 0/255 | `textures/item/<id>.png` | pixelize + critic. Weapons use `item/handheld` (`FLAT_HANDHELD_ITEM`) |
| Spawn egg icon | 16x16 | `textures/item/<mob>_spawn_egg.png` | pixelize + critic |
| Worn armor, upper | **64x32** | `textures/entity/equipment/humanoid/<material>.png` | armor_texture |
| Worn armor, leggings | **64x32** | `textures/entity/equipment/humanoid_leggings/<material>.png` | armor_texture |
| Worn armor, baby | 64x64 | `textures/entity/equipment/humanoid_baby/<material>.png` | not generated yet (see above) |
| Equipment asset | JSON | `assets/<modid>/equipment/<material>.json` | Composer: `{"layers":{"humanoid":[{"texture":"<modid>:<material>"}],"humanoid_leggings":[...]}}` |
| Mob texture | `model.texture_size` (64x64 default) | `textures/entity/<mob>.png` | mob_build (must equal `LayerDefinition.create(mesh, W, H)`, which the generated code does) |
| Mob model and animations | JSON | `geckolib/models/<mob>.geo.json`, `geckolib/animations/<mob>.animation.json` | mob_build |
| Client item definition | JSON | `assets/<modid>/items/<id>.json` | datagen |

**Naming:** everything is lower_snake_case. The registry id, texture, lang key and spec file share one `<id>`, and set pieces are `<material>_<piece>`.

## Tools in `pipeline/tools/` (tested Dec 1 2026 on Python 3.12 with Pillow 12 and PyYAML)
| Tool | What it does | Test |
|---|---|---|
| `make_assets.py` | One command per spec. Runs the tools below and installs approved files | Ran on all 3 Void examples into a scratch repo, and `check_specs` reported "icon ok / layer ok / texture ok" |
| `pixelize.py` | Image to N x N sprite. Background removal, crop, k-means or locked palette, majority vote, `--dilate`, `--grid auto|N`, auto-clean (lone pixels, 1px holes, speckles), `--symmetric`, auto outline (skipped when the art already has one), preview | `test_pixelize.py`: 7 checks PASS |
| `texture_critic.py` | Runs the pixelize variants, scores them against a local checklist, writes a review packet (`contact_sheet.png` + `review.md`). Exit code 2 means the auto-score failed (the agent still reviews). No API calls. | Void Sword: 12 candidates ranked, packet written, PASS |
| `armor_texture.py` | Spec `style:` to 64x32 humanoid and leggings layers, mannequin preview, 8x layer sheet with UV guide | Voidsteel |
| `mob_build.py` | Spec `model:`/`animations:` to geo.json, animation.json, texture, `.bbmodel`, 26.3 Java model and animations, previews | Hollow Stalker. Headless Blockbench MCP: validate 0 errors, animations 0 errors, Bedrock export identical |
| `check_specs.py` | Balance, fields, model sanity, PNG checks, `--brief` | All examples OK |
| `armor_template.py` | Old 64x32 guide templates. Kept only for debugging UVs | — |
| `mclib.py` | Shared helpers | — |

Samples: `samples/out/v2/` (icons), `samples/critic/void_sword/contact_sheet.png` and `review.md`, `samples/armor/voidsteel/`, `samples/mobs/hollow_stalker/`.

## Key caveats
- **Legal:** prompts describe an *original* item "in a blocky Minecraft-inspired style". Never upload Mojang textures as references, and never ship Mojang pixels (`AGENT_BRIEFING.md` §6). Check the image tool's commercial terms before publishing, because Modrinth and CurseForge payouts count as income.
- **26.3 API names** in briefs and generated Java come from the Fabric 26.3 docs and source. Anything marked VERIFY gets checked in genSources and recorded in `docs/API_NOTES.md`.
- **Gemini names change fast.** As of Dec 1 2026:
  - images: Nano Banana 2 (free) and 2.1 (paid)
  - video: Gemini Omni 1.2 Flash. The Veo 3.1 preview in the API shut down on Oct 22 2026.

## Files in this folder
- `PIPELINE.md`: this file
- `BALANCE.md`: vanilla numbers, sources and tier rules
- `PROMPTS_IMAGE_AI.md`: Gemini prompts (native-grid icons, look sheets, spec, `model:` and `style:` writer)
- `PROMPTS_CURSOR.md`: Grok and Composer prompts, including the art tasks §7-§10 and the texture review §11
- `README.md`: where to unzip this folder and how to hook it into the mod repo
- `cursor/content.mdc`: Cursor rule (copy it to `.cursor/rules/`)
- `specs/templates/*.yaml` and `specs/examples/*.yaml`: templates (mob `model:`, armor `style:`) and the worked Void set
- `tools/`, `palettes/`, `samples/`
