class_name Aura
extends RefCounted
## Glow FX worn over any skin. Port of sim/Aura.kt.

enum { NONE, EMBER, FROST, TOXIC, NEON, GOLD, VOID, RAINBOW }
const COUNT := 8
const KEY := ["NONE", "EMBER", "FROST", "TOXIC", "NEON", "GOLD", "VOID", "RAINBOW"]
const TITLE := ["No Glow", "Ember", "Frost", "Toxic", "Neon", "Royal Gold", "Galaxy", "Rainbow"]
const PRICE := [0, 0, 1200, 1200, 1800, 2200, 2500, 3500]
const SPARKS := [false, true, true, true, true, true, true, true]
const PALETTE := [
	[],
	[0xFFFF5A1F, 0xFFFFB13D, 0xFFE0281E],
	[0xFF7FE8FF, 0xFFFFFFFF, 0xFF3D9BFF],
	[0xFF8CFF3D, 0xFF3DFF8C, 0xFFE6FF5A],
	[0xFFFF3DD8, 0xFF3DE8FF],
	[0xFFFFD43B, 0xFFFFF2B0, 0xFFFF9D1F],
	[0xFFB04DFF, 0xFFFF4FD8, 0xFF5B5BFF, 0xFFFFFFFF],
	[0xFFFF4D4D, 0xFFFF9F1F, 0xFFFFE14D, 0xFF5AE65A, 0xFF3DB8FF, 0xFF8C5BFF],
]


static func palette(a: int) -> PackedColorArray:
	var out := PackedColorArray()
	for v in PALETTE[a]:
		out.append(Look.c(v))
	return out


static func by_name(n: String) -> int:
	var i := KEY.find(n.to_upper())
	return maxi(i, 0)
