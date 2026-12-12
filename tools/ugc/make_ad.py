#!/usr/bin/env python3
"""Cuts a raw recording (tools/ugc/record.sh) into a 9:16 ad: hook text, cuts around the moments in the event log,
a counter on each moment, and an end card with the logo.

  python3 tools/ugc/make_ad.py work/ugc/raw/hunt_101.mp4 --event kill --hook "इसने सोचा बच जाएगा 💀" \
      --out work/ugc/ads/ad3_killstreak.mp4

--event   which events to cut around: kill | grew | creature_caught | perk | none (none = one straight piece)
--from/--to  with --event none: the piece of the clip to use (seconds)
--counter    label before the count, e.g. "KILLS" (empty = no counter)
"""
import argparse
import json
import os
import subprocess
import sys
import tempfile

from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
FONT_HI = "/usr/share/fonts/truetype/noto/NotoSansDevanagari-Bold.ttf"
FONT_EN = os.path.join(ROOT, "godot-snake/assets/fonts/SpaceGrotesk-Bold.ttf")
LOGO = os.path.join(ROOT, "art/branding/logo_source.png")
W, H = 1080, 1920


def font(size, word):
    hindi = any("\u0900" <= ch <= "\u097f" for ch in word)
    return ImageFont.truetype(FONT_HI if hindi else FONT_EN, size, layout_engine=ImageFont.Layout.RAQM)


def strip_emoji(text):
    # Neither font has emoji glyphs; drop them rather than draw boxes.
    return "".join(ch for ch in text if ord(ch) < 0x2190 or 0x0900 <= ord(ch) <= 0x097F).strip()


def mixed_line(d, words, size, x_center, y, fill, stroke):
    """Draws words left to right, each in the font that has its script (Hindi words / Latin words)."""
    gap = size * 0.28
    widths = [d.textlength(w, font=font(size, w)) for w in words]
    x = x_center - (sum(widths) + gap * (len(words) - 1)) / 2
    for w, wd in zip(words, widths):
        d.text((x, y), w, font=font(size, w), fill=fill, stroke_width=stroke, stroke_fill=(0, 0, 0))
        x += wd + gap


def wrap(d, text, size, max_w):
    lines, cur = [], []
    for w in text.split():
        trial = cur + [w]
        width = sum(d.textlength(x, font=font(size, x)) for x in trial) + size * 0.28 * (len(trial) - 1)
        if cur and width > max_w:
            lines.append(cur)
            cur = [w]
        else:
            cur = trial
    if cur:
        lines.append(cur)
    return lines


def text_png(path, text, size, box_h, fill=(255, 255, 255), stroke=10):
    img = Image.new("RGBA", (W, box_h), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    lines = wrap(d, strip_emoji(text), size, W - 120)
    lh = int(size * 1.3)
    y = (box_h - lh * len(lines)) // 2
    for words in lines:
        mixed_line(d, words, size, W / 2, y, fill, stroke)
        y += lh
    img.save(path)


def end_card(path, title, cta):
    img = Image.new("RGB", (W, H), (14, 26, 28))
    d = ImageDraw.Draw(img)
    if os.path.exists(LOGO):
        logo = Image.open(LOGO).convert("RGBA")
        k = min(820 / logo.width, 620 / logo.height)
        logo = logo.resize((int(logo.width * k), int(logo.height * k)), Image.LANCZOS)
        img.paste(logo, ((W - logo.width) // 2, 600 - logo.height // 2), logo)
    mixed_line(d, strip_emoji(title).split(), 96, W / 2, 1000, (255, 255, 255), 4)
    mixed_line(d, strip_emoji(cta).split(), 76, W / 2, 1140, (255, 200, 60), 4)
    img.save(path)


def segments(events, kind, pre, post, start_at, end_at):
    times = [e["t"] for e in events if e["event"] == kind]
    segs = []
    for t in times:
        a, b = max(start_at, t - pre), min(end_at, t + post)
        if segs and a <= segs[-1][1] + 0.4:
            segs[-1][1] = b
        else:
            segs.append([a, b])
    return segs, times


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("clip")
    ap.add_argument("--event", default="kill")
    ap.add_argument("--hook", required=True)
    ap.add_argument("--counter", default="")
    ap.add_argument("--out", required=True)
    ap.add_argument("--pre", type=float, default=1.4)
    ap.add_argument("--post", type=float, default=0.8)
    ap.add_argument("--max", type=float, default=22.0, help="longest body in seconds")
    ap.add_argument("--from", dest="t0", type=float, default=0.6)
    ap.add_argument("--to", dest="t1", type=float, default=0.0)
    ap.add_argument("--title", default="Worm Clash")
    ap.add_argument("--cta", default="Play Store पर FREE")
    a = ap.parse_args()

    log = json.load(open(os.path.splitext(a.clip)[0] + ".json"))
    length = log["seconds"] - 0.1
    if a.event == "none":
        segs, times = [[a.t0, a.t1 or length]], []
    else:
        segs, times = segments(log["events"], a.event, a.pre, a.post, 0.6, length)
        if not segs:
            sys.exit("no '%s' events in the log" % a.event)
    # Keep the body under --max by dropping the last pieces.
    total, kept = 0.0, []
    for s in segs:
        if total + (s[1] - s[0]) > a.max and kept:
            break
        kept.append(s)
        total += s[1] - s[0]
    segs = kept
    # Where each event lands in the cut.
    marks, acc = [], 0.0
    for s in segs:
        for t in times:
            if s[0] <= t <= s[1]:
                marks.append(acc + t - s[0])
        acc += s[1] - s[0]

    tmp = tempfile.mkdtemp(prefix="ad_")
    text_png(f"{tmp}/hook.png", a.hook, 104, 440)
    end_card(f"{tmp}/end.png", a.title, a.cta)
    counters = []
    if a.counter:
        for i in range(len(marks)):
            p = f"{tmp}/c{i}.png"
            text_png(p, f"{a.counter} {i + 1}", 84, 160, fill=(255, 214, 64), stroke=8)
            counters.append(p)

    inputs = ["-i", a.clip, "-loop", "1", "-t", "2.2", "-i", f"{tmp}/hook.png",
              "-loop", "1", "-t", "2.0", "-framerate", "60", "-i", f"{tmp}/end.png",
              "-f", "lavfi", "-t", "2.0", "-i", "anullsrc=r=48000:cl=stereo"]
    for p in counters:
        inputs += ["-i", p]
    fc = []
    for i, (s, e) in enumerate(segs):
        fc.append(f"[0:v]trim={s:.3f}:{e:.3f},setpts=PTS-STARTPTS,fps=60[v{i}]")
        fc.append(f"[0:a]atrim={s:.3f}:{e:.3f},asetpts=PTS-STARTPTS[a{i}]")
    fc.append("".join(f"[v{i}][a{i}]" for i in range(len(segs))) + f"concat=n={len(segs)}:v=1:a=1[body][abody]")
    fc.append("[1:v]format=rgba,fade=t=out:st=1.9:d=0.3:alpha=1[hook]")
    fc.append("[body][hook]overlay=0:300:eof_action=pass[b0]")
    last = "b0"
    for i, (m, _) in enumerate(zip(marks, counters)):
        until = marks[i + 1] if i + 1 < len(marks) else acc
        fc.append(f"[{4 + i}:v]format=rgba[cc{i}]")
        fc.append(f"[{last}][cc{i}]overlay=0:1300:enable='between(t,{m:.3f},{until:.3f})'[b{i + 1}]")
        last = f"b{i + 1}"
    fc.append(f"[2:v]format=yuv420p,fade=t=in:st=0:d=0.25,setsar=1[endv]")
    fc.append(f"[abody]afade=t=out:st={max(acc - 0.6, 0):.3f}:d=0.6[ab2]")
    fc.append(f"[{last}]format=yuv420p,setsar=1[bodyv]")
    fc.append("[bodyv][ab2][endv][3:a]concat=n=2:v=1:a=1[outv][outa]")
    os.makedirs(os.path.dirname(os.path.abspath(a.out)), exist_ok=True)
    cmd = ["ffmpeg", "-y", "-loglevel", "error", *inputs, "-filter_complex", ";".join(fc),
           "-map", "[outv]", "-map", "[outa]", "-c:v", "libx264", "-preset", "medium", "-crf", "18",
           "-pix_fmt", "yuv420p", "-r", "60", "-c:a", "aac", "-b:a", "192k", "-movflags", "+faststart", a.out]
    subprocess.run(cmd, check=True)
    print(f"saved {a.out}  ({acc + 2.0:.1f} s, {len(segs)} pieces, {len(marks)} moments)")


if __name__ == "__main__":
    main()
