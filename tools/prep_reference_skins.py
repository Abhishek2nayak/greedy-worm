#!/usr/bin/env python3
"""Prepare the transparent head/body/tail sets in app/reference/outputs.

Run this, then tools/compose_cards.py card to regenerate sprites and shop cards.
Geometry is measured before resizing; reference_specs.json also feeds the card
composer. Keep SkinSprites.kt's reference entries in step with these measurements.
"""
import json
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
SOURCE = ROOT / "app/reference/outputs"
RES = ROOT / "app/src/main/res/drawable-nodpi"
GEOMETRY = ROOT / "art/skins/reference_specs.json"


def opaque_bounds(image):
    return image.getchannel("A").point(lambda a: 255 if a >= 128 else 0).getbbox()


def prepare():
    specs = {}
    # Ignore the nested duplicate doodle exports: each root-level triplet is one skin.
    for path in sorted(SOURCE.glob("*-head.png")):
        source_name = path.stem.removesuffix("-head")
        name = source_name.replace("-", "_")
        head = Image.open(path).convert("RGBA")
        left, top, right, bottom = opaque_bounds(head)
        # Remove the flat neck outline, then soften its seam over the body disc.
        head = head.crop((left + 6, top, right, bottom))
        alpha = head.getchannel("A")
        for x in range(16):
            for y in range(head.height):
                alpha.putpixel((x, y), round(alpha.getpixel((x, y)) * x / 16))
        head.putalpha(alpha)
        # All exports use a ~384px neck/body core. Scaling to the skull's
        # widest point gives the same 1.1-body-width head fit as existing skins.
        neck = 384
        spec = dict(neckX=0.0, neckLength=round(2 * head.width / neck, 6),
                    skull=round(head.height / neck, 6))

        body = Image.open(SOURCE / f"{source_name}-body.png").convert("RGBA")
        bounds = opaque_bounds(body)
        core = max(bounds[2] - bounds[0], bounds[3] - bounds[1])
        side = round(core / 0.962)
        square = Image.new("RGBA", (side, side))
        body = body.crop(bounds)
        square.alpha_composite(body, ((side - body.width) // 2, (side - body.height) // 2))

        tail = Image.open(SOURCE / f"{source_name}-tail.png").convert("RGBA")
        tail = tail.crop(opaque_bounds(tail))
        # Tail points left; its rounded right end joins the last body disc.
        radius = tail.height / 2
        spec.update(tailX=round((tail.width - radius) / tail.width, 6),
                    tailR=round(radius / tail.width, 6))
        for part, image, limit in (("head", head, 768), ("body", square, 384), ("tail", tail, 768)):
            image.thumbnail((limit, limit), Image.Resampling.LANCZOS)
            image.save(RES / f"{part}_{name}.webp", "WEBP", lossless=True, method=6)
        specs[name] = spec
    GEOMETRY.write_text(json.dumps(specs, indent=2) + "\n")
    return specs


if __name__ == "__main__":
    for name, spec in prepare().items():
        print(name, spec)
