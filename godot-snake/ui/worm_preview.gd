class_name WormPreview
extends Control
## A worm wiggling in place for menus and cards (Home, Skins, Shop), drawn by the native renderer like in a round.
## Lies left to right with the head at the right. Set `skin` or `look` (a Look without a skin shows the worn skin),
## and optionally `segments`, `speed`; it sizes itself to the control.

var look: Look:
	set(v):
		look = v
		queue_redraw()
## A new-engine skin (SkinLibrary). When set it wins over `look`.
var skin: SkinDef
## Accessory id to wear ("" = none).
var accessory := ""
var segments := 18
## How fast the wave runs down the body; 0 holds it still.
var speed := 1.0
## Wave height as a share of the worm's radius.
var sway := 0.9

var _t := 0.0
var _native := WormSim.new()
var _skin_item := Node2D.new()
var _acc_item := Node2D.new()
var _head := [Vector2.ZERO, 0.0, 1.0] # position, heading, radius
var _drawn: SkinDef


func _ready() -> void:
	mouse_filter = Control.MOUSE_FILTER_IGNORE
	_skin_item.material = SkinLibrary.standard_material()
	_skin_item.texture_repeat = CanvasItem.TEXTURE_REPEAT_ENABLED
	add_child(_skin_item)
	add_child(_acc_item)
	_acc_item.texture_filter = CanvasItem.TEXTURE_FILTER_LINEAR_WITH_MIPMAPS
	_acc_item.draw.connect(func() -> void:
		if accessory != "" and _drawn:
			Accessories.draw(_acc_item, accessory, _drawn, _head[0], _head[2], _head[1]))


func _process(delta: float) -> void:
	_t += delta * speed
	_refresh()


func _refresh() -> void:
	var skin := self.skin
	if skin == null and look != null:
		skin = SkinLibrary.by_name(look.skin_name if look.skin_name != "" else Game.skin_v2)
	_skin_item.visible = skin != null and size.x >= 8.0 and size.y >= 8.0
	if not _skin_item.visible:
		return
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
	_drawn = skin
	_head = [pts[0], (pts[0] - pts[1]).angle(), r]
	_acc_item.queue_redraw()
	if _skin_item.material != skin.material:
		_skin_item.material = skin.material
	_native.render_preview(_skin_item.get_canvas_item(), pts, r, skin.body.get_rid(), skin.strip_widths,
		skin.face.get_rid(), skin.rects, _t, skin.head.get_rid() if skin.head else RID(), skin.fringe, skin.stamp)
