package com.greedyworm.snakebattle.sim

import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// How a round is won. CLASSIC never ends while you survive; TIME_RUSH ends when the clock runs out and ranks everyone
// by length; ZONE_ROYALE closes a safe circle in stages until one worm is left.
enum class Mode(val seconds: Float, val bots: Int) {
    CLASSIC(0f, 0),
    TIME_RUSH(180f, 0),
    ZONE_ROYALE(0f, 90);

    companion object {
        fun of(ordinal: Int): Mode = values().getOrElse(ordinal) { CLASSIC }
    }
}

// The safe circle in Zone Royale. Each stage it holds still for a while, showing where it will close to next, then
// shrinks onto that smaller circle, which always lies inside the current one. Worms outside lose length until they die.
class Zone(private val rng: Random) {

    var x = Tune.CENTER
        private set
    var y = Tune.CENTER
        private set
    var r = Tune.ARENA_RADIUS
        private set

    // Where it closes to next.
    var nextX = Tune.CENTER
        private set
    var nextY = Tune.CENTER
        private set
    var nextR = Tune.ARENA_RADIUS
        private set

    var shrinking = false
        private set
    var phaseLeft = 0f
        private set
    var stage = 0
        private set

    private var fromX = 0f
    private var fromY = 0f
    private var fromR = 0f

    val closed: Boolean get() = stage >= RADII.size - 1

    fun reset() {
        x = Tune.CENTER
        y = Tune.CENTER
        r = RADII[0]
        stage = 0
        shrinking = false
        phaseLeft = HOLD[0]
        planNext()
    }

    // Moves the zone on by dt. True on the step it starts to shrink.
    fun step(dt: Float): Boolean {
        if (closed) return false
        phaseLeft -= dt
        if (shrinking) {
            val t = (1f - phaseLeft / SHRINK[stage]).coerceIn(0f, 1f)
            x = fromX + (nextX - fromX) * t
            y = fromY + (nextY - fromY) * t
            r = fromR + (nextR - fromR) * t
            if (phaseLeft <= 0f) {
                x = nextX
                y = nextY
                r = nextR
                stage++
                shrinking = false
                if (!closed) {
                    phaseLeft = HOLD[stage]
                    planNext()
                }
            }
            return false
        }
        if (phaseLeft > 0f) return false
        shrinking = true
        fromX = x
        fromY = y
        fromR = r
        phaseLeft = SHRINK[stage]
        return true
    }

    // How far outside the safe circle a point is; zero or less is safe.
    fun outside(px: Float, py: Float): Float {
        val dx = px - x
        val dy = py - y
        return sqrt(dx * dx + dy * dy) - r
    }

    private fun planNext() {
        nextR = RADII[stage + 1]
        val room = (r - nextR) * 0.75f
        val a = rng.nextFloat() * Mathx.TAU
        val d = sqrt(rng.nextFloat()) * room
        nextX = x + cos(a) * d
        nextY = y + sin(a) * d
    }

    companion object {
        val RADII = floatArrayOf(Tune.ARENA_RADIUS, 9500f, 6000f, 3600f, 2000f, 1000f, 450f, 0f)
        val HOLD = floatArrayOf(25f, 20f, 18f, 15f, 14f, 12f, 10f)
        val SHRINK = floatArrayOf(25f, 22f, 20f, 18f, 15f, 14f, 18f)

        // Length lost each second outside the zone: a fixed part so small worms go fast, and a share so big ones
        // can't just sit it out.
        const val DRAIN_BASE = 8f
        const val DRAIN_SHARE = 0.09f
        const val DEAD_BELOW = 8f
    }
}
