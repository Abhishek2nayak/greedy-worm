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
## The skin whose head is drawn from its face atlas (falls back to the worn skin).
var skin: SkinDef:
	set(v):
		skin = v
		_refresh()
var _head := Control.new()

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
	_head.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_head.draw.connect(_draw_head)
	_mask.add_child(_head)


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


func _refresh() -> void:
	_head.visible = _shown() != null
	_head.size = _mask.size
	_head.queue_redraw()


func _shown() -> SkinDef:
	return skin if skin else SkinLibrary.by_name(Game.skin_v2)


## The skin's idle face from its atlas, facing up-right, blinking now and then.
func _draw_head() -> void:
	var skin := _shown()
	if skin == null or skin.face == null:
		return
	var side := minf(_head.size.x, _head.size.y)
	var k := side * 1.15 / 512.0
	var blink := fmod(_t, 3.3) > 3.17
	var layers := ["base", "mouth_closed", "eyes_closed" if blink else "eyes_open"]
	if not blink:
		layers.append("pupils")
	layers.append("extra")
	_head.draw_set_transform(_head.size * 0.5, -PI / 4.0, Vector2(k, k))
	for name in layers:
		var o: int = SkinLibrary.SLOTS.find(name) * 6
		var w := skin.rects[o + 2]
		if w <= 0.0:
			continue
		var dest := Rect2(skin.rects[o + 4] - 256.0, skin.rects[o + 5] - 256.0, w, skin.rects[o + 3])
		if name == "base" and skin.head:
			# Code skins: the head disc is its own texture; the shared face atlas holds the rest at atlas_scale.
			_head.draw_texture_rect(skin.head, dest, false)
			continue
		var src := Rect2(skin.rects[o], skin.rects[o + 1], w * skin.atlas_scale, skin.rects[o + 3] * skin.atlas_scale)
		_head.draw_texture_rect_region(skin.face, dest, src)
	_head.draw_set_transform(Vector2.ZERO, 0.0, Vector2.ONE)
