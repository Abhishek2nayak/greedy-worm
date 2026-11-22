class_name FloorPainter
extends RefCounted
## The arena floor: a repeating tile clipped to the arena circle, the world outside it darkened, and a glowing rim in
## the floor's theme colour. Port of paint/FloorPainter.kt.

const TILE_WORLD := 480.0
## Arena floors (ui/ArenaBackground.kt): key -> [title, tile, price, rim].
const FLOORS := {
	"CLASSIC": ["Classic", "floor_tile", 0, 0xFFFF6B5A],
	"LAVA": ["Lava", "floor_lava", 1500, 0xFFFF7A1A],
	"FROZEN": ["Frozen", "floor_frozen", 1500, 0xFF7FE8FF],
	"OCEAN": ["Ocean", "floor_ocean", 1500, 0xFF3DC8FF],
	"SPACE": ["Space", "floor_space", 2000, 0xFFB04DFF],
	"JUNGLE": ["Jungle", "floor_jungle", 1200, 0xFF8CE65A],
	"CRYSTAL": ["Crystal Cave", "floor_crystal", 2000, 0xFFFF6BD8],
	"CIRCUIT": ["Mint Circuit", "floor_circuit", 800, 0xFF3DFFB0],
	"DUNES": ["Amber Dunes", "floor_dunes", 800, 0xFFFFB13D],
}

var tile: Texture2D
var outside: Color
var glow: Color
var rim: Color
var rim_core := Color8(0xFF, 0xE3, 0xD6)


func _init(floor_key: String) -> void:
	var f: Array = FLOORS.get(floor_key, FLOORS["CLASSIC"])
	tile = Art.tex(f[1])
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


func draw(c: CanvasItem, v: WormView) -> void:
	var screen := Rect2(0, 0, v.screen_w, v.screen_h)
	c.draw_rect(screen, outside)
	var ox := v.sx(Tune.CENTER)
	var oy := v.sy(Tune.CENTER)
	var r := Tune.ARENA_RADIUS * v.scale
	# The floor polygon is the screen, or the screen cut by the arena circle near the edge.
	var corners := [Vector2(0, 0), Vector2(v.screen_w, 0), Vector2(v.screen_w, v.screen_h), Vector2(0, v.screen_h)]
	var inside := true
	for p: Vector2 in corners:
		if p.distance_to(Vector2(ox, oy)) > r:
			inside = false
			break
	var polys: Array = []
	if inside:
		polys.append(PackedVector2Array(corners))
	else:
		var circle := PackedVector2Array()
		var n := 720
		for i in n:
			var a := TAU * i / n
			circle.append(Vector2(ox + cos(a) * r, oy + sin(a) * r))
		polys = Geometry2D.intersect_polygons(PackedVector2Array(corners), circle)
	if tile:
		var k := TILE_WORLD
		for poly: PackedVector2Array in polys:
			var uvs := PackedVector2Array()
			for p in poly:
				# Screen to world, then world to tile repeats; the tile grid is anchored at world (0, 0) like Kotlin.
				uvs.append(Vector2((p.x - v.screen_w * 0.5) / v.scale + v.cx, (p.y - v.screen_h * 0.5) / v.scale + v.cy) / k)
			c.draw_colored_polygon(poly, Color.WHITE, uvs, tile)
	if not inside:
		_ring(c, ox, oy, r + 30.0 * v.scale, 90.0 * v.scale, glow, v)
		_ring(c, ox, oy, r + 13.0 * v.scale, 26.0 * v.scale, rim, v)
		_ring(c, ox, oy, r + 4.0 * v.scale, 6.0 * v.scale, rim_core, v)


## Only the stretch of a huge circle that crosses the screen, so it stays smooth.
func _ring(c: CanvasItem, ox: float, oy: float, r: float, width: float, color: Color, v: WormView) -> void:
	var to_screen := Vector2(v.screen_w * 0.5 - ox, v.screen_h * 0.5 - oy)
	var mid := to_screen.angle()
	var diag := Vector2(v.screen_w, v.screen_h).length()
	var half := minf(PI, (diag + width) / maxf(r, 1.0) * 1.2)
	c.draw_arc(Vector2(ox, oy), r, mid - half, mid + half, 160, color, width)
