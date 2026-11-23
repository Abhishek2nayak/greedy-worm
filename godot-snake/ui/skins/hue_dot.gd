class_name HueDot
extends SkinsTappable
## A round colour swatch for the Studio's colour page, ringed in gold when chosen.

var hue := 0
var chosen := false:
	set(v):
		chosen = v
		queue_redraw()


func _init(hue_: int) -> void:
	super()
	hue = hue_
	custom_minimum_size.y = 52.0 * UI.dp()


func _draw() -> void:
	var d := UI.dp()
	var c := size * 0.5
	var diameter := minf(size.x, size.y)
	var r := diameter * 0.34
	var col := Color.from_hsv(hue / 360.0, 0.85, 0.95)
	draw_circle(c, r, col, true, -1.0, true)
	draw_arc(c, r, 0.0, TAU, 40, UI.INK, 3.0 * d, true)
	if chosen:
		draw_arc(c, diameter * 0.43, 0.0, TAU, 48, SkinsKit.SUN, 3.5 * d, true)
