class_name FloorPage
extends SkinsPicker
## Skins -> Backgrounds: a big preview of the arena floor with your worm on it, a row of themes to pick from, and one
## button to unlock or equip the chosen theme. Animated floors (lava, lagoon) run their shader on the stage.

const TILE_DP := 240.0
const FOODS := ["food_mango", "food_samosa", "food_lollipop", "food_mushroom", "food_jalebi", "food_star_fruit", "food_gummy_bear", "food_fish"]
const FOOD_AT := [Vector2(.10, .25), Vector2(.23, .70), Vector2(.58, .16), Vector2(.80, .76), Vector2(.90, .40), Vector2(.40, .84), Vector2(.66, .62), Vector2(.14, .48)]

var _keys: Array = FloorPainter.FLOORS.keys()
var _painters := {}
var _view: Control
var _worm: WormPreview


func _ready() -> void:
	selected = maxi(0, _keys.find(Game.floor_key))
	build()
	_view = Control.new()
	_view.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_view.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_view.texture_repeat = CanvasItem.TEXTURE_REPEAT_ENABLED
	_view.draw.connect(_draw_view)
	stage.add_child(_view)
	stage.move_child(_view, 0)
	_worm = WormPreview.new()
	_worm.set_anchors_and_offsets_preset(Control.PRESET_CENTER)
	stage.add_child(_worm)
	stage.move_child(_worm, 1)
	stage.resized.connect(_layout_worm)
	visibility_changed.connect(func() -> void: _worm.set_process(is_visible_in_tree()))
	_layout_worm()
	refresh()


func _painter(key: String) -> FloorPainter:
	if not _painters.has(key):
		_painters[key] = FloorPainter.new(key)
	return _painters[key]


func _layout_worm() -> void:
	var s := stage.size
	_worm.size = Vector2(s.x * 0.55, s.y * 0.75)
	_worm.position = (s - _worm.size) * 0.5


## The floor itself is the stage, so there is no dark box to draw.
func _draw_stage() -> void:
	pass


func _count() -> int:
	return _keys.size()


func _title(i: int) -> String:
	return FloorPainter.FLOORS[_keys[i]][0]


func _refresh_stage() -> void:
	if _worm == null:
		return
	_worm.look = Look.by_id(Game.look_id)
	_worm.skin = SkinLibrary.by_name(Game.skin_v2)
	_worm.accessory = Game.accessory
	heading.text = _title(selected).to_upper()
	hint.text = ""
	_view.material = _painter(_keys[selected]).material
	_view.queue_redraw()


## The floor tile repeated over a rounded rectangle, drawn as a textured polygon so a floor's shader sees tile UVs.
func _tiled(c: CanvasItem, rect: Rect2, radius: float, key: String, zoom: float) -> void:
	var p := _painter(key)
	if p.tile == null:
		return
	var pts := PackedVector2Array()
	var corners := [rect.position + Vector2(radius, radius), Vector2(rect.end.x - radius, rect.position.y + radius),
		rect.end - Vector2(radius, radius), Vector2(rect.position.x + radius, rect.end.y - radius)]
	for k in 4:
		for s in 7:
			var a := PI + k * PI * 0.5 + s * PI * 0.5 / 6.0
			pts.append(corners[k] + Vector2(cos(a), sin(a)) * radius)
	var uvs := PackedVector2Array()
	var tile_px := TILE_DP * UI.dp() * zoom
	for pt in pts:
		uvs.append((pt - rect.position) / tile_px)
	c.draw_colored_polygon(pts, Color.WHITE, uvs, p.tile)


func _draw_view() -> void:
	var d := UI.dp()
	_tiled(_view, Rect2(Vector2.ZERO, _view.size), 14.0 * d, _keys[selected], 1.0)
	var side := minf(_view.size.x / 16.0, _view.size.y / 6.0)
	for i in FOODS.size():
		var t := Art.tex(FOODS[i])
		if t:
			_view.draw_texture_rect(t, Rect2(FOOD_AT[i] * _view.size - Vector2(side, side) * 0.5, Vector2(side, side)), false)


func _paint_option(card: Control, rect: Rect2, i: int) -> void:
	_tiled(card, rect, 10.0 * UI.dp(), _keys[i], 0.5)


func _worn(i: int) -> bool:
	return Game.floor_key == _keys[i]


func _owned(i: int) -> bool:
	return Game.owns_floor(_keys[i])


func _price(i: int) -> int:
	return FloorPainter.FLOORS[_keys[i]][2]


func _status(i: int) -> String:
	if _worn(i):
		return "EQUIPPED"
	if _owned(i):
		return "OWNED"
	return ""


func _equip(i: int) -> bool:
	return Game.equip_floor(_keys[i])
