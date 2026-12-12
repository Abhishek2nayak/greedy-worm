class_name AccessoryPage
extends SkinsPicker
## Skins -> Accessories: your worm on the stage trying on the chosen item, a row of items, and one button to buy or wear
## it. The first option takes everything off.

var _items: Array = [{"id": "", "title": "None", "price": 0}]
var _worm: WormPreview


func _ready() -> void:
	_items.append_array(Accessories.all())
	for i in _items.size():
		if _items[i].id == Game.accessory:
			selected = i
	build()
	_worm = WormPreview.new()
	_worm.segments = 9
	stage.add_child(_worm)
	stage.resized.connect(_layout)
	visibility_changed.connect(func() -> void: _worm.set_process(is_visible_in_tree()))
	_layout()
	refresh()


## Taller than the stage, so the worm (and what it wears) is drawn big; the stage clips it.
func _layout() -> void:
	_worm.size = Vector2(stage.size.x * 0.75, stage.size.y * 1.15)
	_worm.position = (stage.size - _worm.size) * 0.5


func _refresh_stage() -> void:
	if _worm == null:
		return
	_worm.skin = SkinLibrary.by_name(Game.skin_v2)
	_worm.accessory = _items[selected].id
	heading.text = str(_items[selected].title).to_upper()
	hint.text = "Works with every skin"


func _count() -> int:
	return _items.size()


func _title(i: int) -> String:
	return _items[i].title


func _paint_option(card: Control, rect: Rect2, i: int) -> void:
	var d := UI.dp()
	SkinsKit.box(card, rect, Color8(0x2A, 0x1D, 0x3D), 10.0)
	var mid := rect.get_center()
	if _items[i].id == "":
		card.draw_arc(mid, 13.0 * d, 0.0, TAU, 40, Color(UI.TEXT_MAIN, 0.55), 3.0 * d, true)
		card.draw_line(mid + Vector2(-9, 9) * d, mid + Vector2(9, -9) * d, Color(UI.TEXT_MAIN, 0.55), 3.0 * d, true)
		return
	var t := Accessories.texture(_items[i].id)
	var s := t.get_size() * minf(rect.size.x * 0.8 / t.get_width(), rect.size.y * 0.82 / t.get_height())
	card.draw_texture_rect(t, Rect2(mid - s * 0.5, s), false)


func _worn(i: int) -> bool:
	return Game.accessory == _items[i].id


func _owned(i: int) -> bool:
	return Game.owns_accessory(_items[i].id)


func _price(i: int) -> int:
	return int(_items[i].price)


func _status(i: int) -> String:
	return "EQUIPPED" if _worn(i) else "OWNED" if _owned(i) else ""


func _equip(i: int) -> bool:
	return Game.equip_accessory(_items[i].id)
