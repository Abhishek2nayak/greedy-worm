class_name Confetti
extends Control
## A spray of paper bits and coins for celebrations: bursts out of a point, tumbles, falls under gravity and removes
## itself. Simulated here by hand (one draw call per bit) rather than as nodes, so a burst costs almost nothing.

const COLORS: Array[Color] = [Color8(0xFF, 0xC8, 0x3D), Color8(0x45, 0xD2, 0x5D), Color8(0xFF, 0x5C, 0x7A),
	Color8(0x6E, 0xC6, 0xFF), Color8(0xFF, 0x8A, 0x1F), Color8(0xFF, 0xF4, 0xDC)]

var _bits: Array[Bit] = []
var _coin: Texture2D = load("res://assets/res/coin.png")


class Bit:
	var pos: Vector2
	var vel: Vector2
	var angle: float
	var spin: float
	var flutter: float
	var size: float
	var color: Color
	var coin: bool


func _init() -> void:
	set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	mouse_filter = Control.MOUSE_FILTER_IGNORE
	set_process(false)


## Sprays `count` bits upward and outward from a point in this control's space; `coin_share` of them are coins.
func burst(origin: Vector2, count: int, coin_share := 0.25) -> void:
	var dp := UI.dp()
	for i in count:
		var b := Bit.new()
		b.pos = origin
		var dir := Vector2.from_angle(randf_range(-PI * 0.95, -PI * 0.05))
		b.vel = dir * randf_range(350.0, 1100.0) * dp / 2.5
		b.angle = randf() * TAU
		b.spin = randf_range(-9.0, 9.0)
		b.flutter = randf() * TAU
		b.coin = randf() < coin_share
		b.size = (randf_range(15.0, 22.0) if b.coin else randf_range(6.0, 11.0)) * dp
		b.color = COLORS[randi() % COLORS.size()]
		_bits.append(b)
	set_process(true)


func _process(delta: float) -> void:
	var g := 1500.0 * UI.dp() / 2.5
	for b in _bits:
		b.vel.y += g * delta
		b.vel.x *= 1.0 - 0.9 * delta
		b.pos += b.vel * delta
		b.angle += b.spin * delta
		b.flutter += 9.0 * delta
	_bits = _bits.filter(func(b: Bit) -> bool: return b.pos.y < size.y + 60.0)
	if _bits.is_empty():
		set_process(false)
	queue_redraw()


func _draw() -> void:
	for b in _bits:
		# Squashing one axis with a sine fakes the bit turning edge-on as it tumbles.
		var squash := absf(sin(b.flutter))
		draw_set_transform(b.pos, b.angle, Vector2(1.0, maxf(squash, 0.15)))
		if b.coin:
			draw_texture_rect(_coin, Rect2(Vector2.ONE * -b.size * 0.5, Vector2.ONE * b.size), false)
		else:
			draw_rect(Rect2(Vector2(-b.size * 0.5, -b.size * 0.275), Vector2(b.size, b.size * 0.55)), b.color)
