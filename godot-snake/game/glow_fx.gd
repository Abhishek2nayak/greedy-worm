class_name GlowFx
extends RefCounted
## The living glow round a glowing skin: soft blobs in the skin's colours along the body, each swelling and drifting on
## its own beat, plus sparks drifting off. Drawn on a canvas item with additive blending. Port of paint/GlowFx.kt.

const AURA_GAP := 1.1
const MAX_BLOBS := 70
const AURA_ALPHA := 0.55
const MAX_SPARKS := 14
const SPARK_LIFE := 1.3


static func aura(c: CanvasItem, palette: PackedColorArray, n: int, xs: PackedFloat32Array, ys: PackedFloat32Array,
		rs: PackedFloat32Array, idx: PackedInt32Array, time: float, seed: int, sprint: float, quality := 1) -> void:
	if n < 2 or palette.is_empty():
		return
	var total := idx[n - 1] + 1
	var max_blobs := 20 if quality == 3 else 35 if quality == 2 else MAX_BLOBS
	var gap := maxf(AURA_GAP / Tune.spacing(1.0), total / float(max_blobs))
	var boost := 1.0 + sprint * 0.9
	var j := int(idx[n - 1] / gap)
	var tex := Art.blob()
	for k in range(n - 1, 0, -1):
		var a := idx[k]
		var b := idx[k - 1]
		var span := float(a - b)
		if span <= 0.0:
			continue
		var dx := xs[k - 1] - xs[k]
		var dy := ys[k - 1] - ys[k]
		var l := maxf(sqrt(dx * dx + dy * dy), 1e-3)
		var nx := -dy / l
		var ny := dx / l
		while j >= 0 and j * gap >= b:
			var seg := j * gap
			var t := (a - seg) / span
			var r := rs[k] + (rs[k - 1] - rs[k]) * t
			var h := Tune.ihash(j * 31 + seed)
			var u := (h & 1023) / 1023.0
			var wave := sin(seg * 0.22 - time * 4.2)
			var flicker := 0.6 + 0.4 * sin(time * (2.1 + u * 2.4) + u * 40.0)
			var size := r * (2.7 + 0.7 * wave + 0.8 * u) * (1.0 + sprint * 0.15)
			var drift := r * 0.5 * sin(time * (1.1 + u) + u * 25.0)
			var tailward := 1.0 - 0.45 * (seg / total)
			var alpha := AURA_ALPHA * flicker * (0.75 + 0.25 * wave) * tailward * boost
			_stamp(c, tex, palette[h % palette.size()], xs[k] + dx * t + nx * drift, ys[k] + dy * t + ny * drift, size, alpha)
			j -= 1
	var hr := rs[0]
	var pulse := 0.5 + 0.5 * sin(time * 3.1 + seed)
	_stamp(c, tex, palette[0], xs[0], ys[0], hr * (3.2 + 0.5 * pulse) * (1.0 + sprint * 0.2), (0.45 + 0.25 * pulse) * boost)


static func sparks(c: CanvasItem, palette: PackedColorArray, n: int, xs: PackedFloat32Array, ys: PackedFloat32Array,
		rs: PackedFloat32Array, idx: PackedInt32Array, time: float, seed: int, sprint: float, quality := 1) -> void:
	if n < 2 or palette.is_empty():
		return
	var total := idx[n - 1] + 1
	var max_sparks := 4 if quality >= 3 else 8 if quality == 2 else MAX_SPARKS
	var extra := 2.0 if quality >= 3 else 4.0 if quality >= 2 else 6.0
	var count := mini(max_sparks, 4 + total / 12) + int(sprint * extra)
	var tex := Art.blob()
	for i in count:
		var hi := Tune.ihash(i * 977 + seed)
		var life := SPARK_LIFE * (0.7 + (hi & 255) / 255.0 * 0.6)
		var clk := time / life + (hi & 1023) / 1023.0
		var cycle := int(floor(clk))
		var p := clk - cycle
		var h := Tune.ihash(hi + cycle * 7919)
		var seg := float(h % total)
		var k := n - 1
		while k > 0 and idx[k - 1] > seg:
			k -= 1
		if k == 0:
			k = 1
		var a := idx[k]
		var b := idx[k - 1]
		var t := 0.0 if a == b else (a - seg) / (a - b)
		var x := xs[k] + (xs[k - 1] - xs[k]) * t
		var y := ys[k] + (ys[k - 1] - ys[k]) * t
		var r := rs[k]
		var ang := ((h >> 8) & 1023) / 1023.0 * TAU
		var out := r * (1.0 + 2.2 * p)
		var fade := (1.0 - p) * (1.0 - p) * minf(1.0, p * 8.0)
		var size := r * (0.75 + 0.45 * ((h >> 4) & 15) / 15.0) * (1.0 - 0.4 * p)
		_stamp(c, tex, palette[(h >> 3) % palette.size()], x + cos(ang) * out, y + sin(ang) * out, size, 0.9 * fade)
		_stamp(c, tex, Color.WHITE, x + cos(ang) * out, y + sin(ang) * out, size * 0.35, 0.5 * fade)


static func _stamp(c: CanvasItem, tex: Texture2D, color: Color, x: float, y: float, radius: float, alpha: float) -> void:
	if alpha <= 0.01 or radius < 0.5:
		return
	c.draw_texture_rect(tex, Rect2(x - radius, y - radius, radius * 2.0, radius * 2.0), false,
		Color(color.r, color.g, color.b, minf(alpha, 1.0)))
