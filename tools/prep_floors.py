#!/usr/bin/env python3
"""Turns the arena floor paintings in art/backgrounds/<name>.png into game tiles res/drawable-nodpi/floor_<name>.webp.

Run from the repo root: python3 tools/prep_floors.py
  * makes the tile seamless: a narrow band along each edge is blended with the image shifted by half, whose edges
    were the painting's continuous middle, so no seam shows where tiles meet;
  * dims the brightest themes so worms stay easy to see on them (BRIGHTNESS);
  * scales to 1024 px. The originals are left untouched.
"""
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
SOURCE = ROOT / "art/backgrounds"
RES = ROOT / "app/src/main/res/drawable-nodpi"
SIZE = 1024
BAND = 0.1  # share of the tile along each edge that is blended
BRIGHTNESS = {"lava": 0.72, "ocean": 0.74, "frozen": 0.78, "jungle": 0.9, "crystal": 0.92, "space": 0.95}


def seamless(a):
    h, w, _ = a.shape
    shifted = np.roll(a, (h // 2, w // 2), axis=(0, 1))

    def ramp(n):
        d = np.minimum(np.arange(n), np.arange(n)[::-1]) / (n * BAND)
        t = np.clip(d, 0, 1)
        return t * t * (3 - 2 * t)  # 0 at the edge, 1 once past the band

    keep = np.minimum.outer(ramp(h), ramp(w))[..., None]
    return a * keep + shifted * (1 - keep)


for path in sorted(SOURCE.glob("*.png")):
    name = path.stem
    a = np.asarray(Image.open(path).convert("RGB")).astype(np.float32)
    a = seamless(a) * BRIGHTNESS.get(name, 0.9)
    tile = Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).resize((SIZE, SIZE), Image.Resampling.LANCZOS)
    tile.save(RES / f"floor_{name}.webp", "WEBP", quality=88, method=6)
    print(name, "->", f"floor_{name}.webp")
