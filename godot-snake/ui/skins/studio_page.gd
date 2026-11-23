class_name StudioPage
extends HBoxContainer
## Customize, the Skin Studio (Kotlin SkinsActivity.customizePage): mix the painted head, body and tail of any skin and
## repaint the whole worm in one colour. The worm in progress lives in `Look.custom`, so the preview and the in-game
## painter draw it exactly; it only becomes the player's worm on SAVE (revert() puts the saved one back).

signal locked(skin_id: int)
signal saved

const HUES := [0, 22, 45, 80, 125, 160, 188, 212, 240, 268, 292, 325]
const NAMES := ["Head", "Body", "Tail", "Colour"]

var _kit: Array = [Look.STARTER_ID, Look.STARTER_ID, Look.STARTER_ID, -1]
var _worm: WormPreview
var _tabs: Array[SkinTab] = []
var _pages: Array[Control] = []
var _tiles: Array[Array] = [[], [], []]
var _original: SkinTab
var _dots: Array[HueDot] = []
var _stage: Control
var _toast: Callable


func _init(toast: Callable) -> void:
	_toast = toast
	size_flags_vertical = Control.SIZE_EXPAND_FILL
	add_theme_constant_override("separation", roundi(10.0 * UI.dp()))


func _ready() -> void:
	var saved := Game.kitbash()
	if not saved.is_empty():
		_kit = saved
	_build_stage()
	var right := VBoxContainer.new()
	right.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	right.size_flags_stretch_ratio = 1.0
	right.add_theme_constant_override("separation", roundi(8.0 * UI.dp()))
	var bar := HBoxContainer.new()
	bar.add_theme_constant_override("separation", roundi(6.0 * UI.dp()))
	right.add_child(bar)
	var drawer := MarginContainer.new()
	drawer.size_flags_vertical = Control.SIZE_EXPAND_FILL
	right.add_child(drawer)
	for i in NAMES.size():
		var tab := SkinTab.new(NAMES[i], 14.0, 38.0)
		tab.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		tab.tapped.connect(_select.bind(i))
		bar.add_child(tab)
		_tabs.append(tab)
		var page: Control = _part_page(i) if i < 3 else _colour_page()
		drawer.add_child(page)
		_pages.append(page)
	add_child(right)
	_select(0)
	_apply()


func _build_stage() -> void:
	var d := UI.dp()
	_stage = Control.new()
	_stage.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_stage.size_flags_stretch_ratio = 1.15
	_stage.clip_contents = true
	_stage.draw.connect(func() -> void:
		SkinsKit.box(_stage, Rect2(Vector2.ZERO, _stage.size), Color8(0x11, 0x0B, 0x19), 14.0)
		_stage.draw_texture_rect(SkinsKit.stage_texture(Color8(0x33, 0x24, 0x4A), Color8(0x11, 0x0B, 0x19, 0)), Rect2(Vector2.ZERO, _stage.size), false))
	_worm = WormPreview.new()
	_worm.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_worm.offset_top = 36.0 * d
	_worm.offset_bottom = -54.0 * d
	_stage.add_child(_worm)
	visibility_changed.connect(func() -> void: _worm.set_process(is_visible_in_tree()))
	var title := UI.label("MY WORM", 20.0, UI.TEXT_MAIN, true, HORIZONTAL_ALIGNMENT_LEFT)
	UI.shadow(title, UI.INK, 2.0, 0.0)
	title.position = Vector2(12, 8) * d
	_stage.add_child(title)
	var actions := HBoxContainer.new()
	actions.set_anchors_and_offsets_preset(Control.PRESET_BOTTOM_WIDE)
	actions.offset_left = 8.0 * d
	actions.offset_right = -8.0 * d
	actions.offset_top = -52.0 * d
	actions.offset_bottom = -8.0 * d
	actions.add_theme_constant_override("separation", roundi(6.0 * d))
	for spec in [["RANDOM", "arcade_blue"], ["SAVE", "arcade_green"]]:
		var b := DButton.new(spec[1], spec[0], 16.0, 44.0)
		b.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		b.shadow_color = UI.INK
		b.shadow_dy = 2.5
		b.pressed.connect(_randomise if spec[0] == "RANDOM" else _save)
		actions.add_child(b)
	_stage.add_child(actions)
	add_child(_stage)


func _select(i: int) -> void:
	for k in _tabs.size():
		_tabs[k].active = k == i
		_pages[k].visible = k == i
	_apply()


func _scrolling(content: Control) -> Control:
	var panel := DPanel.new("lobby_glass", 6.0)
	panel.add_child(SkinsKit.scroller(content))
	return panel


func _part_page(part: int) -> Control:
	var grid := GridContainer.new()
	grid.columns = 3
	grid.add_theme_constant_override("h_separation", roundi(8.0 * UI.dp()))
	grid.add_theme_constant_override("v_separation", roundi(8.0 * UI.dp()))
	for id in SkinSprites.painted():
		var tile := PartTile.new(id, part)
		tile.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		tile.tapped.connect(_pick_part.bind(id, part))
		grid.add_child(tile)
		_tiles[part].append(tile)
	return _scrolling(grid)


func _colour_page() -> Control:
	var d := UI.dp()
	var col := VBoxContainer.new()
	col.add_theme_constant_override("separation", roundi(6.0 * d))
	var hint := UI.label("Repaint every part in one colour", 12.0, Color(UI.TEXT_MAIN, 0.7), true, HORIZONTAL_ALIGNMENT_LEFT)
	col.add_child(hint)
	_original = SkinTab.new("ORIGINAL COLOURS", 14.0, 40.0)
	_original.tapped.connect(_pick_hue.bind(-1))
	col.add_child(_original)
	var grid := GridContainer.new()
	grid.columns = 4
	for h in HUES:
		var dot := HueDot.new(h)
		dot.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		dot.tapped.connect(_pick_hue.bind(h))
		grid.add_child(dot)
		_dots.append(dot)
	col.add_child(grid)
	return _scrolling(col)


func _pick_part(id: int, part: int) -> void:
	if not Game.owns(Look.by_id(id)):
		locked.emit(id)
		return
	_kit[part] = id
	_apply()


func _pick_hue(h: int) -> void:
	_kit[3] = h
	_apply()


## Rebuilds the worm in progress and brings every tile and the preview in line with it.
func _apply() -> void:
	if _worm == null:
		return
	Look.set_custom(_kit[0], _kit[1], _kit[2], _kit[3])
	_worm.look = Look.custom
	for part in 3:
		for tile: PartTile in _tiles[part]:
			tile.chosen = tile.skin == _kit[part]
			tile.owned = Game.owns(Look.by_id(tile.skin))
			tile.hue = _kit[3]
	_original.active = _kit[3] == -1
	for dot in _dots:
		dot.chosen = dot.hue == _kit[3]


## Parts bought elsewhere (the detail panel) unlock their tiles.
func refresh_owned() -> void:
	_apply()


func _randomise() -> void:
	var owned: Array = SkinSprites.painted().filter(func(id: int) -> bool: return Game.owns(Look.by_id(id)))
	if owned.is_empty():
		owned = [Look.STARTER_ID]
	_kit = [owned.pick_random(), owned.pick_random(), owned.pick_random(), -1 if randf() < 0.3 else HUES.pick_random()]
	_apply()


func _save() -> void:
	Game.set_kitbash(_kit[0], _kit[1], _kit[2], _kit[3])
	Game.look_id = Look.CUSTOM_ID
	_toast.call("Worm saved")
	saved.emit()


## Drops unsaved changes: the game's custom worm goes back to the saved kit (or the default one).
func revert() -> void:
	var k := Game.kitbash()
	_kit = k if not k.is_empty() else [Look.STARTER_ID, Look.STARTER_ID, Look.STARTER_ID, -1]
	Look.set_custom(_kit[0], _kit[1], _kit[2], _kit[3])
	if k.is_empty():
		Look.custom.kitbash = []
	_apply()
