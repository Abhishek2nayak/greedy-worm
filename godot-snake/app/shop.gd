extends Control
## The coin shop: COINS packs, OFFERS bundles and FREE rewards (ad for coins, daily gift, daily spin).
## Port of ShopPanel.kt as the hub's Store pages. Purchases settle inside the Android plugin (see StoreBridge), so the
## screen simply re-reads the profile once a second and celebrates whatever changed.
##
## Test hook: GREEDY_SHOP_TAB=0|1|2 opens that tab (COINS, OFFERS, FREE).

const HOME := "res://app/home.tscn"
const SPIN := "res://app/spin.tscn"
const PALETTE := [Color8(0xFF, 0xE5, 0xAD), Color8(0xFF, 0xEC, 0xCD), Color8(0xF1, 0xCF, 0x92), Color8(0xFF, 0xF3, 0xD5),
		Color8(0xE5, 0xBB, 0x76), Color8(0xFF, 0xD8, 0x98), Color8(0xF7, 0xDE, 0xB0)]
const COIN_FACE := [0, 1, 3, 5, 2, 0]
const COIN_SHRINK := [18, 12, 6, 2, 0, 0]
const OFFER_FACE := [0, 3, 1]
const TABS := ["COINS", "OFFERS", "FREE"]
const POLL := 1.0
const INK_SHADOW := 2.5

var _pill: CoinPill
var _chips: Array[TabChip] = []
var _pages: Array[Control] = []
var _scroller: DragScroll
var _toast: Label
var _toast_tween: Tween
var _listing := {}
var _prices := {}
var _price_buttons := {}
var _coins_seen := 0
var _tab := 0
var _ad_button: DButton
var _ad_left: Label
var _gift_button: DButton
var _gift_art: TextureRect
var _poll_left := POLL


func _ready() -> void:
	Analytics.event("open_screen", {"screen": "shop"})
	set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	Game.play_music("home")
	_build()
	_coins_seen = Game.coins
	_pill.snap(_coins_seen)
	var want := OS.get_environment("GREEDY_SHOP_TAB")
	_pick(int(want) if want.is_valid_int() and ShopCatalog.REAL_MONEY else (0 if ShopCatalog.REAL_MONEY else TABS.find("FREE")))
	_sync()


func _process(delta: float) -> void:
	_poll_left -= delta
	if _poll_left <= 0.0:
		_poll_left = POLL
		_sync()


func _notification(what: int) -> void:
	if what == NOTIFICATION_WM_GO_BACK_REQUEST:
		_back()
	elif what == NOTIFICATION_APPLICATION_FOCUS_IN:
		# Back from the Play purchase sheet or an ad: coins and ownership may have changed.
		_sync()


func _unhandled_key_input(event: InputEvent) -> void:
	if event.is_action_pressed("ui_cancel"):
		_back()


func _back() -> void:
	get_tree().change_scene_to_file(HOME)


# --- Layout ----------------------------------------------------------------------------------------------------

func _build() -> void:
	var bg := TextureRect.new()
	bg.texture = load("res://assets/res/lobby_blurred.webp")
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
		margin.add_theme_constant_override("margin_" + side, roundi(14 * UI.dp()))
	margin.add_theme_constant_override("margin_top", roundi(8 * UI.dp()))
	margin.add_theme_constant_override("margin_bottom", roundi(10 * UI.dp()))
	add_child(margin)
	var col := UI.vbox(8)
	col.alignment = BoxContainer.ALIGNMENT_BEGIN
	margin.add_child(col)
	col.add_child(_top_bar())

	var holder := DPanel.new("lobby_glass", 12)
	holder.padding(12, 12, 12, 18)
	holder.size_flags_vertical = Control.SIZE_EXPAND_FILL
	col.add_child(holder)
	var inner := UI.vbox(8)
	inner.alignment = BoxContainer.ALIGNMENT_BEGIN
	holder.add_child(inner)
	var tabs := UI.hbox(6)
	inner.add_child(tabs)
	for i in TABS.size():
		var chip := TabChip.new(TABS[i], 36.0)
		chip.pressed.connect(_pick.bind(i))
		tabs.add_child(chip)
		_chips.append(chip)
		# Without real-money sales only FREE is offered, so the tab row would be a single chip: hide it.
		chip.visible = ShopCatalog.REAL_MONEY
	tabs.visible = ShopCatalog.REAL_MONEY
	var stack := Control.new()
	stack.size_flags_vertical = Control.SIZE_EXPAND_FILL
	inner.add_child(stack)
	for page in [_coins_page(), _offers_page(), _free_page()]:
		page.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
		stack.add_child(page)
		_pages.append(page)

	_toast = UI.label("", 18.0, UI.TEXT_MAIN, true)
	UI.outline(_toast, UI.INK, 4.0)
	_toast.modulate.a = 0.0
	_toast.set_anchors_and_offsets_preset(Control.PRESET_CENTER_BOTTOM)
	_toast.position.y = -110 * UI.dp()
	_toast.grow_horizontal = Control.GROW_DIRECTION_BOTH
	add_child(_toast)



func _top_bar() -> Control:
	var bar := UI.hbox(8)
	bar.custom_minimum_size.y = 52 * UI.dp()
	var back := DButton.new("btn_dark", "←", 26.0, 52.0, 60.0)
	back.shadow_color = UI.INK
	back.shadow_dy = INK_SHADOW
	back.pressed.connect(_back)
	bar.add_child(back)
	var logo := TextureRect.new()
	logo.texture = load("res://assets/res/carnival_logo.png")
	logo.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	logo.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	logo.custom_minimum_size = Vector2(72, 40) * UI.dp()
	logo.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	bar.add_child(logo)
	var title := _text("Shop", 22.0, UI.TEXT_MAIN)
	UI.shadow(title, UI.INK, INK_SHADOW, 0.0)
	bar.add_child(title)
	var fill := Control.new()
	fill.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	bar.add_child(fill)
	if StoreBridge.is_test() and ShopCatalog.REAL_MONEY:
		bar.add_child(UI.label("TEST BUILD\npurchases are granted free", 11.0, UI.TEXT_SOFT))
	_pill = CoinPill.new()
	_pill.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	bar.add_child(_pill)
	return bar


func _text(s: String, sp: float, color := UI.INK) -> Label:
	return UI.label(s, sp, color, true)


func _art(name: String) -> TextureRect:
	var t := TextureRect.new()
	var path := "res://assets/res/%s.webp" % name
	if not ResourceLoader.exists(path):
		path = "res://assets/res/%s.png" % name
	t.texture = load(path)
	t.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	t.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	t.size_flags_vertical = Control.SIZE_EXPAND_FILL
	t.mouse_filter = Control.MOUSE_FILTER_IGNORE
	return t


func _padded(child: Control, l: float, t: float, r: float, b: float) -> MarginContainer:
	var m := MarginContainer.new()
	m.size_flags_vertical = Control.SIZE_EXPAND_FILL
	m.mouse_filter = Control.MOUSE_FILTER_IGNORE
	for pair in [["left", l], ["top", t], ["right", r], ["bottom", b]]:
		m.add_theme_constant_override("margin_" + pair[0], roundi(pair[1] * UI.dp()))
	m.add_child(child)
	return m


func _price_button(p: Dictionary, height: float) -> DButton:
	var b := DButton.new("btn_green", p.price, 18.0, height)
	b.shadow_color = UI.INK
	b.shadow_dy = INK_SHADOW
	b.pressed.connect(_buy.bind(p.id))
	_price_buttons[p.id] = b
	return b


func _was_swipe() -> bool:
	return _scroller != null and _scroller.swiped


# --- COINS -----------------------------------------------------------------------------------------------------

func _coins_page() -> Control:
	_scroller = DragScroll.new()
	var pad := MarginContainer.new()
	pad.add_theme_constant_override("margin_top", roundi(14 * UI.dp()))
	pad.add_theme_constant_override("margin_bottom", roundi(2 * UI.dp()))
	# Room for the cards' outline, which the scroller would otherwise clip.
	pad.add_theme_constant_override("margin_left", roundi(3 * UI.dp()))
	pad.add_theme_constant_override("margin_right", roundi(3 * UI.dp()))
	pad.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	pad.size_flags_vertical = Control.SIZE_EXPAND_FILL
	var row := UI.hbox(10)
	row.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	pad.add_child(row)
	_scroller.add_child(pad)
	for i in ShopCatalog.COINS.size():
		row.add_child(_coin_card(ShopCatalog.COINS[i], i))
	return _scroller


func _coin_card(p: Dictionary, i: int) -> Control:
	var card := ShopCard.new(PALETTE[COIN_FACE[i]])
	card.padding(8, 18, 8, 14)
	card.custom_minimum_size.x = 136 * UI.dp()
	card.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	card.was_swipe = _was_swipe
	card.tapped.connect(_buy.bind(p.id))
	if p.tag != "":
		card.ribbon = p.tag
		card.ribbon_color = Color8(0xB2, 0x2C, 0x35) if p.tag == "POPULAR" else Color8(0x82, 0x52, 0x1A)
	var col := UI.vbox(0)
	col.alignment = BoxContainer.ALIGNMENT_BEGIN
	card.add_child(col)
	# Bigger packs get bigger piles.
	var s: float = COIN_SHRINK[i]
	col.add_child(_padded(_art(p.art), s, s, s, 4))
	col.add_child(_text(p.title, 22.0))
	var bonus := CenterContainer.new()
	bonus.mouse_filter = Control.MOUSE_FILTER_IGNORE
	if p.bonus > 0:
		var pill := PanelContainer.new()
		var sb := StyleBoxFlat.new()
		sb.bg_color = Color8(0xFF, 0x4A, 0x4A)
		sb.set_corner_radius_all(100)
		sb.set_border_width_all(roundi(2 * UI.dp()))
		sb.border_color = UI.INK
		sb.content_margin_left = 8 * UI.dp()
		sb.content_margin_right = 8 * UI.dp()
		sb.content_margin_top = 2 * UI.dp()
		sb.content_margin_bottom = 2 * UI.dp()
		pill.add_theme_stylebox_override("panel", sb)
		pill.add_child(_text("+%d%%" % p.bonus, 12.0, UI.TEXT_MAIN))
		bonus.add_child(pill)
	else:
		bonus.add_child(UI.spacer(20))
	col.add_child(_padded(bonus, 0, 4, 0, 0))
	col.add_child(_padded(_price_button(p, 50.0), 0, 10, 0, 0))
	return card


# --- OFFERS ----------------------------------------------------------------------------------------------------

func _offers_page() -> Control:
	var row := UI.hbox(14)
	row.alignment = BoxContainer.ALIGNMENT_BEGIN
	for i in ShopCatalog.OFFERS.size():
		var card := _offer_card(ShopCatalog.OFFERS[i], i)
		card.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		row.add_child(card)
	return row


func _offer_card(p: Dictionary, i: int) -> Control:
	var card := ShopCard.new(PALETTE[OFFER_FACE[i]], 24.0)
	card.padding(14, 12, 14, 16)
	card.tapped.connect(_buy.bind(p.id))
	var col := UI.vbox(0)
	col.alignment = BoxContainer.ALIGNMENT_BEGIN
	card.add_child(col)
	col.add_child(_text(p.title.to_upper(), 22.0))
	var show: Control
	if p.looks.size() > 0:
		# The bundle's worms, one above the other, wiggling in place.
		show = UI.vbox(0)
		for id: int in p.looks:
			var w := WormPreview.new()
			w.look = Look.by_id(id)
			w.size_flags_vertical = Control.SIZE_EXPAND_FILL
			w.custom_minimum_size.y = 34 * UI.dp()
			show.add_child(w)
	else:
		show = CenterContainer.new()
		if p.remove_ads:
			show.add_child(_struck_ad())
		else:
			var art := _art(p.art)
			art.custom_minimum_size = Vector2(90, 90) * UI.dp()
			show.add_child(art)
	show.size_flags_vertical = Control.SIZE_EXPAND_FILL
	show.mouse_filter = Control.MOUSE_FILTER_IGNORE
	col.add_child(_padded(show, 0, 6, 0, 6))
	var lines := PackedStringArray()
	if p.looks.size() == 1:
		lines.append("+ %s skin" % Look.by_id(p.looks[0]).title)
	elif p.looks.size() > 1:
		lines.append("+%d skins" % p.looks.size())
	if p.coins > 0:
		lines.append("+ %s coins" % Sticker.group(p.coins))
	if p.remove_ads:
		lines.append("No ads between rounds")
	var info := UI.label("\n".join(lines), 14.0, UI.INK)
	info.label_settings.font = Fonts.heavy()
	info.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	info.custom_minimum_size = Vector2(60, 44) * UI.dp()
	col.add_child(info)
	col.add_child(_padded(_price_button(p, 54.0), 0, 12, 0, 0))
	return card


## "No Ads" has no picture; it gets a red AD sticker with a strike through it.
func _struck_ad() -> Control:
	var tag := CardPanel.new(Color8(0xFF, 0x4A, 0x4A), 18.0, 5.0)
	tag.padding(22, 6, 22, 6)
	tag.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var l := _text("AD", 40.0, UI.TEXT_MAIN)
	UI.shadow(l, UI.INK, INK_SHADOW, 0.0)
	tag.add_child(l)
	# A second child fills the same space and draws the strike over the letters.
	var strike := Control.new()
	strike.mouse_filter = Control.MOUSE_FILTER_IGNORE
	strike.draw.connect(func() -> void:
		var y := strike.size.y * 0.5
		strike.draw_line(Vector2(-6 * UI.dp(), y), Vector2(strike.size.x + 6 * UI.dp(), y), UI.INK, 7 * UI.dp())
		strike.draw_line(Vector2(-6 * UI.dp(), y), Vector2(strike.size.x + 6 * UI.dp(), y), UI.TEXT_MAIN, 4 * UI.dp()))
	tag.add_child(strike)
	return tag


# --- FREE ------------------------------------------------------------------------------------------------------

func _free_page() -> Control:
	var row := UI.hbox(14)
	var ad := _free_card("Watch an ad for coins", "icon_watch_ad", "+%d" % Game.AD_COIN_REWARD, "btn_power", PALETTE[1])
	_ad_button = ad.button
	_ad_left = ad.note
	_ad_button.pressed.connect(_watch_ad)
	var gift := _free_card("Free gift", "pic_gift", "+%d" % Game.FREE_GIFT, "btn_green", PALETTE[0])
	_gift_button = gift.button
	_gift_art = gift.art
	_gift_button.pressed.connect(_claim_gift)
	var spin := _free_card("Daily Spin", "icon_crown", "%d–%d" % [Game.SPIN_REWARDS[0], Game.SPIN_REWARDS[-1]], "btn_green", PALETTE[0])
	spin.button.text = "OPEN SPIN"
	spin.note.text = "Up to %d coins daily" % Game.SPIN_REWARDS[-1]
	spin.button.pressed.connect(func() -> void: get_tree().change_scene_to_file(SPIN))
	for c: Control in [ad.card, gift.card, spin.card]:
		c.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		row.add_child(c)
	return row


func _free_card(name: String, art: String, amount: String, button: String, face: Color) -> Dictionary:
	var card := CardPanel.new(face, 24.0)
	card.padding(14, 14, 14, 16)
	var col := UI.vbox(0)
	col.alignment = BoxContainer.ALIGNMENT_BEGIN
	card.add_child(col)
	col.add_child(_text(name.to_upper(), 18.0))
	var pic := _art(art)
	col.add_child(_padded(pic, 0, 8, 0, 8))
	var row := UI.hbox(6)
	row.alignment = BoxContainer.ALIGNMENT_CENTER
	var coin := TextureRect.new()
	coin.texture = load("res://assets/res/coin.png")
	coin.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	coin.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	coin.custom_minimum_size = Vector2(28, 28) * UI.dp()
	row.add_child(coin)
	row.add_child(_text(amount, 24.0))
	col.add_child(row)
	var note := _text("", 12.0)
	note.custom_minimum_size.y = 16 * UI.dp()
	col.add_child(_padded(note, 0, 4, 0, 0))
	var b := DButton.new(button, "WATCH", 18.0, 54.0)
	b.shadow_color = UI.INK
	b.shadow_dy = INK_SHADOW
	col.add_child(_padded(b, 0, 10, 0, 0))
	return {card = card, button = b, note = note, art = pic}


# --- Actions ---------------------------------------------------------------------------------------------------

func _pick(i: int) -> void:
	if not ShopCatalog.REAL_MONEY:
		i = TABS.find("FREE")
	_tab = i
	for n in _pages.size():
		_pages[n].visible = n == i
		_chips[n].active = n == i


func _buy(id: String) -> void:
	if _listing.get(id, {}).get("owned", false):
		return
	if StoreBridge.buy(id):
		_sync()


func _watch_ad() -> void:
	if not Game.can_watch_ad_for_coins:
		return
	# Game.watch_coin_ad pays the coins; _sync notices them arriving and celebrates.
	if not await Game.watch_coin_ad():
		_say("Ad not ready yet, try again")
	if is_inside_tree():
		_sync()


func _claim_gift() -> void:
	if Game.claim_gift():
		_sync()


# --- Refresh ---------------------------------------------------------------------------------------------------

## Re-reads the profile and the store listing; celebrates new coins and newly owned offers.
func _sync() -> void:
	var now := Game.coins
	if now > _coins_seen:
		Game.play(Game.Cue.COIN)
		_say("+%s coins!" % Sticker.group(now - _coins_seen))
	_coins_seen = now
	_pill.set_amount(now)

	var fresh := StoreBridge.listing()
	for id: String in fresh:
		var was: bool = _listing.get(id, {}).get("owned", false)
		if fresh[id].owned and not was and not _listing.is_empty():
			_say("%s unlocked!" % ShopCatalog.by_id(id).title)
			Game.play(Game.Cue.MEGA)
		var b: DButton = _price_buttons[id]
		b.text = "OWNED ✓" if fresh[id].owned else fresh[id].price
		b.enabled = not fresh[id].owned
	_listing = fresh

	var left := Game.MAX_AD_COINS_PER_DAY - Game.ad_coins_watched_today
	_ad_left.text = "%d / %d left today" % [left, Game.MAX_AD_COINS_PER_DAY]
	_ad_button.enabled = Game.can_watch_ad_for_coins
	_gift_button.enabled = Game.can_claim_gift
	_gift_button.text = "CLAIM" if Game.can_claim_gift else "TOMORROW"
	_gift_art.texture = load("res://assets/res/%s.webp" % ("pic_gift" if Game.can_claim_gift else "pic_gift_open"))


## A line that pops in above the bottom edge, holds, and fades.
func _say(msg: String) -> void:
	_toast.text = msg
	_toast.pivot_offset = _toast.size * 0.5
	if _toast_tween:
		_toast_tween.kill()
	_toast.modulate.a = 1.0
	_toast.scale = Vector2.ONE * 0.6
	_toast_tween = create_tween()
	_toast_tween.tween_property(_toast, "scale", Vector2.ONE, 0.25).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	_toast_tween.tween_interval(1.6)
	_toast_tween.tween_property(_toast, "modulate:a", 0.0, 0.35)
