#!/usr/bin/env python3
"""Turns a biome's raw art (art/biomes/<biome>/source/) into game files.

    python3 tools/prep_biome.py wild_garden

Floor: the three floor images are handed to tools/prep_floor.py as <key>_{floor,height,mask}.png.
Food:  food_*.png -> godot-snake/assets/res/<prefix>food_*.png, 256 px, item filling 88% like the other food art.
Props: prop_*.png -> godot-snake/assets/biomes/<key>/prop_*.png, longest side 512 px, trimmed to the art.
Hedge: border_*.png -> godot-snake/assets/biomes/<key>/border.png, the opaque band only, 1024 px wide, seamless.
Truck: truck_<x>.png -> godot-snake/creatures/food_truck/master.png (facing right, trimmed), truck_icon -> HUD icon.
"""
import shutil
import subprocess
import sys
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
GAME = ROOT / "godot-snake"
# biome folder -> (floor key used in file names, food file prefix)
BIOMES = {"wild_garden": ("garden", "g")}


def trimmed(path):
    im = Image.open(path).convert("RGBA")
    a = np.array(im)[..., 3]
    a[a < 12] = 0
    ys, xs = np.where(a > 0)
    return im.crop((xs.min(), ys.min(), xs.max() + 1, ys.max() + 1))


def fit(im, side, fill):
    im = im.copy()
    k = side * fill / max(im.size)
    im = im.resize((max(1, round(im.width * k)), max(1, round(im.height * k))), Image.LANCZOS)
    out = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    out.alpha_composite(im, ((side - im.width) // 2, (side - im.height) // 2))
    return out


def main():
    biome = sys.argv[1] if len(sys.argv) > 1 else "wild_garden"
    key, prefix = BIOMES[biome]
    src = ROOT / "art" / "biomes" / biome / "source"
    out = GAME / "assets" / "biomes" / key
    out.mkdir(parents=True, exist_ok=True)

    raw = ROOT / "app" / "reference" / "outputs" / f"{key}_floor" / "raw"
    raw.mkdir(parents=True, exist_ok=True)
    for kind in ("floor", "height", "mask"):
        shutil.copy(src / f"{biome}_{kind}.png", raw / f"{key}_{kind}.png")
    subprocess.run([sys.executable, "tools/prep_floor.py", key, "--flatten"], cwd=ROOT, check=True)

    for f in sorted(src.glob("food_*.png")):
        fit(trimmed(f), 256, 0.88).save(GAME / "assets" / "res" / f"{prefix}{f.name}")
        print("food ", f.name)
    for f in sorted(src.glob("prop_*.png")):
        im = trimmed(f)
        im.thumbnail((512, 512), Image.LANCZOS)
        im.save(out / f.name)
        print("prop ", f.name, im.size)
    for f in sorted(src.glob("border_*.png")):
        im = Image.open(f).convert("RGBA")
        a = np.array(im)[..., 3]
        rows = np.where((a > 12).mean(1) > 0.02)[0]
        im = im.crop((0, rows.min(), im.width, rows.max() + 1))
        im = im.resize((1024, max(1, round(im.height * 1024 / im.width))), Image.LANCZOS)
        im.save(out / "border.png")
        print("hedge", im.size)
    truck = GAME / "creatures" / "food_truck"
    truck.mkdir(parents=True, exist_ok=True)
    for f in sorted(src.glob("truck_*.png")):
        if f.stem == "truck_icon":
            fit(trimmed(f), 128, 0.96).save(GAME / "assets" / "res" / "icon_truck.png")
        else:
            im = trimmed(f)
            im.thumbnail((640, 640), Image.LANCZOS)
            im.save(truck / "master.png")
        print("truck", f.name)


if __name__ == "__main__":
    main()
