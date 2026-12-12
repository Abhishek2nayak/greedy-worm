#!/usr/bin/env python3
"""Turns green-screen art (#00FF00 backdrop) into transparent PNGs in art/source/.

    python3 tools/key_green.py <image> <name> [--keep-green]      # writes art/source/<name>.png

Unlike prep_art.keyed(), this removes only the backdrop that is connected to the image border, so art that is itself
lime green (a green button, a tick badge) keeps its face. Holes fully enclosed by the art (a ring's centre) are cleared
too when they are the exact backdrop colour.
"""
import pathlib
import sys

import numpy as np
from PIL import Image, ImageFilter

ROOT = pathlib.Path(__file__).resolve().parent.parent
OUT = ROOT / "art" / "source"
CLEAR, SOLID, HOLE = 70.0, 120.0, 6.0
SEED = 3


def flood(mask: np.ndarray, seeds) -> np.ndarray:
    """Pixels of `mask` reachable from any seed through 4-connected neighbours (PIL's floodfill is unreliable here)."""
    h, w = mask.shape
    flat = mask.ravel()
    seen = np.zeros(h * w, dtype=bool)
    stack = [y * w + x for x, y in seeds if mask[y, x]]
    for i in stack:
        seen[i] = True
    while stack:
        i = stack.pop()
        x = i % w
        for j in (i - w, i + w, i - 1 if x > 0 else -1, i + 1 if x < w - 1 else -1):
            if 0 <= j < h * w and flat[j] and not seen[j]:
                seen[j] = True
                stack.append(j)
    return seen.reshape(h, w)


def key(path: str, keep_green: bool = False) -> Image.Image:
    rgba = np.asarray(Image.open(path).convert("RGBA"), dtype=np.float32)
    h, w = rgba.shape[:2]
    corners = np.array([rgba[2, 2], rgba[2, w - 3], rgba[h - 3, 2], rgba[h - 3, w - 3]])
    bg = np.median(corners[:, :3], axis=0)
    rgb = rgba[..., :3]
    dist = np.sqrt(((rgb - bg) ** 2).sum(axis=2))
    near = dist < SOLID
    # Some images have a thin non-backdrop frame on their very edge, so seed a few pixels in, along all four sides.
    seeds = [(x, y) for x in (SEED, w // 2, w - 1 - SEED) for y in (SEED, h - 1 - SEED)]
    seeds += [(x, y) for x in (SEED, w - 1 - SEED) for y in (h // 2,)]
    outer = flood(near, seeds)
    fringe = np.asarray(Image.fromarray((outer * 255).astype(np.uint8)).filter(ImageFilter.MaxFilter(11))) > 0
    ramp = np.clip((dist - CLEAR) / (SOLID - CLEAR), 0.0, 1.0)
    alpha = np.where(fringe, ramp, 1.0)
    alpha[dist < HOLE] = 0.0
    alpha[:SEED + 1, :] = alpha[-SEED - 1:, :] = 0.0
    alpha[:, :SEED + 1] = alpha[:, -SEED - 1:] = 0.0
    if not keep_green:
        # Edge pixels are part backdrop: pull the green that bled into them back out.
        rb = np.maximum(rgb[..., 0], rgb[..., 2])
        rgb[..., 1] = np.where(fringe, np.minimum(rgb[..., 1], rb + 12), rgb[..., 1])
    out = np.dstack([rgb, alpha * 255]).round().astype(np.uint8)
    return Image.fromarray(out, "RGBA")


if __name__ == "__main__":
    src, name = sys.argv[1], sys.argv[2]
    im = key(src, keep_green="--keep-green" in sys.argv)  # for art whose own colours are green: skip the edge de-greening
    im.save(OUT / f"{name}.png", optimize=True)
    print(f"{src} -> art/source/{name}.png {im.size}")
