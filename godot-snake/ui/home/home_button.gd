class_name HomeButton
extends DButton
## A lobby button (Kotlin LobbyMenuButton): an arcade drawable, heavy label with a soft drop shadow that shrinks to fit,
## and an optional icon sitting just left of the label. It squashes while held and springs back, like Juice.pressable.

const PRESSED_SCALE := 0.92
const MIN_SP := 10.0
## The icons carry no padding of their own, so they stand a little off the label.
const ICON_GAP_DP := 5.0

var icon_scale := 0.62
var max_sp := 19.0
var _tween: Tween


func _init(drawable_: String, label: String, sp := 19.0, icon_: Texture2D = null, icon_scale_ := 0.62) -> void:
	super(drawable_, label, sp, 0.0)
	max_sp = sp
	icon = icon_
	icon_scale = icon_scale_
	text_color = Color8(0xFF, 0xF8, 0xEC)
	custom_minimum_size = Vector2.ZERO


func _gui_input(event: InputEvent) -> void:
	if enabled and event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT:
		_squash(event.pressed)
	super(event)


func _squash(down: bool) -> void:
	pivot_offset = size * 0.5
	if _tween:
		_tween.kill()
	_tween = create_tween()
	if down:
		_tween.tween_property(self, "scale", Vector2.ONE * PRESSED_SCALE, 0.07)
	else:
		_tween.set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
		_tween.tween_property(self, "scale", Vector2.ONE, 0.26)


func _draw() -> void:
	var dp := UI.dp()
	var state := "disabled" if not enabled else ("pressed" if _down else "default")
	Drawable.draw(self, drawable, Rect2(Vector2.ZERO, size), dp, state)
	var h := size.y
	var isz := h * icon_scale if icon else 0.0
	# The 3D face sits above the bottom lip, so the content rides a little high.
	var lift := -h * 0.04
	var avail := size.x - h * 0.6 - isz * 2.0
	var font := Fonts.heavy()
	var px := roundi(max_sp * dp)
	var w := font.get_string_size(text, HORIZONTAL_ALIGNMENT_LEFT, -1, px).x
	while w > avail and px > MIN_SP * dp:
		px -= 1
		w = font.get_string_size(text, HORIZONTAL_ALIGNMENT_LEFT, -1, px).x
	var col := text_color
	var base := (h + font.get_ascent(px) - font.get_descent(px)) * 0.5 + lift
	if icon:
		draw_texture_rect(icon, Rect2((size.x - w) * 0.5 - isz - ICON_GAP_DP * dp, (h - isz) * 0.5 + lift, isz, isz), false, Color(1, 1, 1, col.a))
	var x := (size.x - w) * 0.5
	if shadow_color.a > 0.0:
		draw_string(font, Vector2(x, base + shadow_dy * dp), text, HORIZONTAL_ALIGNMENT_LEFT, -1, px, shadow_color)
	draw_string(font, Vector2(x, base), text, HORIZONTAL_ALIGNMENT_LEFT, -1, px, col)
