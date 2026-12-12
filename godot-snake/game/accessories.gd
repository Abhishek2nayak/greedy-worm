class_name Accessories
extends RefCounted
## Hats, glasses and other things a worm wears on its head, on any skin. All data: res://accessories/index.json lists
## them and <id>.png is the picture, so adding one needs no code. Game.accessory is the one the player wears.

const HEAD_FIT := 1.1 ## head disc / body width, as in native/src/worm_render.cpp
const DISC := 200.0   ## head disc radius on the 512 px face canvas (docs/SKIN_STANDARD.md)

static var _all: Array = []
static var _tex := {}


static func all() -> Array:
	if _all.is_empty():
		var d: Variant = JSON.parse_string(FileAccess.get_file_as_string("res://accessories/index.json"))
		_all = d.accessories if d is Dictionary else []
	return _all


static func by_id(id: String) -> Dictionary:
	for a: Dictionary in all():
		if a.id == id:
			return a
	return {}


static func texture(id: String) -> Texture2D:
	if not _tex.has(id):
		_tex[id] = Art.load_path("res://accessories/%s.png" % id)
	return _tex[id]


## Draws accessory `id` on a head at `pos` (body radius `r`, all in the canvas item's units).
static func draw(c: CanvasItem, id: String, skin: SkinDef, pos: Vector2, r: float, heading: float) -> void:
	var a := by_id(id)
	if a.is_empty() or texture(id) == null:
		return
	var t := texture(id)
	var head := r * HEAD_FIT
	var w: float = a.width * head
	var y := 0.0 # centre of the picture; + is toward the mouth
	if a.anchor == "eyes":
		var mid := 0.1
		var span := 1.4
		var o := SkinLibrary.SLOTS.find("eyes_open") * 6
		if skin and skin.rects.size() > o + 5 and skin.rects[o + 3] > 0.0:
			mid = (skin.rects[o + 4] + skin.rects[o + 2] * 0.5 - 256.0) / DISC
			span = skin.rects[o + 3] / DISC
		w = a.width * span * head
		y = (mid + float(a.get("forward", 0.0))) * head
	else:
		y = a.base * head - w * t.get_height() / t.get_width() * 0.5
	var size := Vector2(w, w * t.get_height() / t.get_width())
	c.draw_set_transform(pos, heading - PI * 0.5)
	c.draw_texture_rect(t, Rect2(Vector2(0, y) - size * 0.5, size), false)
	c.draw_set_transform(Vector2.ZERO)
