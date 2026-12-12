class_name HomeBar
extends Control
## A progress bar painted with one of the app's bar drawables (bar_xp, splash_progress) with optional centred text on
## top, like the Kotlin ProgressBar + TextView stacks on Home, the daily card and the splash.

var drawable := "bar_xp"
## 0..1 share of the bar that is filled.
var progress := 0.0:
	set(v):
		progress = v
		queue_redraw()
var text := "":
	set(v):
		text = v
		queue_redraw()
var font_sp := 10.0
var text_color := UI.TEXT_MAIN
var shadow_dy := 1.0


func _init(drawable_ := "bar_xp", height_dp := 16.0) -> void:
	drawable = drawable_
	custom_minimum_size.y = height_dp * UI.dp()
	mouse_filter = Control.MOUSE_FILTER_IGNORE


func _draw() -> void:
	var dp := UI.dp()
	Drawable.draw(self, drawable, Rect2(Vector2.ZERO, size), dp, "default", progress)
	if text == "":
		return
	var font := Fonts.heavy()
	var px := roundi(font_sp * dp)
	var w := font.get_string_size(text, HORIZONTAL_ALIGNMENT_LEFT, -1, px).x
	var y := (size.y + font.get_ascent(px) - font.get_descent(px)) * 0.5
	var x := (size.x - w) * 0.5
	draw_string(font, Vector2(x, y + shadow_dy * dp), text, HORIZONTAL_ALIGNMENT_LEFT, -1, px, Color(0, 0, 0, 0.9))
	draw_string(font, Vector2(x, y), text, HORIZONTAL_ALIGNMENT_LEFT, -1, px, text_color)
