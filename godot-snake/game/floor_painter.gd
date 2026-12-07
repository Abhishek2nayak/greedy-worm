class_name FloorPainter
extends RefCounted
## The arena floor: a repeating tile clipped to the arena circle, the world outside it darkened, and a glowing rim in
## the floor's theme colour. Port of paint/FloorPainter.kt.

const TILE_WORLD := 480.0
## Arena floors (ui/ArenaBackground.kt): key -> [title, tile, price, rim].
const FLOORS := {
	"CLASSIC": ["Classic", "floor_tile", 0, 0xFFFF6B5A],
	"LAVA": ["Lava", "floor_lava", 1500, 0xFFFF7A1A],
	"LAGOON": ["Lagoon", "", 1500, 0xFF3DC8FF],
	"GARDEN": ["Wild Garden", "", 2000, 0xFF7CD14A],
	# The garden with deadly hedge walls inside the arena (Maze, WallPainter).
	"MAZE": ["Hedge Maze", "", 2500, 0xFF7CD14A],
}
## Animated floors, built by tools/prep_floor.py into assets/floors/<dir>/: key -> [dir, shader, tile size in world
## units, particles]. Particles: "embers" rise from the masked parts, "sparkles" twinkle on them.
const ANIMATED := {
	"LAVA": ["lava", "lava_floor", 760.0, "embers"],
	"LAGOON": ["water", "water_floor", 900.0, "sparkles"],
	"GARDEN": ["garden", "garden_floor", 1100.0, "fireflies"],
	"MAZE": ["garden", "garden_floor", 1100.0, "fireflies"],
}
## Biome floors: the arena edge is a textured wall (res://assets/biomes/<dir>/border.png) instead of the glowing ring.
const BORDERS := {"GARDEN": "garden", "MAZE": "garden"}
## Floors that reuse another floor's food (and critters).
const FOOD_FROM := {"MAZE": "GARDEN"}
## The wall's width in world units; it starts BORDER_IN inside the arena edge so the worms brush against it.
const BORDER_W := 300.0
const BORDER_IN := 70.0

var tile: Texture2D
var outside: Color
var glow: Color
var rim: Color
var rim_core := Color8(0xFF, 0xE3, 0xD6)
## Animated floors: a shader for the tile layer and particles over it (null / "" for still floors).
var material: ShaderMaterial
var particles := ""
## Biome wall along the arena edge (null: the glowing ring).
var border: Texture2D


var tile_world := TILE_WORLD
var _polys: Array = []
var _inside := true
var _ox := 0.0
var _oy := 0.0
var _r := 0.0
## Tile-space points (0..1) inside the mask, where particles start.
var _points := PackedVector3Array()


func _init(floor_key: String) -> void:
	var f: Array = FLOORS.get(floor_key, FLOORS["CLASSIC"])
	var anim: Array = ANIMATED.get(floor_key, [])
	var dir := "res://assets/floors/%s/" % anim[0] if not anim.is_empty() else ""
	tile = Art.load_path(dir + "floor.png") if dir != "" else Art.tex(f[1])
	rim = Look.c(f[3])
	glow = Color(rim.r, rim.g, rim.b, 0x66 / 255.0)
	var avg := Color(0.16, 0.14, 0.25)
	if tile:
		var img := tile.get_image()
		if img:
			img = img.duplicate()
			if img.is_compressed():
				img.decompress()
			img.resize(1, 1, Image.INTERPOLATE_BILINEAR)
			avg = img.get_pixel(0, 0)
	outside = Color(avg.r * 0.4, avg.g * 0.4, avg.b * 0.4)
	if BORDERS.has(floor_key):
		border = Art.load_path("res://assets/biomes/%s/border.png" % BORDERS[floor_key])
	if not anim.is_empty():
		material = ShaderMaterial.new()
		material.shader = load("res://game/fx/%s.gdshader" % anim[1])
		material.set_shader_parameter("normal_tex", Art.load_path(dir + "normal.png"))
		material.set_shader_parameter("fx_tex", Art.load_path(dir + "fx.png"))
		tile_world = anim[2]
		particles = anim[3]
		for line in FileAccess.get_file_as_string(dir + "points.txt").split("\n", false):
			var p := line.split(" ")
			if p.size() >= 3:
				_points.append(Vector3(float(p[0]), float(p[1]), float(p[2])))


## The world outside the arena.
func draw_back(c: CanvasItem, v: WormView) -> void:
	c.draw_rect(Rect2(0, 0, v.screen_w, v.screen_h), outside)


## Works out which part of the screen is floor, once a frame before the floor layers draw.
func prepare(v: WormView) -> void:
	_ox = v.sx(Tune.CENTER)
	_oy = v.sy(Tune.CENTER)
	_r = Tune.ARENA_RADIUS * v.scale
	# The floor polygon is the screen, or the screen cut by the arena circle near the edge.
	var corners := [Vector2(0, 0), Vector2(v.screen_w, 0), Vector2(v.screen_w, v.screen_h), Vector2(0, v.screen_h)]
	_inside = true
	for p: Vector2 in corners:
		if p.distance_to(Vector2(_ox, _oy)) > _r:
			_inside = false
			break
	_polys = []
	if _inside:
		_polys.append(PackedVector2Array(corners))
	else:
		var circle := PackedVector2Array()
		var n := 720
		for i in n:
			var a := TAU * i / n
			circle.append(Vector2(_ox + cos(a) * _r, _oy + sin(a) * _r))
		_polys = Geometry2D.intersect_polygons(PackedVector2Array(corners), circle)


## The repeating floor tile, on its own layer so an animated floor's shader touches nothing else.
func draw_tile(c: CanvasItem, v: WormView) -> void:
	if not tile:
		return
	var k := tile_world
	for poly: PackedVector2Array in _polys:
		var uvs := PackedVector2Array()
		for p in poly:
			# Screen to world, then world to tile repeats; the tile grid is anchored at world (0, 0) like Kotlin.
			uvs.append(Vector2((p.x - v.screen_w * 0.5) / v.scale + v.cx, (p.y - v.screen_h * 0.5) / v.scale + v.cy) / k)
		c.draw_colored_polygon(poly, Color.WHITE, uvs, tile)


## The glowing arena rim, when the edge is on screen.
func draw_rim(c: CanvasItem, v: WormView) -> void:
	if not _inside and border:
		_wall(c, v)
	elif not _inside:
		_ring(c, _ox, _oy, _r + 30.0 * v.scale, 90.0 * v.scale, glow, v)
		_ring(c, _ox, _oy, _r + 13.0 * v.scale, 26.0 * v.scale, rim, v)
		_ring(c, _ox, _oy, _r + 4.0 * v.scale, 6.0 * v.scale, rim_core, v)


## The biome wall: the border strip bent along the visible stretch of the arena circle, repeating along it.
func _wall(c: CanvasItem, v: WormView) -> void:
	var to_screen := Vector2(v.screen_w * 0.5 - _ox, v.screen_h * 0.5 - _oy)
	var mid := to_screen.angle()
	var diag := Vector2(v.screen_w, v.screen_h).length()
	var half := minf(PI, (diag + BORDER_W * v.scale) / maxf(_r, 1.0) * 1.2)
	var r_in := (Tune.ARENA_RADIUS - BORDER_IN) * v.scale
	var r_out := r_in + BORDER_W * v.scale
	# One repeat of the strip covers as much wall as its aspect ratio says, at the wall's middle radius.
	var repeat_len := BORDER_W * border.get_width() / float(border.get_height())
	var steps := clampi(int(half * _r / (60.0 * maxf(v.scale, 0.01)) / 4.0), 24, 160)
	var a0 := mid - half
	var da := 2.0 * half / steps
	var mid_r := Tune.ARENA_RADIUS - BORDER_IN + BORDER_W * 0.5
	for i in steps:
		var a := a0 + i * da
		var b := a + da
		var ua := a * mid_r / repeat_len
		var ub := b * mid_r / repeat_len
		var ca := Vector2(cos(a), sin(a))
		var cb := Vector2(cos(b), sin(b))
		var o := Vector2(_ox, _oy)
		c.draw_polygon(PackedVector2Array([o + ca * r_in, o + cb * r_in, o + cb * r_out, o + ca * r_out]),
			PackedColorArray([Color.WHITE]), PackedVector2Array([Vector2(ua, 1), Vector2(ub, 1), Vector2(ub, 0), Vector2(ua, 0)]), border)


## Only the stretch of a huge circle that crosses the screen, so it stays smooth.
func _ring(c: CanvasItem, ox: float, oy: float, r: float, width: float, color: Color, v: WormView) -> void:
	var to_screen := Vector2(v.screen_w * 0.5 - ox, v.screen_h * 0.5 - oy)
	var mid := to_screen.angle()
	var diag := Vector2(v.screen_w, v.screen_h).length()
	var half := minf(PI, (diag + width) / maxf(r, 1.0) * 1.2)
	c.draw_arc(Vector2(ox, oy), r, mid - half, mid + half, 160, color, width)


# --- Particles ---------------------------------------------------------------------------------------------------

const EMBER_LIFE := 2.4
const EMBER_RISE := 110.0
const EMBER_SHARE := 0.22
const EMBER_HOT := Color(1.0, 0.85, 0.35)
const EMBER_COOL := Color(1.0, 0.32, 0.06)
const SPARKLE_LIFE := 1.8
const SPARKLE_SHARE := 0.12
const FIREFLY_LIFE := 7.0
const FIREFLY_SHARE := 0.05
const FIREFLY := Color(0.8, 1.0, 0.3)


## Particles over the masked parts of an animated floor: embers drifting up out of lava, sparkles twinkling on water.
## Each tile repeat gives some of its points a particle on its own loop, so they stay on the floor as the camera moves
## and cost nothing to store. Drawn on an additive layer.
func draw_particles(c: CanvasItem, v: WormView, time: float) -> void:
	if particles == "" or _points.is_empty():
		return
	var rising := particles == "embers"
	var flies := particles == "fireflies"
	var blob := Art.blob()
	var disc := Art.disc()
	var k := tile_world
	var lift := EMBER_RISE if rising else 0.0
	var x0 := floori(((0.0 - v.screen_w * 0.5) / v.scale + v.cx) / k)
	var x1 := floori(((v.screen_w * 0.5) / v.scale + v.cx) / k)
	var y0 := floori(((0.0 - v.screen_h * 0.5) / v.scale + v.cy) / k)
	var y1 := floori(((v.screen_h * 0.5) / v.scale + v.cy + lift) / k)
	# Far zoomed out, thin them so the count stays near a few hundred.
	var tiles := (x1 - x0 + 1) * (y1 - y0 + 1)
	var share := (EMBER_SHARE if rising else FIREFLY_SHARE if flies else SPARKLE_SHARE) * clampf(12.0 / maxf(tiles, 1.0), 0.15, 1.0)
	var life := EMBER_LIFE if rising else FIREFLY_LIFE if flies else SPARKLE_LIFE
	var arena2 := Tune.ARENA_RADIUS * Tune.ARENA_RADIUS
	var margin := 40.0 / v.scale
	for ty in range(y0, y1 + 1):
		for tx in range(x0, x1 + 1):
			for i in _points.size():
				var h := _hash(tx * 977 + i, ty * 131 + i * 7)
				if h > share:
					continue
				var s := fposmod(h * 91.7, 1.0)
				var t := fposmod(time / (life * (0.7 + s * 0.6)) + fposmod(h * 37.3, 1.0), 1.0)
				var cp := _points[i]
				var wx := (tx + cp.x) * k
				var wy := (ty + cp.y) * k
				if rising:
					wx += sin(t * 6.0 + s * 9.0) * 14.0
					wy -= t * EMBER_RISE * (0.6 + s)
				elif flies:
					# A lazy loop over the grass.
					var ph := t * TAU + s * 20.0
					wx += sin(ph) * 60.0 + sin(ph * 2.3) * 20.0
					wy += cos(ph * 0.8) * 45.0
				var x := v.sx(wx)
				var y := v.sy(wy)
				if x < -margin or y < -margin or x > v.screen_w + margin or y > v.screen_h + margin:
					continue
				var dx := wx - Tune.CENTER
				var dy := wy - Tune.CENTER
				if dx * dx + dy * dy > arena2:
					continue
				var fade := sin(t * PI)
				if flies:
					# Blinks on and off a few times per loop, glowing yellow-green.
					var blink := clampf(sin(t * TAU * 3.0 + s * 7.0) * 1.6, 0.0, 1.0) * fade
					var size := (3.0 + s * 2.5) * v.scale
					if size < 0.6 or blink < 0.02:
						continue
					c.draw_texture_rect(blob, Rect2(x - size * 4.0, y - size * 4.0, size * 8.0, size * 8.0), false, Color(FIREFLY, blink * 0.35))
					c.draw_texture_rect(disc, Rect2(x - size * 0.6, y - size * 0.6, size * 1.2, size * 1.2), false, Color(1.0, 1.0, 0.8, blink))
				elif rising:
					var size := (2.5 + s * 4.0) * (1.0 - t * 0.5) * v.scale
					if size < 0.6:
						continue
					var col := EMBER_HOT.lerp(EMBER_COOL, t)
					c.draw_texture_rect(blob, Rect2(x - size * 3.0, y - size * 3.0, size * 6.0, size * 6.0), false, Color(col, fade * 0.27))
					c.draw_texture_rect(disc, Rect2(x - size * 0.6, y - size * 0.6, size * 1.2, size * 1.2), false, Color(1.0, 0.95, 0.75, fade * 0.9))
				else:
					# A four-point glint: a quick swell and fade, like sun catching a ripple.
					var size := (1.6 + s * 2.4) * v.scale * fade
					if size < 0.6:
						continue
					var a := fade * fade * 0.7
					c.draw_texture_rect(blob, Rect2(x - size * 2.0, y - size * 2.0, size * 4.0, size * 4.0), false, Color(0.8, 0.95, 1.0, a * 0.35))
					c.draw_line(Vector2(x - size * 1.8, y), Vector2(x + size * 1.8, y), Color(1, 1, 1, a), maxf(1.0, size * 0.25))
					c.draw_line(Vector2(x, y - size * 1.8), Vector2(x, y + size * 1.8), Color(1, 1, 1, a), maxf(1.0, size * 0.25))


static func _hash(x: int, y: int) -> float:
	var n := x * 374761393 + y * 668265263
	n = (n ^ (n >> 13)) * 1274126177
	return float((n ^ (n >> 16)) & 0xFFFFFF) / float(0xFFFFFF)
