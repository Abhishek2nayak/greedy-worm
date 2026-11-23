class_name SkinsPicker
extends VBoxContainer
## The shape Glow FX and Backgrounds share (Kotlin GlowPage / BackgroundPage): a big stage showing the choice, a row of
## option cards to pick from, and one button to unlock or equip. Subclasses fill the item hooks below.

signal changed
signal need_coins

var selected := 0
var stage: Control
var heading: Label
var hint: Label
var _row: HBoxContainer
var _cards: Array[SkinsOption] = []
var _action: DButton


func _init() -> void:
	size_flags_vertical = Control.SIZE_EXPAND_FILL
	add_theme_constant_override("separation", roundi(6.0 * UI.dp()))


## Builds the stage, row and button once the subclass has set up its items.
func build() -> void:
	stage = Control.new()
	stage.size_flags_vertical = Control.SIZE_EXPAND_FILL
	stage.clip_contents = true
	stage.draw.connect(_draw_stage)
	add_child(stage)
	var box := VBoxContainer.new()
	box.mouse_filter = Control.MOUSE_FILTER_IGNORE
	box.position = Vector2(12, 10) * UI.dp()
	heading = UI.label("", 22.0, UI.TEXT_MAIN, true, HORIZONTAL_ALIGNMENT_LEFT)
	UI.shadow(heading, UI.INK, 2.0, 0.0)
	box.add_child(heading)
	hint = UI.label("", 12.0, Color(UI.TEXT_MAIN, 0.7), true, HORIZONTAL_ALIGNMENT_LEFT)
	box.add_child(hint)
	stage.add_child(box)
	_row = HBoxContainer.new()
	_row.add_theme_constant_override("separation", roundi(8.0 * UI.dp()))
	for i in _count():
		var card := SkinsOption.new(_title(i), _paint_option.bind(i))
		card.tapped.connect(func() -> void:
			selected = i
			refresh())
		_cards.append(card)
		_row.add_child(card)
	var scroll := ScrollContainer.new()
	scroll.vertical_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_SHOW_NEVER
	scroll.custom_minimum_size.y = 104.0 * UI.dp()
	scroll.add_child(_row)
	add_child(scroll)
	_action = DButton.new("arcade_green", "", 16.0, 46.0)
	_action.pressed.connect(_act)
	add_child(_action)
	refresh()


func refresh() -> void:
	_refresh_stage()
	for i in _cards.size():
		_cards[i].show_state(i == selected, _worn(i), _status(i), _owned(i), 0 if _owned(i) else _price(i))
	var worn := _worn(selected)
	var owned := _owned(selected)
	var price := _price(selected)
	var affordable := Game.coins >= price
	var label := "EQUIPPED"
	if not worn:
		label = "EQUIP" if owned else ("UNLOCK  %s" % SkinsKit.group_digits(price) if affordable else "GET COINS  -  NEED %s" % SkinsKit.group_digits(price - Game.coins))
	SkinsKit.style_action(_action, label, not worn, not owned and affordable)
	stage.queue_redraw()


func _act() -> void:
	if _worn(selected):
		return
	if not _owned(selected) and Game.coins < _price(selected):
		need_coins.emit()
		return
	if _equip(selected):
		changed.emit()
		refresh()


func _draw_stage() -> void:
	SkinsKit.box(stage, Rect2(Vector2.ZERO, stage.size), Color8(0x0E, 0x0A, 0x16), 14.0)
	stage.draw_texture_rect(_backdrop(), Rect2(Vector2.ZERO, stage.size), false)


func _backdrop() -> Texture2D:
	return SkinsKit.stage_texture(Color8(0x2A, 0x1D, 0x3D), Color8(0x0E, 0x0A, 0x16, 0))


# --- Hooks ---------------------------------------------------------------------------------------------------------

func _count() -> int:
	return 0


func _title(_i: int) -> String:
	return ""


func _paint_option(_card: Control, _rect: Rect2, _i: int) -> void:
	pass


func _status(_i: int) -> String:
	return ""


func _worn(_i: int) -> bool:
	return false


func _owned(_i: int) -> bool:
	return true


func _price(_i: int) -> int:
	return 0


func _equip(_i: int) -> bool:
	return false


func _refresh_stage() -> void:
	pass
