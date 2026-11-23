class_name HomeAvatar
extends Control
## The player's face in a red-gold ring: the equipped skin's head, large, clipped to a circle (Kotlin LookSwatch with
## headOnly). Tap to open My Skins.

signal pressed

const RING_INSET_DP := 3.0

var look: Look:
	set(v):
		look = v
		_refresh()
var aura := Aura.NONE

var _painter := SnakePainter.new()
var _slot: SnakeSlot
var _mask: Control
var _t := 0.0


func _init() -> void:
	mouse_filter = Control.MOUSE_FILTER_STOP
	focus_mode = Control.FOCUS_NONE
	# The mask paints a white disc that clips what lies inside it and is not itself drawn.
	_mask = Control.new()
	_mask.clip_children = CanvasItem.CLIP_CHILDREN_ONLY
	_mask.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_mask.draw.connect(func() -> void:
		var disc := StyleBoxFlat.new()
		disc.set_corner_radius_all(int(maxf(_mask.size.x, _mask.size.y)))
		_mask.draw_style_box(disc, Rect2(Vector2.ZERO, _mask.size)))
	add_child(_mask)
	_slot = SnakeSlot.new(_painter)
	_mask.add_child(_slot)


func _ready() -> void:
	resized.connect(_on_resized)
	_on_resized()


func _on_resized() -> void:
	var m := RING_INSET_DP * UI.dp()
	_mask.position = Vector2(m, m)
	_mask.size = size - Vector2(m, m) * 2.0
	_refresh()
	queue_redraw()


func _process(delta: float) -> void:
	_t += delta
	_refresh()


func _gui_input(event: InputEvent) -> void:
	if event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT and not event.pressed:
		if Rect2(Vector2.ZERO, size).has_point(event.position):
			Game.click()
			pressed.emit()
		accept_event()


func _draw() -> void:
	Drawable.draw(self, "avatar_ring", Rect2(Vector2.ZERO, size), UI.dp())


# Head near the centre facing up-right; the neck trails off past the lower-left edge and is clipped away.
func _refresh() -> void:
	if look == null or _mask.size.x < 4.0:
		_slot.visible = false
		return
	_slot.visible = true
	var w := _mask.size.x
	var h := _mask.size.y
	var r := minf(w, h) * 0.27
	var step := Tune.spacing(r)
	var pts := PackedVector2Array()
	for i in 6:
		pts.append(Vector2(w * 0.55 - i * step * 0.72, h * 0.47 + i * step * 0.69))
	_painter.preview(_slot, look, pts, r, _t, aura)
