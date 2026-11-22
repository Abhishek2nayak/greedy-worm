class_name DButton
extends Control
## A button painted with one of the app's drawables (its pressed state shown while held), with centred text and an
## optional icon on the left, like the Kotlin PillButton and lobby buttons. Emits `pressed` on release inside.

signal pressed

var drawable := ""
var text := "":
	set(v):
		text = v
		queue_redraw()
var font: Font
var font_px := 0
var text_color := UI.TEXT_MAIN
var shadow_color := Color(0, 0, 0, 0)
var shadow_dy := 0.0
var outline_color := Color(0, 0, 0, 0)
var outline_px := 0
var icon: Texture2D
var icon_dp := 0.0
var icon_left_dp := 14.0
var text_offset_dp := 0.0
var enabled := true:
	set(v):
		enabled = v
		queue_redraw()
var click_sound := true
var _down := false


func _init(name_: String = "", label := "", sp := 19.0, height_dp := 52.0, width_dp := 0.0) -> void:
	drawable = name_
	text = label
	font = Fonts.heavy()
	font_px = roundi(sp * UI.dp())
	custom_minimum_size = Vector2(width_dp, height_dp) * UI.dp()
	mouse_filter = Control.MOUSE_FILTER_STOP
	focus_mode = Control.FOCUS_NONE


func _gui_input(event: InputEvent) -> void:
	if not enabled:
		return
	if event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT:
		if event.pressed:
			_down = true
			queue_redraw()
		elif _down:
			_down = false
			queue_redraw()
			if Rect2(Vector2.ZERO, size).has_point(event.position):
				if click_sound:
					Game.click()
				pressed.emit()
		accept_event()
	elif event is InputEventScreenTouch:
		accept_event()


func _notification(what: int) -> void:
	if what == NOTIFICATION_MOUSE_EXIT and _down:
		_down = false
		queue_redraw()


func _draw() -> void:
	var state := "disabled" if not enabled else ("pressed" if _down else "default")
	var r := Rect2(Vector2.ZERO, size)
	if drawable != "":
		Drawable.draw(self, drawable, r, UI.dp(), state)
	var dp := UI.dp()
	var lift := 2.0 * dp if _down and drawable.begins_with("btn_") else 0.0
	var icon_w := 0.0
	if icon:
		var s := icon_dp * dp
		icon_w = s
		draw_texture_rect(icon, Rect2(icon_left_dp * dp, (size.y - s) * 0.5 + lift, s, s), false)
	if text == "":
		return
	var w := font.get_string_size(text, HORIZONTAL_ALIGNMENT_LEFT, -1, font_px).x
	var asc := font.get_ascent(font_px)
	var desc := font.get_descent(font_px)
	var x := (size.x - w) * 0.5 + text_offset_dp * dp
	var y := (size.y + asc - desc) * 0.5 + lift
	var col := text_color if enabled else Color(text_color, 0.5)
	if shadow_color.a > 0.0:
		draw_string(font, Vector2(x, y + shadow_dy * dp), text, HORIZONTAL_ALIGNMENT_LEFT, -1, font_px, shadow_color)
	if outline_px > 0:
		draw_string_outline(font, Vector2(x, y), text, HORIZONTAL_ALIGNMENT_LEFT, -1, font_px, outline_px, outline_color)
	draw_string(font, Vector2(x, y), text, HORIZONTAL_ALIGNMENT_LEFT, -1, font_px, col)
