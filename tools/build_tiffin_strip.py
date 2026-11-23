"""Bakes Tiffin Titan's three body tiers into one seamless strip texture for the bending body mesh.

Tiers are laid left to right (head at the right) PITCH px apart, each drawn over the one behind it, exactly as the
chain preview stacks them; one period of three tiers is cut out, so the texture repeats with no seam.
Output: godot-snake/assets/skins/tiffin_titan/body_strip.png (core rows CORE_TOP..CORE_BOTTOM = the worm's width).
"""
from PIL import Image

SRC = "app/reference/outputs/tiffin_titan/rive_ready/body/"
OUT = "godot-snake/assets/skins/tiffin_titan/body_strip.png"
PITCH = 213          # 1.3 radii at a core of 328 px
ROW_TOP, ROW_BOTTOM = 80, 432

tiers = [Image.open(SRC + n).convert("RGBA") for n in ("body_a.png", "body_b.png", "body_c.png")]
canvas = Image.new("RGBA", (512 + PITCH * 9, 512), (0, 0, 0, 0))
for k in range(10):
    canvas.alpha_composite(tiers[k % 3], (k * PITCH, 0))
x0 = 256 + 3 * PITCH
strip = canvas.crop((x0, ROW_TOP, x0 + 3 * PITCH, ROW_BOTTOM))
strip.save(OUT)
print(OUT, strip.size)
