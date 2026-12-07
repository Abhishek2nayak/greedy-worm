class_name FxPainter
extends RefCounted
## Premium lighting effects (roadmap 3.3, SKIN_STANDARD §7b). A skin picks modules and colours in skin.yaml `fx:`;
## nothing here knows any skin. Two additive world-space layers: `under` sits below the worms (glow trail, flame
## tongues that lick out past the body edge), `over` sits above them (lightning, shed sprites, motes, boost flash).
##
## Rule: effects show while boosting. Past ALWAYS_ON_SCORE they idle at IDLE strength all the time and go to full
## while boosting. Only the player and the nearest effect worms (MAX_WORMS in all) get effects, so a crowded round
## stays at 60 fps; the rest keep their native boost glow.

const ALWAYS_ON_SCORE := 200000
const IDLE := 0.4
const MAX_WORMS := 5
const BOLT_EVERY := 1.0 / 16.0
const MAX_PARTS := 260
const SPRITES := ["ember", "spark", "star", "ash", "bubble", "ice_shard", "wisp"]
## Debug builds: GREEDY_FX=1 shows every effect at full strength (stills and tests).
static var force := OS.is_debug_build() and OS.get_environment("GREEDY_FX") != ""

var under := Node2D.new()
var over := Node2D.new()
var sim: WormSim
var _atlas: Texture2D
var _frames := {}
## Worm index -> state (see _state()).
var _worms := {}
var _active: Array = []
## Shed sprites: [pos, vel, age, life, size, frame Rect2, color, spin, angle]
var _parts: Array = []
var _rng := RandomNumberGenerator.new()
var _time := 0.0


func _init(s: WormSim) -> void:
	sim = s
	_atlas = Art.load_path("res://assets/fx/fx_atlas.png")
	var table: Variant = JSON.parse_string(FileAccess.get_file_as_string("res://assets/fx/fx_atlas.json"))
	if table is Dictionary:
		for k: String in table:
			var list: Array[Rect2] = []
			for r: Array in table[k]:
				list.append(Rect2(r[0], r[1], r[2], r[3]))
			_frames[k.trim_prefix("fx_")] = list
	for n in [under, over]:
		var add := CanvasItemMaterial.new()
		add.blend_mode = CanvasItemMaterial.BLEND_MODE_ADD
		n.material = add
	under.draw.connect(_draw_under)
	over.draw.connect(_draw_over)


## Effect settings of a skin, parsed once: {mods: {name: true}, color, core, sprite} or {} for none.
static func config(skin: SkinDef) -> Dictionary:
	if skin == null or skin.code:
		return {}
	if skin.data.has("_fx"):
		return skin.data["_fx"]
	var fx: Dictionary = skin.data.get("fx", {})
	var out := {}
	var mods: Array = fx.get("modules", [])
	if not mods.is_empty():
		var on := {}
		for m in mods:
			on[str(m)] = true
		var sprite := str(fx.get("sprite", "spark"))
		out = {"mods": on, "color": Color.html(str(fx.get("color", skin.glow.to_html(false)))),
			"core": Color.html(str(fx.get("core", "#ffffff"))), "sprite": sprite if sprite in SPRITES else "spark"}
	skin.data["_fx"] = out
	return out


func update(layer: WormLayer, v: WormView, dt: float) -> void:
	_time += dt
	under.transform = layer.transform
	over.transform = layer.transform
	# Pick the worms: the player always, then the nearest effect worms on screen.
	var picks: Array = []
	var info := layer.info
	for k in info.size() / 7:
		var o := k * 7
		var i := int(info[o])
		var cfg := config(layer.skin_for.get(i))
		if cfg.is_empty():
			continue
		var d := Vector2(info[o + 1] - v.cx, info[o + 2] - v.cy).length_squared()
		picks.append([-1.0 if i == 0 else d, i, o, cfg])
	picks.sort_custom(func(a: Array, b: Array) -> bool: return a[0] < b[0])
	picks.resize(mini(picks.size(), MAX_WORMS))
	_active.clear()
	var seen := {}
	for p: Array in picks:
		var i: int = p[1]
		var o: int = p[2]
		var st := sim.snake_state(i)
		if st.size() == 0 or st[0] < 0.5:
			continue
		seen[i] = true
		var w: Dictionary = _worms.get(i, {})
		if w.is_empty():
			w = {"boost": 0.0, "bolts": [], "bolt_t": 0.0, "burst": -1.0, "shed": 0.0}
			_worms[i] = w
		var boost: float = 1.0 if force else st[9]
		var amt := boost
		if Score.of(st[5]) >= ALWAYS_ON_SCORE:
			amt = IDLE + (1.0 - IDLE) * boost
		w.cfg = p[3]
		w.r = info[o + 4]
		w.amt = amt
		w.pts = _body(i, Vector2(info[o + 1], info[o + 2]) - Vector2(st[1], st[2]))
		if w.pts.size() < 2:
			continue
		var mods: Dictionary = w.cfg.mods
		if mods.has("boost_burst") and boost > 0.5 and w.boost <= 0.5:
			w.burst = 0.0
		w.boost = boost
		if w.burst >= 0.0:
			w.burst += dt
			if w.burst > 0.45:
				w.burst = -1.0
		if mods.has("arc_bolts"):
			w.bolt_t -= dt
			if w.bolt_t <= 0.0:
				w.bolt_t = BOLT_EVERY
				w.bolts = _bolts(w.pts, w.r, amt)
		if mods.has("ember_trail") and amt > 0.02:
			_shed(w, dt)
		_active.append(w)
	for i in _worms.keys():
		if not seen.has(i):
			_worms.erase(i)
	_step_parts(dt)
	under.queue_redraw()
	over.queue_redraw()


## The worm's body points, head first, shifted to the interpolated head so effects sit on the drawn body.
func _body(i: int, shift: Vector2) -> PackedVector2Array:
	var b := sim.snake_body(i)
	var n := b.size() / 2
	var out := PackedVector2Array()
	out.resize(n)
	for k in n:
		out[k] = Vector2(b[k * 2], b[k * 2 + 1]) + shift
	return out


static func _normal(pts: PackedVector2Array, k: int) -> Vector2:
	var a := pts[maxi(k - 1, 0)]
	var b := pts[mini(k + 1, pts.size() - 1)]
	var d := (a - b).normalized()
	return Vector2(-d.y, d.x)


# --- Lightning ------------------------------------------------------------------------------------------------------

## Fresh bolts: arcs that crackle AROUND the worm, never across the skin. Each leaves the body edge, wanders in a
## jagged random walk a little outside it (past any side spikes) along a stretch of the body, and lands back on the
## edge; a forked branch reaches outward. One arc in a while wraps the head.
func _bolts(pts: PackedVector2Array, r: float, amt: float) -> Array:
	var out: Array = []
	if amt < 0.02:
		return out
	var n := pts.size()
	var count := clampi(2 + n / 25, 2, 6)
	count = maxi(1, roundi(count * clampf(amt * 1.3, 0.0, 1.0)))
	for b in count:
		var span := _rng.randi_range(4, 11)
		var s := _rng.randi_range(0, maxi(0, n - span - 1))
		var e := mini(s + span, n - 1)
		var side := 1.0 if _rng.randf() < 0.5 else -1.0
		var line := PackedVector2Array([pts[s] + _normal(pts, s) * side * r * 0.95])
		var off := _rng.randf_range(1.3, 1.7)
		for k in range(s, e):
			var nrm := _normal(pts, k) * side
			for q in [0.0, 0.33, 0.66]:
				var at := pts[k].lerp(pts[k + 1], q)
				line.append(at + nrm * (off + _rng.randf_range(-0.2, 0.2)) * r)
				off = clampf(off + _rng.randf_range(-0.35, 0.35), 1.25, 2.1)
		line.append(pts[e] + _normal(pts, e) * side * r * 0.95)
		out.append(line)
		# A fork reaching away from the body.
		var at := _rng.randi_range(1, line.size() - 2)
		var dir := _normal(pts, clampi(s + (at / 3), 0, n - 1)) * side * r
		var fork := PackedVector2Array([line[at]])
		for q in 3:
			dir = dir.rotated(_rng.randf_range(-0.6, 0.6))
			fork.append(fork[fork.size() - 1] + dir * _rng.randf_range(0.3, 0.6))
		out.append(fork)
	# Now and then an arc wraps round the front of the head.
	if n >= 2 and _rng.randf() < 0.35 * amt:
		var fwd := (pts[0] - pts[1]).normalized()
		var base := fwd.angle()
		var a0 := base + _rng.randf_range(0.9, 1.6) * (1.0 if _rng.randf() < 0.5 else -1.0)
		var a1 := base - (a0 - base) * _rng.randf_range(0.3, 1.0)
		var ring := PackedVector2Array()
		for q in 9:
			var a := lerpf(a0, a1, q / 8.0)
			ring.append(pts[0] + Vector2(cos(a), sin(a)) * r * _rng.randf_range(1.45, 1.85))
		out.append(ring)
	return out


# --- Shed sprites ---------------------------------------------------------------------------------------------------

func _shed(w: Dictionary, dt: float) -> void:
	var pts: PackedVector2Array = w.pts
	var n := pts.size()
	w.shed += dt * w.amt * clampf(10.0 + n * 0.4, 10.0, 60.0)
	var frames: Array = _frames.get(w.cfg.sprite, [])
	if frames.is_empty():
		return
	while w.shed >= 1.0 and _parts.size() < MAX_PARTS:
		w.shed -= 1.0
		# Biased toward the back half, where a trail reads best.
		var k := clampi(int(pow(_rng.randf(), 0.6) * (n - 1)), 0, n - 1)
		var nrm := _normal(pts, k) * (1.0 if _rng.randf() < 0.5 else -1.0)
		var r: float = w.r
		var pos := pts[k] + nrm * r * _rng.randf_range(0.3, 0.9)
		var vel := nrm * r * _rng.randf_range(0.8, 2.2) + Vector2(_rng.randf_range(-1, 1), _rng.randf_range(-1, 1)) * r * 0.4
		var tint: Color = w.cfg.color if _rng.randf() < 0.75 else w.cfg.core
		_parts.append([pos, vel, 0.0, _rng.randf_range(0.45, 0.9), r * _rng.randf_range(1.8, 3.0),
			frames[_rng.randi() % frames.size()], tint, _rng.randf_range(-4.0, 4.0), _rng.randf() * TAU])
	w.shed = minf(w.shed, 1.0)


func _step_parts(dt: float) -> void:
	var k := 0
	while k < _parts.size():
		var p: Array = _parts[k]
		p[2] += dt
		if p[2] >= p[3]:
			_parts[k] = _parts[_parts.size() - 1]
			_parts.pop_back()
			continue
		p[0] += p[1] * dt
		p[1] *= 1.0 - minf(1.0, dt * 2.5)
		p[8] += p[7] * dt
		k += 1


# --- Drawing --------------------------------------------------------------------------------------------------------

func _draw_under() -> void:
	for w: Dictionary in _active:
		if w.amt < 0.02:
			continue
		if w.cfg.mods.has("body_aura"):
			_aura(w)
		if w.cfg.mods.has("glow_trail"):
			_glow_trail(w)
		if w.cfg.mods.has("flame_aura"):
			_flames(w)


## A soft ribbon of light, wider than the body, over its back 70%, fading to the tail.
func _glow_trail(w: Dictionary) -> void:
	var pts: PackedVector2Array = w.pts
	var n := pts.size()
	var from := int(n * 0.3)
	if n - from < 2:
		return
	var r: float = w.r
	var c: Color = w.cfg.color
	var verts := PackedVector2Array()
	var cols := PackedColorArray()
	var idx := PackedInt32Array()
	for k in range(from, n):
		var t := float(k - from) / float(n - 1 - from)
		var half := r * lerpf(2.8, 1.4, t)
		var a: float = w.amt * 0.9 * (1.0 - t) * (0.85 + 0.15 * sin(_time * 9.0 + k * 0.4))
		var nrm := _normal(pts, k)
		verts.append_array([pts[k] - nrm * half, pts[k], pts[k] + nrm * half])
		cols.append_array([Color(c, 0.0), Color(c, a), Color(c, 0.0)])
		if k > from:
			var b := (k - from) * 3
			idx.append_array([b - 3, b - 2, b, b, b - 2, b + 1, b - 2, b - 1, b + 1, b + 1, b - 1, b + 2])
	RenderingServer.canvas_item_add_triangle_array(under.get_canvas_item(), idx, verts, cols)


## An aura of light round the whole worm, head to tail: a soft halo wider than the body on both sides, a round glow
## round the head, and a slow pulse running down the body. Drawn under the worm, so only the part past the body edge
## shows. One triangle mesh per worm.
func _aura(w: Dictionary) -> void:
	var pts: PackedVector2Array = w.pts
	var n := pts.size()
	if n < 2:
		return
	var r: float = w.r
	var c: Color = w.cfg.color
	var ci := under.get_canvas_item()
	var verts := PackedVector2Array()
	var cols := PackedColorArray()
	var idx := PackedInt32Array()
	# Each cross-section: full light up to just past the body edge (1.15 r), fading to nothing at `half`.
	for k in n:
		var t := float(k) / float(n - 1)
		var half := r * lerpf(2.9, 2.0, t)
		var a: float = w.amt * 0.75 * (1.0 - 0.5 * t) * (0.75 + 0.25 * sin(_time * 5.0 - k * 0.3))
		var nrm := _normal(pts, k)
		verts.append_array([pts[k] - nrm * half, pts[k] - nrm * r * 1.15, pts[k], pts[k] + nrm * r * 1.15, pts[k] + nrm * half])
		cols.append_array([Color(c, 0.0), Color(c, a), Color(c, a), Color(c, a), Color(c, 0.0)])
		if k > 0:
			var b := k * 5
			for q in 4:
				idx.append_array([b - 5 + q, b - 4 + q, b + q, b + q, b - 4 + q, b + 1 + q])
	RenderingServer.canvas_item_add_triangle_array(ci, idx, verts, cols)
	# Round caps in front of the nose and behind the tail, with the same light profile as the ribbon, so the aura has
	# no seam at the head and no flat end at the tail. Half discs only, so they never add up with the ribbon.
	var pulse := 0.75 + 0.25 * sin(_time * 5.0)
	_aura_cap(ci, pts[0], (pts[0] - pts[1]).angle(), r, r * 2.9, w.amt * 0.75 * pulse, c)
	var a_tail: float = w.amt * 0.75 * 0.5 * (0.75 + 0.25 * sin(_time * 5.0 - (n - 1) * 0.3))
	_aura_cap(ci, pts[n - 1], (pts[n - 1] - pts[n - 2]).angle(), r, r * 2.0, a_tail, c)


## A half disc facing `fwd`: full light `a` out to 1.15 r, fading to nothing at `outer`.
func _aura_cap(ci: RID, at: Vector2, fwd: float, r: float, outer: float, a: float, c: Color) -> void:
	var verts := PackedVector2Array([at])
	var cols := PackedColorArray([Color(c, a)])
	var idx := PackedInt32Array()
	for q in 9:
		var d := Vector2.from_angle(fwd - PI * 0.5 + PI * q / 8.0)
		verts.append_array([at + d * r * 1.15, at + d * outer])
		cols.append_array([Color(c, a), Color(c, 0.0)])
		if q > 0:
			var b := 1 + q * 2
			idx.append_array([0, b - 2, b, b - 2, b - 1, b, b - 1, b + 1, b])
	RenderingServer.canvas_item_add_triangle_array(ci, idx, verts, cols)


## Flame tongues standing out from both sides of the body, flickering through the wisp frames.
func _flames(w: Dictionary) -> void:
	var frames: Array = _frames.get("wisp", [])
	if frames.is_empty():
		return
	var pts: PackedVector2Array = w.pts
	var r: float = w.r
	var step := maxi(1, pts.size() / 40)
	var k := 1
	while k < pts.size():
		var t := float(k) / pts.size()
		for side: float in [-1.0, 1.0]:
			var nrm := _normal(pts, k) * side
			var flick := 0.75 + 0.25 * sin(_time * 13.0 + k * 1.9 + side)
			var size := r * 1.7 * flick * (1.0 - 0.5 * t)
			var at := pts[k] + nrm * r * 0.75
			var f: Rect2 = frames[int(_time * 12.0 + k * 1.7 + (side + 1.0)) % frames.size()]
			under.draw_set_transform(at, nrm.angle() + PI * 0.5)
			under.draw_texture_rect_region(_atlas, Rect2(-size * 0.5, -size * 0.85, size, size), f, Color(w.cfg.color, w.amt * 0.9))
		k += step * 2
	under.draw_set_transform(Vector2.ZERO)


func _draw_over() -> void:
	for p: Array in _parts:
		var life: float = p[2] / p[3]
		var a := (1.0 - life) * minf(1.0, p[2] * 12.0)
		var s: float = p[4] * (1.0 - 0.4 * life)
		over.draw_set_transform(p[0], p[8])
		over.draw_texture_rect_region(_atlas, Rect2(-s * 0.5, -s * 0.5, s, s), p[5], Color(p[6], a))
	over.draw_set_transform(Vector2.ZERO)
	for w: Dictionary in _active:
		var r: float = w.r
		var c: Color = w.cfg.color
		if w.amt > 0.02 and w.cfg.mods.has("arc_bolts"):
			for line: PackedVector2Array in w.bolts:
				var fl: float = _rng.randf_range(0.6, 1.0) * w.amt
				over.draw_polyline(line, Color(c, 0.25 * fl), r * 0.55)
				over.draw_polyline(line, Color(c, 0.6 * fl), r * 0.22)
				over.draw_polyline(line, Color(w.cfg.core, fl), r * 0.07)
		if w.amt > 0.02 and w.cfg.mods.has("orbit_motes"):
			var frames: Array = _frames.get(w.cfg.sprite, [])
			if not frames.is_empty():
				for m in 3:
					var ang := _time * 2.6 + m * TAU / 3.0
					var at: Vector2 = w.pts[0] + Vector2(cos(ang), sin(ang) * 0.85) * r * 2.0
					var s := r * (0.8 + 0.2 * sin(_time * 7.0 + m))
					over.draw_texture_rect_region(_atlas, Rect2(at - Vector2(s, s) * 0.5, Vector2(s, s)), frames[m % frames.size()], Color(c, w.amt))
		if w.burst >= 0.0:
			var frames: Array = _frames.get("burst", [])
			if not frames.is_empty():
				var t: float = w.burst / 0.45
				var f: Rect2 = frames[mini(int(t * frames.size()), frames.size() - 1)]
				var s := r * lerpf(4.0, 8.0, t)
				over.draw_texture_rect_region(_atlas, Rect2(w.pts[0] - Vector2(s, s) * 0.5, Vector2(s, s)), f, Color(c, 1.0 - t * 0.6))
				over.draw_texture_rect_region(_atlas, Rect2(w.pts[0] - Vector2(s, s) * 0.3, Vector2(s, s) * 0.6), f, Color(w.cfg.core, 0.7 * (1.0 - t)))
