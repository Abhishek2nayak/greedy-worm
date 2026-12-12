class_name PlaceholderSkins
extends RefCounted
## Stand-in art for renderer v2 until the skin engine (Phase 2) exists: a seamless strip and a round head built from
## a Look's colours by the native code. Cached by colours and pattern, so bots sharing colours share textures.

const STRIP_W := 256
const STRIP_H := 64
const HEAD := 128

static var _cache := {}


## [body_texture, head_texture] for this look.
static func for_look(look: Look) -> Array:
	var cols := look.colors
	var key := "%d:%s" % [look.pattern, ",".join(Array(cols).map(func(c: Color) -> String: return c.to_html(false)))]
	if _cache.has(key):
		return _cache[key]
	var body := ImageTexture.create_from_image(_mip(WormSim.make_strip(cols, look.pattern, look.band, STRIP_W, STRIP_H)))
	var b: Color = cols[1] if cols.size() > 1 else cols[0]
	var head := ImageTexture.create_from_image(_mip(WormSim.make_head(cols[0], b, HEAD)))
	var pair := [body, head]
	_cache[key] = pair
	return pair


static func _mip(img: Image) -> Image:
	img.generate_mipmaps()
	return img


## Soft across-the-band gradient for shadows and glow: opaque in the middle, clear at both edges.
static func soft() -> Texture2D:
	if _cache.has("_soft"):
		return _cache["_soft"]
	var img := Image.create_empty(4, 64, false, Image.FORMAT_RGBA8)
	for y in 64:
		var e := absf((y + 0.5) / 64.0 * 2.0 - 1.0)
		var a := pow(clampf(1.0 - e, 0.0, 1.0), 1.6)
		for x in 4:
			img.set_pixel(x, y, Color(1, 1, 1, a))
	var tex := ImageTexture.create_from_image(img)
	_cache["_soft"] = tex
	return tex


## Shadow band: solid across, softening only near the edge, so the crescent peeking out under the worm reads.
static func shadow() -> Texture2D:
	if _cache.has("_shadow"):
		return _cache["_shadow"]
	var img := Image.create_empty(4, 64, false, Image.FORMAT_RGBA8)
	for y in 64:
		var e := absf((y + 0.5) / 64.0 * 2.0 - 1.0)
		var a := 1.0 - smoothstep(0.6, 1.0, e)
		for x in 4:
			img.set_pixel(x, y, Color(1, 1, 1, a))
	var tex := ImageTexture.create_from_image(img)
	_cache["_shadow"] = tex
	return tex
