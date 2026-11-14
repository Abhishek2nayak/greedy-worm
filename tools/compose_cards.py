#!/usr/bin/env python3
"""Lays a painted skin's sprites along a curve the way paint/SkinSprites.kt does in game; writes shop cards or a preview.

Run from the repo root:
  python3 tools/compose_cards.py card              # rewrites res/drawable-nodpi/card_<name>.webp
  python3 tools/compose_cards.py preview out.png   # one sheet with every skin, for checking proportions
Keep SPECS in step with SkinSprites.pixel(): headLength = neckLength * HEAD_FIT / skull.
"""
import math
import pathlib
import sys
from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi"
mode = sys.argv[1] if len(sys.argv) > 1 else "card"
OUT = sys.argv[2] if mode == "preview" else RES

HEAD_FIT = 1.1  # SkinSprites.HEAD_FIT


def spec(neckX, neckLength, skull, tailX, tailR):
    return dict(headNeckX=neckX, headLength=neckLength * HEAD_FIT / skull, headBack=1.0, bodyCore=0.962,
                pieceGap=0.9, tailCoreX=tailX, tailCoreR=tailR)


SPECS = {
    "bijli": spec(0.023, 2.911, 1.272, 0.76, 0.236),
    "galaxy": spec(0.021, 2.967, 1.292, 0.766, 0.23),
    "baby": spec(0.021, 3.226, 1.31, 0.765, 0.231),
    "surya": spec(0.02, 3.639, 1.44, 0.831, 0.165),
}


def place(canvas, img, ax, ay, scale, angle, x, y):
    w, h = img.size
    im = img.resize((max(1, round(w * scale)), max(1, round(h * scale))), Image.LANCZOS)
    ax *= scale
    ay *= scale
    # rotate about the anchor: pad so the anchor is the centre
    W, H = im.size
    side = int(2 * max(ax, W - ax, ay, H - ay)) + 2
    pad = Image.new("RGBA", (side, side))
    pad.paste(im, (int(side / 2 - ax), int(side / 2 - ay)))
    rot = pad.rotate(-math.degrees(angle), resample=Image.BICUBIC)
    canvas.alpha_composite(rot, (int(x - side / 2), int(y - side / 2)))


def worm(name, W, H, r, n, wave):
    s = SPECS[name]
    head = Image.open(f"{RES}/head_{name}.webp")
    body = Image.open(f"{RES}/body_{name}.webp")
    tail = Image.open(f"{RES}/tail_{name}.webp")
    step = 0.6 * r
    pts = []
    x0 = W * 0.82
    for i in range(n):
        x = x0 - i * step * 0.97
        y = H / 2 + math.sin(i * wave) * H * 0.18
        pts.append((x, y))
    c = Image.new("RGBA", (W, H))
    lx, ly = pts[-1]
    px, py = pts[-2]
    away = math.atan2(ly - py, lx - px)
    place(c, tail, s["tailCoreX"] * tail.width, tail.height / 2, r / (s["tailCoreR"] * tail.width), away + math.pi, lx, ly)
    gap = s["pieceGap"] / 0.6
    j = math.ceil((n - 1) / gap) - 1
    while j >= 0:
        f = j * gap
        k = int(f)
        k2 = min(k + 1, n - 1)
        t = f - k
        x = pts[k][0] + (pts[k2][0] - pts[k][0]) * t
        y = pts[k][1] + (pts[k2][1] - pts[k][1]) * t
        ang = math.atan2(pts[max(k - 1, 0)][1] - pts[k2][1], pts[max(k - 1, 0)][0] - pts[k2][0])
        place(c, body, body.width / 2, body.height / 2, r * 2 / (s["bodyCore"] * body.width), ang, x, y)
        j -= 1
    hx, hy = pts[0]
    hd = math.atan2(pts[0][1] - pts[1][1], pts[0][0] - pts[1][0])
    bx = hx - math.cos(hd) * r * s["headBack"]
    by = hy - math.sin(hd) * r * s["headBack"]
    place(c, head, s["headNeckX"] * head.width, head.height / 2, r * s["headLength"] / head.width, hd, bx, by)
    return c


if mode == "preview":
    rows = []
    for name in SPECS:
        rows.append(worm(name, 1100, 300, 34, 40, 0.16))
    sheet = Image.new("RGBA", (1100, 300 * len(rows)), (24, 26, 38, 255))
    for i, im in enumerate(rows):
        sheet.alpha_composite(im, (0, 300 * i))
    sheet.save(OUT)
else:
    for name in SPECS:
        worm(name, 600, 273, 30, 24, 0.22).save(f"{OUT}/card_{name}.webp", "WEBP", quality=90, method=6)
