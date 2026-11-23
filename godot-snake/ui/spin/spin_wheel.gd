class_name SpinWheel
extends Control
## The daily wheel (ui/SpinWheel.kt). The pointer stays fixed at the top; the amounts turn with their segments.
## `angle` is the wheel's rotation in degrees, clockwise; SpinWheel.landing_angle(i) brings slot i under the pointer.

const SEGMENT_A := Color8(0x81, 0x3B, 0xC2)
const SEGMENT_B := Color8(0xC5, 0x8B, 0xFA)
const RIM_DARK := Color8(0x5A, 0x0B, 0x18)
const HUB_DARK := Color8(0x7A, 0x0D, 0x1D)
const BULBS := 16

var angle := 0.0:
	set(v):
		angle = v
		queue_redraw()
## 0..1, how far the pointer is kicked back by a peg; the screen sets it on every tick and it springs back.
var flick := 0.0:
	set(v):
		flick = v
		queue_redraw()
## The slot to pulse after landing, or -1.
var highlight := -1
## Bulbs chase around the rim while the wheel is turning.
var spinning := false
var _t := 0.0
var _coin: Texture2D = load("res://assets/res/coin.png")


func _init() -> void:
	mouse_filter = Control.MOUSE_FILTER_IGNORE


static func landing_angle(index: int) -> float:
	return float((360 - index * 45) % 360)


func _process(delta: float) -> void:
	_t += delta
	if flick > 0.0:
		flick = maxf(0.0, flick - delta * 7.0)
	queue_redraw()


func _draw() -> void:
	var c := size * 0.5
	var r := minf(size.x, size.y) * 0.44
	if r <= 0.0:
		return
	_rim(c, r)
	var rewards: Array = Game.SPIN_REWARDS
	var font := Fonts.heavy()
	for i in rewards.size():
		var a0 := deg_to_rad(angle - 112.5 + i * 45.0)
		var base := SEGMENT_A if i % 2 == 0 else SEGMENT_B
		_pie(c, r, a0, a0 + deg_to_rad(45.0), base)
		if i == highlight:
			var glow := 0.25 + 0.2 * sin(_t * 8.0)
			_pie(c, r, a0, a0 + deg_to_rad(45.0), Color(1, 1, 1, glow))
		# The amount, upright on its own segment: rotate the canvas to the segment's centre line.
		draw_set_transform(c, deg_to_rad(angle + i * 45.0), Vector2.ONE)
		var px := roundi(r * 0.15)
		var txt := str(rewards[i])
		var w := font.get_string_size(txt, HORIZONTAL_ALIGNMENT_LEFT, -1, px).x
		var ink := Color.WHITE if i % 2 == 0 else UI.INK
		var y := -r * 0.64 + (font.get_ascent(px) - font.get_descent(px)) * 0.5
		draw_string(font, Vector2(-w * 0.5, y), txt, HORIZONTAL_ALIGNMENT_LEFT, -1, px, ink)
		var s := r * 0.15
		draw_texture_rect(_coin, Rect2(-s * 0.5, -r * 0.84 - s * 0.5, s, s), false)
		draw_set_transform(Vector2.ZERO, 0.0, Vector2.ONE)
	_bulbs(c, r)
	_hub(c, r)
	_pointer(c, r)


## Gold bezel and a dark ring behind the segments, with an ink outline so it sits like a sticker.
func _rim(c: Vector2, r: float) -> void:
	var outer := _circle(c, r * 1.1, 48)
	var colors := PackedColorArray()
	for p in outer:
		var t := clampf((p.y - (c.y - r * 1.1)) / (r * 2.2), 0.0, 1.0)
		colors.append(Color8(0xFF, 0xF5, 0xB2).lerp(UI.SUN, t * 2.0) if t < 0.5 else UI.SUN.lerp(Color8(0xAA, 0x5A, 0x10), (t - 0.5) * 2.0))
	draw_polygon(outer, colors)
	var loop := outer.duplicate()
	loop.append(outer[0])
	draw_polyline(loop, UI.INK, maxf(2.0, r * 0.02), true)
	draw_circle(c, r * 1.02, RIM_DARK)


func _pie(c: Vector2, r: float, a0: float, a1: float, color: Color) -> void:
	var pts := PackedVector2Array([c])
	var steps := 12
	for k in steps + 1:
		var a := lerpf(a0, a1, float(k) / steps)
		pts.append(c + Vector2(cos(a), sin(a)) * r)
	draw_colored_polygon(pts, color)
	if color.a >= 1.0:
		var edge := pts.duplicate()
		edge.append(c)
		draw_polyline(edge, UI.SUN, maxf(1.0, r * 0.012), true)


func _circle(c: Vector2, r: float, n: int) -> PackedVector2Array:
	var pts := PackedVector2Array()
	for i in n:
		var a := TAU * i / n
		pts.append(c + Vector2(cos(a), sin(a)) * r)
	return pts


func _bulbs(c: Vector2, r: float) -> void:
	# Idle: every other bulb, swapping slowly. Spinning: they race.
	var phase := int(_t * (14.0 if spinning else 2.0))
	for i in BULBS:
		var a := TAU * i / BULBS
		var lit := (i + phase) % 2 == 0
		var col := Color8(0xFF, 0xF5, 0xCF) if lit else Color8(0xFF, 0xCB, 0x42)
		var pos := c + Vector2(cos(a), sin(a)) * r * 1.055
		if lit:
			draw_circle(pos, r * 0.05, Color(1, 0.9, 0.5, 0.35))
		draw_circle(pos, r * 0.022, col)


func _hub(c: Vector2, r: float) -> void:
	draw_circle(c, r * 0.26, UI.INK)
	draw_circle(c, r * 0.24, UI.SUN)
	draw_circle(c, r * 0.19, HUB_DARK)
	var star := PackedVector2Array()
	for i in 10:
		var a := -PI * 0.5 + PI * i / 5.0
		star.append(c + Vector2(cos(a), sin(a)) * r * (0.12 if i % 2 == 0 else 0.052))
	draw_colored_polygon(star, Color.WHITE)


## The fixed pointer; a peg passing kicks it sideways about its top edge.
func _pointer(c: Vector2, r: float) -> void:
	var pivot := c + Vector2(0, -r * 1.14)
	draw_set_transform(pivot, deg_to_rad(-flick * 22.0), Vector2.ONE)
	var tri := PackedVector2Array([Vector2(-r * 0.14, 0), Vector2(r * 0.14, 0), Vector2(0, r * 0.34)])
	draw_colored_polygon(tri, Color8(0xFF, 0xD1, 0x4C))
	var loop := tri.duplicate()
	loop.append(tri[0])
	draw_polyline(loop, UI.INK, maxf(2.0, r * 0.03), true)
	draw_polyline(loop, Color8(0xFF, 0xF4, 0xBD), maxf(1.0, r * 0.012), true)
	draw_set_transform(Vector2.ZERO, 0.0, Vector2.ONE)
