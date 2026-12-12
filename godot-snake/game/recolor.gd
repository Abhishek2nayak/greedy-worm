class_name Recolor
extends RefCounted
## Repaints painted skin parts for the Skin Studio: hue-rotates each image so its main hue lands on the chosen one,
## keeping brightness (the SVG hueRotate matrix). Port of paint/Recolor.kt; the pixel work runs in the native module.

static var _hues := {}


static func dominant_hue(tex: Texture2D) -> float:
	var key := tex.get_rid().get_id()
	if not _hues.has(key):
		_hues[key] = WormSim.dominant_hue(tex.get_image())
	return _hues[key]


## A copy of `tex` repainted so its main colour is `target` degrees; the texture itself when target < 0.
static func copy(tex: Texture2D, target: int) -> Texture2D:
	if target < 0:
		return tex
	var img := WormSim.hue_rotate(tex.get_image(), target - dominant_hue(tex))
	img.generate_mipmaps()
	return ImageTexture.create_from_image(img)
