class_name RankMedal
extends Control
## The finishing place as a medal: gold, silver and bronze with ribbon tails for #1 to #3, a purple badge for the rest.
## `shine` (0 to 1) sweeps a glint across the face; `sweep()` plays it once.

const GOLD := [Color8(0xFF, 0xE0, 0x8A), Color8(0xFF, 0x9F, 0x1C), Color8(0x8A, 0x4B, 0x06)]
const SILVER := [Color8(0xF2, 0xF5, 0xFA), Color8(0xA9, 0xB4, 0xC6), Color8(0x4A, 0x55, 0x6B)]
const BRONZE := [Color8(0xFF, 0xC9, 0x95), Color8(0xD0, 0x7A, 0x3A), Color8(0x6B, 0x35, 0x12)]
const PURPLE := [Color8(0xC9, 0x9B, 0xFF), Color8(0x7A, 0x3F, 0xD6), Color8(0x35, 0x14, 0x6E)]

var rank := 1
var field := 1
var shine := -1.0:
	set(v):
		shine = v
		queue_redraw()


func _init(rank_: int, field_: int) -> void:
	rank = rank_
	field = field_
	custom_minimum_size = Vector2(108, 112) * UI.dp()
	mouse_filter = Control.MOUSE_FILTER_IGNORE


func sweep() -> void:
	shine = 0.0
	create_tween().tween_property(self, "shine", 1.0, 0.55).set_trans(Tween.TRANS_SINE)


func _palette() -> Array:
	match rank:
		1: return GOLD
		2: return SILVER
		3: return BRONZE
	return PURPLE


func _draw() -> void:
	var dp := UI.dp()
	var pal := _palette()
	var r := minf(size.x, size.y) * 0.44
	var c := Vector2(size.x * 0.5, size.y * 0.5 - (4.0 * dp if rank <= 3 else 0.0))
	if rank <= 3:
		# Ribbon tails hang behind the lower rim.
		var tail := Color8(0xE0, 0x2F, 0x4A) if rank != 2 else Color8(0x3B, 0x82, 0xE0)
		for side in [-1.0, 1.0]:
			var top := c + Vector2(side * r * 0.35, r * 0.6)
			Art.polygon(self, PackedVector2Array([top, top + Vector2(side * r * 0.5, 0), top + Vector2(side * r * 0.32, r * 0.75),
				top + Vector2(side * r * 0.1, r * 0.5), top + Vector2(-side * r * 0.1, r * 0.75)]), tail)
	draw_circle(c + Vector2(0, 3.0 * dp), r, Color(0, 0, 0, 0.35))
	draw_circle(c, r, pal[2])
	draw_circle(c, r - 3.0 * dp, pal[1])
	draw_circle(c, r * 0.8, pal[2].lerp(pal[1], 0.5))
	draw_circle(c, r * 0.8 - 2.0 * dp, pal[0].lerp(pal[1], 0.35))
	# Soft highlight on the upper-left of the face.
	draw_arc(c, r * 0.62, deg_to_rad(200), deg_to_rad(280), 16, Color(1, 1, 1, 0.55), 4.0 * dp, true)
	if shine >= 0.0 and shine <= 1.0:
		_draw_glint(c, r * 0.8)
	var font := Fonts.heavy()
	var px := roundi(r * (0.82 if rank < 10 else 0.66))
	var txt := "#%d" % rank
	var w := font.get_string_size(txt, HORIZONTAL_ALIGNMENT_LEFT, -1, px).x
	var y := c.y + (font.get_ascent(px) - font.get_descent(px)) * 0.5 - r * 0.1
	draw_string(font, Vector2(c.x - w * 0.5, y + 2.0 * dp), txt, HORIZONTAL_ALIGNMENT_LEFT, -1, px, Color(1, 1, 1, 0.45))
	draw_string(font, Vector2(c.x - w * 0.5, y), txt, HORIZONTAL_ALIGNMENT_LEFT, -1, px, pal[2].darkened(0.35))
	var small := roundi(r * 0.27)
	var of_txt := "of %d" % field
	var ow := font.get_string_size(of_txt, HORIZONTAL_ALIGNMENT_LEFT, -1, small).x
	draw_string(font, Vector2(c.x - ow * 0.5, c.y + r * 0.56), of_txt, HORIZONTAL_ALIGNMENT_LEFT, -1, small, pal[2].darkened(0.35))


## A slanted white band clipped to the face circle, sliding left to right as `shine` goes 0 to 1.
func _draw_glint(c: Vector2, r: float) -> void:
	var slant := 0.5
	var width := r * 0.38
	var left := lerpf(-r * 1.6, r * 1.2, shine)
	var a := PackedVector2Array()
	var b := PackedVector2Array()
	for i in 17:
		var y := lerpf(-r, r, i / 16.0)
		var half := sqrt(maxf(r * r - y * y, 0.0))
		var x0 := clampf(left + y * slant, -half, half)
		var x1 := clampf(left + width + y * slant, -half, half)
		a.append(c + Vector2(x0, y))
		b.append(c + Vector2(x1, y))
	b.reverse()
	a.append_array(b)
	# Collapsed (fully clipped) rows give zero-area slivers, which Godot refuses to triangulate; skip the band then.
	if Geometry2D.triangulate_polygon(a).is_empty():
		return
	draw_colored_polygon(a, Color(1, 1, 1, 0.6))
