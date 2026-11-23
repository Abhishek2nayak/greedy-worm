class_name SnakePainter
extends RefCounted
## Turns each worm into screen samples and paints it with its painted pieces or the drawn worm, its glow, shield
## bubble, name and the leader's crown. Fallen worms swell and fade for half a second. Port of paint/SnakePainter.kt.

const MIN_SAMPLE_PX := 2.5
const SPRITE_MIN_PX := 3.0
const GLOW_MIN_PX := 4.0
const SPARK_MIN_PX := 7.0
const GHOST_POINTS := 64
const GHOST_LIFE := 0.5
const PREVIEW_SEED := 7
const SHADOW_ALPHA := 0.28
const CROWN_GOLD := Color8(0xFF, 0xC8, 0x3D)
const CROWN_BAND := Color8(0xE8, 0x9A, 0x1C)
const CROWN_EDGE := Color8(0x3A, 0x24, 0x00)
const CROWN_GLOW := Color(1.0, 0xD5 / 255.0, 0x4F / 255.0, 0x40 / 255.0)

var quality := 1
var motion := WormMotion.new()


func prepare(slot: SnakeSlot, look: Look, body: PackedFloat32Array, length: int, radius: float, v: WormView, sprint_glow: float,
		heading: float, aim: float, alive_for: float, seed: int, aura: int, m: WormMotion.State = null) -> bool:
	if length < 2:
		return false
	var r := radius
	var sr := r * v.scale
	if sr < 0.4:
		return false
	# On screen?
	var x0 := INF
	var x1 := -INF
	var y0 := INF
	var y1 := -INF
	var step := maxi(1, length / 24)
	var i := 0
	while i < length:
		x0 = minf(x0, body[i * 2]); x1 = maxf(x1, body[i * 2])
		y0 = minf(y0, body[i * 2 + 1]); y1 = maxf(y1, body[i * 2 + 1])
		i += step
	var lx := body[(length - 1) * 2]
	var ly := body[(length - 1) * 2 + 1]
	x0 = minf(x0, lx); x1 = maxf(x1, lx); y0 = minf(y0, ly); y1 = maxf(y1, ly)
	var pad := r * 2.0 + 40.0
	if x1 + pad < v.left or x0 - pad > v.right or y1 + pad < v.top or y0 - pad > v.bottom:
		return false
	var gap_px := Tune.spacing(r) * v.scale
	var stride := 1
	while gap_px * stride < MIN_SAMPLE_PX:
		stride += 1
	stride = mini(stride * quality, maxi(stride, 2))
	var n := 0
	i = 0
	var rs_px := r * v.scale
	while i < length:
		slot.xs[n] = v.sx(body[i * 2]); slot.ys[n] = v.sy(body[i * 2 + 1]); slot.rs[n] = rs_px; slot.idx[n] = i
		n += 1
		i += stride
	if slot.idx[n - 1] != length - 1:
		slot.xs[n] = v.sx(lx); slot.ys[n] = v.sy(ly); slot.rs[n] = rs_px; slot.idx[n] = length - 1
		n += 1
	WormMotion.swell(m, n, slot.rs, slot.idx)
	_setup(slot, look, length, n, sprint_glow, heading, aim, alive_for, seed, aura)
	slot.motion = m
	slot.dead_for = -1.0
	return true


## Picks how the worm is painted (Kotlin paint()): painted pieces, or the drawn worm; glow and sparks if it shines.
func _setup(slot: SnakeSlot, look: Look, total: int, n: int, sprint_glow: float, heading: float, aim: float, time: float,
		seed: int, aura: int) -> void:
	slot.look = look
	slot.total = total
	slot.n = n
	slot.sprint_glow = sprint_glow
	slot.heading = heading
	slot.aim = aim
	slot.time = time
	slot.seed = seed
	var r0 := slot.rs[0]
	var worn := aura != Aura.NONE
	var shine := PackedColorArray()
	slot.rigged = TiffinRig.is_rigged(look) and r0 >= SPRITE_MIN_PX
	if r0 >= GLOW_MIN_PX:
		shine = Aura.palette(aura) if worn else (TiffinRig.GLOW if TiffinRig.is_rigged(look) else SkinSprites.glow(look))
	slot.shine = shine
	slot.show_sparks = not shine.is_empty() and r0 >= SPARK_MIN_PX and (not worn or Aura.SPARKS[aura])
	slot.pieces = SkinSprites.get_set(look) if r0 >= SPRITE_MIN_PX and not slot.rigged else null
	slot.plain = slot.pieces == null and not slot.rigged


func draw_glow(c: CanvasItem, s: SnakeSlot) -> void:
	if s.shine.is_empty():
		return
	GlowFx.aura(c, s.shine, s.n, s.xs, s.ys, s.rs, s.idx, s.time, s.seed, s.sprint_glow, quality)


func draw_sparks(c: CanvasItem, s: SnakeSlot) -> void:
	if s.show_sparks:
		GlowFx.sparks(c, s.shine, s.n, s.xs, s.ys, s.rs, s.idx, s.time, s.seed, s.sprint_glow, quality)


func draw_body(c: CanvasItem, s: SnakeSlot) -> void:
	if s.n < 2:
		return
	SnakeArt.quality = quality
	_shadow(c, s)
	var hop := s.motion.hop if s.motion != null else 0.0
	if s.rigged:
		TiffinRig.body(c, s.n, s.xs, s.ys, s.rs, s.idx, s.time, s.sprint_glow)
		TiffinRig.head(c, s.xs[0], s.ys[0], s.rs[0], s.heading, s.aim, s.time, s.motion, s.dead_for)
	elif s.pieces != null:
		SnakeArt.underlay(c, s.look, s.total, s.n, s.xs, s.ys, s.rs, s.sprint_glow, s.idx)
		SkinSprites.body(c, s.pieces, s.n, s.xs, s.ys, s.rs, s.idx)
		# Every bite makes the head pop a little.
		SkinSprites.head(c, s.pieces, s.xs[0], s.ys[0], s.rs[0] * (1.0 + 0.07 * hop), s.heading)
	else:
		SnakeArt.body(c, s.look, s.total, s.n, s.xs, s.ys, s.rs, s.idx, s.sprint_glow, s.time)
		SnakeArt.head(c, s.look, s.total, s.xs[0], s.ys[0], s.rs[0], s.heading, s.aim, s.time, s.seed, s.sprint_glow)
	if s.bubble:
		_bubble(c, s)
	var sr := s.head_r
	var named := s.name_text != "" and sr > 5.0
	var tag_size := maxf(22.0, sr * 0.9)
	if named:
		var font := Fonts.medium()
		var y := s.head_screen.y - sr * 2.1
		Fonts.text(c, font, s.name_text, s.head_screen.x + 0.0, y + 1.0, tag_size, Color(0, 0, 0, 0xAA / 255.0), 0)
		Fonts.text(c, font, s.name_text, s.head_screen.x, y, tag_size, Color(1, 1, 1, 0xE6 / 255.0), 0)
	if s.crowned:
		var k := maxf(12.0, sr * 0.95)
		var bob := sin(s.time * 3.0) * k * 0.12
		var lift := sr * 2.1 + tag_size + k * 0.4 if named else sr * 1.9
		crown(c, s.head_screen.x, s.head_screen.y - lift + bob, k)


## A soft shadow under the worm, a little down and right of it (light from the top-left), so it stands on the floor.
func _shadow(c: CanvasItem, s: SnakeSlot) -> void:
	var r := s.rs[0]
	if r < 4.0:
		return
	var off := Vector2(r * 0.22, r * 0.38)
	var pts := PackedVector2Array()
	pts.resize(s.n)
	for k in s.n:
		pts[k] = Vector2(s.xs[k], s.ys[k]) + off
	var col := Color(0, 0, 0, SHADOW_ALPHA * s.modulate.a)
	c.draw_polyline(pts, col, r * 2.0)
	Art.circle(c, pts[0].x, pts[0].y, r * 1.1, col)
	Art.circle(c, pts[s.n - 1].x, pts[s.n - 1].y, r, col)


func _bubble(c: CanvasItem, s: SnakeSlot) -> void:
	var sr := s.head_r * 2.1
	var left := s.bubble_left
	var shielded := s.bubble_shielded
	var a := minf(1.0, left * 1.5) * (210.0 if shielded else 160.0)
	if shielded and left < 1.5 and sin(s.time * 22.0) < 0.0:
		a /= 3.0
	var cx := s.head_screen.x
	var cy := s.head_screen.y
	var fill := Look.c(0x4FE3FF) if shielded else Look.c(0x80E8FF)
	Art.circle(c, cx, cy, sr, Color(fill, a / 4.0 / 255.0))
	var ring: Color = Perk.TINT[Perk.SHIELD] if shielded else Look.c(0x9BEBFF)
	c.draw_arc(Vector2(cx, cy), sr, 0, TAU, 48, Color(ring, a / 255.0), maxf(2.0, sr * (0.1 if shielded else 0.07)))


static func crown(c: CanvasItem, x: float, y: float, k: float) -> void:
	Art.circle(c, x, y - k * 0.55, k * 1.45, CROWN_GLOW)
	var p := PackedVector2Array([Vector2(x - k, y), Vector2(x - k * 1.05, y - k * 0.95), Vector2(x - k * 0.5, y - k * 0.45),
		Vector2(x, y - k * 1.25), Vector2(x + k * 0.5, y - k * 0.45), Vector2(x + k * 1.05, y - k * 0.95), Vector2(x + k, y)])
	Art.polygon(c, p, CROWN_GOLD)
	c.draw_rect(Rect2(x - k, y - k * 0.24, k * 2.0, k * 0.24), CROWN_BAND)
	Art.closed_stroke(c, p, CROWN_EDGE, maxf(1.5, k * 0.12))
	var tip := k * 0.15
	var gem := Color8(0xFF, 0xF4, 0xC2)
	Art.circle(c, x - k * 1.05, y - k * 0.95, tip, gem)
	Art.circle(c, x, y - k * 1.25, tip, gem)
	Art.circle(c, x + k * 1.05, y - k * 0.95, tip, gem)
	Art.circle(c, x, y - k * 0.12, k * 0.13, Color8(0xE8, 0x28, 0x3C))
	Art.circle(c, x - k * 0.55, y - k * 0.12, k * 0.09, Color8(0x2E, 0xA8, 0xFF))
	Art.circle(c, x + k * 0.55, y - k * 0.12, k * 0.09, Color8(0x2E, 0xA8, 0xFF))


# --- Ghosts ------------------------------------------------------------------------------------------------------

class Ghost:
	var age := GHOST_LIFE
	var look: Look
	var total := 0
	var heading := 0.0
	var seed := 0
	var wx := PackedFloat32Array()
	var wy := PackedFloat32Array()
	var wr := PackedFloat32Array()
	var part := PackedInt32Array()


var ghosts: Array[Ghost] = []
var _next_ghost := 0


func _ensure_ghosts() -> void:
	if ghosts.is_empty():
		for i in 8:
			ghosts.append(Ghost.new())


func fallen(look: Look, body: PackedFloat32Array, length: int, radius: float, heading: float, seed: int) -> void:
	if length < 2:
		return
	_ensure_ghosts()
	var g := ghosts[_next_ghost]
	_next_ghost = (_next_ghost + 1) % ghosts.size()
	g.age = 0.0
	g.look = look
	g.total = length
	g.heading = heading
	g.seed = seed
	g.wx.clear(); g.wy.clear(); g.wr.clear(); g.part.clear()
	var stride := maxi(1, (length + GHOST_POINTS - 2) / (GHOST_POINTS - 1))
	var i := 0
	while i < length and g.wx.size() < GHOST_POINTS - 1:
		g.wx.append(body[i * 2]); g.wy.append(body[i * 2 + 1]); g.wr.append(radius); g.part.append(i)
		i += stride
	var last := length - 1
	if g.part[g.part.size() - 1] != last:
		g.wx.append(body[last * 2]); g.wy.append(body[last * 2 + 1]); g.wr.append(radius); g.part.append(last)


func tick_ghosts(dt: float) -> void:
	for g in ghosts:
		if g.age < GHOST_LIFE:
			g.age += dt


func clear_ghosts() -> void:
	for g in ghosts:
		g.age = GHOST_LIFE


## Fills slots for visible ghosts; returns how many were used. Each slot's modulate carries the fade.
func prepare_ghosts(slots: Array, v: WormView) -> int:
	var used := 0
	for g in ghosts:
		if g.age >= GHOST_LIFE or g.wx.size() < 2 or used >= slots.size():
			continue
		var seen := false
		for k in g.wx.size():
			if v.visible(g.wx[k], g.wy[k], g.wr[k] * 2.0):
				seen = true
				break
		if not seen:
			continue
		var t := g.age / GHOST_LIFE
		var swell := 1.0 + 0.35 * t
		var slot: SnakeSlot = slots[used]
		used += 1
		for k in g.wx.size():
			slot.xs[k] = v.sx(g.wx[k]); slot.ys[k] = v.sy(g.wy[k]); slot.rs[k] = g.wr[k] * v.scale * swell; slot.idx[k] = g.part[k]
		_setup(slot, g.look, g.total, g.wx.size(), 0.0, g.heading, g.heading, 0.5, g.seed, Aura.NONE)
		slot.motion = null
		slot.dead_for = g.age
		slot.bubble = false
		slot.name_text = ""
		slot.crowned = false
		slot.modulate = Color(1, 1, 1, (1.0 - t) * (1.0 - t) * 230.0 / 255.0)
		slot.visible = true
		slot.redraw()
	return used


## Draws a worm from screen points laid head first one segment apart, for previews outside a round.
func preview(slot: SnakeSlot, look: Look, pts: PackedVector2Array, r: float, time: float, aura := Aura.NONE) -> void:
	var count := mini(pts.size(), slot.xs.size())
	if count < 2:
		slot.n = 0
		return
	for k in count:
		slot.xs[k] = pts[k].x; slot.ys[k] = pts[k].y; slot.rs[k] = r; slot.idx[k] = k
	var heading := (pts[0] - pts[1]).angle()
	_setup(slot, look, count, count, 0.0, heading, heading, time, PREVIEW_SEED, aura)
	slot.motion = null
	slot.dead_for = -1.0
	slot.bubble = false
	slot.name_text = ""
	slot.crowned = false
	slot.redraw()
