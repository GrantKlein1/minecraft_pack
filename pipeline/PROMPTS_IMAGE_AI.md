# Prompts for Gemini and image/video AI

Grant writes or pastes the prompt, then picks from what comes back. **Nobody cleans up, paints or models
by hand.** Scripts do the pixel work (`make_assets.py`, which runs `pixelize.py`, `texture_critic.py`,
`armor_texture.py` and `mob_build.py`). If a result is bad, regenerate it instead of fixing it.

Tools (as of Dec 1 2026):
- **Images:** Nano Banana 2 (free) or Nano Banana 2.1 (paid) in the Gemini app, AI Studio, or any other generator.
- **Video:** Gemini Omni 1.2 Flash. It's optional, and the pipeline works without any video.

Model names change often, and the prompts work on any of them.

**How to use:** style block (§0) + one subject (§A-§F) + avoid line (§I). Change the `{braces}`.
**Batch rule:** make **4 images per prompt** and save every one to `art/<id>/gen/` (armor icons go in
`art/<id>/gen/<piece>/`, spawn eggs in `art/<id>/gen/spawn_egg/`). The critic ranks all of them, so there's
no need to pick a favourite first.

## 0. Style block (paste first, every time) [PROVISIONAL until you lock your own look]
```
STYLE: original game item art for a blocky voxel survival game, inspired by Minecraft's look but not copying any existing item. Pixel art with big square pixels, one object, flat orthographic front view, no perspective. Solid flat pure magenta #FF00FF background. Bold dark outline #1B1426, light from top-left, 3-step flat shading, limited palette of about 10 colors, no gradients, no anti-aliasing.
```
To make a set match, add the palette words `palette: void dark #140D2E, void purple #412265, teal glow #10D4C6, gold #DBA215, wood #7A5230`.

Why magenta: the scripts remove the background by sampling the border, and magenta almost never appears in the object itself. If your item *is* pink or purple, use `#00FF00` green instead and tell Composer to pass `--bg "#00FF00"`.

## A. Item or weapon icon, native-grid version (best results)
```
{STYLE BLOCK}
SUBJECT: a {short sword} made of {dark void-purple metal with 3-4 bright teal crack pixels}, {gold crossguard}, {dark brown grip}. Drawn as a 16x16 pixel sprite scaled up: every pixel is one big flat square, exactly 1/16 of the image width. The sword runs diagonally, handle in the bottom-left corner, tip in the top-right corner, like vanilla swords. Dark 1-pixel outline around the whole object.
{AVOID LINE}
```
- **Flat items** (ingots, gems, food, materials): replace "runs diagonally..." with "centered, upright, filling 70% of the frame".
- **Armor piece icons:** `SUBJECT: a {voidsteel helmet} seen straight from the front, centered, 16x16 sprite scaled up ...`
- **Spawn egg:** `SUBJECT: a spawn egg, oval egg shape, base colour {slate grey #3B3F4E} with {teal #10D4C6} spots, 16x16 sprite scaled up, centered`.

What happens next: `pixelize.py --grid auto` finds the AI's own pixel grid and reads each pixel exactly. In testing on Dec 1 2026, this worked even though the AI drew a 26x26-pixel sword when we asked for 16x16:
- At 32x32 the read is lossless.
- At 16x16 it gets a majority-vote shrink, which loses some detail.

The critic also tries the normal mode (§B-style downscale) on the same images and keeps whichever scores best. See `samples/void_sword_grid_gen.jpg` and `samples/critic/void_sword/contact_sheet.png`.

## B. "Clean concept" variant (when the pixel version comes out muddy)
```
{STYLE BLOCK, but replace "Pixel art with big square pixels" with "clean flat cel-shaded illustration, bold shapes"}
SUBJECT: ...same as A, minus the "16x16 sprite" sentence...
```
Flat cel shading downsamples cleanly. Thin glowing lines survive because the critic tries `--dilate 0.15`.

## C. Armor look (for picking colours and pattern only)
```
{STYLE BLOCK, but replace the first sentence with "Character armor concept sheet for a blocky voxel game, inspired by Minecraft's look; the wearer is a plain blocky humanoid built from rectangular boxes"}
SUBJECT: a full {voidsteel} armor set, {dark purple plates, teal glowing seams, gold rivets}, on a plain grey blocky mannequin, front and back views side by side, flat orthographic, same scale.
{AVOID LINE}
```
The worn 64x32 textures are **painted by `armor_texture.py`** from the spec's `style:` section:
- base, trim and accent colours
- pattern: `plates`, `glow_lines` or `ridges`
- rivets and visor

Composer or Gemini (prompt §H2) reads the concept and fills in `style:`. Grant compares the rendered preview (`build-art/<id>/preview/<id>_worn.png`) with the concept and says yes, or which colour or pattern to change.

## D. (removed) Material swatches for hand painting are no longer needed.

## E. Mob concept turnaround (reference for writing the `model:` section)
```
STYLE: character turnaround sheet for an original mob in a blocky voxel game, inspired by Minecraft's look; the body is built ONLY from rectangular boxes (cuboids) like Minecraft mobs, no curves, no realistic anatomy. Flat orthographic views, no perspective. Plain light grey background. Flat colors with simple top-left shading, limited palette.
SUBJECT: {Hollow Stalker}: {a thin hunched cave hunter, deep slate-grey body, long thin box arms reaching the knees, small box head with no eyes and a glowing slit mouth, glowing teal cracks across chest and arms}. Three views side by side at the same scale: FRONT, SIDE (facing right), BACK. Feet on the same baseline. Arms slightly out so the limbs are separate.
{AVOID LINE}
```
Grant picks one. Composer (PROMPTS_CURSOR.md §7) or Gemini (§H2) turns it into the spec's `model:` section: bones, boxes, palette and patterns. `mob_build.py` then builds the model, texture, animations and previews, and Grant approves the preview or asks for changes like "longer arms" or "more cracks".

## F. Mob palette / pattern study (optional)
```
{STYLE from E}
SUBJECT: flat colour study of the {Hollow Stalker}'s skin: three swatches (main, dark, glow) and one example of its surface pattern, viewed straight on.
```
This is only used to choose the hex colours in `model.palette`.

## G. Animation reference video (optional, not needed)
The animations come from presets (`idle`, `walk`, `attack`) plus a few numbers in the spec, so no video is needed. If Grant wants a specific motion, a short clip helps Composer or Grok write explicit keyframes from a **text description of the clip**. The video itself never goes to Cursor.
```
A {Hollow Stalker}: {thin hunched blocky creature made only of rectangular boxes...}. ACTION: {does a two-armed downward slash then returns to stance}. Stiff, mechanical motion: limbs swing from shoulder and hip pivots like rigid boxes, no bending elbows or knees. CAMERA: fixed, side-on, full body, never moves. BACKGROUND: plain mid-grey. TIMING: {wind-up 0.2 s, strike, recover by 0.5 s}. No text, no cuts.
```
Afterwards, ask Gemini: "Describe the key poses of this clip as a list of time (s), and shoulder, hip and head angles in degrees. Under 10 lines." Paste that text into the spec's `animations:` under `keys:`, or hand it to Composer (§9 in PROMPTS_CURSOR.md).

## H. Gemini spec designer (Gemini chat, text only)
Paste this prompt, then the template YAML, then the BALANCE summary below it.
```
You are a Minecraft Java 26.3 mod balance designer. Design ONE {weapon | armor_set | item | mob} for my Fabric mod.
Idea: {one or two sentences, e.g. "a sword forged from shards dropped by a deep-cave mob; cold, void-themed"}.
Target tier: {iron | diamond | diamond_plus | netherite | beyond}.

Rules:
- Use these vanilla numbers (do not invent others): sword damage/DPS/durability — wood 4/6.4/59, stone 5/8/131, iron 6/9.6/250, diamond 7/11.2/1561, netherite 8/12.8/2031 (speed 1.6). Armor sets armor/toughness — iron 15/0, diamond 20/8, netherite 20/12 (+0.4 knockback). Armor durability = base x (helmet 11, chest 16, legs 15, boots 13); base iron 15, diamond 33, netherite 37. Mobs hp/attack/armor/speed — zombie 20/3/2/0.23, enderman 40/7/0/0.3.
- DPS = damage x attack speed. Stay inside the tier band. "_plus" means between that tier and the next.
- One upside, one cost. At most one special effect, described in one sentence.
- Recipe cost must match power; mob drops need killed_by_player and a low base count with looting bonus.
- Numbers are tooltip totals (what the player sees), not Java arguments.
- Ids are lower_snake_case.

Output ONLY valid YAML in exactly the template format below, every field filled, then one line "WHY:" explaining the balance in under 40 words. No other text.
TEMPLATE:
{paste pipeline/specs/templates/<kind>.yaml}
```
Save the YAML and run `check_specs.py`. If Gemini's maths is off, the checker catches it.

## H2. Gemini: concept image -> `model:` or `style:` (attach the picked concept image)
```
Attached is the concept for my Minecraft mob {Hollow Stalker}. Write ONLY the `model:` YAML section for it, following these rules exactly:
- Units 16 = 1 block, Y up, feet at y=0, the mob faces NORTH (-Z), its right side is +X. Total height = {hitbox.height*16} px.
- 6-12 boxes. Bones: body, head (parent body), right_arm/left_arm (parent body), right_leg/left_leg, plus extras if needed. Each bone: name, parent, pivot [x,y,z] at the joint, optional rotation [x,y,z] degrees (-X tips the top forward), cubes: from [x,y,z] (min corner), size [w,h,d] whole numbers.
- palette: 2-4 material roles as hex (e.g. skin, dark, glow). Each cube: material role, pattern none|cracks|plates|stripes, optional details [{face: north, kind: eyes|mouth, y, width, color}].
- texture_size [64, 64].
Copy this example's format: {paste the model: section of pipeline/specs/templates/mob.yaml}
No other text.
```
For armor, use the same prompt with "Write ONLY the `style:` section", and paste the template's `style:` block as the example.

## I. Negative / avoid list (reuse)
Gemini has no separate negative-prompt box, so add this as the last line:
```
AVOID: background scenery, floor, cast shadow, drop shadow, glow halo outside the object, text, letters, watermark, signature, UI frame, border, multiple objects, hands holding it, perspective or 3/4 angle, blur, soft gradients, photorealism, anti-aliased fuzzy edges, noise, copies of existing Minecraft items or logos.
```
- Stable Diffusion / ComfyUI: put the same words in the negative prompt. Use a fixed seed for set consistency, and use 1:1 at 1024.
- Midjourney: `--no background, shadow, text, watermark, perspective --ar 1:1 --stylize 50`.

## J. When the critic says NO PASS
`texture_critic.py` prints "fix" lines, such as "prompt: bigger, chunkier object filling the frame" or "prompt: dark 1-pixel outline around the whole object". Add them to the prompt and make 4 more images. To find out which change worked, change one thing per batch:
1. `limited palette of about 6 colors`, for simpler shapes.
2. Swap §A for the §B concept wording.
3. `filling 95% of the frame`, so more pixels survive.
4. Background `#00FF00`, if the magenta bleeds into the object.
5. Attach the best previous icon and add `attached image is the style reference; match its outline, shading and palette`.

## K. Consistency tips
- Keep one "anchor" icon per set, and attach it to every later prompt with "same style as attached".
- Lock the palette. The first approved icon's colours become the palette for the rest of the set: `pixelize.py --palette-out` writes it, and `make_assets.py --palette` uses it.
- Never upload Mojang textures as references. Only use your own previous outputs.

## L. What comes back into the pipeline
Save the raw images to `art/<id>/gen/`. Then:
1. Composer runs `make_assets.py`, which writes `build-art/<id>/critic/contact_sheet.png` and `review.md`.
2. A Cursor agent reviews those two files only (PROMPTS_CURSOR.md §11) and writes `art/<id>/review_decision.md`.
3. Grant approves the pick (or asks for a different number, or a new batch of images).
4. Composer runs `make_assets.py --install --pick N`.

Cursor does not open the raw Gemini images or the individual candidates, only the one contact sheet.
