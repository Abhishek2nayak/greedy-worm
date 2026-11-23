"""Turns a ChatGPT floor set (tile + height map + mask) into game textures.

Usage: python3 tools/prep_floor.py <name> [--seam PX] [--flatten]
In:  app/reference/outputs/<name>_floor/raw/{<name>_floor,<name>_height,<name>_mask}.png (same layout)
Out: godot-snake/assets/floors/<name>/
     floor.png   colour tile
     normal.png  surface normals from the height map (tangent space, y down)
     fx.png      R = mask (lava, water...), G = soft band around the mask (glow, shore foam), B = height
     points.txt  tile-space points (0..1) inside the mask, where particles start
--seam PX   makes a tile seamless that isn't: the opposite edge bands (PX wide) are cross-faded into one band, the
            tile loses PX and is scaled back, the same cut on all three images so they stay aligned.
--crop PX   trims a frame PX wide off every side first (ChatGPT sometimes paints a lighter border).
--flatten   evens out large light patches on the unmasked ground (ChatGPT often lights one corner).
All filters wrap around the edges.
"""
import argparse
import os
import numpy as np
from PIL import Image

p = argparse.ArgumentParser()
p.add_argument("name")
p.add_argument("--seam", type=int, default=0)
p.add_argument("--crop", type=int, default=0)
p.add_argument("--flatten", action="store_true")
p.add_argument("--halo", type=int, default=18)
p.add_argument("--strength", type=float, default=3.0)
a = p.parse_args()
RAW = f"app/reference/outputs/{a.name}_floor/raw/{a.name}_"
OUT = f"godot-snake/assets/floors/{a.name}/"


def load(kind, mode):
    return np.asarray(Image.open(RAW + kind + ".png").convert(mode), dtype=np.float32) / 255.0


def wrap_blur(x, r):
    for _ in range(3):
        k = 2 * r + 1
        c = np.cumsum(np.pad(x, ((0, 0), (r + 1, r)) + ((0, 0),) * (x.ndim - 2), mode="wrap"), axis=1)
        x = (c[:, k:] - c[:, :-k]) / k
        c = np.cumsum(np.pad(x, ((r + 1, r), (0, 0)) + ((0, 0),) * (x.ndim - 2), mode="wrap"), axis=0)
        x = (c[k:] - c[:-k]) / k
    return x


def seam(x, b, axis):
    """Cross-fades the last b and first b lines into one band placed first, so the result wraps smoothly."""
    x = np.moveaxis(x, axis, 0)
    n = x.shape[0]
    s = np.linspace(0.0, 1.0, b).reshape((b,) + (1,) * (x.ndim - 1))
    band = x[n - b:] * (1 - s) + x[:b] * s
    out = np.concatenate([band, x[b:n - b]], axis=0)
    return np.moveaxis(out, 0, axis)


def resize(x, size):
    if x.ndim == 2:
        return np.asarray(Image.fromarray((x * 255).astype(np.uint8), "L").resize(size, Image.LANCZOS), np.float32) / 255.0
    return np.asarray(Image.fromarray((x * 255).astype(np.uint8), "RGB").resize(size, Image.LANCZOS), np.float32) / 255.0


col, h, m = load("floor", "RGB"), load("height", "L"), load("mask", "L")
size = (col.shape[1], col.shape[0])
if a.crop:
    c = a.crop
    col, h, m = col[c:-c, c:-c], h[c:-c, c:-c], m[c:-c, c:-c]
if a.seam:
    for ax in (1, 0):
        col, h, m = seam(col, a.seam, ax), seam(h, a.seam, ax), seam(m, a.seam, ax)
if a.seam or a.crop:
    col, h, m = resize(np.clip(col, 0, 1), size), resize(h, size), resize(m, size)
if a.flatten:
    land = (m < 0.3).astype(np.float32)
    lum = col.mean(axis=2)
    local = wrap_blur(lum * land, 60) / np.maximum(wrap_blur(land, 60), 1e-3)
    mean = (lum * land).sum() / max(land.sum(), 1)
    gain = np.clip(mean / np.maximum(local, 1e-3), 0.75, 1.3)
    col = np.clip(col * gain[..., None], 0, 1)

os.makedirs(OUT, exist_ok=True)
Image.fromarray((col * 255).astype(np.uint8), "RGB").save(OUT + "floor.png")
hs = wrap_blur(h, 1)
dx = (np.roll(hs, -1, 1) - np.roll(hs, 1, 1)) * 0.5 * a.strength * 10
dy = (np.roll(hs, -1, 0) - np.roll(hs, 1, 0)) * 0.5 * a.strength * 10
n = np.stack([-dx, -dy, np.ones_like(hs)], -1)
n /= np.linalg.norm(n, axis=-1, keepdims=True)
Image.fromarray(((n * 0.5 + 0.5) * 255).astype(np.uint8), "RGB").save(OUT + "normal.png")
halo = wrap_blur(m, a.halo)
halo = np.clip(halo / max(halo.max(), 1e-6) * 1.6, 0, 1)
Image.fromarray((np.stack([m, halo, h], -1) * 255).astype(np.uint8), "RGB").save(OUT + "fx.png")
ys, xs = np.nonzero(m > 0.6)
rng = np.random.default_rng(7)
pick = rng.choice(len(xs), size=min(160, len(xs)), replace=False)
with open(OUT + "points.txt", "w") as f:
    for i in pick:
        f.write(f"{xs[i] / m.shape[1]:.4f} {ys[i] / m.shape[0]:.4f} {m[ys[i], xs[i]]:.2f}\n")
print(a.name, "mask cover", round(float((m > 0.5).mean()) * 100, 1), "% ->", OUT)
