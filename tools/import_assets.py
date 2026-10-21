#!/usr/bin/env python3
"""
Copies the hand-made art and audio into the app.

    python3 tools/import_assets.py <source-dir>

Images are trimmed, centred and resized so every sprite shares one framing;
the floor tile is resized; the logo and menu background become WebP; the
launcher picture becomes every mipmap; sounds are trimmed and, with the
music, encoded to Ogg Vorbis (needs ffmpeg and Pillow). Missing files are
skipped.
"""
import os
import subprocess
import sys

from PIL import Image

FILL = 0.88
ITEM_PX = 256
FLOOR_PX = 512
ICON_PX = 160
MENU_H = 720
LOGO_W = 900

ITEMS = [f"food_{i:02d}" for i in range(18)] + [
    "bottle_magnet", "bottle_multiply", "bottle_speedup",
    "bottle_zoom", "bottle_radar", "bottle_turn",
    "coin", "drop_glow",
]
RENAMES = {"bottle_multiply_10X": "bottle_multiply10"}
ICONS = ["icon_magnet", "icon_x5", "icon_speed", "icon_zoom", "icon_radar", "icon_turn",
         "ui_boost_chevrons", "ui_dot", "ui_ring"]
SOUNDS = ["sfx_eat", "sfx_coin", "sfx_powerup", "sfx_die", "sfx_kill", "sfx_click", "sfx_results"]
MUSIC = ["music_loop", "music_loop2"]
DENSITIES = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}

RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "app", "src", "main", "res")
OUT = os.path.join(RES, "drawable-nodpi")


def frame(src, px=ITEM_PX, fill=FILL):
    im = Image.open(src).convert("RGBA")
    box = im.getchannel("A").point(lambda a: 255 if a > 8 else 0).getbbox()
    if box:
        im = im.crop(box)
    side = round(max(im.size) / fill)
    canvas = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    canvas.paste(im, ((side - im.width) // 2, (side - im.height) // 2))
    return canvas.resize((px, px), Image.LANCZOS)


def trimmed(src):
    im = Image.open(src).convert("RGBA")
    box = im.getchannel("A").point(lambda a: 255 if a > 8 else 0).getbbox()
    return im.crop(box) if box else im


def launcher(src):
    for d, k in DENSITIES.items():
        folder = os.path.join(RES, "mipmap-" + d)
        os.makedirs(folder, exist_ok=True)
        legacy = frame(src, round(48 * k), 0.92)
        legacy.save(os.path.join(folder, "ic_launcher.png"), optimize=True)
        legacy.save(os.path.join(folder, "ic_launcher_round.png"), optimize=True)
        frame(src, round(108 * k), 0.64).save(os.path.join(folder, "ic_launcher_foreground.png"), optimize=True)


def encode(src, dst, quality, trim):
    """Ogg Vorbis via ffmpeg; trim cuts after the last sample above -40 dB plus a short tail."""
    af = []
    if trim:
        import wave, struct
        w = wave.open(src)
        rate, ch, n = w.getframerate(), w.getnchannels(), w.getnframes()
        data = struct.unpack("<%dh" % (n * ch), w.readframes(n))
        last = max((i // ch for i, v in enumerate(data) if abs(v) > 328), default=n)
        end = min(n, last + rate * 15 // 100) / rate
        af = ["-t", f"{end:.3f}", "-af", f"afade=t=out:st={max(0, end - 0.08):.3f}:d=0.08"]
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", src, *af, "-c:a", "libvorbis",
                    "-q:a", str(quality), dst], check=True)


def main(src_dir):
    os.makedirs(OUT, exist_ok=True)
    done = []
    for name in ITEMS + list(RENAMES):
        src = os.path.join(src_dir, name + ".png")
        if not os.path.exists(src):
            print("skip (missing)", name)
            continue
        res = RENAMES.get(name, name)
        frame(src).save(os.path.join(OUT, res + ".png"), optimize=True)
        done.append(res)
    for name in ICONS:
        src = os.path.join(src_dir, name + ".png")
        if os.path.exists(src):
            frame(src, ICON_PX, 0.94).save(os.path.join(OUT, name + ".png"), optimize=True)
            done.append(name)
    logo = os.path.join(src_dir, "logo.png")
    if os.path.exists(logo):
        im = trimmed(logo)
        im.resize((LOGO_W, round(im.height * LOGO_W / im.width)), Image.LANCZOS) \
            .save(os.path.join(OUT, "logo.webp"), quality=90)
    menu = os.path.join(src_dir, "menu_background.png")
    if os.path.exists(menu):
        im = Image.open(menu).convert("RGB")
        im.resize((round(im.width * MENU_H / im.height), MENU_H), Image.LANCZOS) \
            .save(os.path.join(OUT, "menu_background.webp"), quality=85)
    icon = os.path.join(src_dir, "ic_launcher.png")
    if os.path.exists(icon):
        launcher(icon)
        print("launcher icons written")
    raw = os.path.join(RES, "raw")
    os.makedirs(raw, exist_ok=True)
    for name in SOUNDS + MUSIC:
        src = os.path.join(src_dir, name + ".wav")
        if not os.path.exists(src):
            continue
        old = os.path.join(raw, name + ".wav")
        if os.path.exists(old):
            os.remove(old)
        encode(src, os.path.join(raw, name + ".ogg"), 3 if name in MUSIC else 4, name in SOUNDS)
        print("audio", name, os.path.getsize(os.path.join(raw, name + ".ogg")) // 1024, "KB")
    floor = os.path.join(src_dir, "floor_tile.png")
    if os.path.exists(floor):
        Image.open(floor).convert("RGB").resize((FLOOR_PX, FLOOR_PX), Image.LANCZOS) \
            .save(os.path.join(OUT, "floor_tile.png"), optimize=True)
        done.append("floor_tile")
    total = sum(os.path.getsize(os.path.join(OUT, n + ".png")) for n in done)
    print(f"imported {len(done)} files, {total // 1024} KB -> {os.path.normpath(OUT)}")


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    main(sys.argv[1])
