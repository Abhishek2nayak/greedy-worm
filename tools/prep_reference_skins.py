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


# Heads the automatic skull finder misreads (horns or a scaly neck wider than the face), measured by hand as shares
# of the trimmed head image: where to cut the neck, the skull's centre, and the face's width over the image height.
HEAD_OVERRIDES = {
    "frost-wyrm": dict(cut=0.36, skull_at=0.68, skull=0.48),
}


def fit_head(path):
    big = HEAD_SCALE.get(path.stem.removesuffix("-head"), 1.0)
    head = Image.open(path).convert("RGBA")
    head = head.crop(solid(head).getbbox())
    heights = column_heights(solid(head))
    manual = HEAD_OVERRIDES.get(path.stem.removesuffix("-head"))
    if manual:
        widest = manual["skull"] * head.height
        skull_x = manual["skull_at"] * head.width
        cut = round(manual["cut"] * head.width)
    else:
        widest = max(heights)
        wide = [x for x, v in enumerate(heights) if v >= 0.97 * widest]
        skull_x = sum(wide) / len(wide)
        cut = next(x for x, v in enumerate(heights) if v >= NECK_CUT * widest)
    head = head.crop((cut, 0, head.width, head.height))
    skull_x -= cut
    # Radii per pixel when the skull is SKULL_FIT body widths wide.
    k = 2 * SKULL_FIT * big / widest
    reach = (head.width - skull_x) * k
    squash = min(1.0, MAX_SNOUT * big / reach)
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
        snout=round(max(0.0, min(reach, MAX_SNOUT * big) - 1.0), 2),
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


# Skins whose body art is a seamless horizontal tube tile (pattern runs off the left and right edges, outline only
# along the top and bottom) instead of a round disc. The game wraps the tile along the worm as one continuous strip,
# so the body reads as one creature rather than a string of beads. The tile's right side faces the head.
# upscale: small pixel-art tiles are enlarged with hard pixels so the game's smoothing keeps them crisp.
# plates: how many repeats (plates, joint centre to joint centre) the tile holds, for skins whose head carries the same
#   plates; the strip is then shifted so a joint lands exactly where the head image begins.
TUBE = {
    "piranha-commander": dict(upscale=2),
    "astro-mech": dict(upscale=1, plates=4),
}

# Heads whose neck is a piece of the tube itself (same band, same plates): drawn so the neck band is exactly the body's
# width, with the head point [point] of the way along the image. Their numbers come from the neck, not the skull.
NECK_FIT = {"astro-mech": dict(point=0.483)}

# Tails whose base is a piece of the tube: the band at the base is the body's width, and the base reaches [overlap]
# radii past the last point so it covers where the strip ends.
TAIL_FIT = {"astro-mech": dict(overlap=0.3)}

# Heads drawn bigger than SKULL_FIT for a bolder, more characterful face.
HEAD_SCALE = {"piranha-commander": 1.3}


def band_at(image, x):
    """Top and height of the unbroken opaque run through the middle row of column x (fins beside it are skipped)."""
    px = solid(image).load()
    top = bottom = image.height // 2
    while top > 0 and px[x, top - 1]:
        top -= 1
    while bottom < image.height - 1 and px[x, bottom + 1]:
        bottom += 1
    return top, bottom - top + 1


def fit_neck(path, point):
    head = Image.open(path).convert("RGBA")
    head = head.crop(solid(head).getbbox())
    _, core = band_at(head, 3)
    k = 2 / core  # radii per pixel
    spec = dict(neckX=point, headLength=round(head.width * k, 6),
                snout=round((1 - point) * head.width * k - 1, 2), headSquash=1.0)
    return head, spec


def fit_tube_tail(path, overlap):
    tail = Image.open(path).convert("RGBA")
    tail = tail.crop(solid(tail).getbbox())
    _, core = band_at(tail, tail.width - 4)
    radius = core / 2
    spec = dict(tailX=round((tail.width - overlap * radius) / tail.width, 6), tailR=round(radius / tail.width, 6),
                tailSquash=1.0)
    return tail, spec


def fit_tube(path, upscale):
    tile = Image.open(path).convert("RGBA")
    a = solid(tile)
    left, top, right, bottom = a.getbbox()
    tile = tile.crop((0, top, tile.width, bottom))  # keep the full width: the art repeats across it
    heights = column_heights(solid(tile))
    # The core band (outline to outline) is the narrowest column; spikes and fins stick out past it.
    core = min(h for h in heights if h)
    x = heights.index(core)
    px = solid(tile).load()
    core_top = next(y for y in range(tile.height) if px[x, y])
    spec = dict(tubeTop=round(core_top / tile.height, 6), tubeBottom=round((core_top + core) / tile.height, 6),
                tubeCoreW=core / tile.width)
    if upscale > 1:
        tile = tile.resize((tile.width * upscale, tile.height * upscale), Image.Resampling.NEAREST)
    return tile, spec


def tube_start(spec, plates):
    """Where the strip's first joint sits, as a share of the tile width before the head point (0 or negative), so a
    joint lands exactly at the back edge of a head built from the same plates."""
    behind = spec["neckX"] * spec["headLength"]   # radii from the head point back to the head image's edge
    tiles = behind * spec["tubeCoreW"] / 2        # the same distance in tile widths (the core band is 2 radii)
    period = 1 / plates
    return round(tiles % period - period, 6)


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
        missing = [p for p in ("tail", "body") if not (SOURCE / f"{source_name}-{p}.png").exists()]
        if missing:
            print("skip", source_name, "- missing", ", ".join(missing))
            continue
        if source_name in NECK_FIT:
            head, spec = fit_neck(path, **NECK_FIT[source_name])
        else:
            head, spec = fit_head(path)
        if source_name in TAIL_FIT:
            tail, tspec = fit_tube_tail(SOURCE / f"{source_name}-tail.png", **TAIL_FIT[source_name])
        else:
            tail, tspec = fit_tail(SOURCE / f"{source_name}-tail.png")
        spec.update(tspec)
        if source_name in TUBE:
            tube = TUBE[source_name]
            body, bspec = fit_tube(SOURCE / f"{source_name}-body.png", tube["upscale"])
            spec.update(bspec)
            if "plates" in tube:
                spec["tubeStart"] = tube_start(spec, tube["plates"])
            del spec["tubeCoreW"]
        else:
            body = fit_body(SOURCE / f"{source_name}-body.png")
        body_limit = 1024 if source_name in TUBE else 384
        for part, image, limit in (("head", head, 768), ("body", body, body_limit), ("tail", tail, 768)):
            image.thumbnail((limit, limit), Image.Resampling.LANCZOS)
            image.save(RES / f"{part}_{name}.webp", "WEBP", lossless=True, method=6)
        specs[name] = spec
    GEOMETRY.write_text(json.dumps(specs, indent=2) + "\n")
    return specs


if __name__ == "__main__":
    for name, spec in prepare().items():
        print(name, spec)
