class_name Perk
extends RefCounted
## Port of sim/Perk.kt. Perks are ints (the Kotlin ordinal).

enum { MAGNET, FEAST5, TURBO, EAGLE_EYE, RADAR, AGILITY, FEAST10, SHIELD }
const COUNT := 8
const TITLE := ["Magnet", "x5 Feast", "Turbo", "Eagle Eye", "Radar", "Agility", "x10 Feast", "Shield"]
const SECONDS := [12.0, 8.0, 6.0, 15.0, 20.0, 9.0, 6.0, 6.0]
const TINT := [Color8(0xE8, 0x46, 0x3C), Color8(0xF2, 0xB6, 0x30), Color8(0x4C, 0xC3, 0xF0), Color8(0x7C, 0xD1, 0x4A),
	Color8(0xB2, 0x77, 0xE8), Color8(0xFF, 0x8A, 0x3D), Color8(0xE0, 0x40, 0xFB), Color8(0x4F, 0xE3, 0xFF)]
const ROLL := [6, 5, 6, 3, 2, 3, 0, 4]
const ROLL_TOTAL := 29
## Bottle art (Art.flask) and HUD badge art (Art.badge).
const FLASK_ART := ["bottle_magnet", "bottle_multiply", "bottle_speedup", "bottle_zoom", "bottle_radar", "bottle_turn", "bottle_multiply10", "bottle_shield"]
const BADGE_ART := ["icon_magnet", "icon_x5", "icon_speed", "icon_zoom", "icon_radar", "icon_turn", "bottle_multiply10", "icon_shield"]


static func feast_factor(p: int) -> float:
	return 5.0 if p == FEAST5 else 10.0 if p == FEAST10 else 1.0


static func random(rng: RandomNumberGenerator) -> int:
	var pick := rng.randi() % ROLL_TOTAL
	for p in COUNT:
		if pick < ROLL[p]:
			return p
		pick -= ROLL[p]
	return MAGNET
