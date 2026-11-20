# Skins art

One folder per skin: `art/skins/<skin_name>/` (lowercase, underscores). Full-size originals only; the game-ready
files are produced from these by the prep script.

## Files in each skin folder

| File | What | Rules |
|---|---|---|
| `head.png` | Head sprite | Top-down, mirror-symmetric, snout points RIGHT, neck on the LEFT edge cut flat. Green #00FF00 background |
| `motif.png` | Icon stamped along the body | Pure WHITE with grey shading and black outline, lying horizontal. Green background |
| `edge.png` | One spike / fin / thorn | Pure WHITE, wide base LEFT, tip RIGHT, symmetric top-bottom. Green background |
| `card.png` | Shop / Play Store poster | Any angle, real background, no text |
| `skin.json` | Colours and unlock info | See `_template/skin.json` |

Files starting with `_` are kept for reference and never shipped (rejected takes, promo-only art).

## Status

| Skin | head | motif | edge | card | skin.json |
|---|---|---|---|---|---|
| doomsday | done | done | done | done | done |
| arrow_rush | done | done | done | done | done |
| jugaad_auto | done | done | done | done | done |
| six_hitter | done | done | done | todo | done |

## Transparent reference triplets

The nine sets in `app/reference/outputs/` are already transparent: Cherry Racer,
Doodle Blue, Doodle Orange, Geometric, Orange Crab, Pink Python, Retro LCD,
Sharkbite and Soldier Armor. Their saved look IDs are 31–39, respectively.
Nested doodle exports duplicate the root-level files and are not imported twice.

Regenerate their game assets from the repository root:

```sh
python3 tools/prep_reference_skins.py
python3 tools/compose_cards.py card
python3 tools/compose_cards.py preview /tmp/skin-preview.png
```

The importer trims transparent margins, softens the flat neck seam, measures
head/tail proportions, and writes lossless WebP sprites and
`art/skins/reference_specs.json`. The card composer reads those measurements
and fits the complete silhouette, including long tail tips, into each card.
Keep the matching entries in `SkinSprites.kt` synchronized after changing source
art. In `Look.kt`, `snout` is the head's forward reach beyond a normal radius:
the `snout` value printed by the prep script (forward reach past one radius).
