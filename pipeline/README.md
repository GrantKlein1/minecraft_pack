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

## Day-to-day

1. Grant pastes a prompt from `pipeline/PROMPTS_IMAGE_AI.md` into Gemini and saves the 4 images to `art/<id>/gen/` (armor icons go in `art/<id>/gen/<piece>/`, spawn eggs in `art/<id>/gen/spawn_egg/`).
2. Composer runs `py pipeline\tools\make_assets.py content\specs\<kind>\<id>.yaml --modid <modid>`. That writes a review packet: `build-art/<id>/critic/contact_sheet.png` and `review.md`.
3. A Cursor agent reviews those two files only (`PROMPTS_CURSOR.md` §11) and writes `art/<id>/review_decision.md`.
4. Grant approves the pick (or asks for a different number, or a new batch of images).
5. Composer re-runs the same command with `--install --pick N`. That copies the approved files into `src/main/resources/assets/<modid>/...`.
6. Grok plans the Java, Composer codes it, Grant play-tests.

Armor worn textures and mob models skip the contact sheet: they come from the spec's `style:` / `model:` sections and a rendered preview, which Grant approves the same way.
