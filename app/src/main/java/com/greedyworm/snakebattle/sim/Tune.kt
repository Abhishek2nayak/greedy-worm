package com.greedyworm.snakebattle.sim

import kotlin.math.ln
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

    const val FOOD_TARGET = 33_000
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
    // Sharp bots: about one in five checks its path every step through the live body grid and swerves early.
    const val SHARP_SHARE = 0.2f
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

    // Width grows visibly with mass (roughly 3x by 1,000 and 5.5x by 10,000), Wormzilla style.
    fun girth(mass: Float): Float = minOf(MAX_GIRTH, 1f + 1.25f * ln(1f + mass / 250f))

    // The width curve before worms got fatter. Kept so a worm's length along the ground stays what it was: segment
    // spacing grows with the radius, so the segment count shrinks by the same ratio.
    fun slimGirth(mass: Float): Float = minOf(6.5f, 1f + 0.85f * ln(1f + mass / 300f))

    fun segmentsFor(mass: Float): Int =
        (MIN_SEGMENTS + (sqrt(mass) * 1.45f * slimGirth(mass) / girth(mass)).toInt()).coerceIn(MIN_SEGMENTS, MAX_SEGMENTS)

    fun spacing(radius: Float): Float = radius * 0.6f

    // Tuned against the wider girth curve so a worm of a given mass turns about as it did before.
    fun turnRate(girth: Float): Float = TURN_BASE / (0.76f + 0.22f * girth)

    fun sprintBurn(mass: Float): Float = 3f + mass * 0.006f
}
