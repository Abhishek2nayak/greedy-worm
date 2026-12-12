"""Turn the Kotlin app's drawable XML into data the Godot UI can draw at any size.

* <vector> drawables become SVG files (Android pathData is SVG path syntax).
* <shape>, <layer-list>, <inset> and <selector> become JSON layer specs that ui/drawable.gd renders: rounded rects
  and ovals with solid or gradient fills and strokes, stacked with insets, exactly as Android composes them.
* 9-patch PNGs are copied without their marker border, with their stretch margins recorded.

Run from the repo root: python3 tools/convert_drawables.py
"""
import json
import os
import re
import xml.etree.ElementTree as ET
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "app/src/main/res"
OUT = ROOT / "godot-snake/assets/ui"
A = "{http://schemas.android.com/apk/res/android}"

colors = {}
for c in ET.parse(RES / "values/colors.xml").getroot():
    colors[c.get("name")] = c.text.strip()


def color(v):
    if v is None:
        return None
    v = v.strip()
    if v.startswith("@color/"):
        v = colors[v[7:]]
    if v.startswith("@android:color/transparent"):
        return [0, 0, 0, 0]
    h = v.lstrip("#")
    if len(h) == 3:
        h = "FF" + "".join(ch * 2 for ch in h)
    elif len(h) == 4:
        h = "".join(ch * 2 for ch in h)
    elif len(h) == 6:
        h = "FF" + h
    a, r, g, b = (int(h[i:i + 2], 16) / 255.0 for i in (0, 2, 4, 6))
    return [round(r, 4), round(g, 4), round(b, 4), round(a, 4)]


def dim(v, default=0.0):
    if v is None:
        return default
    m = re.match(r"(-?[\d.]+)(dp|dip|sp|px)?", v.strip())
    return float(m.group(1)) if m else default


def shape_spec(el):
    spec = {"type": "shape", "shape": el.get(A + "shape", "rectangle")}
    for child in el:
        tag = child.tag
        if tag == "corners":
            r = dim(child.get(A + "radius"))
            spec["corners"] = [dim(child.get(A + k), r) for k in ("topLeftRadius", "topRightRadius", "bottomRightRadius", "bottomLeftRadius")]
        elif tag == "solid":
            spec["solid"] = color(child.get(A + "color"))
        elif tag == "gradient":
            g = {"angle": float(child.get(A + "angle", "0")), "type": child.get(A + "type", "linear"),
                 "start": color(child.get(A + "startColor")), "end": color(child.get(A + "endColor"))}
            if child.get(A + "centerColor"):
                g["center"] = color(child.get(A + "centerColor"))
            if child.get(A + "gradientRadius"):
                g["radius"] = child.get(A + "gradientRadius")
            g["cx"] = float(child.get(A + "centerX", "0.5").rstrip("%")) if child.get(A + "centerX") else 0.5
            g["cy"] = float(child.get(A + "centerY", "0.5").rstrip("%")) if child.get(A + "centerY") else 0.5
            spec["gradient"] = g
        elif tag == "stroke":
            spec["stroke"] = {"width": dim(child.get(A + "width")), "color": color(child.get(A + "color")),
                              "dash": dim(child.get(A + "dashWidth")), "gap": dim(child.get(A + "dashGap"))}
        elif tag == "size":
            spec["size"] = [dim(child.get(A + "width")), dim(child.get(A + "height"))]
        elif tag == "padding":
            spec["padding"] = [dim(child.get(A + k)) for k in ("left", "top", "right", "bottom")]
    return spec


def ref(name):
    return convert(RES / "drawable" / (name + ".xml"))


def element(el):
    """Spec for one drawable element; a list of layers for layer-lists."""
    tag = el.tag
    if tag == "shape":
        return [shape_spec(el)]
    if tag == "layer-list":
        layers = []
        for item in el.findall("item"):
            inner = item_drawable(item)
            if inner is None:
                continue
            box = {"inset": [dim(item.get(A + k)) for k in ("left", "top", "right", "bottom")]}
            if item.get(A + "width"):
                box["size"] = [dim(item.get(A + "width")), dim(item.get(A + "height"))]
            if item.get(A + "gravity"):
                box["gravity"] = item.get(A + "gravity")
            for layer in inner:
                layers.append(nest(layer, box))
        return layers
    if tag == "inset":
        inner = item_drawable(el)
        box = {"inset": [dim(el.get(A + k)) for k in ("insetLeft", "insetTop", "insetRight", "insetBottom")]}
        return [nest(layer, box) for layer in inner]
    if tag == "selector":
        out = {"type": "selector"}
        for item in el.findall("item"):
            states = [k for k in item.attrib if "state_" in k]
            inner = item_drawable(item)
            if not states:
                out["default"] = inner
            elif item.get(A + "state_pressed") == "true":
                out["pressed"] = inner
            elif item.get(A + "state_enabled") == "false":
                out["disabled"] = inner
            elif item.get(A + "state_selected") == "true" or item.get(A + "state_checked") == "true":
                out["selected"] = inner
        return [out]
    if tag == "clip":
        # Progress fill: drawn cut to the bar's progress fraction.
        return [{"type": "clip", "child": layer} for layer in element(list(el)[0])]
    raise ValueError("unsupported " + tag)


def nest(layer, box):
    """Wraps a layer in a positioned box (layer-list item / inset)."""
    return {"type": "box", "box": box, "child": layer}


def item_drawable(item):
    d = item.get(A + "drawable")
    if d:
        if d.startswith("@drawable/"):
            return ref(d[10:])
        if d.startswith("@color/") or d.startswith("#"):
            return [{"type": "shape", "shape": "rectangle", "solid": color(d)}]
    kids = list(item)
    return element(kids[0]) if kids else None


vectors = {}


def vector(path, root):
    w = dim(root.get(A + "width"))
    h = dim(root.get(A + "height"))
    vw = float(root.get(A + "viewportWidth"))
    vh = float(root.get(A + "viewportHeight"))
    scale = 4  # rasterise sharply: 4 px per dp, Godot scales down with mipmaps
    parts = ['<svg xmlns="http://www.w3.org/2000/svg" width="%d" height="%d" viewBox="0 0 %s %s">' % (round(w * scale), round(h * scale), vw, vh)]

    def emit(el, depth):
        for child in el:
            if child.tag == "group":
                tf = []
                tx, ty = child.get(A + "translateX", "0"), child.get(A + "translateY", "0")
                px, py = child.get(A + "pivotX", "0"), child.get(A + "pivotY", "0")
                rot = child.get(A + "rotation", "0")
                sx, sy = child.get(A + "scaleX", "1"), child.get(A + "scaleY", "1")
                tf.append("translate(%s %s)" % (float(tx) + float(px), float(ty) + float(py)))
                tf.append("rotate(%s)" % rot)
                tf.append("scale(%s %s)" % (sx, sy))
                tf.append("translate(%s %s)" % (-float(px), -float(py)))
                parts.append('<g transform="%s">' % " ".join(tf))
                emit(child, depth + 1)
                parts.append("</g>")
            elif child.tag == "path":
                attrs = ['d="%s"' % child.get(A + "pathData")]
                fc = color(child.get(A + "fillColor"))
                if fc:
                    attrs.append('fill="rgb(%d,%d,%d)" fill-opacity="%s"' % (fc[0] * 255, fc[1] * 255, fc[2] * 255, fc[3] * float(child.get(A + "fillAlpha", "1"))))
                else:
                    attrs.append('fill="none"')
                sc = color(child.get(A + "strokeColor"))
                if sc:
                    attrs.append('stroke="rgb(%d,%d,%d)" stroke-opacity="%s" stroke-width="%s"' % (sc[0] * 255, sc[1] * 255, sc[2] * 255, sc[3], child.get(A + "strokeWidth", "1")))
                    if child.get(A + "strokeLineCap"):
                        attrs.append('stroke-linecap="%s"' % child.get(A + "strokeLineCap"))
                    if child.get(A + "strokeLineJoin"):
                        attrs.append('stroke-linejoin="%s"' % child.get(A + "strokeLineJoin"))
                if child.get(A + "fillType") == "evenOdd":
                    attrs.append('fill-rule="evenodd"')
                parts.append("<path %s/>" % " ".join(attrs))
    emit(root, 0)
    parts.append("</svg>")
    (OUT / "vec").mkdir(parents=True, exist_ok=True)
    (OUT / "vec" / (path.stem + ".svg")).write_text("\n".join(parts))
    tint = color(root.get(A + "tint"))
    spec = {"type": "vector", "svg": "res://assets/ui/vec/%s.svg" % path.stem, "w": w, "h": h}
    if tint:
        spec["tint"] = tint
    return [spec]


cache = {}


def convert(path):
    if path.stem in cache:
        return cache[path.stem]
    root = ET.parse(path).getroot()
    spec = vector(path, root) if root.tag == "vector" else element(root)
    cache[path.stem] = spec
    return spec


def ninepatch(path):
    img = Image.open(path).convert("RGBA")
    w, h = img.size
    px = img.load()
    xs = [x for x in range(1, w - 1) if px[x, 0][3] > 0 and px[x, 0][0] < 128]
    ys = [y for y in range(1, h - 1) if px[0, y][3] > 0 and px[0, y][0] < 128]
    inner = img.crop((1, 1, w - 1, h - 1))
    name = path.name.replace(".9.png", "")
    (OUT / "np").mkdir(parents=True, exist_ok=True)
    inner.save(OUT / "np" / (name + ".png"))
    iw, ih = inner.size
    left = (min(xs) - 1) if xs else 0
    right = iw - max(xs) if xs else 0
    top = (min(ys) - 1) if ys else 0
    bottom = ih - max(ys) if ys else 0
    # xxhdpi art: 3 px per dp.
    return [{"type": "ninepatch", "png": "res://assets/ui/np/%s.png" % name, "margins": [left, top, right, bottom], "density": 3.0}]


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    specs = {}
    for f in sorted((RES / "drawable").glob("*.xml")):
        specs[f.stem] = convert(f)
    for f in sorted((RES / "drawable-xxhdpi").glob("*.9.png")):
        specs[f.name.replace(".9.png", "")] = ninepatch(f)
    (OUT / "drawables.json").write_text(json.dumps(specs, indent=1))
    print("wrote %d drawables" % len(specs))


main()
