class_name WormPreview
extends Control
## A worm wiggling in place for menus and cards (Home, Skins, Shop): any Look and aura, drawn by the in-game painter,
## so rigged skins like Tiffin Titan blink and breathe here too. Lies left to right with the head at the right.
## Set `look` (and optionally `aura`, `segments`, `speed`); it sizes itself to the control.

var look: Look:
	set(v):
		look = v
		queue_redraw()
## A new-engine skin (SkinLibrary). When set it wins over `look` and is drawn by the native renderer.
var skin: SkinDef
var aura := Aura.NONE
var segments := 18
## How fast the wave runs down the body; 0 holds it still.
var speed := 1.0
## Wave height as a share of the worm's radius.
var sway := 0.9

var _painter := SnakePainter.new()
var _slot: SnakeSlot
var _t := 0.0
var _native := WormSim.new()
var _skin_item := Node2D.new()


func _ready() -> void:
	mouse_filter = Control.MOUSE_FILTER_IGNORE
	_slot = SnakeSlot.new(_painter)
	add_child(_slot)
	_skin_item.material = SkinLibrary.standard_material()
	_skin_item.texture_repeat = CanvasItem.TEXTURE_REPEAT_ENABLED
	add_child(_skin_item)


func _process(delta: float) -> void:
	_t += delta * speed
	_refresh()


func _refresh() -> void:
	var skin := self.skin
	if skin == null and look != null and look.skin_name != "":
		skin = SkinLibrary.by_name(look.skin_name)
	if (look == null and skin == null) or size.x < 8.0 or size.y < 8.0:
		_slot.visible = false
		_skin_item.visible = false
		return
	_slot.visible = skin == null
	_skin_item.visible = skin != null
	var n := maxi(segments, 3)
	# Biggest radius that fits: the worm spans about 2r + (n - 1) gaps across 90% of the width.
	var r := minf(size.y * 0.2, size.x * 0.9 / (2.0 + Tune.spacing(1.0) * (n - 1)))
	var gap := Tune.spacing(r)
	var span := gap * (n - 1)
	var head_x := size.x * 0.5 + span * 0.5
	var pts := PackedVector2Array()
	var prev := Vector2.ZERO
	for k in n:
		var along := float(k) / (n - 1)
		var y := size.y * 0.5 + sin(_t * 3.0 - k * 0.45) * r * sway * (0.25 + along)
		var p := Vector2(head_x - k * gap, y)
		# Keep the points one gap apart along the wave, so pieces don't bunch up on the slopes.
		if k > 0:
			p = prev + (p - prev).normalized() * gap
		pts.append(p)
		prev = p
	if skin:
		if _skin_item.material != skin.material:
			_skin_item.material = skin.material
		_native.render_preview(_skin_item.get_canvas_item(), pts, r, skin.body.get_rid(), skin.strip_widths,
			skin.face.get_rid(), skin.rects, _t)
	else:
		_painter.preview(_slot, look, pts, r, _t, aura)
