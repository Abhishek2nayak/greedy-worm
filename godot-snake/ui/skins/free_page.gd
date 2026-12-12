class_name FreePage
extends HBoxContainer
## Skins -> Free: the ways to earn coins without paying (Kotlin ShopPanel.freePage): watch an ad, claim the daily gift,
## or open the Daily Spin. Each is a sticker card with the picture, the reward and one button.

signal changed

var _toast: Callable
var _ad_btn: DButton
var _ad_left: Label
var _gift_btn: DButton


func _init(toast: Callable) -> void:
	_toast = toast
	size_flags_vertical = Control.SIZE_EXPAND_FILL
	alignment = BoxContainer.ALIGNMENT_CENTER
	add_theme_constant_override("separation", roundi(16.0 * UI.dp()))


func _ready() -> void:
	var ad := _card("Watch an ad for coins", "pic_coins", "+%d" % Game.AD_COIN_REWARD, "btn_power", 1)
	_ad_btn = ad[0]
	_ad_left = ad[1]
	_ad_btn.pressed.connect(_watch_ad)
	var gift := _card("Free gift", "pic_gift", "+%d" % Game.FREE_GIFT, "btn_green", 0)
	_gift_btn = gift[0]
	_gift_btn.pressed.connect(func() -> void:
		if Game.claim_gift():
			_toast.call("+%d coins!" % Game.FREE_GIFT)
		changed.emit()
		refresh())
	var spin := _card("Daily Spin", "icon_crown", "25-500", "btn_green", 0)
	spin[0].text = "OPEN SPIN"
	spin[1].text = "Up to 500 coins daily"
	spin[0].pressed.connect(func() -> void: get_tree().change_scene_to_file("res://app/spin.tscn"))
	refresh()


## Returns [button, small caption label].
func _card(title: String, art: String, reward: String, button: String, face: int) -> Array:
	var d := UI.dp()
	var panel := StickerPanel.new([Color8(0xFF, 0xE5, 0xAD), Color8(0xFF, 0xEC, 0xCD)][face], 24.0, 6.0, SkinsKit.SUN, 3.0, 14.0)
	panel.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	panel.size_flags_vertical = Control.SIZE_EXPAND_FILL
	panel.size_flags_stretch_ratio = 1.0
	var col := VBoxContainer.new()
	col.add_theme_constant_override("separation", roundi(4.0 * d))
	panel.add_child(col)
	col.add_child(UI.label(title.to_upper(), 18.0, UI.INK, true))
	var pic := TextureRect.new()
	pic.texture = Art.tex(art)
	pic.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	pic.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	pic.size_flags_vertical = Control.SIZE_EXPAND_FILL
	pic.mouse_filter = Control.MOUSE_FILTER_IGNORE
	col.add_child(pic)
	var amount := UI.hbox(6.0)
	amount.alignment = BoxContainer.ALIGNMENT_CENTER
	var coin := TextureRect.new()
	coin.texture = SkinsKit.coin()
	coin.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	coin.custom_minimum_size = Vector2(28, 28) * d
	amount.add_child(coin)
	amount.add_child(UI.label(reward, 24.0, UI.INK, true))
	col.add_child(amount)
	var left := UI.label("", 12.0, UI.INK, true)
	col.add_child(left)
	var b := DButton.new(button, "WATCH", 18.0, 54.0)
	b.shadow_color = UI.INK
	b.shadow_dy = 2.5
	col.add_child(b)
	add_child(panel)
	return [b, left]


func refresh() -> void:
	_ad_left.text = "%d / %d left today" % [Game.MAX_AD_COINS_PER_DAY - Game.ad_coins_watched_today, Game.MAX_AD_COINS_PER_DAY]
	_ad_btn.enabled = Game.can_watch_ad_for_coins
	_gift_btn.text = "CLAIM" if Game.can_claim_gift else "TOMORROW"
	_gift_btn.enabled = Game.can_claim_gift
	_gift_btn.queue_redraw()


func _watch_ad() -> void:
	if not Game.can_watch_ad_for_coins:
		return
	# Game.watch_coin_ad pays the coins itself.
	if not await Game.watch_coin_ad():
		_toast.call("Ad not ready yet, try again")
		return
	_toast.call("+%d coins earned!" % Game.AD_COIN_REWARD)
	changed.emit()
	refresh()
