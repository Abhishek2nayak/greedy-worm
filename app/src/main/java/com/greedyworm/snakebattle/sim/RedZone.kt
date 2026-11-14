package com.greedyworm.snakebattle.sim

import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// A Classic-round event: every minute or so a red circle appears near the player. It warns for a few seconds, then
// arms and counts down; any worm whose head is still inside when it goes off is lost. Extra food is dropped inside
// when it arms, so the greedy are tempted to stay a little too long.
class RedZone(private val rng: Random) {

    enum class Phase { IDLE, WARN, ARMED }

    var phase = Phase.IDLE
        private set
    var x = 0f
        private set
    var y = 0f
        private set
    var r = 0f
        private set
    // Seconds left in the current phase, or until the next zone while idle.
    var left = 0f
        private set

    val showing: Boolean get() = phase != Phase.IDLE

    fun reset() {
        phase = Phase.IDLE
        left = FIRST_AFTER
    }

    fun inside(px: Float, py: Float): Boolean = phase != Phase.IDLE && insideAt(px, py)

    // Inside the current (or just-fired) circle, whatever the phase.
    fun insideAt(px: Float, py: Float): Boolean {
        val dx = px - x
        val dy = py - y
        return dx * dx + dy * dy < r * r
    }

    // Test builds: brings the next change closer.
    fun skip(seconds: Float) {
        left = maxOf(0.05f, left - seconds)
    }

    enum class Event { NONE, WARNED, ARMED, BLAST }

    // Advances the zone; [px], [py] is the player's head, which the next zone is placed near.
    fun step(dt: Float, px: Float, py: Float, playerRadius: Float, playerAlive: Boolean): Event {
        left -= dt
        if (left > 0f) return Event.NONE
        return when (phase) {
            Phase.IDLE -> {
                if (!playerAlive) {
                    left = 5f
                    return Event.NONE
                }
                place(px, py, playerRadius)
                phase = Phase.WARN
                left = WARN_SECONDS
                Event.WARNED
            }
            Phase.WARN -> {
                phase = Phase.ARMED
                left = ARMED_SECONDS
                Event.ARMED
            }
            Phase.ARMED -> {
                phase = Phase.IDLE
                left = EVERY_MIN + rng.nextFloat() * EVERY_SPREAD
                Event.BLAST
            }
        }
    }

    // Close enough to the player to matter, but never centred on them: the circle's middle sits a fair way off, so
    // the escape is always a few seconds of steering, never a sprint across its whole width.
    private fun place(px: Float, py: Float, playerRadius: Float) {
        // Sized to the player, so a small worm still sees the edge on screen and a big one still has to work to get out.
        r = R_MIN + rng.nextFloat() * (R_MAX - R_MIN) + playerRadius * R_PER_RADIUS
        val a = rng.nextFloat() * Mathx.TAU
        val d = r * (0.45f + rng.nextFloat() * 0.6f)
        var cx = px + cos(a) * d
        var cy = py + sin(a) * d
        val lim = Tune.ARENA_RADIUS - r - 200f
        val dx = cx - Tune.CENTER
        val dy = cy - Tune.CENTER
        val dist = sqrt(dx * dx + dy * dy)
        if (dist > lim && dist > 1f) {
            cx = Tune.CENTER + dx / dist * lim
            cy = Tune.CENTER + dy / dist * lim
        }
        x = cx
        y = cy
    }

    companion object {
        const val FIRST_AFTER = 35f
        const val EVERY_MIN = 60f
        const val EVERY_SPREAD = 30f
        const val WARN_SECONDS = 3f
        const val ARMED_SECONDS = 7f
        const val R_MIN = 450f
        const val R_MAX = 650f
        const val R_PER_RADIUS = 8f
        const val BAIT_PIECES = 40
        const val BAIT_WORTH = 5f
    }
}
