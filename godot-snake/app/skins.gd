extends Control
## Skins: Explore (Featured / Free / All), My Skins, Customize (the Skin Studio, reached from My Skins), Glow FX,
## Backgrounds and Free coins, with a detail panel to buy and equip. Port of SkinsActivity.kt.
##
## Opens on `Game.get_meta("skins_tab")` when a screen set it (the tab numbers are the Kotlin constants below).
## Test-only environment hooks: GREEDY_SKINS_TAB=<tab number> picks the tab, GREEDY_SKINS_DETAIL=<look id> opens that
## skin's detail panel, so screenshots can reach every page.

const TAB_EXPLORE := 0
const TAB_MINE := 1
const TAB_CUSTOMIZE := 2
const TAB_FREE := 3
const TAB_BACKGROUNDS := 4
const TAB_GLOW := 6
const FILTERS := ["Featured", "Free", "All"]
## Rail order and icons: [tab, label, icon drawable].
const RAIL := [[TAB_EXPLORE, "Explore", "pic_chest"], [TAB_MINE, "My Skins", "icon_tshirt"], [TAB_GLOW, "Glow FX", "icon_streak"],
	[TAB_BACKGROUNDS, "Backgrounds", "icon_themes"], [TAB_FREE, "Free", "icon_watch_ad"]]

var _tab := TAB_EXPLORE
var _browsing := 0
var _rail := {}
var _pages := {}
var _filter_tabs: Array[SkinTab] = []
var _explore_grid: SkinGrid
var _mine_grid: SkinGrid
var _explore_cards := {}
var _mine_cards := {}
var _studio: StudioPage
var _floors: FloorPage
var _glows: GlowPage
var _free: FreePage
var _detail: SkinDetail
var _coins: Label
var _toast_node: Control
## False while the pages are still being built (their first refresh would touch ones that don't exist yet).
var _built := false


func _ready() -> void:
	var d := UI.dp()
	set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_browsing = Game.look_id if Game.look_id != Look.CUSTOM_ID else Look.STARTER_ID
	var bg := TextureRect.new()
	bg.texture = Art.tex("lobby_blurred")
	bg.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	bg.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_COVERED
	bg.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	bg.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(bg)
	var shade := ColorRect.new()
	shade.color = Color8(0x1A, 0x10, 0x1E, 0xC5)
	shade.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	shade.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(shade)
	var margin := MarginContainer.new()
	margin.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	for side in ["left", "right"]:
		margin.add_theme_constant_override("margin_" + side, roundi(14.0 * d))
	margin.add_theme_constant_override("margin_top", roundi(8.0 * d))
	margin.add_theme_constant_override("margin_bottom", roundi(10.0 * d))
	add_child(margin)
	var column := VBoxContainer.new()
	column.add_theme_constant_override("separation", roundi(8.0 * d))
	margin.add_child(column)
	column.add_child(_top_bar())
	var body := HBoxContainer.new()
	body.size_flags_vertical = Control.SIZE_EXPAND_FILL
	body.add_theme_constant_override("separation", roundi(14.0 * d))
	column.add_child(body)
	body.add_child(_rail_column())
	var holder := DPanel.new("lobby_glass", 12.0)
	holder.padding(12, 12, 12, 18)
	holder.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	body.add_child(holder)
	_pages[TAB_EXPLORE] = _explore_page()
	_pages[TAB_MINE] = _mine_page()
	_studio = StudioPage.new(_show_toast)
	_studio.locked.connect(_browse)
	_studio.saved.connect(_refresh)
	_pages[TAB_CUSTOMIZE] = _studio
	_free = FreePage.new(_show_toast)
	_free.changed.connect(_refresh)
	_pages[TAB_FREE] = _free
	_floors = FloorPage.new()
	_floors.changed.connect(_refresh)
	_floors.need_coins.connect(_pick.bind(TAB_FREE))
	_pages[TAB_BACKGROUNDS] = _floors
	_glows = GlowPage.new()
	_glows.changed.connect(_refresh)
	_glows.need_coins.connect(_pick.bind(TAB_FREE))
	_pages[TAB_GLOW] = _glows
	for tab in _pages:
		holder.add_child(_pages[tab])
	_detail = SkinDetail.new()
	_detail.acted.connect(_act)
	_detail.closed.connect(_refresh)
	add_child(_detail)
	_built = true
	var start := TAB_EXPLORE
	if Game.has_meta("skins_tab"):
		start = Game.get_meta("skins_tab")
	elif Game.look_id == Look.CUSTOM_ID:
		start = TAB_MINE
	if OS.get_environment("GREEDY_SKINS_TAB") != "":
		start = int(OS.get_environment("GREEDY_SKINS_TAB"))
	_pick(start)
	if OS.get_environment("GREEDY_SKINS_DETAIL") != "":
		_browse(int(OS.get_environment("GREEDY_SKINS_DETAIL")))


func _unhandled_key_input(event: InputEvent) -> void:
	if event.is_action_pressed("ui_cancel"):
		_back()


func _notification(what: int) -> void:
	if what == NOTIFICATION_WM_GO_BACK_REQUEST:
		_back()


func _back() -> void:
	if _detail.visible:
		_detail.dismiss()
		return
	# Unsaved Studio changes are dropped, so the game's custom worm stays the saved one.
	_studio.revert()
	get_tree().change_scene_to_file("res://app/home.tscn")


# --- Frame ---------------------------------------------------------------------------------------------------------

func _top_bar() -> Control:
	var d := UI.dp()
	var bar := HBoxContainer.new()
	bar.custom_minimum_size.y = 52.0 * d
	bar.add_theme_constant_override("separation", roundi(8.0 * d))
	var back := DButton.new("btn_dark", "", 26.0, 52.0, 60.0)
	SkinsKit.overlay(back, func(layer: Control) -> void:
		var c := layer.size * 0.5 + Vector2(0, -3.0 * d)
		var w := 2.8 * d
		layer.draw_line(c + Vector2(11, 0) * d, c + Vector2(-11, 0) * d, UI.TEXT_MAIN, w, true)
		layer.draw_polyline(PackedVector2Array([c + Vector2(-3, -8) * d, c + Vector2(-11, 0) * d, c + Vector2(-3, 8) * d]), UI.TEXT_MAIN, w, true))
	back.pressed.connect(_back)
	bar.add_child(back)
	var logo := TextureRect.new()
	logo.texture = Art.tex("carnival_logo")
	logo.custom_minimum_size = Vector2(72, 40) * d
	logo.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	logo.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	logo.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	bar.add_child(logo)
	var title := UI.label("Skins", 22.0, UI.TEXT_MAIN, true)
	UI.shadow(title, UI.INK, 2.0, 0.0)
	bar.add_child(title)
	var fill := Control.new()
	fill.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	bar.add_child(fill)
	var pill := DPanel.new("pill_profile")
	pill.padding(5, 0, 16, 0)
	pill.custom_minimum_size = Vector2(124, 44) * d
	pill.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	var row := UI.hbox(8.0)
	var coin := TextureRect.new()
	coin.texture = SkinsKit.coin()
	coin.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	coin.custom_minimum_size = Vector2(32, 32) * d
	coin.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	row.add_child(coin)
	_coins = UI.label("0", 18.0, UI.TEXT_MAIN, true)
	_coins.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	UI.shadow(_coins, UI.INK, 2.0, 0.0)
	row.add_child(_coins)
	pill.add_child(row)
	bar.add_child(pill)
	return bar


func _rail_column() -> Control:
	var d := UI.dp()
	var col := VBoxContainer.new()
	col.custom_minimum_size.x = clampf(get_viewport_rect().size.x / d / 6.0, 110.0, 170.0) * d
	col.add_theme_constant_override("separation", roundi(6.0 * d))
	for entry in RAIL:
		var tab := SkinTab.new(entry[1], 14.0, 52.0, true)
		tab.icon = Art.tex(entry[2])
		tab.tapped.connect(_pick.bind(entry[0]))
		col.add_child(tab)
		_rail[entry[0]] = tab
	return col


func _pick(tab: int) -> void:
	if _tab == TAB_CUSTOMIZE and tab != TAB_CUSTOMIZE:
		_studio.revert()
	_tab = tab
	for id in _rail:
		_rail[id].active = id == tab or (tab == TAB_CUSTOMIZE and id == TAB_MINE)
	for id in _pages:
		_pages[id].visible = id == tab
	if tab == TAB_MINE:
		_fill_mine()
	if tab == TAB_BACKGROUNDS:
		_floors.refresh()
	if tab == TAB_GLOW:
		_glows.refresh()
	if tab == TAB_FREE:
		_free.refresh()
	_refresh()


## Brings coins and every card's owned / equipped state in line with the profile.
func _refresh() -> void:
	if not _built:
		return
	_coins.text = SkinsKit.group_digits(Game.coins)
	var worn := Game.look_id
	for cards: Dictionary in [_explore_cards, _mine_cards]:
		for id in cards:
			var card: SkinCard = cards[id]
			var custom: bool = id == Look.CUSTOM_ID
			card.show_state(custom or Game.owns(card.look), id == worn, not custom and id == _browsing)
	if _detail.visible:
		_detail.refresh()
	_floors.refresh()
	_glows.refresh()


func _show_toast(msg: String) -> void:
	if _toast_node:
		_toast_node.queue_free()
	var d := UI.dp()
	var panel := PanelContainer.new()
	var sb := StyleBoxFlat.new()
	sb.bg_color = Color(0.1, 0.06, 0.12, 0.94)
	sb.set_corner_radius_all(roundi(14.0 * d))
	sb.content_margin_left = 18.0 * d
	sb.content_margin_right = 18.0 * d
	sb.content_margin_top = 10.0 * d
	sb.content_margin_bottom = 10.0 * d
	panel.add_theme_stylebox_override("panel", sb)
	panel.add_child(UI.label(msg, 16.0, UI.TEXT_MAIN, true))
	panel.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(panel)
	panel.set_anchors_and_offsets_preset(Control.PRESET_CENTER_BOTTOM, Control.PRESET_MODE_MINSIZE, roundi(40.0 * d))
	_toast_node = panel
	var tw := create_tween()
	tw.tween_interval(1.6)
	tw.tween_property(panel, "modulate:a", 0.0, 0.4)
	tw.tween_callback(panel.queue_free)


# --- Explore and My Skins ------------------------------------------------------------------------------------------

func _card(look: Look, title := "") -> SkinCard:
	var c := SkinCard.new(look, title)
	c.tapped.connect(_browse.bind(look.id))
	return c


func _explore_page() -> Control:
	var col := VBoxContainer.new()
	col.add_theme_constant_override("separation", roundi(8.0 * UI.dp()))
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", roundi(6.0 * UI.dp()))
	for i in FILTERS.size():
		var t := SkinTab.new(FILTERS[i], 13.0, 38.0)
		t.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		t.tapped.connect(_set_filter.bind(i))
		row.add_child(t)
		_filter_tabs.append(t)
	col.add_child(row)
	_explore_grid = SkinGrid.new(120.0, 1.2)
	for look: Look in Look.shop():
		_explore_cards[look.id] = _card(look)
	col.add_child(SkinsKit.scroller(_explore_grid))
	_set_filter(0)
	return col


func _set_filter(i: int) -> void:
	for k in _filter_tabs.size():
		_filter_tabs[k].active = k == i
	var cards := []
	match i:
		# Featured: the most special skins first; the rest is sorted by price.
		0:
			var featured := Look.shop()
			featured.sort_custom(func(a: Look, b: Look) -> bool: return a.rarity() > b.rarity() or (a.rarity() == b.rarity() and a.price > b.price))
			cards = featured.map(func(l: Look) -> SkinCard: return _explore_cards[l.id])
		1:
			var looks := Look.shop().filter(func(l: Look) -> bool: return l.price == 0)
			cards = looks.map(func(l: Look) -> SkinCard: return _explore_cards[l.id])
		_:
			var sorted := Look.shop()
			sorted.sort_custom(func(a: Look, b: Look) -> bool: return a.price < b.price)
			cards = sorted.map(func(l: Look) -> SkinCard: return _explore_cards[l.id])
	_explore_grid.show_cards(cards)
	_refresh()


func _mine_page() -> Control:
	_mine_grid = SkinGrid.new(170.0, 1.0)
	return SkinsKit.scroller(_mine_grid)


func _fill_mine() -> void:
	# Your own worm first: tapping it opens the Studio.
	if not _mine_cards.has(Look.CUSTOM_ID):
		var mine := SkinCard.new(Look.custom, "My Worm")
		mine.tapped.connect(func() -> void:
			if Game.look_id != Look.CUSTOM_ID:
				Game.look_id = Look.CUSTOM_ID
			_pick(TAB_CUSTOMIZE))
		_mine_cards[Look.CUSTOM_ID] = mine
	_mine_cards[Look.CUSTOM_ID].set_look(Look.custom)
	var cards := [_mine_cards[Look.CUSTOM_ID]]
	for look: Look in Look.shop():
		if Game.owns(look):
			if not _mine_cards.has(look.id):
				_mine_cards[look.id] = _card(look)
			cards.append(_mine_cards[look.id])
	_mine_grid.show_cards(cards)


func _browse(id: int) -> void:
	_browsing = id
	_detail.open(Look.by_id(id))
	_refresh()


## The detail panel's button: equip, unlock (and equip), or off to the Free tab when coins are short.
func _act(look: Look) -> void:
	if Game.look_id == look.id:
		return
	if Game.owns(look):
		Game.look_id = look.id
	elif Game.coins >= look.price:
		if not Game.buy(look):
			return
		Game.look_id = look.id
		_show_toast("%s unlocked!" % look.title)
	else:
		_detail.dismiss()
		_pick(TAB_FREE)
		return
	if _tab == TAB_MINE:
		_fill_mine()
	_studio.refresh_owned()
	_refresh()
