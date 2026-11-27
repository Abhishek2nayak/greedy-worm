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
    return {"strip_widths": round(out_w / STRIP_H, 4), "size": [out_w, STRIP_H], "image": img}


MASK_CHANNELS = {"emission": 0, "shine": 1, "height": 2, "clear": 3}


def build_mask(body_img, rules, out, check):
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
        Image.fromarray((mask * 255).astype(np.uint8), "RGBA").save(out / "mask.png")
    return "mask.png"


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
    body = build_body(src / "body.png", out, check) if (src / "body.png").exists() else None
    if body is None and not (src / "body.png").exists():
        note("MISSING", "body.png")
    mask = build_mask(body["image"], meta["mask"], out, check) if body and meta.get("mask") else ""
    face = build_head(src, out, check, meta.get("extras", []))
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
        "price": meta.get("price", 0), "free": bool(meta.get("free", False)), "starter": bool(meta.get("starter", False)), "bot_eligible": bool(meta.get("bot_eligible", True)),
        "palette": meta.get("palette", {}), "material": meta.get("material", "standard"),
        "material_params": meta.get("material_params", {}), "trail": meta.get("trail", ""),
        "signature": meta.get("signature", ""), "signature_params": meta.get("signature_params", {}),
        "extras": meta.get("extras", []), "strip_widths": body["strip_widths"] if body else 4.0,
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
