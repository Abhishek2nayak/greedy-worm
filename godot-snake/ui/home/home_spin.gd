class_name HomeSpin
extends Control
## The lobby's Daily Spin: a golden wheel with a label badge. While a spin is waiting a halo breathes and the wheel
## rocks to draw the eye; otherwise it rests and shows the wait. Port of SpinWheel.kt plus showSpin() in HomeActivity.

signal pressed

const COLORS := [Color8(0x81, 0x3B, 0xC2), Color8(0xC5, 0x8B, 0xFA)]
const SUN := Color8(0xFF, 0xC8, 0x3D)
const GOLD_RIM := Color8(0xE8, 0xAF, 0x2C)

var ready_to_spin := false
var label := "DAILY SPIN"

var _t := 0.0
var _glow: GradientTexture2D
var _label_font := Fonts.heavy()


func _init() -> void:
	mouse_filter = Control.MOUSE_FILTER_STOP
	focus_mode = Control.FOCUS_NONE
	var g := Gradient.new()
	g.colors = PackedColorArray([Color8(0xFF, 0xE0, 0x70, 0xF2), Color8(0xFF, 0xB0, 0x2E, 0xCC), Color8(0xFF, 0x6A, 0x3D, 0x66), Color8(0xFF, 0x4A, 0x8A, 0)])
	g.offsets = PackedFloat32Array([0.0, 0.33, 0.66, 1.0])
	_glow = GradientTexture2D.new()
	_glow.gradient = g
	_glow.fill = GradientTexture2D.FILL_RADIAL
	_glow.fill_from = Vector2(0.5, 0.5)
	_glow.fill_to = Vector2(1.0, 0.5)
	_glow.width = 256
	_glow.height = 256


func _process(delta: float) -> void:
	if ready_to_spin:
		_t += delta
		queue_redraw()


func _gui_input(event: InputEvent) -> void:
	if event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT:
		pivot_offset = size * 0.5
		var tw := create_tween()
		if event.pressed:
			tw.tween_property(self, "scale", Vector2.ONE * 0.92, 0.07)
		else:
			tw.set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
			tw.tween_property(self, "scale", Vector2.ONE, 0.26)
			if Rect2(Vector2.ZERO, size).has_point(event.position):
				Game.click()
				pressed.emit()
		accept_event()


func _draw() -> void:
	var dp := UI.dp()
	# 0..1 breathing phase (950 ms each way, eased), 0 when resting.
	var t := 0.0
	if ready_to_spin:
		t = 0.5 - 0.5 * cos(_t * TAU / 1.9)
	var badge_h := 30.0 * dp
	var frame := Rect2(0, 0, size.x, size.y - badge_h + 14.0 * dp)
	var c := frame.get_center()
	if ready_to_spin:
		var gr := minf(frame.size.x, frame.size.y) * 0.5 * (0.9 + 0.16 * t)
		draw_texture_rect(_glow, Rect2(c - Vector2.ONE * gr, Vector2.ONE * gr * 2.0), false, Color(1, 1, 1, 0.45 + 0.55 * t))
	var view := frame.grow(-22.0 * dp)
	var r := minf(view.size.x, view.size.y) * 0.44
	if r > 0.0:
		_wheel(view.get_center(), r, deg_to_rad(-8.0 + 16.0 * t) if ready_to_spin else 0.0)
	_badge(Vector2(size.x * 0.5, size.y - badge_h * 0.5), badge_h, dp, 1.0 + 0.06 * t)


func _wheel(c: Vector2, r: float, angle: float) -> void:
	draw_circle(c, r * 1.1, Color8(0xFF, 0xE0, 0x70))
	draw_circle(c, r * 1.02, Color8(0x5A, 0x0B, 0x18))
	var n: int = Game.SPIN_REWARDS.size()
	var step := TAU / n
	for i in n:
		var a0 := angle - PI / n - PI / 2.0 + i * step
		var pie := PackedVector2Array([c])
		for k in 13:
			pie.append(c + Vector2.from_angle(a0 + step * k / 12.0) * r)
		draw_colored_polygon(pie, COLORS[i % 2])
		draw_polyline(PackedVector2Array([pie[1], c, pie[13]]), SUN, maxf(1.0, r * 0.012))
	for i in 16:
		var p := c + Vector2.from_angle(i * PI / 8.0) * r * 1.055
		draw_circle(p, r * 0.022, Color8(0xFF, 0xF5, 0xCF) if i % 2 == 0 else Color8(0xFF, 0xCB, 0x42))
	draw_circle(c, r * 0.24, SUN)
	draw_circle(c, r * 0.19, Color8(0x7A, 0x0D, 0x1D))
	_star(c, r * 0.12)
	var tip := PackedVector2Array([c + Vector2(-r * 0.14, -r * 1.14), c + Vector2(r * 0.14, -r * 1.14), c + Vector2(0, -r * 0.8)])
	draw_colored_polygon(tip, Color8(0xFF, 0xD1, 0x4C))
	draw_polyline(PackedVector2Array([tip[0], tip[1], tip[2], tip[0]]), Color8(0xFF, 0xF4, 0xBD), maxf(1.0, r * 0.015))



func _star(c: Vector2, r: float) -> void:
	var pts := PackedVector2Array()
	for i in 10:
		pts.append(c + Vector2.from_angle(-PI / 2.0 + i * PI / 5.0) * (r if i % 2 == 0 else r * 0.45))
	draw_colored_polygon(pts, Color.WHITE)


# The pill under the wheel (spin_label drawable) with its heavy white caption.
func _badge(c: Vector2, h: float, dp: float, k: float) -> void:
	var px := roundi(14.0 * dp)
	var w := _label_font.get_string_size(label, HORIZONTAL_ALIGNMENT_LEFT, -1, px).x * k
	var rect := Rect2(c - Vector2(w * 0.5 + 14.0 * dp * k, h * 0.5 * k), Vector2(w + 28.0 * dp * k, h * k))
	Drawable.draw(self, "spin_label", rect, dp * k)
	var base := c.y + (_label_font.get_ascent(px) - _label_font.get_descent(px)) * 0.5 * k
	var fs := roundi(px * k)
	var x := c.x - w * 0.5
	draw_string(_label_font, Vector2(x, base + 1.5 * dp), label, HORIZONTAL_ALIGNMENT_LEFT, -1, fs, Color(0, 0, 0, 0.7))
	draw_string(_label_font, Vector2(x, base), label, HORIZONTAL_ALIGNMENT_LEFT, -1, fs, Color.WHITE)
