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
