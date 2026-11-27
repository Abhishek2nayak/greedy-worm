class_name HomePopup
extends Control
## A modal card over a dark scrim, like the Kotlin settings and daily sheets: a rounded panel under a ribbon title with
## a round close button. Fill `body` with the content, then call `open()`. Emits `closed` when dismissed.

signal closed

var body := VBoxContainer.new()
var _panel: DPanel
var _ribbon: DButton
var _close: DButton
var _card: Control
var _width_dp := 410.0


func _init(title: String, ribbon_drawable: String, width_dp: float) -> void:
	# Modal: the native ad banner hides while this is shown (Game.track_modal).
	tree_entered.connect(func() -> void: Game.track_modal(self))
	_width_dp = width_dp
	set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	mouse_filter = Control.MOUSE_FILTER_STOP
	var scrim := UI.scrim()
	add_child(scrim)
	# A tap on the dim area closes the card, as the Kotlin back button does.
	scrim.gui_input.connect(func(e: InputEvent) -> void:
		if e is InputEventMouseButton and e.pressed:
			close())
	body.alignment = BoxContainer.ALIGNMENT_BEGIN
	_panel = DPanel.new("panel_modal", 0.0, width_dp)
	_panel.padding(22, 40, 22, 22)
	_panel.add_child(body)
	_ribbon = DButton.new(ribbon_drawable, title, 26.0, 54.0, 240.0)
	_ribbon.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_ribbon.shadow_color = UI.INK
	_ribbon.shadow_dy = 3.0
	_ribbon.font_px = roundi(26.0 * UI.dp())
	var tw := _ribbon.font.get_string_size(title, HORIZONTAL_ALIGNMENT_LEFT, -1, _ribbon.font_px).x
	_ribbon.custom_minimum_size.x = maxf(240.0 * UI.dp(), tw + 60.0 * UI.dp())
	_close = DButton.new("btn_close", "✕", 24.0, 52.0, 52.0)
	_close.shadow_color = Color(0, 0, 0, 0.6)
	_close.shadow_dy = 1.5
	_close.pressed.connect(close)
	_card = _PopupCard.new(_panel, _ribbon, _close)
	scrim.add_child(UI.center(_card))


## Pops the card in from small.
func open(parent: Node) -> void:
	parent.add_child(self)
	_card.pivot_offset = _card.get_combined_minimum_size() * 0.5
	_card.scale = Vector2(0.8, 0.8)
	_card.modulate.a = 0.0
	var tw := create_tween().set_parallel()
	tw.set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	tw.tween_property(_card, "scale", Vector2.ONE, 0.26)
	tw.tween_property(_card, "modulate:a", 1.0, 0.2)


func close() -> void:
	if is_queued_for_deletion():
		return
	closed.emit()
	queue_free()


## Lays the panel under the ribbon and pins the close button to the top-right corner.
class _PopupCard extends Control:
	const RIBBON_DROP_DP := 26.0
	var panel: Control
	var ribbon: Control
	var close: Control

	func _init(p: Control, r: Control, c: Control) -> void:
		panel = p
		ribbon = r
		close = c
		add_child(panel)
		add_child(ribbon)
		add_child(close)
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
		close.size = close.get_combined_minimum_size()
		close.position = Vector2(size.x - close.size.x, 2.0 * UI.dp())
