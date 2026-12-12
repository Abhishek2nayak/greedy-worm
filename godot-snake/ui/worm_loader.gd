class_name WormLoader
extends Control
## Splash loading bar: a worm crawls along a line from 0 to 100%, the line filling in behind it, with the percentage
## under it. The worm is the player's own skin (a new player's plain starter worm), drawn by the native renderer.
## Set `progress` (0..1).

var progress := 0.0:
	set(v):
		progress = clampf(v, 0.0, 1.0)
		queue_redraw()

const SEGMENTS := 9
const TRACK := Color(1, 1, 1, 0.12)
const FILL := Color8(0xFF, 0xC8, 0x3D)

var _native := WormSim.new()
var _worm := Node2D.new()
var _skin: SkinDef
var _label: Label
var _t := 0.0


func _ready() -> void:
	mouse_filter = Control.MOUSE_FILTER_IGNORE
	_skin = SkinLibrary.by_name(Game.skin_v2)
	_worm.texture_repeat = CanvasItem.TEXTURE_REPEAT_ENABLED
	_worm.material = _skin.material if _skin else SkinLibrary.standard_material()
	add_child(_worm)
	_label = UI.label("0%", 13.0, Color(UI.TEXT_MAIN, 0.7))
	add_child(_label)


func _get_minimum_size() -> Vector2:
	return Vector2(0, 46.0 * UI.dp())


## Worm radius, the line's height and where it runs (the worm's whole body fits inside the line at 0%).
func _geometry() -> Dictionary:
	var d := UI.dp()
	var r := 8.0 * d
	var gap := Tune.spacing(r)
	var body := gap * (SEGMENTS - 1) + r
	var y := 14.0 * d
	var x0 := r
	var x1 := size.x - r
	return {"r": r, "gap": gap, "y": y, "x0": x0, "x1": x1, "head": lerpf(x0 + body, x1, progress)}


func _process(delta: float) -> void:
	_t += delta
	if _skin == null or size.x < 40.0:
		return
	var g := _geometry()
	var pts := PackedVector2Array()
	# Crawl: a small wave runs down the body, quicker while it is still moving.
	var speed := 9.0 if progress < 1.0 else 3.0
	for k in SEGMENTS:
		var x: float = g.head - k * g.gap
		pts.append(Vector2(x, g.y + sin(_t * speed - k * 0.9) * g.r * 0.35))
	_native.render_preview(_worm.get_canvas_item(), pts, g.r, _skin.body.get_rid(), _skin.strip_widths,
		_skin.face.get_rid(), _skin.rects, _t, _skin.head.get_rid() if _skin.head else RID(), _skin.fringe, _skin.stamp)
	queue_redraw()


func _draw() -> void:
	var g := _geometry()
	var w := 4.0 * UI.dp()
	draw_line(Vector2(g.x0, g.y), Vector2(g.x1, g.y), TRACK, w, true)
	draw_line(Vector2(g.x0, g.y), Vector2(maxf(g.x0, g.head - g.r), g.y), FILL, w, true)
	_label.text = "%d%%" % roundi(progress * 100.0)
	_label.size = _label.get_combined_minimum_size()
	_label.position = Vector2((size.x - _label.size.x) * 0.5, g.y + g.r + 6.0 * UI.dp())
