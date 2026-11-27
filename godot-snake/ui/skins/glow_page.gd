class_name GlowPage
extends SkinsPicker
## Skins -> Glow FX: glows are worn over any skin. A live preview of your worm wearing the chosen glow, the row of
## glows, and one button to unlock or equip.

var _worm: WormPreview


func _ready() -> void:
	selected = Game.aura
	build()
	_worm = WormPreview.new()
	_worm.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_worm.offset_left = 40.0 * UI.dp()
	_worm.offset_right = -40.0 * UI.dp()
	_worm.offset_top = 20.0 * UI.dp()
	_worm.offset_bottom = -8.0 * UI.dp()
	stage.add_child(_worm)
	stage.move_child(_worm, 0)
	visibility_changed.connect(func() -> void: _worm.set_process(is_visible_in_tree()))
	refresh()


func _count() -> int:
	return Aura.COUNT


func _title(i: int) -> String:
	return Aura.TITLE[i]


func _refresh_stage() -> void:
	if _worm == null:
		return
	_worm.look = Look.by_id(Game.look_id)
	_worm.skin = SkinLibrary.by_name(Game.skin_v2)
	_worm.aura = selected
	heading.text = Aura.TITLE[selected].to_upper()
	hint.text = "Your skin's own look" if selected == Aura.NONE else "Works with every skin"


func _worn(i: int) -> bool:
	return Game.aura == i


func _owned(i: int) -> bool:
	return Game.owns_aura(i)


func _price(i: int) -> int:
	return Aura.PRICE[i]


func _status(i: int) -> String:
	if _worn(i):
		return "EQUIPPED"
	if _owned(i):
		return "FREE" if Aura.PRICE[i] == 0 else "OWNED"
	return ""


func _equip(i: int) -> bool:
	return Game.equip_aura(i)


## A glow's swatch: a ring of soft lights in its colours round a bright core, on the dark it will glow against.
func _paint_option(card: Control, rect: Rect2, i: int) -> void:
	SkinsKit.box(card, rect, Color8(0x12, 0x0C, 0x1A), 10.0)
	var palette := Aura.palette(i)
	var c := rect.get_center()
	var r := minf(rect.size.x, rect.size.y) * 0.42
	if palette.is_empty():
		var col := Color(1, 1, 1, 0.5)
		card.draw_arc(c, r * 0.6, 0.0, TAU, 32, col, r * 0.12, true)
		card.draw_line(c + Vector2(-0.42, 0.42) * r, c + Vector2(0.42, -0.42) * r, col, r * 0.12, true)
		return
	for k in palette.size():
		var a := k * TAU / palette.size() - 1.2
		var p := c + Vector2(cos(a), sin(a)) * r * 0.45
		var rr := r * 0.8
		card.draw_texture_rect(SkinsKit.glow_texture(Color(palette[k], 0.82)), Rect2(p - Vector2(rr, rr), Vector2(rr, rr) * 2.0), false)
	var core := r * 0.45
	card.draw_texture_rect(SkinsKit.glow_texture(Color(1, 1, 1, 0.94)), Rect2(c - Vector2(core, core), Vector2(core, core) * 2.0), false)
