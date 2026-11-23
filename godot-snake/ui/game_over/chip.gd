class_name Chip
extends Control
## A small highlighted pill with an icon and text, for a bonus or a finished daily challenge.

var _icon: Texture2D
var _text: String
var _box := StyleBoxFlat.new()


func _init(icon_name: String, text: String, fill: Color) -> void:
	_icon = Art.tex(icon_name)
	_text = text
	mouse_filter = Control.MOUSE_FILTER_IGNORE
	var dp := UI.dp()
	_box.bg_color = fill
	_box.border_color = Color(1, 1, 1, 0.55)
	_box.set_border_width_all(roundi(2.0 * dp))
	_box.set_corner_radius_all(roundi(16.0 * dp))
	_box.anti_aliasing = true
	var w := Fonts.heavy().get_string_size(text, HORIZONTAL_ALIGNMENT_LEFT, -1, roundi(14.0 * dp)).x
	custom_minimum_size = Vector2(w + 54.0 * dp, 30.0 * dp)


func _draw() -> void:
	var dp := UI.dp()
	draw_style_box(_box, Rect2(Vector2.ZERO, size))
	var isz := 22.0 * dp
	draw_texture_rect(_icon, Rect2(6.0 * dp, (size.y - isz) * 0.5, isz, isz), false)
	var font := Fonts.heavy()
	var px := roundi(14.0 * dp)
	var y := (size.y + font.get_ascent(px) - font.get_descent(px)) * 0.5
	draw_string(font, Vector2(34.0 * dp, y + 1.5 * dp), _text, HORIZONTAL_ALIGNMENT_LEFT, -1, px, Color(0, 0, 0, 0.4))
	draw_string(font, Vector2(34.0 * dp, y), _text, HORIZONTAL_ALIGNMENT_LEFT, -1, px, Color.WHITE)
