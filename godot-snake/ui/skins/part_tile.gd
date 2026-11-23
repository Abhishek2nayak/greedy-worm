class_name PartTile
extends SkinsTappable
## One painted part (a head, body piece or tail) in the Studio grid: the art on a sticker, the skin's name, and a
## price tag over the parts of skins you don't own yet.

const THUMB_PX := 128

static var _thumbs := {}
static var _tinted := {}

var skin := 0
var part := 0
var chosen := false:
	set(v):
		chosen = v
		queue_redraw()
var owned := true:
	set(v):
		owned = v
		queue_redraw()
var hue := -1:
	set(v):
		hue = v
		queue_redraw()
var _title := ""


func _init(skin_: int, part_: int) -> void:
	super()
	skin = skin_
	part = part_
	_title = Look.by_id(skin_).title
	custom_minimum_size.y = 84.0 * UI.dp()


## A small copy of the part for the grid: the full pieces are large and the grid shows dozens of them.
static func _thumb(id: int, part_: int) -> Texture2D:
	var key := id * 10 + part_
	if _thumbs.has(key):
		return _thumbs[key]
	var tex := Art.tex(SkinSprites.part_names(id)[part_])
	var out: Texture2D = null
	if tex:
		var img := tex.get_image()
		if img.is_compressed():
			img.decompress()
		img.resize(THUMB_PX, maxi(1, THUMB_PX * img.get_height() / img.get_width()), Image.INTERPOLATE_BILINEAR)
		out = ImageTexture.create_from_image(img)
	_thumbs[key] = out
	return out


## The thumbnail repainted to the Studio colour, so tiles show the parts as they will look.
func _picture() -> Texture2D:
	var t := _thumb(skin, part)
	if t == null or hue < 0:
		return t
	var key := Vector3i(skin * 10 + part, hue, 0)
	if not _tinted.has(key):
		_tinted[key] = Recolor.copy(t, hue)
	return _tinted[key]


func _draw() -> void:
	var d := UI.dp()
	var r := Rect2(Vector2.ZERO, size)
	var lift := 1.0 * d if held else 0.0
	SkinsKit.sticker(self, Rect2(0, lift, size.x, size.y - lift), Color8(0x5A, 0x3F, 0x26) if chosen else Color8(0x2E, 0x22, 0x38), 12.0, 3.0,
		SkinsKit.SUN if chosen else Color8(0x5A, 0x4A, 0x64), 3.0 if chosen else 1.0)
	var pic := _picture()
	if pic:
		var box := Rect2(8.0 * d, 8.0 * d + lift, size.x - 16.0 * d, 46.0 * d)
		var k := minf(box.size.x / pic.get_width(), box.size.y / pic.get_height())
		var s := Vector2(pic.get_width(), pic.get_height()) * k
		draw_texture_rect(pic, Rect2(box.get_center() - s * 0.5, s), false, Color(1, 1, 1, 1.0 if owned else 0.55))
	SkinsKit.text(self, _title, Rect2(6.0 * d, 58.0 * d + lift, size.x - 12.0 * d, 16.0 * d), 11.0, UI.TEXT_MAIN, HORIZONTAL_ALIGNMENT_CENTER, true, 8.0)
	if not owned:
		var tag := Rect2(size.x - 52.0 * d, 3.0 * d, 49.0 * d, 16.0 * d)
		SkinsKit.pill(self, tag, SkinsKit.SUN)
		SkinsKit.price(self, Look.by_id(skin).price, tag, 9.0, SkinsKit.ACTIVE_INK)
