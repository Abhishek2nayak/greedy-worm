#!/usr/bin/env python3
"""Packs the effect sprites (art/fx/source/*.png, drawn on pure black for additive blending) into one tintable atlas.

    python3 tools/prep_fx.py

Every frame becomes greyscale light (the brightest channel), so a skin tints it with its own colour in the game.
A sheet (fx_burst_sheet, fx_wisp_sheet) is cut into square frames along its width.
Output: godot-snake/assets/fx/fx_atlas.png and fx_atlas.json {name: [[x, y, w, h], ...]}.
"""
import json
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "art" / "fx" / "source"
OUT = ROOT / "godot-snake" / "assets" / "fx"
CELL = 128
COLS = 8


def light(im):
    a = np.array(im.convert("RGB")).astype(np.float32)
    v = a.max(2)
    v = np.clip((v - 6.0) / (255.0 - 6.0), 0, 1) ** 0.9 * 255.0  # black stays black
    return Image.fromarray(v.astype(np.uint8), "L")


def main():
    frames = []
    for f in sorted(SRC.glob("fx_*.png")):
        im = Image.open(f)
        n = max(1, round(im.width / im.height))
        side = im.width // n
        name = f.stem.replace("_sheet", "")
        for k in range(n):
            frames.append((name, light(im.crop((k * side, 0, (k + 1) * side, im.height))).resize((CELL, CELL), Image.LANCZOS)))
    rows = (len(frames) + COLS - 1) // COLS
    atlas = Image.new("L", (COLS * CELL, rows * CELL), 0)
    table = {}
    for i, (name, im) in enumerate(frames):
        x, y = (i % COLS) * CELL, (i // COLS) * CELL
        atlas.paste(im, (x, y))
        table.setdefault(name, []).append([x, y, CELL, CELL])
    OUT.mkdir(parents=True, exist_ok=True)
    atlas.convert("RGB").save(OUT / "fx_atlas.png")
    (OUT / "fx_atlas.json").write_text(json.dumps(table, indent=1))
    print("atlas", atlas.size, {k: len(v) for k, v in table.items()})


if __name__ == "__main__":
    main()
