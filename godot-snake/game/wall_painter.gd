class_name WallPainter
extends RefCounted
## Draws the deadly maze walls (Maze.walls) as hedges: the biome's hedge strip repeated along each wall, a round bush
## at each end (and for pillars), and a soft shadow down-right for height. Drawn in world units on a node that carries
## the camera transform (WormLayer.camera), above the food and below the worms. The hedge is drawn a little thicker
## than the wall the sim tests, so a worm never dies short of the leaves.

const LOOK := 1.2
const SHADOW := Color(0.0, 0.05, 0.0, 0.4)
const SHADOW_OFF := Vector2(22.0, 34.0)
const CAP_SIDES := 18

var walls: PackedFloat32Array
var tex: Texture2D
## Share of the strip's width one bush cap samples (a square of the strip).
var _cap_u := 0.12


func _init(w: PackedFloat32Array, dir: String) -> void:
	walls = w
	tex = Art.load_path("res://assets/biomes/%s/border.png" % dir)
	if tex:
		_cap_u = tex.get_height() / float(tex.get_width())


func draw(c: CanvasItem, v: WormView) -> void:
	if tex == null:
		return
	var hw := v.screen_w * 0.5 / v.scale + 300.0
	var hh := v.screen_h * 0.5 / v.scale + 300.0
	var view := Rect2(v.cx - hw, v.cy - hh, hw * 2.0, hh * 2.0)
	var seen: Array[int] = []
	for i in range(0, walls.size() - 4, 5):
		var a := Vector2(walls[i], walls[i + 1])
		var b := Vector2(walls[i + 2], walls[i + 3])
		var r := walls[i + 4] * LOOK
		if Rect2(a, Vector2.ZERO).expand(b).grow(r).intersects(view):
			seen.append(i)
	# All shadows first, so one wall's shadow never falls across another wall.
	for i in seen:
		var a := Vector2(walls[i], walls[i + 1]) + SHADOW_OFF
		var b := Vector2(walls[i + 2], walls[i + 3]) + SHADOW_OFF
		var r := walls[i + 4] * LOOK
		c.draw_circle(a, r, SHADOW)
		if a != b:
			c.draw_circle(b, r, SHADOW)
			var n := (b - a).normalized().orthogonal() * r
			c.draw_colored_polygon(PackedVector2Array([a + n, b + n, b - n, a - n]), SHADOW)
	for i in seen:
		var a := Vector2(walls[i], walls[i + 1])
		var b := Vector2(walls[i + 2], walls[i + 3])
		var r := walls[i + 4] * LOOK
		var seed := fposmod(i * 0.137, 1.0)
		_cap(c, a, r, seed)
		if a == b:
			continue
		_cap(c, b, r, fposmod(seed + 0.5, 1.0))
		var n := (b - a).normalized().orthogonal() * r
		# One repeat of the strip covers its aspect ratio times the wall's thickness.
		var u1 := seed + a.distance_to(b) / (2.0 * r) * _cap_u
		c.draw_polygon(PackedVector2Array([a - n, b - n, b + n, a + n]), PackedColorArray([Color.WHITE]),
			PackedVector2Array([Vector2(seed, 0), Vector2(u1, 0), Vector2(u1, 1), Vector2(seed, 1)]), tex)


## A round bush: a disc cut from a square of the hedge strip.
func _cap(c: CanvasItem, at: Vector2, r: float, u0: float) -> void:
	var pts := PackedVector2Array()
	var uvs := PackedVector2Array()
	var half := _cap_u * 0.5
	for k in CAP_SIDES:
		var d := Vector2.from_angle(TAU * k / CAP_SIDES)
		pts.append(at + d * r)
		uvs.append(Vector2(u0 + half + d.x * half, 0.5 + d.y * 0.5))
	c.draw_polygon(pts, PackedColorArray([Color.WHITE]), uvs, tex)
