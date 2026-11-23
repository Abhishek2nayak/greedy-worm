class_name TabChip
extends Control
## A shop tab (Kit.tabFace): the chosen one is a raised gold sticker, the others a dim glass chip.

signal pressed

var text := ""
var active := false:
	set(v):
		active = v
		queue_redraw()
var _down := false


func _init(label := "", height_dp := 36.0) -> void:
	text = label
	custom_minimum_size = Vector2(0, height_dp * UI.dp())
	size_flags_horizontal = Control.SIZE_EXPAND_FILL
	mouse_filter = Control.MOUSE_FILTER_STOP
	focus_mode = Control.FOCUS_NONE


func _gui_input(event: InputEvent) -> void:
	if event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT:
		if event.pressed:
			_down = true
		elif _down:
			_down = false
			if Rect2(Vector2.ZERO, size).has_point(event.position):
				Game.click()
				pressed.emit()
		queue_redraw()
		accept_event()


func _draw() -> void:
	var dp := UI.dp()
	var r := Rect2(Vector2.ZERO, size)
	var radius := 12.0 * dp
	var ink := UI.INK
	if active:
		Sticker.face(self, r, radius, Color8(0xB8, 0x6A, 0x0C), Color8(0xB8, 0x6A, 0x0C))
		Sticker.face(self, Rect2(r.position, r.size - Vector2(0, 3 * dp)), radius, Color8(0xFF, 0xE0, 0x66), Color8(0xFF, 0xB2, 0x1F), Color8(0xFF, 0xF4, 0xC2), 2 * dp)
	else:
		Sticker.face(self, r, radius, Color8(0x24, 0x1A, 0x2C, 0xD9), Color8(0x24, 0x1A, 0x2C, 0xD9), Color(1, 1, 1, 0.25), dp)
	var font := Fonts.heavy()
	var px := roundi(14.0 * dp)
	var w := font.get_string_size(text, HORIZONTAL_ALIGNMENT_LEFT, -1, px).x
	var x := (size.x - w) * 0.5
	var y := (size.y - (3 * dp if active else 0.0) + font.get_ascent(px) - font.get_descent(px)) * 0.5
	if not active:
		draw_string(font, Vector2(x, y + 2 * dp), text, HORIZONTAL_ALIGNMENT_LEFT, -1, px, ink)
	draw_string(font, Vector2(x, y), text, HORIZONTAL_ALIGNMENT_LEFT, -1, px, Color8(0x3A, 0x1C, 0x00) if active else Color8(0xFF, 0xF1, 0xCF, 0xE6))
