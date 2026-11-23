class_name SkinsOption
extends SkinsTappable
## One choice in a picker row (Backgrounds, Glow FX; Kotlin OptionCard): its art, name and status. The one being looked
## at wears a thick gold ring; the one worn carries a green tick.

var title := ""
var status := ""
var chosen := false
var worn := false
var owned := false
var price := 0
## Draws the art into the given rect (a floor tile, a glow orb).
var paint_art: Callable


func _init(title_ := "", paint: Callable = Callable()) -> void:
	super()
	title = title_
	paint_art = paint
	custom_minimum_size = Vector2(96, 100) * UI.dp()


func show_state(chosen_: bool, worn_: bool, status_: String, owned_: bool, price_ := 0) -> void:
	price = price_
	chosen = chosen_
	worn = worn_
	status = status_
	owned = owned_
	queue_redraw()


func _draw() -> void:
	var d := UI.dp()
	var r := Rect2(Vector2.ZERO, size)
	SkinsKit.box(self, r, Color8(0x3A, 0x2A, 0x1C) if chosen else Color8(0x24, 0x1A, 0x2C, 0xD9), 14.0,
		SkinsKit.SUN if chosen else Color(1, 1, 1, 0.25), 3.0 if chosen else 1.0)
	var art := Rect2(Vector2(6, 6) * d, Vector2(size.x - 12.0 * d, size.y - 50.0 * d))
	if paint_art.is_valid():
		paint_art.call(self, art)
	SkinsKit.box(self, art, SkinsKit.NO_COLOR, 10.0, Color(0, 0, 0, 0.35), 1.0)
	SkinsKit.text(self, title, Rect2(art.position.x, art.end.y + 4.0 * d, art.size.x, 18.0 * d), 13.0, UI.TEXT_MAIN, HORIZONTAL_ALIGNMENT_CENTER, true, 9.0)
	var col := SkinsKit.GREEN_LIGHT if worn else (SkinsKit.DIM_TEXT if owned else SkinsKit.GOLD_SOFT)
	var line := Rect2(art.position.x, art.end.y + 22.0 * d, art.size.x, 15.0 * d)
	if price > 0:
		SkinsKit.price(self, price, line, 11.0, col)
	else:
		SkinsKit.text(self, status, line, 11.0, col, HORIZONTAL_ALIGNMENT_CENTER, false)
	if worn:
		var t := Rect2(size.x - 24.0 * d, 2.0 * d, 22.0 * d, 22.0 * d)
		SkinsKit.box(self, t, SkinsKit.GREEN, 11.0, Color.WHITE, 2.0)
		SkinsKit.check(self, t.get_center(), 10.0 * d, UI.TEXT_MAIN, 2.0 * d)
