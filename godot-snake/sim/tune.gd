class_name Tune
extends RefCounted
## Game constants and curves. Line-for-line port of sim/Tune.kt; world coordinates match Kotlin
## (the arena is a circle of ARENA_RADIUS centred on (CENTER, CENTER)).

const STEP := 1.0 / 60.0

const ARENA_RADIUS := 15000.0
const CENTER := ARENA_RADIUS
const ARENA_SIZE := ARENA_RADIUS * 2.0

const BASE_RADIUS := 17.0
const MAX_GIRTH := 8.0
const MIN_SEGMENTS := 8
const MAX_SEGMENTS := 320
const TRAIL_CAPACITY := 2048

const CRUISE_SPEED := 215.0
const SPRINT_SPEED := 470.0
const SPRINT_MIN_MASS := 30.0
const TURN_BASE := 5.4
const HIT_FACTOR := 0.9
const SNOUT := 0.3
const EAT_REACH := 2.5
const BOT_EAT_REACH := 1.6

const SPAWN_GUARD := 2.5
const DROP_SHARE := 0.7
const DROP_LIFE_MIN := 30.0
const DROP_LIFE_SPREAD := 15.0
const PELLET_GROW_IN := 0.5
const PELLET_EDIBLE_AFTER := 0.35

const FOOD_TARGET := 32200
const COIN_TARGET := 400
const FLASK_TARGET := 290
const TREAT_TARGET := 200
const CLUSTER_MIN := 2
const CLUSTER_SPREAD := 3
const CLUSTER_RADIUS := 150.0
const CLUSTER_CLEARANCE := 700.0
const CLUSTERS_PER_STEP := 16

const BOTS_LOW := 150
const BOTS_HIGH := 170
const BOT_RESPAWN_MIN := 2.0
const BOT_RESPAWN_SPREAD := 4.0
const CROWD_REROLL := 30.0
const CHASERS_MAX := 2
const CHASE_GRACE := 20.0
const PLAYER_ROOM := 900.0
const SPAWN_OUT_OF_SIGHT := 1800.0
const FOOD_OUT_OF_SIGHT := 750.0

const BOX_EVERY := 5
const BOT_DROP_SEEK := 800.0
const BOT_LOOT_SEEK := 400.0
const BOT_FOOD_SEEK := 6.0
const GLUTTON_SEEK := 1.5
const PERK_SEEK := 2.0
const BOT_RECHECK := 0.5
const BOT_WANDER_SPAN := 0.9
const BOT_WANDER_ARRIVE := 60.0
const BOT_WANDER_REST := 60.0
const BOT_WANDER_REST_SPREAD := 30.0
const BOT_PUSH := 70.0
const BOT_BLIND_PAD := 0.5
const BOT_RIM_MARGIN := 150.0
const BOT_RIM_PUSH := 30.0
const BOT_FOCUS_RANGE := 1500.0
const BOT_CADENCE := 4
const BOT_ALWAYS_ALERT := 5
const BOT_SPRINT_MASS := 300.0
const BOT_SPRINT_NEAR_MASS := 2000.0
const BOT_SPRINT_CUT := 0.3
const SHARP_SHARE := 0.3
const SHARP_LOOKAHEAD := 0.45
const SHARP_PUSH := 120.0
const SHARP_SEEK := 1.5
const SHARP_CUT_MASS := 150.0
const HUNT_CLOSE := 500.0
const HUNT_LEAD := 150.0
const HUNT_LEAD_SCALE := 0.3
const HUNT_LEAD_MAX := 600.0
const HUNT_RECRUIT_EVERY := 1.0
const CORPSE_CALL := 1000.0
const CORPSE_CALLED := 3
const REVENGE_RANGE := 1500.0
const REVENGE_SECONDS := 10.0
const REVENGE_EXTRA := 1

const MEGA_FLASK_EVERY := 120.0
const MEGA_FLASK_NEAR := 1200.0
const MEGA_FLASK_FAR := 2500.0

const REVIVE_COST := 300
const REVIVE_KEEP := 0.4
const RANK_REFRESH := 0.5

const MAGNET_PULL_RANGE := 6.0
const MAGNET_PULL_SPEED := 420.0
const MAGNET_REACH := 1.8
const TURBO_FACTOR := 1.35
const AGILITY_FACTOR := 1.6

const TAIL_GROW := 0.55
const TAIL_GROW_MIN := 1.5


static func girth(mass: float) -> float:
	return minf(MAX_GIRTH, 1.0 + 0.022 * pow(maxf(mass, 0.0), 0.59))


static func slim_girth(mass: float) -> float:
	return minf(6.5, 1.0 + 0.85 * log(1.0 + mass / 300.0))


static func segments_for_f(mass: float) -> float:
	return clampf(MIN_SEGMENTS + sqrt(maxf(mass, 0.0)) * 1.45 * slim_girth(mass) / girth(mass), MIN_SEGMENTS, MAX_SEGMENTS)


static func segments_for(mass: float) -> int:
	return clampi(int(segments_for_f(mass)), MIN_SEGMENTS, MAX_SEGMENTS)


static func spacing(radius: float) -> float:
	return radius * 0.6


static func turn_rate(mass: float) -> float:
	return TURN_BASE / (0.7 + 0.3 * slim_girth(mass))


static func sprint_burn(mass: float) -> float:
	return 3.0 + mass * 0.006


# --- Mathx -------------------------------------------------------------------

static func wrap_angle(a: float) -> float:
	var r := fmod(a, TAU)
	if r > PI:
		r -= TAU
	elif r <= -PI:
		r += TAU
	return r


static func turn_toward(from: float, to: float, max_step: float) -> float:
	var d := wrap_angle(to - from)
	if d > max_step:
		return wrap_angle(from + max_step)
	if d < -max_step:
		return wrap_angle(from - max_step)
	return wrap_angle(to)


static func d2(ax: float, ay: float, bx: float, by: float) -> float:
	var dx := ax - bx
	var dy := ay - by
	return dx * dx + dy * dy


static func dist(ax: float, ay: float, bx: float, by: float) -> float:
	return sqrt(d2(ax, ay, bx, by))


static func approach(current: float, target: float, step: float) -> float:
	return minf(target, current + step) if current < target else maxf(target, current - step)


static func ease(current: float, target: float, rate: float, dt: float) -> float:
	return current + (target - current) * minf(rate * dt, 1.0)


## Integer hash shared by the painters (SnakeArt.hash / GlowFx.hash).
static func ihash(i: int) -> int:
	var h := (i * 0x45d9f3b) & 0xFFFFFFFF
	h = ((h ^ (h >> 16)) * 0x45d9f3b) & 0xFFFFFFFF
	h = h ^ (h >> 16)
	return h & 0x7fffffff
