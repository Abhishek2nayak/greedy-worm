class_name ShopCard
extends CardPanel
## A sticker card that squashes under the finger and emits `tapped` on release (Juice.pressable + setOnClickListener).
## An optional ribbon (POPULAR, BEST VALUE) hangs over its top edge.

signal tapped

var ribbon := ""
var ribbon_color := Color8(0xB2, 0x2C, 0x35)
## Asked on release; true when the press was really a swipe of the surrounding scroller.
var was_swipe: Callable = func() -> bool: return false
var _down := false
var _tween: Tween


func _init(face_: Color = Color.WHITE, radius_dp_ := 20.0, lip_dp_ := 6.0) -> void:
	super(face_, radius_dp_, lip_dp_)
	mouse_filter = Control.MOUSE_FILTER_STOP
	resized.connect(func() -> void: pivot_offset = size * 0.5)


func _gui_input(event: InputEvent) -> void:
	if event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT:
		if event.pressed:
			_down = true
			_squash(0.96)
		elif _down:
			_down = false
			_squash(1.0)
			if Rect2(Vector2.ZERO, size).has_point(event.position) and not was_swipe.call():
				Game.click()
				tapped.emit()
		accept_event()


func _notification(what: int) -> void:
	if what == NOTIFICATION_MOUSE_EXIT and _down:
		_down = false
		_squash(1.0)


func _squash(to: float) -> void:
	if _tween:
		_tween.kill()
	_tween = create_tween()
	_tween.tween_property(self, "scale", Vector2.ONE * to, 0.12).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)


func _draw() -> void:
	super()
	if ribbon == "":
		return
	var dp := UI.dp()
	var font := Fonts.heavy()
	var px := roundi(11.0 * dp)
	var w := font.get_string_size(ribbon, HORIZONTAL_ALIGNMENT_LEFT, -1, px).x
	var r := Rect2((size.x - w) * 0.5 - 10 * dp, -11 * dp, w + 20 * dp, 22 * dp)
	Sticker.face(self, r, 11 * dp, ribbon_color, ribbon_color, UI.INK, 2 * dp)
	var y := r.position.y + (r.size.y + font.get_ascent(px) - font.get_descent(px)) * 0.5
	draw_string(font, Vector2(r.position.x + 10 * dp, y + dp), ribbon, HORIZONTAL_ALIGNMENT_LEFT, -1, px, UI.INK)
	draw_string(font, Vector2(r.position.x + 10 * dp, y), ribbon, HORIZONTAL_ALIGNMENT_LEFT, -1, px, UI.TEXT_MAIN)
