#!/usr/bin/env python3
"""Builds one skin from art/skins/<name>/ into godot-snake/skins/<name>/ (docs/SKIN_STANDARD.md).

    python3 tools/skin_build.py raja_bagh [--check]

Source files (art/skins/<name>/source/): body.png, head_master.png and the head variants v_*.png (each an edit of
the master). skin.yaml sits next to source/. Output: body.png (strip, height 256), face.png (atlas of trimmed face
layers on a 512 head canvas), skin.json (data + atlas rects) and BUILD_REPORT.txt.

Every check prints PASS, FIXED (repaired automatically), FLAG (needs a decision or new art) or MISSING.
--check runs the checks and writes nothing.
"""
import json
import sys
from pathlib import Path

import numpy as np
import yaml
from PIL import Image, ImageFilter

ROOT = Path(__file__).resolve().parent.parent
STRIP_H = 256
HEAD = 512
HEAD_R = 200.0
SEAM_MAX = 6.0
SYM_MAX = 0.10
ASPECT_MIN, ASPECT_MAX = 3.5, 8.0
ATLAS_W = 1024

# Layer name -> (variant file, base to diff against, region). Regions are on the 512 canvas, head facing +X.
EYE_LAYERS = {
    "eyes_closed": "v_eyes_closed",
    "eyes_happy": "v_eyes_happy",
    "eyes_angry": "v_eyes_angry",
    "eyes_wide": "v_eyes_wide",
    "eyes_x": "v_eyes_x",
}
REQUIRED = ["v_no_face", "v_no_pupils"] + list(EYE_LAYERS.values()) + ["v_mouth_open"]

report = []
# Source art may face down (head at the bottom: the pose image models draw best, like a portrait). The engine's
# canvas faces +X, so such art is turned a quarter counter-clockwise on load (bottom -> right). skin.yaml: facing.
FACING = {"right": 0, "down": 90, "left": 180, "up": 270}
_turn = 0


def note(status, what, detail=""):
    report.append((status, what, detail))
    print(f"  {status:8} {what}" + (f": {detail}" if detail else ""))


def rgba(path):
    im = Image.open(path)
    mode = im.mode
    im = im.convert("RGBA")
    if _turn:
        im = im.rotate(_turn, expand=True)
    return mode, np.array(im).astype(np.float32)


def lum(a):
    return a[..., 0] * 0.299 + a[..., 1] * 0.587 + a[..., 2] * 0.114


# --- Body ---------------------------------------------------------------------------------------------------------

def build_body(src, out, check):
    mode, a = rgba(src)
    alpha = a[..., 3]
    rows = np.where((alpha > 20).mean(1) > 0.5)[0]
    if len(rows) == 0:
        note("FLAG", "body", "no opaque band found")
        return None
    band = a[rows.min(): rows.max() + 1]
    h, w = band.shape[:2]
    aspect = w / h
    if ASPECT_MIN <= aspect <= ASPECT_MAX:
        note("PASS", "body length", f"{aspect:.2f} body-widths per strip")
    else:
        note("FLAG", "body length", f"{aspect:.2f} widths per strip, allowed {ASPECT_MIN:.0f}-{ASPECT_MAX:.0f}")
    full = (band[..., 3] > 20).mean()
    note("PASS" if full > 0.97 else "FLAG", "body fills the band", f"{full * 100:.1f}% opaque")

    seam = np.abs(band[:, 0, :3] - band[:, -1, :3]).mean()
    if seam <= SEAM_MAX:
        note("PASS", "body seam", f"edge difference {seam:.1f}/255")
    else:
        # Wrap the strip onto itself: the last eighth fades smoothly into what follows the start, then that start
        # region is dropped, so the end flows into the beginning with no hard line.
        k = max(8, w // 8)
        head = band[:, :k].copy()
        t = np.linspace(0, 1, k)[None, :, None]
        t = t * t * (3 - 2 * t)
        band[:, w - k:] = band[:, w - k:] * (1 - t) + head * t
        band = band[:, k:]
        w = band.shape[1]
        note("FIXED", "body seam", f"edge difference {seam:.1f}/255, ends cross-faded")
    return finish_strip(band, out, check)


def finish_strip(band, out, check, core_h=None):
    """Balances the light top/bottom, scales the strip to STRIP_H and saves it. core_h: rows of the body itself when
    the strip also carries a fringe margin (segment skins); the strip then repeats every w / core_h body widths."""
    h, w = band.shape[:2]
    core_h = core_h or h
    # Rotation-safe light: the luminance profile across the band must mirror top/bottom. Fix by scaling each row
    # toward the mirrored average, which keeps the pattern and colours and only moves the light.
    prof = lum(band).mean(1)
    asym = np.abs(prof - prof[::-1]).mean() / max(prof.mean(), 1e-3)
    if asym <= SYM_MAX:
        note("PASS", "body light symmetric", f"{asym * 100:.1f}% top/bottom difference")
    else:
        target = (prof + prof[::-1]) * 0.5
        gain = np.clip(target / np.maximum(prof, 1.0), 0.6, 1.6)
        band[..., :3] = np.clip(band[..., :3] * gain[:, None, None], 0, 255)
        after = lum(band).mean(1)
        asym2 = np.abs(after - after[::-1]).mean() / max(after.mean(), 1e-3)
        note("FIXED", "body light symmetric", f"{asym * 100:.1f}% -> {asym2 * 100:.1f}% (rows re-balanced)")

    out_w = int(round(w * STRIP_H / h))
    img = Image.fromarray(band.astype(np.uint8), "RGBA").resize((out_w, STRIP_H), Image.LANCZOS)
    if not check:
        img.save(out / "body.png")
        # The strip repeats along the worm: keep it lossless (the project default is lossy WebP, which roughens the
        # wrap edge). Godot fills in the other import settings the first time it sees the file.
        imp = out / "body.png.import"
        if not imp.exists():
            imp.write_text('[remap]\n\nimporter="texture"\ntype="CompressedTexture2D"\n\n[params]\n\ncompress/mode=0\n')
    return {"strip_widths": round(w / core_h, 4), "fringe": round(h / core_h - 1.0, 4), "size": [out_w, STRIP_H],
            "image": img}


# --- Body from one segment (recipe v2) ------------------------------------------------------------------------------
# The artist draws ONE plate (segment.png, optional segment_b.png). Art faces down, so in the source the tail is up and
# the head is down; after the turn the head is +X. Plates are stacked tail to head with overlap, each plate drawn over
# the one behind it, so their rounded tail-side edges show like real scales. A strip of N plates (N a multiple of the
# pattern) is cut from an endless row, so it repeats with no seam by construction.
SEG_TARGET_WIDTHS = 6.0


STAMP_PX = 256   # plate atlas: pixels per body width
STAMP_PAD = 0.06  # transparent margin on each side of a plate, in body widths (no bleeding between cells)


def build_stamp(plates, pattern, cols, top, hgt, core_h, pitch, out, check):
    """Stamped body (SKIN_STANDARD §3b): the plates themselves, side by side in one atlas, for the renderer to draw
    one rotated quad per plate along the worm (Little Big Snake style: plates fan open on the outside of a bend)."""
    keys = [k for k in dict.fromkeys(pattern)]
    pad = int(round(STAMP_PAD * core_h))
    cells = []
    for k in keys:
        a = plates[k]
        cell = np.zeros((hgt, cols.max() - cols.min() + 1 + 2 * pad, 4), np.float32)
        y0, y1 = max(0, top), min(a.shape[0], top + hgt)
        cell[y0 - top: y1 - top, pad: pad + cols.max() - cols.min() + 1] = a[y0:y1, cols.min(): cols.max() + 1]
        cells.append(cell)
    atlas = np.concatenate(cells, 1)
    scale = STAMP_PX / core_h
    cw = int(round(cells[0].shape[1] * scale))
    img = Image.fromarray(atlas.astype(np.uint8), "RGBA").resize((cw * len(cells), int(round(hgt * scale))), Image.LANCZOS)
    if not check:
        img.save(out / "plates.png")
        imp = out / "plates.png.import"
        if not imp.exists():
            imp.write_text('[remap]\n\nimporter="texture"\ntype="CompressedTexture2D"\n\n[params]\n\ncompress/mode=0\nmipmaps/generate=true\n')
    meta = {"atlas": "plates.png", "cells": len(cells), "stride": round(pitch / core_h, 4), "tail": -1,
            "len": round(cells[0].shape[1] / core_h, 4), "across": round(hgt / core_h, 4),
            "pattern": [keys.index(k) for k in pattern]}
    note("PASS", "stamp", f"{len(cells)} plate(s) {img.width // len(cells)}x{img.height}px, one every {meta['stride']} body widths")
    return meta, img


# --- Disc skins (snake-skin-kit, Worms Zone style) ----------------------------------------------------------------
# body_0.png, body_1.png ... (round discs), optional tail.png; kit canvas: part radius KIT_R px at the centre, art facing
# up (skin.yaml facing: up). The renderer stamps one disc every `stride` body widths, head-ward discs on top.
KIT_R = 110.0


def build_disc(src, disc, out, check):
    bodies = []
    for k in range(8):
        f = src / f"body_{k}.png"
        if f.exists():
            bodies.append(rgba(f)[1])
    if not bodies:
        note("MISSING", "body_0.png", "disc skins need at least one disc")
        return None
    cells = list(bodies)
    tail = -1
    if disc.get("tail", True) and (src / "tail.png").exists():
        tail = len(cells)
        cells.append(rgba(src / "tail.png")[1])
    if any(c.shape != cells[0].shape for c in cells):
        note("FLAG", "disc sizes", "every disc / tail image must be the same size")
        return None
    kr = KIT_R * cells[0].shape[1] / 256.0
    core = 2.0 * kr
    scale = STAMP_PX / core
    cw = int(round(cells[0].shape[1] * scale))
    ims = [Image.fromarray(c.astype(np.uint8), "RGBA").resize((cw, cw), Image.LANCZOS) for c in cells]
    atlas = Image.new("RGBA", (cw * len(ims), cw), (0, 0, 0, 0))
    for i, im in enumerate(ims):
        atlas.paste(im, (i * cw, 0))
    pattern = [int(k) for k in disc.get("pattern", [0])]
    if any(k < 0 or k >= len(bodies) for k in pattern):
        note("FLAG", "disc pattern", f"pattern uses a disc that doesn't exist ({len(bodies)} found)")
        return None
    stride = float(disc.get("stride", 0.32))
    if disc.get("beads"):
        # Worm category (bead chains, WORMS_hilarious.md): each bead's picture must show, so beads sit further apart.
        note("PASS" if 0.45 <= stride <= 0.75 else "FLAG", "bead stride", f"{stride} body widths (0.55-0.65 shows each bead's picture)")
    else:
        note("PASS" if 0.2 <= stride <= 0.45 else "FLAG", "disc stride", f"{stride} body widths (0.23 = kit preview look)")
    if not check:
        atlas.save(out / "plates.png")
        imp = out / "plates.png.import"
        if not imp.exists():
            imp.write_text('[remap]\n\nimporter="texture"\ntype="CompressedTexture2D"\n\n[params]\n\ncompress/mode=0\nmipmaps/generate=true\n')
    meta = {"atlas": "plates.png", "cells": len(ims), "stride": stride, "len": round(cells[0].shape[1] / core, 4),
            "across": round(cells[0].shape[0] / core, 4), "pattern": pattern, "tail": tail}
    note("PASS", "discs", f"{len(bodies)} disc(s){' + tail' if tail >= 0 else ''}, pattern {pattern}")
    return {"strip_widths": 4.0, "fringe": 0.0, "stamp": meta, "stamp_image": atlas, "image": atlas}


def build_kit_head(src, out, check, eye_shift=0.10):
    """Kit head: head.png (empty sockets), eyeballs.png (both whites, drawn `eye_shift` units forward: 0.1 for kit v3,
    0 for scale skins whose eyes already sit on the sockets), pupil.png (one drawn at the middle of each eye white;
    (±0.45, 0.24) if that can't be found); optional eye mood sprites on the eyeballs canvas. Mapped onto our 512 face
    canvas."""
    if not (src / "head.png").exists():
        note("MISSING", "head.png")
        return None
    _, head = rgba(src / "head.png")
    kr = KIT_R * head.shape[1] / 256.0
    c = head.shape[1] / 2.0
    # After the turn (facing up -> right), "forward" is +x in the image and the kit's left/right is the image's y.
    def at(a, fwd, side=0.0):
        return normalise(a, c - fwd * kr, c - side * kr, kr)
    layers = {"base": at(head, 0.0)}
    eye_files = {"eyes_open": "eyeballs.png", "eyes_closed": "eyes_closed.png", "eyes_happy": "eyes_happy.png",
                 "eyes_angry": "eyes_angry.png", "eyes_wide": "eyes_wide.png", "eyes_x": "eyes_x.png"}
    for lname, fname in eye_files.items():
        if (src / fname).exists():
            layers[lname] = at(rgba(src / fname)[1], eye_shift)
    if (src / "pupil.png").exists():
        pu = rgba(src / "pupil.png")[1]
        spots = [(0.24 + eye_shift - 0.10, 0.45), (0.24 + eye_shift - 0.10, -0.45)]
        if (src / "eyeballs.png").exists():
            # The middle of each eye white, in kit units (forward, side) from the canvas centre. The image is already
            # turned (forward = +x), so the two eyes are the upper and lower halves.
            ea = rgba(src / "eyeballs.png")[1][..., 3] > 40
            ec = ea.shape[1] / 2.0
            found = []
            for half in (slice(0, ea.shape[0] // 2), slice(ea.shape[0] // 2, ea.shape[0])):
                ys, xs = np.nonzero(ea[half, :])
                if len(xs) > 50:
                    ys = ys + half.start
                    found.append(((xs.mean() - ec) / kr + eye_shift, (ys.mean() - ec) / kr))
            if len(found) == 2:
                spots = found
                note("PASS", "pupils", "placed at the eye centres " + ", ".join(f"({sd:+.2f}, {fw:.2f})" for fw, sd in found))
        # pupil.png is drawn centred: move its middle onto each spot.
        layers["pupils"] = np.maximum(*[at(pu, fw, sd) for fw, sd in spots])
    # Mouth: either a ready layer (mouth.png / mouth_open.png, transparent except the mouth) or a whole head with the
    # mouth drawn in (head_mouth.png closed, head_mouth_open.png open: edits of head.png). From a whole head only what
    # changed against head.png in the front part of the head is kept, so a slightly redrawn back of the head is ignored.
    # The engine fades mouth_open in and mouth_closed out while the worm eats, gasps or is knocked out.
    h, w = head.shape[:2]
    front = np.broadcast_to(np.arange(w)[None, :] > c + 0.30 * kr, (h, w))
    for lname, layer_file, whole_file in (("mouth_closed", "mouth.png", "head_mouth.png"),
                                          ("mouth_open", "mouth_open.png", "head_mouth_open.png")):
        if (src / layer_file).exists():
            layers[lname] = at(rgba(src / layer_file)[1], 0.0)
        elif (src / whole_file).exists():
            v = rgba(src / whole_file)[1]
            if v.shape != head.shape:
                note("FLAG", whole_file, f"size {v.shape[1]}x{v.shape[0]} differs from head.png; skipped")
                continue
            d = np.abs(v[..., :3] * v[..., 3:] / 255.0 - head[..., :3] * head[..., 3:] / 255.0).mean(2) \
                + np.abs(v[..., 3] - head[..., 3]) * 0.5
            m = soft_mask(d, 22, 5, front, close=6)
            if m.max() < 0.5:
                note("FLAG", whole_file, "no change against head.png found in the front of the head; skipped")
                continue
            layers[lname] = at(layer_from(v, m), 0.0)
            note("PASS", lname, f"from {whole_file}")
    if "mouth_open" in layers and "mouth_closed" not in layers:
        note("FLAG", "mouth", "mouth_open without a closed mouth: head.png must show the closed mouth itself")
    missing = [k for k in eye_files if k not in layers] + ([] if "pupils" in layers else ["pupils"])
    note("PASS" if not missing else "FLAG", "kit face", f"{len(layers)} layers" + (f"; missing {', '.join(missing)} (engine falls back)" if missing else ""))
    return pack(layers, out, check)


def build_segments(src, seg, out, check, stamp=False):
    pattern = str(seg.get("pattern", "A")).upper()
    overlap = float(seg.get("overlap", 0.45))
    plates = {}
    for key, fname in (("A", "segment.png"), ("B", "segment_b.png")):
        if key in pattern:
            if not (src / fname).exists():
                note("MISSING", fname, f"needed by pattern {pattern}")
                return None
            plates[key] = rgba(src / fname)[1]
    a = plates["A"]
    if any(p.shape != a.shape for p in plates.values()):
        note("FLAG", "segment sizes", "segment_b.png must be the same size as segment.png")
        return None
    alpha = a[..., 3] > 20
    rows, cols = np.where(alpha.any(1))[0], np.where(alpha.any(0))[0]
    if len(rows) == 0:
        note("FLAG", "segment", "empty image")
        return None
    # Core = rows that are mostly plate; fringe rows hold only spikes / legs, which cover little of the plate length.
    plen = cols.max() - cols.min() + 1
    cover = alpha[:, cols.min(): cols.max() + 1].mean(1)
    core = np.where(cover > 0.6)[0]
    if len(core) == 0:
        note("FLAG", "segment", "no solid plate found")
        return None
    mid = (core.min() + core.max()) / 2.0
    core_h = core.max() - core.min() + 1
    half = max(mid - rows.min(), rows.max() - mid) + 1  # symmetric around the core, spikes included
    pitch = max(1, int(round(plen * (1.0 - overlap))))
    n = max(1, int(round(SEG_TARGET_WIDTHS * core_h / pitch / len(pattern)))) * len(pattern)
    length = n * pitch
    note("PASS", "segment", f"plate {plen}x{core_h}px, pitch {pitch}px, {n} plates per strip, pattern {pattern}")
    if (core.max() - core.min()) and abs(mid - a.shape[0] / 2.0) > a.shape[0] * 0.05:
        note("FIXED", "segment centre", f"plate centred across the body ({mid - a.shape[0] / 2.0:+.0f}px)")

    top = int(np.floor(mid - half))
    hgt = int(np.ceil(2 * half))
    canvas = Image.new("RGBA", (length + 2 * plen + 2 * pitch, hgt), (0, 0, 0, 0))
    left = plen + pitch  # canvas x of strip position 0
    for k in range(-(plen // pitch + 2), n + plen // pitch + 2):
        x = left + k * pitch - (cols.min())
        if x + a.shape[1] < 0 or x > canvas.width:
            continue
        im = Image.fromarray(plates[pattern[k % len(pattern)]].astype(np.uint8), "RGBA")
        layer = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
        layer.paste(im, (x, -top))
        canvas = Image.alpha_composite(canvas, layer)
    band = np.array(canvas).astype(np.float32)[:, left: left + length]
    cover = (band[..., 3] > 20).mean(1)
    rows_core = int(round(core_h))
    c0 = int(round(mid - top - core_h / 2.0))
    full = cover[c0: c0 + rows_core].mean()
    note("PASS" if full > 0.95 else "FLAG", "plates cover the body", f"{full * 100:.1f}% opaque (gaps: raise overlap)")
    fringe = hgt / core_h - 1.0
    note("PASS" if fringe <= 0.6 else "FLAG", "fringe", f"spikes reach {fringe * 100:.0f}% of the body width past it (max 60%)")
    res = finish_strip(band, out, check, core_h=core_h)
    if stamp:
        res["stamp"], res["stamp_image"] = build_stamp(plates, pattern, cols, top, hgt, core_h, pitch, out, check)
    return res


MASK_CHANNELS = {"emission": 0, "shine": 1, "height": 2, "clear": 3}


def build_mask(body_img, rules, out, check, fname="mask.png"):
    """Effect mask from colour rules in skin.yaml, e.g. mask: {shine: {hue: [41, 68], sat: 0.35, val: 0.5}}.
    hue in degrees (a range may wrap past 360), sat/val minimums 0..1. Channels: emission R, shine G, height B, clear A."""
    a = np.array(body_img.convert("RGBA")).astype(np.float32) / 255.0
    rgb = a[..., :3]
    mx, mn = rgb.max(2), rgb.min(2)
    sat = np.where(mx > 0, (mx - mn) / np.maximum(mx, 1e-6), 0)
    d = np.maximum(mx - mn, 1e-6)
    r, g, b = rgb[..., 0], rgb[..., 1], rgb[..., 2]
    hue = np.where(mx == r, ((g - b) / d) % 6, np.where(mx == g, (b - r) / d + 2, (r - g) / d + 4)) * 60
    mask = np.zeros(a.shape[:2] + (4,), np.float32)
    for name, rule in rules.items():
        if name not in MASK_CHANNELS:
            note("FLAG", "mask", f"unknown channel '{name}' (use {', '.join(MASK_CHANNELS)})")
            continue
        def pick(hr, smin, vmin):
            h0, h1 = hr
            inside = (hue >= h0) & (hue <= h1) if h0 <= h1 else (hue >= h0) | (hue <= h1)
            return inside & (sat >= smin) & (mx >= vmin) & (a[..., 3] > 0.5)

        sel = pick(rule.get("hue", [0, 360]), rule.get("sat", 0), rule.get("val", 0))
        # Optional two-step rule: `sel` seeds only on unmistakable pixels; specks are opened away, then it grows
        # `grow` px into neighbours that match the looser `grow_hue` range (so whole details fill in).
        if rule.get("grow"):
            im = Image.fromarray((sel * 255).astype(np.uint8), "L")
            if rule.get("open", 0):
                im = im.filter(ImageFilter.MinFilter(3)).filter(ImageFilter.MaxFilter(3))
            loose = pick(rule.get("grow_hue", rule.get("hue", [0, 360])), rule.get("grow_sat", 0), rule.get("grow_val", 0))
            cur = np.array(im) > 127
            for _ in range(int(rule["grow"])):
                grown = np.array(Image.fromarray((cur * 255).astype(np.uint8), "L").filter(ImageFilter.MaxFilter(3))) > 127
                cur = cur | (grown & loose)
            sel = cur
        ch = Image.fromarray((sel * 255).astype(np.uint8), "L").filter(ImageFilter.GaussianBlur(1.0))
        mask[..., MASK_CHANNELS[name]] = np.array(ch).astype(np.float32) / 255.0
        note("PASS", f"mask {name}", f"{sel.mean() * 100:.1f}% of the strip")
    if not check:
        Image.fromarray((mask * 255).astype(np.uint8), "RGBA").save(out / fname)
    return fname


# --- Head ---------------------------------------------------------------------------------------------------------

def disc_of(a, iters=4, tol=0.06):
    """Centre, radius and roundness of the head disc. Rays go out from the centre in 360 directions; the ones that
    leave the disc far from the median radius hit an ear, antenna, crest or whisker and are dropped, and a circle is
    fitted to the rest. So decorations never move or shrink the head. Roundness = share of directions on the circle."""
    m = a[..., 3] > 128
    ys, xs = np.nonzero(m)
    cx, cy = xs.mean(), ys.mean()
    th = np.linspace(0, 2 * np.pi, 360, endpoint=False)
    rs = np.arange(0, max(m.shape), 1.0)
    for _ in range(iters):
        px = (cx + np.cos(th)[:, None] * rs[None]).round().astype(int)
        py = (cy + np.sin(th)[:, None] * rs[None]).round().astype(int)
        ok = (px >= 0) & (py >= 0) & (px < m.shape[1]) & (py < m.shape[0])
        inside = np.zeros(px.shape, bool)
        inside[ok] = m[py[ok], px[ok]]
        r = np.argmin(inside, axis=1).astype(float)          # first exit: the disc edge, not a detached whisker
        med = np.median(r)
        keep = np.abs(r - med) < tol * med
        ex, ey = cx + np.cos(th[keep]) * r[keep], cy + np.sin(th[keep]) * r[keep]
        sol = np.linalg.lstsq(np.c_[2 * ex, 2 * ey, np.ones(keep.sum())], ex ** 2 + ey ** 2, rcond=None)[0]
        cx, cy = sol[0], sol[1]
        rad = np.sqrt(sol[2] + cx * cx + cy * cy)
    return cx, cy, rad, keep.mean()


def normalise(a, cx, cy, r):
    """Resample onto the 512 canvas with the disc at (256,256), radius 200."""
    f = HEAD_R / r
    im = Image.fromarray(a.astype(np.uint8), "RGBA")
    big = im.resize((max(1, int(round(im.width * f))), max(1, int(round(im.height * f)))), Image.LANCZOS)
    canvas = Image.new("RGBA", (HEAD, HEAD), (0, 0, 0, 0))
    canvas.paste(big, (int(round(HEAD / 2 - cx * f)), int(round(HEAD / 2 - cy * f))))
    return np.array(canvas).astype(np.float32)


def soft_mask(d, thr, grow, region, close=0):
    """Changed pixels inside `region`, grown by `grow` px; `close` fills holes so a feature comes out as one solid
    blob instead of a speckle of fur."""
    m = ((d > thr) & region).astype(np.uint8) * 255
    im = Image.fromarray(m, "L")
    if close:
        im = im.filter(ImageFilter.MaxFilter(close * 2 + 1)).filter(ImageFilter.MinFilter(close * 2 - 1))
    im = im.filter(ImageFilter.MaxFilter(grow * 2 + 1)).filter(ImageFilter.GaussianBlur(2.0))
    return np.array(im).astype(np.float32) / 255.0 * region


def layer_from(pixels, mask):
    out = pixels.copy()
    out[..., 3] = pixels[..., 3] * mask
    return out


def build_head(src_dir, out, check, extras):
    master_path = src_dir / "head_master.png"
    if not master_path.exists():
        note("MISSING", "head_master.png")
        return None
    _, master = rgba(master_path)
    cx, cy, r, round_share = disc_of(master)
    note("PASS" if round_share >= 0.6 else "FLAG", "head is round",
         f"{round_share * 100:.0f}% of the outline on one circle (ears, antenna, crest are the rest)")
    note("FIXED" if abs(master.shape[1] - HEAD) > 2 or abs(r / master.shape[1] - HEAD_R / HEAD) > 0.02 else "PASS",
         "head canvas", f"{master.shape[1]}px, disc {r * 2 / master.shape[1] * 100:.0f}% -> rescaled to 512 / 78%")

    variants = {}
    extra = extras[0] if extras else ""
    if len(extras) > 1:
        note("FLAG", "extras", f"only the first extra moves on its own ({extra}); the rest stay part of the head")
    for name in REQUIRED + ([f"v_no_{extra}"] if extra else []):
        p = src_dir / f"{name}.png"
        if not p.exists():
            note("MISSING", f"{name}.png")
            continue
        mode, a = rgba(p)
        if a.shape != master.shape:
            note("FLAG", f"{name}.png", f"size {a.shape[1]}x{a.shape[0]} differs from the master")
            continue
        if mode != "RGBA" or a[..., 3].min() > 250:
            a[..., 3] = master[..., 3]
            note("FIXED", f"{name}.png background", "no transparency; master outline applied")
        # Alignment: the variant must be an edit of the master, not a redraw.
        inside = master[..., 3] > 200
        d = np.abs(master[..., :3] - a[..., :3]).mean(2)
        front = np.zeros_like(inside)
        h, w = inside.shape
        front[int(h * 0.2): int(h * 0.8), int(w * 0.55):] = True
        back_diff = d[inside & ~front].mean()
        if extra and name == f"v_no_{extra}":
            back_diff = d[inside & front].mean()
        if back_diff > 14.0:
            note("FLAG", f"{name}.png", f"redrawn, not an edit (outside-change {back_diff:.1f}); regenerate as an edit of the master")
            continue
        variants[name] = normalise(a, cx, cy, r)
    m = normalise(master, cx, cy, r)

    yy, xx = np.mgrid[0:HEAD, 0:HEAD]
    # Stay clear of the silhouette: variants shift by a pixel or two there, which would drag the outline along.
    inner_im = Image.fromarray(((m[..., 3] > 200) * 255).astype(np.uint8), "L").filter(ImageFilter.MinFilter(17))
    inner = np.array(inner_im) > 128
    face = (xx > 210) & inner
    # Mouth: on the centre line in front of the eyes (the eyes sit either side of it).
    mouth = (xx > 330) & (np.abs(yy - 256) < 62) & inner
    eyes = face & ~mouth
    # Extras (crown, tuft, antenna) sit at the back and may reach the outline, so no edge margin here.
    crown_zone = (xx < 340) & (np.abs(yy - 256) < 170)

    layers = {}
    if "v_no_face" not in variants:
        note("FLAG", "face layers", "v_no_face is needed to cut out the face")
        return None
    base = variants["v_no_face"].copy()
    # Where this skin's eyes actually are: the master differs from no-face there. Expressions may grow (wide eyes,
    # brows), so the eye search covers a margin round them, feathered so no layer ends in a hard edge. Extras keep
    # out of it (an extra's variant may have re-rendered the eyes slightly).
    d_face = np.abs(m[..., :3] - base[..., :3]).mean(2)
    seen = Image.fromarray((((d_face > 45) & face & ~mouth) * 255).astype(np.uint8), "L")
    seen = seen.filter(ImageFilter.MinFilter(3)).filter(ImageFilter.MaxFilter(71)).filter(ImageFilter.GaussianBlur(10))
    eye_zone = np.array(seen).astype(np.float32) / 255.0
    eyes = (eye_zone > 0.05) & face & ~mouth
    crown_zone = crown_zone & (eye_zone < 0.05) & ~mouth
    vx = f"v_no_{extra}"
    if extra and vx in variants:
        dc = np.abs(m[..., :3] - variants[vx][..., :3]).mean(2)
        cm = soft_mask(dc, 45, 2, crown_zone, close=6)
        layers[f"extra_{extra}"] = layer_from(m, cm)
        base = base * (1 - cm[..., None]) + variants[vx] * cm[..., None]
        note("PASS", f"extra: {extra}", f"cut from {vx}")
    elif extra:
        note("MISSING", f"{vx}.png", f"{extra} can't move separately")
    layers["base"] = base
    d_master = np.abs(m[..., :3] - base[..., :3]).mean(2)
    layers["mouth_closed"] = layer_from(m, soft_mask(d_master, 28, 3, mouth, close=4))
    if "v_no_pupils" in variants:
        np_ = variants["v_no_pupils"]
        layers["eyes_open"] = layer_from(np_, soft_mask(np.abs(np_[..., :3] - base[..., :3]).mean(2), 40, 3, eyes, close=10) * eye_zone)
        layers["pupils"] = layer_from(m, soft_mask(np.abs(m[..., :3] - np_[..., :3]).mean(2), 50, 1, eyes, close=3))
    for lname, vname in EYE_LAYERS.items():
        if vname in variants:
            v = variants[vname]
            layers[lname] = layer_from(v, soft_mask(np.abs(v[..., :3] - base[..., :3]).mean(2), 40, 3, eyes, close=10) * eye_zone)
    if "v_mouth_open" in variants:
        v = variants["v_mouth_open"]
        # What the edit changed against the master (the open mouth, however far it reaches) plus the mouth box
        # against the no-face base (so the closed mouth is fully covered). Never the eyes: the master's eyes would
        # show through the happy / X eyes while eating or dead.
        grown = soft_mask(np.abs(v[..., :3] - m[..., :3]).mean(2), 28, 4, face, close=4)
        boxed = soft_mask(np.abs(v[..., :3] - base[..., :3]).mean(2), 28, 4, mouth)
        layers["mouth_open"] = layer_from(v, np.maximum(grown, boxed))
    missing_layers = [l for l in ["eyes_open", "pupils", "mouth_open"] + list(EYE_LAYERS) if l not in layers]
    note("PASS" if not missing_layers else "FLAG", "face layers", f"{len(layers)} built" +
         (f"; missing {', '.join(missing_layers)} (engine falls back)" if missing_layers else ""))
    return pack(layers, out, check)


def pack(layers, out, check):
    """Trims every layer and shelf-packs them into one atlas. Rect = [atlas x, y, w, h, canvas x, y]."""
    items = []
    for name, a in layers.items():
        alpha = a[..., 3]
        ys, xs = np.nonzero(alpha > 2)
        if len(xs) == 0:
            continue
        x0, x1, y0, y1 = xs.min(), xs.max() + 1, ys.min(), ys.max() + 1
        items.append((name, a[y0:y1, x0:x1], int(x0), int(y0)))
    items.sort(key=lambda t: -t[1].shape[0])
    x = y = shelf = 0
    rects = {}
    placed = []
    for name, a, cx, cy in items:
        h, w = a.shape[:2]
        if x + w + 2 > ATLAS_W:
            x, y, shelf = 0, y + shelf + 2, 0
        rects[name] = [x, y, w, h, cx, cy]
        placed.append((a, x, y))
        x += w + 2
        shelf = max(shelf, h)
    height = 1
    while height < y + shelf:
        height *= 2
    atlas = np.zeros((height, ATLAS_W, 4), np.float32)
    for a, px, py in placed:
        atlas[py: py + a.shape[0], px: px + a.shape[1]] = a
    if not check:
        Image.fromarray(np.clip(atlas, 0, 255).astype(np.uint8), "RGBA").save(out / "face.png")
    note("PASS", "face atlas", f"{ATLAS_W}x{height}, {len(rects)} layers")
    return rects


def main():
    if len(sys.argv) < 2:
        print(__doc__)
        sys.exit(1)
    name = sys.argv[1]
    check = "--check" in sys.argv
    art = ROOT / "art" / "skins" / name
    src = art / "source"
    out = ROOT / "godot-snake" / "skins" / name
    meta = yaml.safe_load((art / "skin.yaml").read_text())
    global _turn
    _turn = FACING.get(str(meta.get("facing", "right")), 0)
    print(f"Skin {name} (id {meta.get('id')}, art facing {meta.get('facing', 'right')})")
    if not check:
        out.mkdir(parents=True, exist_ok=True)
    if meta.get("body") in ("disc", "scale"):
        disc = dict(meta.get("disc") or {})
        disc["beads"] = meta.get("category") == "worm"
        body = build_disc(src, disc, out, check)
        if body and meta.get("body") == "scale":
            # Scale skins (SKIN_STANDARD §3d): the tail keeps the body's width and the head is the body's size.
            body["stamp"]["taper"] = float(disc.get("taper", 1.0))
            body["stamp"]["head"] = float(disc.get("head", 1.0))
            if disc.get("beads"):
                # Worms breathe like Worms Zone (plate size 0.95..1.03 down the chain); snakes keep 0.02 so scales stay put.
                body["stamp"]["breath"] = float(disc.get("breath", 0.04))
        elif body:
            # Disc skins may set them too (kit preview look: taper 1.0, head 1.0); left out = renderer defaults.
            for k in ("taper", "head"):
                if k in disc:
                    body["stamp"][k] = float(disc[k])
    elif meta.get("segment") is not None or (src / "segment.png").exists():
        body = build_segments(src, meta.get("segment") or {}, out, check, stamp=meta.get("body") == "stamp")
    else:
        body = build_body(src / "body.png", out, check) if (src / "body.png").exists() else None
        if body is None and not (src / "body.png").exists():
            note("MISSING", "body.png", "or segment.png")
    mask = build_mask(body["image"], meta["mask"], out, check) if body and meta.get("mask") else ""
    stamp = body.get("stamp") if body else None
    if stamp and meta.get("mask"):
        stamp["mask"] = build_mask(body["stamp_image"], meta["mask"], out, check, "plates_mask.png")
    elif meta.get("body") == "stamp" and not stamp:
        note("FLAG", "body: stamp", "needs segment.png (recipe v2)")
    face = build_kit_head(src, out, check, 0.0 if meta.get("body") == "scale" else 0.10) if meta.get("body") in ("disc", "scale") else build_head(src, out, check, meta.get("extras", []))
    card = src / "card.png" if (src / "card.png").exists() else art / "card.png"
    has_card = card.exists()
    if not has_card:
        note("MISSING", "card.png", "shop/skins screen art")
    else:
        im = Image.open(card).convert("RGBA")
        alpha = np.array(im)[..., 3]
        if alpha.min() > 250:
            note("FLAG", "card.png", "no transparent background")
        bbox = im.getbbox()
        if bbox:
            im = im.crop(bbox)
        im.thumbnail((512, 512), Image.LANCZOS)
        if not check:
            im.save(out / "card.png")
        note("PASS", "card", f"{im.width}x{im.height} (any aspect; fitted within 512)")
    data = {
        "id": meta["id"], "name": name, "title": meta.get("title", name), "rarity": meta.get("rarity", "common"),
        "category": meta.get("category", "snake"),
        "price": meta.get("price", 0), "free": bool(meta.get("free", False)), "starter": bool(meta.get("starter", False)), "bot_eligible": bool(meta.get("bot_eligible", True)),
        "palette": meta.get("palette", {}), "material": meta.get("material", "standard"),
        "material_params": meta.get("material_params", {}), "trail": meta.get("trail", ""),
        "signature": meta.get("signature", ""), "signature_params": meta.get("signature_params", {}),
        "extras": meta.get("extras", []), "fx": meta.get("fx", {}), "shadow": meta.get("shadow"), "strip_widths": body["strip_widths"] if body else 4.0,
        "fringe": body["fringe"] if body else 0.0, "stamp": stamp or {},
        "card": "card.png" if has_card else "",
        "mask": mask,
        "head_canvas": HEAD, "head_radius": HEAD_R, "face": face or {},
    }
    if not check:
        (out / "skin.json").write_text(json.dumps(data, indent=1))
        lines = [f"{s:8} {w}" + (f": {d}" if d else "") for s, w, d in report]
        (out / "BUILD_REPORT.txt").write_text("\n".join(lines) + "\n")
        print(f"-> {out.relative_to(ROOT)}")
        # Index of every built skin, read by game/skin_library.gd.
        skins_dir = out.parent
        names = sorted(p.name for p in skins_dir.iterdir() if (p / "skin.json").exists())
        (skins_dir / "index.json").write_text(json.dumps({"skins": names}, indent=1))
    bad = [r for r in report if r[0] in ("FLAG", "MISSING")]
    print(f"{len(bad)} item(s) need attention" if bad else "All checks passed")


if __name__ == "__main__":
    main()
