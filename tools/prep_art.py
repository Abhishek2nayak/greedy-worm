#!/usr/bin/env python3
"""Resize full-size art from art/source/ into game-ready WebP files in res/drawable-nodpi/.

Run from the repo root:  python3 tools/prep_art.py [stem ...]   (no stems = rebuild everything)
The rule for each file comes from its name prefix. Head, body and tail sprites keep their canvas uncropped,
because the renderer's anchor points (paint/SkinSprites.kt) are fractions of that canvas. Buttons and panels become
nine-patches in drawable-xxhdpi so they stretch to any width without squashing their rounded ends.
"""
import pathlib
import sys

import numpy as np
from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parent.parent
SRC = ROOT / "art" / "source"
OUT = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi"
NINE_OUT = ROOT / "app" / "src" / "main" / "res" / "drawable-xxhdpi"

BUTTON_HEIGHT = 156  # 52dp at xxhdpi, the common button; taller ones stretch through the middle band
BUTTON_ASPECT = 3.0
BUTTON_RADIUS = 0.28  # of the height
DISABLED_FROM = "button_skins"
PANEL_WIDTH = 540

# A background nine-patch sets its view's minimum width to its own width, so short chips need a short bitmap.
# source stem -> (output stem, height px, aspect, side padding as a fraction of the width). Built in addition to the full-size button.
CHIP_VARIANTS = {
    "button_gold": ("chipbg_on", 100, 2.6, 0.15),
    "button_violet": ("chipbg_off", 100, 2.6, 0.15),
}

ITEM_FILL = 0.88  # paint/Art.kt ITEM_FILL
ICON_FILL = 0.94  # paint/Art.kt ICON_FILL


# Generated art comes on a flat green (#00FF00) backdrop because the image tools can't export transparency. Pixels close
# to the backdrop colour (sampled from the corners) become transparent, with a soft ramp so outlines keep their
# anti-aliasing, and the green that bleeds into those edge pixels is pulled back out. Matching by distance to the
# backdrop rather than by "greenness" keeps genuinely green art (a mint head, a green chili) opaque.
KEY_CLEAR = 70.0
KEY_SOLID = 120.0


def keyed(im: Image.Image) -> Image.Image:
    rgba = np.asarray(im.convert("RGBA"), dtype=np.float32)
    h, w = rgba.shape[:2]
    corners = np.array([rgba[2, 2], rgba[2, w - 3], rgba[h - 3, 2], rgba[h - 3, w - 3]])
    bg = np.median(corners[:, :3], axis=0)
    if corners[:, 3].min() < 250 or bg[1] < 180 or bg[1] - max(bg[0], bg[2]) < 120:
        return im.convert("RGBA")  # already transparent, or not a green-screen image
    rgb = rgba[..., :3]
    dist = np.sqrt(((rgb - bg) ** 2).sum(axis=2))
    alpha = np.clip((dist - KEY_CLEAR) / (KEY_SOLID - KEY_CLEAR), 0.0, 1.0)
    edge = alpha < 1.0
    rb = np.maximum(rgb[..., 0], rgb[..., 2])
    rgb[..., 1] = np.where(edge, np.minimum(rgb[..., 1], rb), rgb[..., 1])
    out = np.dstack([rgb, alpha * rgba[..., 3]]).round().astype(np.uint8)
    return Image.fromarray(out, "RGBA")


def padded_square(im: Image.Image, fill: float, size: int) -> Image.Image:
    box = im.getchannel("A").point(lambda a: 255 if a > 8 else 0).getbbox()
    im = im.crop(box)
    side = int(max(im.size) / fill)
    canvas = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    canvas.paste(im, ((side - im.width) // 2, (side - im.height) // 2))
    return canvas.resize((size, size), Image.LANCZOS)


def to_width(im: Image.Image, width: int) -> Image.Image:
    return im.resize((width, round(im.height * width / im.width)), Image.LANCZOS)


def cropped(im: Image.Image) -> Image.Image:
    return im.crop(im.getchannel("A").point(lambda a: 255 if a > 8 else 0).getbbox())


# Nine-patch: a 1px border whose black runs mark the stretchable band (top, left) and the content area (bottom, right).
def nine_patch(im: Image.Image, stretch_x, stretch_y, content_x, content_y) -> Image.Image:
    w, h = im.size
    out = Image.new("RGBA", (w + 2, h + 2), (0, 0, 0, 0))
    out.paste(im, (1, 1))
    black = (0, 0, 0, 255)
    for x in range(round(w * stretch_x[0]), round(w * stretch_x[1])):
        out.putpixel((x + 1, 0), black)
    for y in range(round(h * stretch_y[0]), round(h * stretch_y[1])):
        out.putpixel((0, y + 1), black)
    for x in range(round(w * content_x[0]), round(w * content_x[1])):
        out.putpixel((x + 1, h + 1), black)
    for y in range(round(h * content_y[0]), round(h * content_y[1])):
        out.putpixel((w + 1, y + 1), black)
    return out


# The generated art is a full pill, which bulges when squeezed into a short button. Rebuild it as a rounded rectangle
# from the art's own colours: its centre column gives the top-to-bottom shading and its middle row the shading in
# from the sides.
def button(im: Image.Image, height: int = BUTTON_HEIGHT, aspect: float = BUTTON_ASPECT, side_pad: float = 0.0) -> Image.Image:
    art = np.asarray(cropped(im), dtype=np.float32)
    ah, aw = art.shape[:2]
    k = 4
    h = height * k
    w = round(h * aspect)
    r = h * BUTTON_RADIUS
    column = art[:, aw // 2]
    profile = np.stack([np.interp(np.linspace(0, ah - 1, h), np.arange(ah), column[:, c]) for c in range(4)], axis=1)
    ys, xs = np.mgrid[0:h, 0:w].astype(np.float32)
    qx = np.abs(xs + 0.5 - w / 2) - (w / 2 - r)
    qy = np.abs(ys + 0.5 - h / 2) - (h / 2 - r)
    outside = np.hypot(np.maximum(qx, 0), np.maximum(qy, 0)) + np.minimum(np.maximum(qx, qy), 0) - r
    depth = -outside
    rows = ys.astype(int)
    edge = np.clip(np.where(ys < h / 2, depth, h - 1 - depth), 0, h - 1).astype(int)
    soft = np.clip(depth / (h * 0.14), 0, 1)
    rgb = profile[rows, :3] * (0.82 + 0.18 * soft * soft * (3 - 2 * soft))[..., None]
    rim = depth < h * 0.035
    rgb[rim] = profile[edge[rim], :3]
    # A soft white gloss across the upper part, inset from the rim.
    gx = np.clip((np.minimum(xs, w - 1 - xs) - r * 0.45) / (r * 0.6), 0, 1)
    gy = np.clip(1 - (ys - h * 0.09) / (h * 0.33), 0, 1) * (ys > h * 0.09)
    gloss = (gx * gy * 0.38)[..., None]
    rgb = rgb * (1 - gloss) + 255 * gloss
    alpha = np.clip(depth / k + 0.5, 0, 1) * 255
    out = np.dstack([np.clip(rgb, 0, 255), alpha]).astype(np.uint8)
    im = Image.fromarray(out, "RGBA").resize((w // k, h // k), Image.LANCZOS)
    end = (BUTTON_RADIUS * 1.6) / aspect
    pad = side_pad or (BUTTON_RADIUS * 0.8) / aspect
    return nine_patch(im, (end, 1 - end), (0.42, 0.58), (pad, 1 - pad), (0.1, 0.84))


# Square 3D tiles (Skins / Studio / Shop). Corners stay fixed and the middle stretches, so the gloss on top and the dark lip
# underneath keep their look at any size; the lower part of the content box is left out so labels clear the lip.
def slab(im: Image.Image) -> Image.Image:
    im = cropped(im).resize((288, 288), Image.LANCZOS)
    return nine_patch(im, (0.4, 0.6), (0.4, 0.6), (0.1, 0.9), (0.1, 0.78))


def disabled(im: Image.Image) -> Image.Image:
    a = np.asarray(im, dtype=np.float32)
    grey = a[..., :3].mean(axis=2, keepdims=True)
    a[..., :3] = (grey * 0.75 + a[..., :3] * 0.1) * 0.8 + 20
    a[0, :, :] = np.asarray(im)[0]
    a[-1, :, :] = np.asarray(im)[-1]
    a[:, 0, :] = np.asarray(im)[:, 0]
    a[:, -1, :] = np.asarray(im)[:, -1]
    return Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGBA")


def panel(im: Image.Image) -> Image.Image:
    im = to_width(cropped(im), PANEL_WIDTH)
    return nine_patch(im, (0.2, 0.8), (0.3, 0.7), (0.08, 0.92), (0.1, 0.9))


# Cross-fades the tile with a copy shifted by half a tile, so the edges match up and it repeats without seams.
def seamless(im: Image.Image, size: int) -> Image.Image:
    side = min(im.size)
    left = (im.width - side) // 2
    top = (im.height - side) // 2
    side -= side % 2
    a = im.convert("RGB").crop((left, top, left + side, top + side))
    h = side // 2
    b = Image.new("RGB", a.size)
    for y0 in (0, h):
        for x0 in (0, h):
            b.paste(a.crop((x0, y0, x0 + h, y0 + h)), ((x0 + h) % side, (y0 + h) % side))
    mask = Image.new("L", a.size)
    px = mask.load()
    for y in range(side):
        fy = 1 - abs(2 * y / (side - 1) - 1)
        for x in range(side):
            fx = 1 - abs(2 * x / (side - 1) - 1)
            t = min(1.0, min(fx, fy) * 3)
            px[x, y] = round(255 * t * t * (3 - 2 * t))
    return Image.composite(a, b, mask).resize((size, size), Image.LANCZOS)


def prepare(path: pathlib.Path) -> Image.Image:
    im = keyed(Image.open(path))
    name = path.stem
    if name.startswith(("food_", "bottle_")):
        return padded_square(im, ITEM_FILL, 256)
    if name.startswith("pic_"):
        return padded_square(im, ICON_FILL, 384)
    if name.startswith("icon_"):
        return padded_square(im, ICON_FILL, 160)
    if name.startswith("body_"):
        side = max(im.size)
        canvas = Image.new("RGBA", (side, side), (0, 0, 0, 0))
        canvas.paste(im, ((side - im.width) // 2, (side - im.height) // 2))
        return canvas.resize((256, 256), Image.LANCZOS)
    if name.startswith(("head_", "tail_")):
        return to_width(im, 512)
    if name.startswith("card_"):
        box = im.getchannel("A").point(lambda a: 255 if a > 8 else 0).getbbox()
        return to_width(im.crop(box), 600)
    if name.startswith("menu_"):
        return to_width(im.convert("RGB"), 1920)
    if name.startswith("floor_"):
        return seamless(im, 512)
    raise SystemExit(f"No rule for {path.name}")


SKINS = ROOT / "art" / "skins"
SKIN_PARTS = {"head": 512, "motif": 256, "edge": 256, "card": 600}


# Sticker skins: art/skins/<key>/{head,motif,edge,card}.png -> drawable-nodpi/skin_<key>_<part>.webp, each cropped
# to its art. The renderer measures the head's neck from the cropped canvas itself (paint/StickerArt.kt), so no
# anchor numbers live here.
def prep_skins() -> None:
    for folder in sorted(p for p in SKINS.iterdir() if p.is_dir() and not p.name.startswith("_")):
        for part, size in SKIN_PARTS.items():
            src = folder / f"{part}.png"
            if not src.exists():
                continue
            im = keyed(Image.open(src))
            if part == "card":
                im = to_width(im.convert("RGB"), size)
            else:
                im = cropped(im)
                k = size / max(im.size)
                im = im.resize((round(im.width * k), round(im.height * k)), Image.LANCZOS)
            out = OUT / f"skin_{folder.name}_{part}.webp"
            im.save(out, "WEBP", quality=90, method=6)
            print(f"{src.relative_to(ROOT)} -> {out.relative_to(ROOT)} {im.size} ({out.stat().st_size // 1024} KB)")


def main() -> None:
    if "--skins" in sys.argv:
        prep_skins()
        return
    only = {a for a in sys.argv[1:] if not a.startswith("--")}  # optional: file stems to rebuild; default is everything
    files = sorted(SRC.glob("*.png"))
    if not files:
        sys.exit(f"Nothing to do in {SRC}")
    NINE_OUT.mkdir(exist_ok=True)
    for path in files:
        if only and path.stem not in only:
            continue
        if path.stem.startswith(("button_", "panel_", "slab_")):
            im = Image.open(path).convert("RGBA")
            out = NINE_OUT / f"{path.stem}.9.png"
            nine = button(im) if path.stem.startswith("button_") else slab(im) if path.stem.startswith("slab_") else panel(im)
            nine.save(out, optimize=True)
            if path.stem in CHIP_VARIANTS:
                name, height, aspect, side = CHIP_VARIANTS[path.stem]
                button(im, height, aspect, side).save(NINE_OUT / f"{name}.9.png", optimize=True)
                print(f"  + {name}.9.png")
            if path.stem == DISABLED_FROM:
                disabled(nine).save(NINE_OUT / "button_off.9.png", optimize=True)
        else:
            out = OUT / f"{path.stem}.webp"
            prepare(path).save(out, "WEBP", quality=90, method=6)
        print(f"{path.name} -> {out.relative_to(ROOT)} ({out.stat().st_size // 1024} KB)")


if __name__ == "__main__":
    main()
