package com.greedyworm.snakebattle.sim

import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

object Tune {
    const val STEP = 1f / 60f

    const val ARENA_RADIUS = 15_000f
    const val CENTER = ARENA_RADIUS
    const val ARENA_SIZE = ARENA_RADIUS * 2f

    const val BASE_RADIUS = 17f
    const val MAX_GIRTH = 8f
    const val MIN_SEGMENTS = 8
    const val MAX_SEGMENTS = 320
    const val TRAIL_CAPACITY = 2048

    const val CRUISE_SPEED = 215f
    const val SPRINT_SPEED = 470f
    const val SPRINT_MIN_MASS = 30f
    const val TURN_BASE = 5.4f
    const val HIT_FACTOR = 0.9f
    const val SNOUT = 0.3f
    const val EAT_REACH = 2.5f
    const val BOT_EAT_REACH = 1.6f

    const val SPAWN_GUARD = 2.5f
    const val DROP_SHARE = 0.7f
    const val DROP_LIFE_MIN = 30f
    const val DROP_LIFE_SPREAD = 15f
    const val PELLET_GROW_IN = 0.5f
    const val PELLET_EDIBLE_AFTER = 0.35f

    const val FOOD_TARGET = 32_200
    const val COIN_TARGET = 400
    const val FLASK_TARGET = 290
    const val TREAT_TARGET = 200
    const val CLUSTER_MIN = 2
    const val CLUSTER_SPREAD = 3
    const val CLUSTER_RADIUS = 150f
    const val CLUSTER_CLEARANCE = 700f
    const val CLUSTERS_PER_STEP = 16

    const val BOTS_LOW = 150
    const val BOTS_HIGH = 170
    const val BOT_RESPAWN_MIN = 2f
    const val BOT_RESPAWN_SPREAD = 4f
    const val CROWD_REROLL = 30f
    const val CHASERS_MAX = 2
    const val CHASE_GRACE = 20f
    const val PLAYER_ROOM = 900f
    const val SPAWN_OUT_OF_SIGHT = 1800f
    const val FOOD_OUT_OF_SIGHT = 750f

    const val BOX_EVERY = 5
    const val BOT_DROP_SEEK = 800f
    const val BOT_LOOT_SEEK = 400f
    const val BOT_FOOD_SEEK = 6f
    const val GLUTTON_SEEK = 1.5f
    const val PERK_SEEK = 2f
    const val BOT_RECHECK = 0.5f
    const val BOT_WANDER_SPAN = 0.9f
    const val BOT_WANDER_ARRIVE = 60f
    const val BOT_WANDER_REST = 60f
    const val BOT_WANDER_REST_SPREAD = 30f
    const val BOT_PUSH = 70f
    const val BOT_BLIND_PAD = 0.5f
    const val BOT_RIM_MARGIN = 150f
    const val BOT_RIM_PUSH = 30f
    const val BOT_FOCUS_RANGE = 1500f
    const val BOT_CADENCE = 4
    const val BOT_ALWAYS_ALERT = 5
    const val BOT_SPRINT_MASS = 300f
    const val BOT_SPRINT_NEAR_MASS = 2000f
    const val BOT_SPRINT_CUT = 0.3f
    // Sharp bots: about three in ten check its path every step through the live body grid and swerves early.
    const val SHARP_SHARE = 0.3f
    const val SHARP_LOOKAHEAD = 0.45f
    const val SHARP_PUSH = 120f
    const val SHARP_SEEK = 1.5f
    const val SHARP_CUT_MASS = 150f
    const val HUNT_CLOSE = 500f
    const val HUNT_LEAD = 150f
    const val HUNT_LEAD_SCALE = 0.3f
    const val HUNT_LEAD_MAX = 600f
    const val HUNT_RECRUIT_EVERY = 1f
    const val CORPSE_CALL = 1000f
    const val CORPSE_CALLED = 3
    const val REVENGE_RANGE = 1500f
    const val REVENGE_SECONDS = 10f
    const val REVENGE_EXTRA = 1

    const val MEGA_FLASK_EVERY = 120f
    const val MEGA_FLASK_NEAR = 1200f
    const val MEGA_FLASK_FAR = 2500f

    const val REVIVE_COST = 300
    const val REVIVE_KEEP = 0.4f
    const val RANK_REFRESH = 0.5f

    const val MAGNET_PULL_RANGE = 6f
    const val MAGNET_PULL_SPEED = 420f
    const val MAGNET_REACH = 1.8f
    const val TURBO_FACTOR = 1.35f
    const val AGILITY_FACTOR = 1.6f

    // Width starts thin and grows slowly, then keeps growing as the score climbs instead of levelling off:
    // about 1.3x at 100, 2.3x at 1,000, 3.5x at 3,000, 6x at 10,000 and the 8x cap near 20,000.
    fun girth(mass: Float): Float = minOf(MAX_GIRTH, 1f + 0.022f * mass.coerceAtLeast(0f).pow(0.59f))

    // The width curve before worms got fatter. Kept so a worm's length along the ground stays what it was: segment
    // spacing grows with the radius, so the segment count shrinks by the same ratio.
    fun slimGirth(mass: Float): Float = minOf(6.5f, 1f + 0.85f * ln(1f + mass / 300f))

    // The body's length in segments, kept fractional so the tail slides out smoothly instead of popping a whole
    // segment the moment a pellet lands.
    fun segmentsForF(mass: Float): Float =
        (MIN_SEGMENTS + sqrt(mass) * 1.45f * slimGirth(mass) / girth(mass))
            .coerceIn(MIN_SEGMENTS.toFloat(), MAX_SEGMENTS.toFloat())

    fun segmentsFor(mass: Float): Int = segmentsForF(mass).toInt().coerceIn(MIN_SEGMENTS, MAX_SEGMENTS)

    // How fast the tail may catch up with the length the mass asks for: at most this many segments per segment the
    // head travels, so after a big meal the new tail grows out behind the worm as it moves (Little Big Snake feel).
    const val TAIL_GROW = 0.55f
    // A floor on that rate, in segments per second, so a worm that is barely moving still settles.
    const val TAIL_GROW_MIN = 1.5f

    fun spacing(radius: Float): Float = radius * 0.6f

    // Turning is keyed to mass through the old width curve, so every worm turns exactly as it did before worms got
    // fatter, whatever the width curve is.
    fun turnRate(mass: Float): Float = TURN_BASE / (0.7f + 0.3f * slimGirth(mass))

    fun sprintBurn(mass: Float): Float = 3f + mass * 0.006f
}
