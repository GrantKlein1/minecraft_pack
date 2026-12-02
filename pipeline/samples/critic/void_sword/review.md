# Texture review packet: void_sword

Kind: `sword`  |  size: 16x16  |  pass threshold: 75  |  12 candidates
Locked palette: samples/palettes/voidsteel.gpl  |  expected accents: #10D4C6

These auto-scores are a local floor (size, alpha, fill, colour count, lone pixels, noise, outline contrast, sword diagonal, accents).
They are not a taste judgement. Several candidates can tie at 100. A Cursor agent does the visual pick from
`contact_sheet.png` plus this file (PROMPTS_CURSOR.md §11). Open only those two files, not each candidate.

## Auto-scores (ranked)

| # | score | file | issues |
|---|------:|------|--------|
| 1 | 100.0 | `void_sword_concept__pal_dilate.png` | clean |
| 2 | 100.0 | `void_sword_grid_gen__pal.png` | clean |
| 3 | 100.0 | `void_sword_grid_gen__pal_dilate.png` | clean |
| 4 | 100.0 | `void_sword_grid_gen__gridauto.png` | clean |
| 5 | 90.0 | `void_sword_concept__pal.png` | edge not darker than inside (weak silhouette) |
| 6 | 90.0 | `void_sword_concept__gridauto.png` | edge not darker than inside (weak silhouette) |
| 7 | 80.0 | `void_sword_concept__base.png` | 13px off-palette; edge not darker than inside (weak silhouette) |
| 8 | 80.0 | `void_sword_concept__dilate.png` | 29px off-palette |
| 9 | 80.0 | `void_sword_grid_gen__avg.png` | 77px off-palette |
| 10 | 70.0 | `void_sword_grid_gen__base.png` | 77px off-palette; edge not darker than inside (weak silhouette) |
| 11 | 70.0 | `void_sword_grid_gen__dilate.png` | 77px off-palette; edge not darker than inside (weak silhouette) |
| 12 | 58.8 | `void_sword_concept__avg.png` | 25px off-palette; edge not darker than inside (weak silhouette); expected accent #10D4C6 missing |

Auto-rank #1 is `void_sword_concept__pal_dilate.png` at 100.0 (PASS vs 75). Copied to `best.png`.

## Visual checklist (fill these in the decision, looking at the contact sheet)

- [ ] Silhouette reads at 16px (the tiny hotbar size would still be recognisable)
- [ ] Palette matches the spec / locked palette (no off-brand colours)
- [ ] No stray pixels, holes, or noisy speckles
- [ ] Outline is consistent (dark, closed, not doubled or missing)
- [ ] Matches the concept (same object, same materials, same pose)

## Decision

Write `art/void_sword/review_decision.md` with either:
- `pick: N` and one line why (then Grant approves; Composer runs `make_assets.py --install --pick N`)
- `reject: all` and specific prompt fixes (Grant generates 4 new images)
