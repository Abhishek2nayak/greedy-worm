#!/usr/bin/env python3
"""Prepare the transparent head/body/tail sets in app/reference/outputs.

Run this, then tools/compose_cards.py card to regenerate sprites and shop cards.
Writes art/skins/reference_specs.json with the numbers SkinSprites.fitted() needs; keep the
matching entries in SkinSprites.kt (and `snout` in Look.kt) in step with what this prints.

Every head is fitted the same way so all skins share one silhouette rule:
  * the skull's widest part is drawn SKULL_FIT body widths wide and sits on the head point;
  * the narrow neck stub behind the skull is cut off where the head reaches NECK_CUT of its width,
    and what is left behind the skull fades out over the first body disc;
  * a snout reaching more than MAX_SNOUT radii ahead of the head point is shortened to fit;
  * a tail longer than MAX_TAIL radii past the last disc is shortened to fit.
"""
import json
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
SOURCE = ROOT / "app/reference/outputs"
RES = ROOT / "app/src/main/res/drawable-nodpi"
GEOMETRY = ROOT / "art/skins/reference_specs.json"

SKULL_FIT = 1.12   # skull width in body widths (SkinSprites.SKULL_FIT)
NECK_CUT = 0.8     # crop the neck where the head is this share of its widest
MAX_SNOUT = 1.9    # body radii from the head point to the snout tip
MAX_TAIL = 3.2     # body radii from the last disc's centre to the tail tip
FEATHER = 0.45     # share of the part behind the skull that fades in


def solid(image):
    return image.getchannel("A").point(lambda a: 255 if a >= 128 else 0)


def column_heights(mask):
    w, h = mask.size
    px = mask.load()
    out = []
    for x in range(w):
        top = next((y for y in range(h) if px[x, y]), None)
        if top is None:
            out.append(0)
            continue
        bottom = next(y for y in range(h - 1, -1, -1) if px[x, y])
        out.append(bottom - top + 1)
    return out


def fit_head(path):
    head = Image.open(path).convert("RGBA")
    head = head.crop(solid(head).getbbox())
    heights = column_heights(solid(head))
    widest = max(heights)
    wide = [x for x, v in enumerate(heights) if v >= 0.97 * widest]
    skull_x = sum(wide) / len(wide)
    cut = next(x for x, v in enumerate(heights) if v >= NECK_CUT * widest)
    head = head.crop((cut, 0, head.width, head.height))
    skull_x -= cut
    # Radii per pixel when the skull is SKULL_FIT body widths wide.
    k = 2 * SKULL_FIT / widest
    reach = (head.width - skull_x) * k
    squash = min(1.0, MAX_SNOUT / reach)
    if squash < 1.0:
        head = head.resize((round(head.width * squash), head.height), Image.Resampling.LANCZOS)
        skull_x *= squash
    # Fade the cut neck so the head grows out of the disc beneath it.
    fade = max(1, round(skull_x * FEATHER))
    alpha = head.getchannel("A")
    px = alpha.load()
    for x in range(fade):
        f = (x / fade) ** 1.5
        for y in range(head.height):
            px[x, y] = round(px[x, y] * f)
    head.putalpha(alpha)
    spec = dict(
        neckX=round(skull_x / head.width, 6),
        headLength=round(head.width * k, 6),
        snout=round(max(0.0, min(reach, MAX_SNOUT) - 1.0), 2),
        headSquash=round(squash, 3),
    )
    return head, spec


def fit_tail(path):
    tail = Image.open(path).convert("RGBA")
    tail = tail.crop(solid(tail).getbbox())
    # Tail points left; its rounded right end joins the last body disc.
    radius = tail.height / 2
    length = (tail.width - radius) / radius
    squash = min(1.0, MAX_TAIL / length)
    if squash < 1.0:
        tail = tail.resize((round(tail.width * squash), tail.height), Image.Resampling.LANCZOS)
    radius_x = radius * squash  # the joint is an ellipse after squashing; anchor on its centre
    spec = dict(tailX=round((tail.width - radius_x) / tail.width, 6), tailR=round(radius / tail.width, 6),
                tailSquash=round(squash, 3))
    return tail, spec


def fit_body(path):
    body = Image.open(path).convert("RGBA")
    bounds = solid(body).getbbox()
    core = max(bounds[2] - bounds[0], bounds[3] - bounds[1])
    side = round(core / 0.962)
    square = Image.new("RGBA", (side, side))
    body = body.crop(bounds)
    square.alpha_composite(body, ((side - body.width) // 2, (side - body.height) // 2))
    return square


def prepare():
    specs = {}
    # Ignore the nested duplicate doodle exports: each root-level triplet is one skin.
    for path in sorted(SOURCE.glob("*-head.png")):
        source_name = path.stem.removesuffix("-head")
        name = source_name.replace("-", "_")
        head, spec = fit_head(path)
        tail, tspec = fit_tail(SOURCE / f"{source_name}-tail.png")
        spec.update(tspec)
        body = fit_body(SOURCE / f"{source_name}-body.png")
        for part, image, limit in (("head", head, 768), ("body", body, 384), ("tail", tail, 768)):
            image.thumbnail((limit, limit), Image.Resampling.LANCZOS)
            image.save(RES / f"{part}_{name}.webp", "WEBP", lossless=True, method=6)
        specs[name] = spec
    GEOMETRY.write_text(json.dumps(specs, indent=2) + "\n")
    return specs


if __name__ == "__main__":
    for name, spec in prepare().items():
        print(name, spec)
