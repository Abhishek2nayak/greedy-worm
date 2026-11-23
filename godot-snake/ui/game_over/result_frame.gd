class_name ResultFrame
extends Control
## The shell of the end-of-round cards, matching the Home popups: a red modal panel under a ribbon title, over a dim
## scrim. It pops in with an overshoot, and its buttons ignore taps until the card has settled, so a player still
## steering when the round ends doesn't hit one by accident. Subclasses fill `body`, register buttons with `gate()`
## and animate their content in `_intro()`.

## Taps are accepted from now on.
signal settled

const SETTLE := 0.6
const RIBBON_DROP_DP := 26.0

var body := VBoxContainer.new()
var card: Control
var ribbon: DButton
## Above the card, so a burst can spray over it.
var fx := Confetti.new()
var _scrim: ColorRect
var _gated: Array[Control] = []


func _init(title: String, width_dp: float) -> void:
	set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	mouse_filter = Control.MOUSE_FILTER_STOP
	# The scrim swallows taps but, unlike the Home popups, a tap on it must not dismiss a result card.
	_scrim = UI.scrim()
	add_child(_scrim)
	body.alignment = BoxContainer.ALIGNMENT_BEGIN
	var panel := DPanel.new("panel_modal", 0.0, width_dp)
	panel.padding(22, 36, 22, 20)
	panel.add_child(body)
	ribbon = DButton.new("ribbon_pink", title, 26.0, 54.0, 240.0)
	ribbon.mouse_filter = Control.MOUSE_FILTER_IGNORE
	ribbon.shadow_color = UI.INK
	ribbon.shadow_dy = 3.0
	var tw := ribbon.font.get_string_size(title, HORIZONTAL_ALIGNMENT_LEFT, -1, ribbon.font_px).x
	ribbon.custom_minimum_size.x = maxf(240.0 * UI.dp(), tw + 60.0 * UI.dp())
	card = _Stack.new(panel, ribbon)
	_scrim.add_child(UI.center(card))
	add_child(fx)


func _ready() -> void:
	_scrim.modulate.a = 0.0
	card.modulate.a = 0.0
	# One frame for the containers to size the card, so it can scale around its own centre.
	await get_tree().process_frame
	card.pivot_offset = card.size * 0.5
	card.scale = Vector2.ONE * 0.55
	var tw := create_tween().set_parallel()
	tw.tween_property(_scrim, "modulate:a", 1.0, 0.25)
	tw.tween_property(card, "modulate:a", 1.0, 0.18)
	tw.tween_property(card, "scale", Vector2.ONE, 0.42).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	pop(ribbon, 0.12, 0.5, 0.4)
	_intro()
	later(SETTLE, _open_buttons)


## Content animates in here, once the card has been laid out.
func _intro() -> void:
	pass


## Makes a button ignore taps until the card has settled.
func gate(b: Control) -> void:
	b.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_gated.append(b)


func _open_buttons() -> void:
	for b in _gated:
		b.mouse_filter = Control.MOUSE_FILTER_STOP
	settled.emit()


## Runs `f` after `seconds`; dies with the card.
func later(seconds: float, f: Callable) -> void:
	create_tween().tween_callback(f).set_delay(seconds)


## Hides `c` now and scales it up from `from` with an overshoot after `delay`.
func pop(c: Control, delay: float, from := 0.4, dur := 0.35) -> void:
	c.pivot_offset = c.size * 0.5
	c.scale = Vector2.ONE * from
	c.modulate.a = 0.0
	var tw := create_tween().set_parallel()
	tw.tween_property(c, "modulate:a", 1.0, dur * 0.5).set_delay(delay)
	tw.tween_property(c, "scale", Vector2.ONE, dur).set_delay(delay).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)


## A quick sideways wobble of the whole card for impacts.
func shake() -> void:
	var tw := create_tween()
	for a in [0.02, -0.016, 0.01, -0.005, 0.0]:
		tw.tween_property(card, "rotation", a, 0.05)


## Centre of `c` in this frame's space, for aiming a confetti burst.
func centre_of(c: Control) -> Vector2:
	return get_global_transform().affine_inverse() * (c.global_position + c.size * c.scale * 0.5)


static func icon(name_: String, dp: float) -> TextureRect:
	var t := TextureRect.new()
	t.texture = Art.tex(name_)
	t.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	t.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	t.custom_minimum_size = Vector2.ONE * dp * UI.dp()
	t.mouse_filter = Control.MOUSE_FILTER_IGNORE
	return t


## Lays the panel under the ribbon, which overhangs the panel's top edge.
class _Stack extends Control:
	var panel: Control
	var ribbon: Control

	func _init(p: Control, r: Control) -> void:
		panel = p
		ribbon = r
		add_child(panel)
		add_child(ribbon)
		mouse_filter = Control.MOUSE_FILTER_PASS

	func _get_minimum_size() -> Vector2:
		var m := panel.get_combined_minimum_size()
		return Vector2(m.x, m.y + RIBBON_DROP_DP * UI.dp())

	func _notification(what: int) -> void:
		if what != NOTIFICATION_RESIZED:
			return
		var drop := RIBBON_DROP_DP * UI.dp()
		panel.position = Vector2(0, drop)
		panel.size = Vector2(size.x, size.y - drop)
		ribbon.size = ribbon.get_combined_minimum_size()
		ribbon.position = Vector2((size.x - ribbon.size.x) * 0.5, 0)
