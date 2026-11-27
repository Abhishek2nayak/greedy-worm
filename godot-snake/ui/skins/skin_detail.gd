class_name SkinDetail
extends Control
## A skin's own panel over the grid (Kotlin detailPanel): the worm big and wearing your glow, its rarity, name, and one
## clear action. Tapping outside, or the close button, dismisses it.

signal closed
## The action button was pressed for this look (equip, unlock, or "get coins").
signal acted(look: Look)

var look: Look
var _worm: WormPreview
var _rarity: Control
var _name: Label
var _status: Label
var _action: DButton
## Colour swatches, shown for code skins (plain worms the player recolours).
var _colors: HFlowContainer


func _init() -> void:
	# Modal: the native ad banner hides while this is shown (Game.track_modal).
	tree_entered.connect(func() -> void: Game.track_modal(self))


func _ready() -> void:
	var d := UI.dp()
	visible = false
	set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	mouse_filter = Control.MOUSE_FILTER_STOP
	var dim := ColorRect.new()
	dim.color = Color(0, 0, 0, 0.7)
	dim.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	dim.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(dim)
	var holder := Control.new()
	holder.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	holder.anchor_left = 1.0 / 7.0
	holder.anchor_right = 6.0 / 7.0
	holder.anchor_top = 1.0 / 8.0
	holder.anchor_bottom = 7.0 / 8.0
	holder.offset_left = 0
	holder.offset_right = 0
	holder.offset_top = 0
	holder.offset_bottom = 0
	add_child(holder)
	var panel := StickerPanel.new(Color8(0x2A, 0x1E, 0x33), 18.0, 5.0, Color8(0x6E, 0x5A, 0x78), 2.0, 12.0)
	panel.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	panel.mouse_filter = Control.MOUSE_FILTER_STOP
	holder.add_child(panel)
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", roundi(16.0 * d))
	panel.add_child(row)
	var stage := Control.new()
	stage.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	stage.size_flags_stretch_ratio = 1.35
	stage.draw.connect(func() -> void:
		SkinsKit.box(stage, Rect2(Vector2.ZERO, stage.size), Color8(0x12, 0x0C, 0x1A), 14.0)
		stage.draw_texture_rect(SkinsKit.stage_texture(Color8(0x3A, 0x29, 0x50), Color8(0x12, 0x0C, 0x1A, 0)), Rect2(Vector2.ZERO, stage.size), false))
	_worm = WormPreview.new()
	_worm.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	for side in ["offset_left", "offset_top"]:
		_worm.set(side, 8.0 * d)
	for side in ["offset_right", "offset_bottom"]:
		_worm.set(side, -8.0 * d)
	stage.add_child(_worm)
	row.add_child(stage)
	var info := VBoxContainer.new()
	info.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	info.alignment = BoxContainer.ALIGNMENT_CENTER
	info.add_theme_constant_override("separation", roundi(8.0 * d))
	_rarity = Control.new()
	_rarity.custom_minimum_size = Vector2(96, 24) * d
	_rarity.size_flags_horizontal = Control.SIZE_SHRINK_BEGIN
	_rarity.draw.connect(_draw_rarity)
	info.add_child(_rarity)
	_name = UI.label("", 26.0, UI.TEXT_MAIN, true, HORIZONTAL_ALIGNMENT_LEFT)
	_name.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	UI.shadow(_name, UI.INK, 2.0, 0.0)
	info.add_child(_name)
	_status = UI.label("", 14.0, Color(UI.TEXT_MAIN, 0.8), true, HORIZONTAL_ALIGNMENT_LEFT)
	info.add_child(_status)
	_colors = HFlowContainer.new()
	_colors.add_theme_constant_override("h_separation", roundi(6.0 * d))
	_colors.add_theme_constant_override("v_separation", roundi(6.0 * d))
	for c in SkinLibrary.palette():
		_colors.add_child(_swatch(c, d))
	info.add_child(_colors)
	info.add_child(UI.spacer(8.0))
	_action = DButton.new("arcade_green", "", 17.0, 50.0)
	_action.pressed.connect(func() -> void: acted.emit(look))
	info.add_child(_action)
	row.add_child(info)
	var close := DButton.new("btn_close_round", "", 20.0, 40.0, 40.0)
	close.set_anchors_and_offsets_preset(Control.PRESET_TOP_RIGHT)
	close.offset_left = -28.0 * d
	close.offset_right = 12.0 * d
	close.offset_top = -12.0 * d
	close.offset_bottom = 28.0 * d
	SkinsKit.overlay(close, func(layer: Control) -> void: SkinsKit.cross(layer, layer.size * 0.5 + Vector2(0, -1.5 * d), 13.0 * d, UI.TEXT_MAIN, 3.0 * d))
	close.pressed.connect(dismiss)
	holder.add_child(close)
	visibility_changed.connect(func() -> void: _worm.set_process(is_visible_in_tree()))


func _gui_input(event: InputEvent) -> void:
	if event is InputEventMouseButton and event.pressed and event.button_index == MOUSE_BUTTON_LEFT:
		dismiss()
	accept_event()


func dismiss() -> void:
	visible = false
	closed.emit()


func open(look_: Look) -> void:
	look = look_
	visible = true
	refresh()


## Brings the name, status and action in line with what the player owns and wears right now.
func refresh() -> void:
	if look == null:
		return
	_worm.look = look
	_name.text = look.title.to_upper()
	var equipped := Game.look_id == look.id
	var owned := Game.owns(look)
	_status.text = "You're wearing this skin" if equipped else ("In your collection" if owned else "Unlock for %s coins" % SkinsKit.group_digits(look.price))
	var affordable := Game.coins >= look.price
	var label := "EQUIPPED" if equipped else ("EQUIP" if owned else ("UNLOCK  %s" % SkinsKit.group_digits(look.price) if affordable else "GET COINS"))
	SkinsKit.style_action(_action, label, not equipped, not owned and affordable)
	var sk := SkinLibrary.by_name(look.skin_name)
	_colors.visible = sk != null and sk.code
	if _colors.visible:
		for sw: Control in _colors.get_children():
			sw.set_meta("on", sw.get_meta("color").is_equal_approx(sk.color))
			sw.queue_redraw()
	_rarity.queue_redraw()


## One colour dot: tap to repaint the plain worm (saved per skin, used in rounds, menus and the Home avatar).
func _swatch(c: Color, d: float) -> Control:
	var sw := Control.new()
	sw.custom_minimum_size = Vector2(26, 26) * d
	sw.set_meta("color", c)
	sw.set_meta("on", false)
	sw.mouse_filter = Control.MOUSE_FILTER_STOP
	sw.draw.connect(func() -> void:
		var mid := sw.size * 0.5
		var r := minf(sw.size.x, sw.size.y) * 0.5
		if sw.get_meta("on"):
			sw.draw_circle(mid, r, UI.SUN)
		sw.draw_circle(mid, r - 3.0 * d, Color(0.1, 0.06, 0.12))
		sw.draw_circle(mid, r - 4.5 * d, c))
	sw.gui_input.connect(func(e: InputEvent) -> void:
		if e is InputEventMouseButton and e.pressed and e.button_index == MOUSE_BUTTON_LEFT:
			Game.click()
			Game.set_skin_color(look.skin_name, c)
			refresh()
			sw.accept_event())
	return sw


func _draw_rarity() -> void:
	if look == null:
		return
	var tag := SkinsKit.rarity_name(look)
	var d := UI.dp()
	var w := Fonts.heavy().get_string_size(tag, HORIZONTAL_ALIGNMENT_LEFT, -1, roundi(12.0 * d)).x + 20.0 * d
	var r := Rect2(Vector2.ZERO, Vector2(w, _rarity.size.y))
	SkinsKit.pill(_rarity, r, SkinsKit.rarity_color(look))
	SkinsKit.text(_rarity, tag, r, 12.0, UI.TEXT_MAIN, HORIZONTAL_ALIGNMENT_CENTER, false)
