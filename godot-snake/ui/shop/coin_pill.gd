class_name CoinPill
extends Control
## The coin counter in a screen's top bar (pill_profile + coin icon). Counts up to a new amount and pops when it grows.

var amount := 0
var _shown := 0.0
var _pop := 0.0
var _tween: Tween
var _coin: Texture2D = load("res://assets/res/coin.png")


func _init() -> void:
	custom_minimum_size = Vector2(124, 44) * UI.dp()
	mouse_filter = Control.MOUSE_FILTER_IGNORE
	pivot_offset = custom_minimum_size * 0.5


func snap(n: int) -> void:
	amount = n
	_shown = n
	queue_redraw()


## Shows the new amount: the number rolls up (or down) and the pill bounces when coins arrive.
func set_amount(n: int) -> void:
	if n == amount:
		return
	var grew := n > amount
	amount = n
	if _tween:
		_tween.kill()
	_tween = create_tween().set_parallel(true)
	_tween.tween_method(_roll, _shown, float(n), 0.6).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_OUT)
	if grew:
		_tween.tween_method(_bounce, 1.0, 0.0, 0.45)


func _roll(v: float) -> void:
	_shown = v
	queue_redraw()


func _bounce(v: float) -> void:
	_pop = sin(v * PI) * 0.18
	scale = Vector2.ONE * (1.0 + _pop)


func _draw() -> void:
	var dp := UI.dp()
	Drawable.draw(self, "pill_profile", Rect2(Vector2.ZERO, size), dp)
	var s := 32.0 * dp
	draw_texture_rect(_coin, Rect2(5 * dp, (size.y - s) * 0.5, s, s), false)
	var font := Fonts.heavy()
	var px := roundi(18.0 * dp)
	var txt := Sticker.group(roundi(_shown))
	var w := font.get_string_size(txt, HORIZONTAL_ALIGNMENT_LEFT, -1, px).x
	var cx := (5 + 32 + 8) * dp + (size.x - (5 + 32 + 8 + 16) * dp - w) * 0.5
	var y := (size.y + font.get_ascent(px) - font.get_descent(px)) * 0.5
	draw_string(font, Vector2(cx, y + 2.5 * dp), txt, HORIZONTAL_ALIGNMENT_LEFT, -1, px, UI.INK)
	draw_string(font, Vector2(cx, y), txt, HORIZONTAL_ALIGNMENT_LEFT, -1, px, UI.TEXT_MAIN)
