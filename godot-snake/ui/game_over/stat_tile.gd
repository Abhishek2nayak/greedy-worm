class_name StatTile
extends Control
## One round statistic: an icon beside a number that counts up from zero, with its name under it.

var _icon: Texture2D
var _label: String
var _format: Callable
var _shown := 0.0
var _box := StyleBoxFlat.new()


## `format` turns the whole-number value being shown into its text.
func _init(icon_name: String, label_: String, format: Callable) -> void:
	_icon = Art.tex(icon_name)
	_label = label_
	_format = format
	custom_minimum_size = Vector2(0, 56) * UI.dp()
	size_flags_horizontal = Control.SIZE_EXPAND_FILL
	mouse_filter = Control.MOUSE_FILTER_IGNORE
	var dp := UI.dp()
	_box.bg_color = Color8(0x3A, 0x08, 0x14, 0xC8)
	_box.border_color = Color8(0xE0, 0xA0, 0x38, 0xB0)
	_box.set_border_width_all(roundi(2.0 * dp))
	_box.set_corner_radius_all(roundi(14.0 * dp))
	_box.anti_aliasing = true


func count_to(target: int, delay: float, dur := 0.7) -> void:
	var tw := create_tween().set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_OUT)
	tw.tween_method(_set_shown, 0.0, float(target), dur).set_delay(delay)


func _set_shown(v: float) -> void:
	_shown = v
	queue_redraw()


func _draw() -> void:
	var dp := UI.dp()
	draw_style_box(_box, Rect2(Vector2.ZERO, size))
	var isz := 34.0 * dp
	draw_texture_rect(_icon, Rect2(8.0 * dp, (size.y - isz) * 0.5, isz, isz), false)
	var x := 8.0 * dp + isz + 6.0 * dp
	var room := size.x - x - 6.0 * dp
	var font := Fonts.heavy()
	var txt: String = _format.call(roundi(_shown))
	# Shrink long numbers (an Indian-grouped crore) to fit rather than clip.
	var px := roundi(21.0 * dp)
	while px > 10 and font.get_string_size(txt, HORIZONTAL_ALIGNMENT_LEFT, -1, px).x > room:
		px -= 1
	draw_string(font, Vector2(x, size.y * 0.5 + 2.0 * dp), txt, HORIZONTAL_ALIGNMENT_LEFT, room, px, UI.SUN)
	var small := roundi(11.5 * dp)
	draw_string(Fonts.medium(), Vector2(x, size.y * 0.5 + 17.0 * dp), _label, HORIZONTAL_ALIGNMENT_LEFT, room, small, UI.TEXT_SOFT)
