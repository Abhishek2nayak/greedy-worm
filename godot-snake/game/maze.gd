class_name Maze
extends RefCounted
## Deadly walls inside the arena (maze maps). The layout lives here as data and goes to the sim with
## WormSim.set_walls before start: capsules, 5 floats each (ax, ay, bx, by, radius), in world units. The sim kills a
## worm whose nose touches one (like the arena edge), steers bots, creatures and walking food round them and keeps
## food, coins and spawns out of them; WallPainter draws them. Same layout every round, so players learn the map.
##
## Layout: a central keep (a ring with four gates), two more broken rings further out, short spokes between the
## rings, and walls, L-corners and pillars scattered between them from a hash of a world grid.

const R := 70.0 ## wall half thickness (a starting worm is 34 wide)
const PILLAR_R := 140.0
const CELL := 2600.0
const CHANCE := 0.5
## Rings: [radius, gates, gate width in radians, turn].
const RINGS := [[2300.0, 4, 0.55, 0.39], [6200.0, 6, 0.42, 0.0], [10600.0, 8, 0.3, 0.2]]

## Maps with walls: floor key -> layout name.
const MAPS := {"MAZE": "hedge"}

static var _cache := {}


static func has_walls(floor_key: String) -> bool:
	return MAPS.has(floor_key)


static func walls(floor_key: String) -> PackedFloat32Array:
	if not MAPS.has(floor_key):
		return PackedFloat32Array()
	if not _cache.has(floor_key):
		_cache[floor_key] = _build()
	return _cache[floor_key]


static func _build() -> PackedFloat32Array:
	var out := PackedFloat32Array()
	var c := Vector2(Tune.CENTER, Tune.CENTER)
	for ring: Array in RINGS:
		var rr: float = ring[0]
		var gates: int = ring[1]
		var gate: float = ring[2]
		var turn: float = ring[3]
		var arc := TAU / gates
		for g in gates:
			var a0 := turn + g * arc + gate * 0.5
			var a1 := turn + (g + 1) * arc - gate * 0.5
			var steps := maxi(2, int((a1 - a0) * rr / 700.0))
			for k in steps:
				var p := c + Vector2.from_angle(lerpf(a0, a1, float(k) / steps)) * rr
				var q := c + Vector2.from_angle(lerpf(a0, a1, float(k + 1) / steps)) * rr
				_add(out, p, q, R)
	# Spokes: short radial walls between the rings, at the middle of each wall stretch of the inner ring.
	for i in RINGS.size() - 1:
		var inner: Array = RINGS[i]
		var outer: Array = RINGS[i + 1]
		var arc := TAU / int(inner[1])
		for g in int(inner[1]):
			var a: float = inner[3] + (g + 0.5) * arc
			var r0: float = inner[0] + 900.0
			var r1: float = minf(outer[0] - 900.0, r0 + 1500.0)
			_add(out, c + Vector2.from_angle(a) * r0, c + Vector2.from_angle(a) * r1, R)
	# Scattered walls, L-corners and pillars, kept clear of the rings and the arena edge.
	var n := int(Tune.ARENA_SIZE / CELL) + 1
	for row in n:
		for col in n:
			if PropPainter._h(col, row, 11) > CHANCE:
				continue
			var p := Vector2((col + 0.2 + 0.6 * PropPainter._h(col, row, 12)) * CELL, (row + 0.2 + 0.6 * PropPainter._h(col, row, 13)) * CELL)
			var d := p.distance_to(c)
			if d > Tune.ARENA_RADIUS - 1600.0 or d < RINGS[0][0] + 900.0:
				continue
			var near_ring := false
			for ring: Array in RINGS:
				if absf(d - float(ring[0])) < 1000.0:
					near_ring = true
			if near_ring:
				continue
			var ang := PropPainter._h(col, row, 14) * TAU
			var kind := PropPainter._h(col, row, 15)
			var length := 700.0 + 900.0 * PropPainter._h(col, row, 16)
			var dir := Vector2.from_angle(ang)
			if kind < 0.45:
				_add(out, p - dir * length * 0.5, p + dir * length * 0.5, R)
			elif kind < 0.8:
				var side := dir.orthogonal() * (1.0 if PropPainter._h(col, row, 17) < 0.5 else -1.0)
				_add(out, p, p + dir * length, R)
				_add(out, p, p + side * length * 0.7, R)
			else:
				_add(out, p, p, PILLAR_R)
	return out


static func _add(out: PackedFloat32Array, a: Vector2, b: Vector2, r: float) -> void:
	out.append_array([a.x, a.y, b.x, b.y, r])
