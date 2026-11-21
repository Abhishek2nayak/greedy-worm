package com.greedyworm.snakebattle.sim

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class Snake(val id: Int, var name: String, var look: Look, val isPlayer: Boolean) {

    var alive = false
        private set

    var hx = 0f
        private set
    var hy = 0f
        private set
    var heading = 0f
        private set
    var aim = 0f
    var wantsSprint = false

    var mass = 0f
    var girth = 1f
        private set
    val radius: Float get() = Tune.BASE_RADIUS * girth

    val bx = FloatArray(Tune.MAX_SEGMENTS)
    val by = FloatArray(Tune.MAX_SEGMENTS)
    var length = 0
        private set

    // The body's length in segments, fractional: the last point sits [tailT] of a gap past the one before it, so the
    // tail slides out of the worm instead of jumping a whole segment each time it grows.
    private var lengthF = 0f
    var tailT = 1f
        private set

    // Whole-body box padded by the radius, refreshed only every few steps so it lags the body. Bots decide whom
    // to steer clear of from it.
    var boxMinX = 0f
        private set
    var boxMaxX = 0f
        private set
    var boxMinY = 0f
        private set
    var boxMaxY = 0f
        private set
    private var boxTick = 0

    private val tx = FloatArray(Tune.TRAIL_CAPACITY)
    private val ty = FloatArray(Tune.TRAIL_CAPACITY)
    private var newest = 0
    private var stored = 0

    val perks = FloatArray(Perk.ALL.size)
    var guard = 0f
    val guarded: Boolean get() = guard > 0f || has(Perk.SHIELD)
    val shieldLeft: Float get() = maxOf(guard, perks[Perk.SHIELD.ordinal])

    val noseX: Float get() = hx + cos(heading) * radius * Tune.SNOUT
    val noseY: Float get() = hy + sin(heading) * radius * Tune.SNOUT

    // Worms are the same width from head to tail.
    @Suppress("UNUSED_PARAMETER")
    fun radiusAt(i: Int): Float = radius

    var kills = 0
    var coins = 0
    var morsels = 0
    var eaten = 0f
    var spent = 0f
    var aliveFor = 0f
    var peakMass = 0f

    var pilot: Pilot? = null
    // A glow worn over the skin (Skins → Glow FX); NONE keeps the skin's own.
    var aura: Aura = Aura.NONE
    var respawnIn = 0f
    var sprintGlow = 0f
        private set
    var pulse = 0f
        private set

    fun has(p: Perk): Boolean = perks[p.ordinal] > 0f

    val sprinting: Boolean get() = alive && wantsSprint && mass > Tune.SPRINT_MIN_MASS

    val speed: Float
        get() {
            var v = if (sprinting) Tune.SPRINT_SPEED else Tune.CRUISE_SPEED
            if (has(Perk.TURBO)) v *= Tune.TURBO_FACTOR
            return v
        }

    // Measured from the pre-fattening width, so wider worms don't also sweep a wider path of food.
    val eatReach: Float get() = Tune.BASE_RADIUS * minOf(girth, Tune.slimGirth(mass)) * (if (isPlayer) Tune.EAT_REACH else Tune.BOT_EAT_REACH) * (if (has(Perk.MAGNET)) Tune.MAGNET_REACH else 1f)

    fun spawn(x: Float, y: Float, dir: Float, startMass: Float) {
        alive = true
        hx = x
        hy = y
        heading = dir
        aim = dir
        wantsSprint = false
        mass = startMass
        girth = Tune.girth(mass)
        lengthF = Tune.segmentsForF(mass)
        length = Tune.segmentsFor(mass)
        tailT = 1f
        perks.fill(0f)
        guard = Tune.SPAWN_GUARD
        kills = 0
        coins = 0
        morsels = 0
        eaten = 0f
        spent = 0f
        aliveFor = 0f
        peakMass = mass
        sprintGlow = 0f
        layTrail()
        rebuildBody()
        rebuildBox()
        boxTick = 1
    }

    fun revive(x: Float, y: Float, dir: Float, keptMass: Float) {
        val k = kills
        val c = coins
        val m = morsels
        val t = aliveFor
        val best = peakMass
        spawn(x, y, dir, keptMass)
        kills = k
        coins = c
        morsels = m
        aliveFor = t
        peakMass = maxOf(best, keptMass)
    }

    fun perish() {
        alive = false
        wantsSprint = false
    }

    // Shielded heads can't die on the rim, so they glance off it instead of leaving the arena.
    fun pushInside(limit: Float) {
        val dx = hx - Tune.CENTER
        val dy = hy - Tune.CENTER
        val d = sqrt(dx * dx + dy * dy)
        if (d <= limit || d < 1e-3f) return
        val nx = dx / d
        val ny = dy / d
        hx = Tune.CENTER + nx * limit
        hy = Tune.CENTER + ny * limit
        var vx = cos(heading)
        var vy = sin(heading)
        val out = vx * nx + vy * ny
        if (out > 0f) {
            vx -= 2f * out * nx
            vy -= 2f * out * ny
            heading = atan2(vy, vx)
            aim = heading
        }
    }

    fun advance(dt: Float): Float {
        aliveFor += dt
        if (guard > 0f) guard = maxOf(0f, guard - dt)
        for (i in perks.indices) if (perks[i] > 0f) perks[i] = maxOf(0f, perks[i] - dt)

        val agile = if (has(Perk.AGILITY)) Tune.AGILITY_FACTOR else 1f
        heading = Mathx.turnToward(heading, aim, Tune.turnRate(mass) * agile * dt)

        val v = speed
        hx += cos(heading) * v * dt
        hy += sin(heading) * v * dt

        var burned = 0f
        if (sprinting) {
            burned = minOf(mass - Tune.SPRINT_MIN_MASS * 0.5f, Tune.sprintBurn(mass) * dt).coerceAtLeast(0f)
            mass -= burned
            spent += burned
        }
        sprintGlow = Mathx.approach(sprintGlow, if (sprinting) 1f else 0f, dt * 4f)
        pulse = (pulse + dt * (if (sprinting) 9f else 4f)) % Mathx.TAU

        girth = Mathx.ease(girth, Tune.girth(mass), 3f, dt)
        growTail(v * dt, dt)

        val step = Tune.spacing(radius) * 0.5f
        if (Mathx.d2(hx, hy, tx[newest], ty[newest]) >= step * step) push(hx, hy)
        rebuildBody()
        if (boxTick == 0) rebuildBox()
        boxTick = (boxTick + 1) % Tune.BOX_EVERY
        if (mass > peakMass) peakMass = mass
        return burned
    }

    // The tail follows the length the mass asks for, but only as fast as the worm travels, so a big meal grows the
    // tail out behind the head over the next few strides instead of shooting a new piece out sideways.
    private fun growTail(moved: Float, dt: Float) {
        val gap = Tune.spacing(radius)
        val want = Tune.segmentsForF(mass)
        val cap = moved / gap * Tune.TAIL_GROW + Tune.TAIL_GROW_MIN * dt
        lengthF += (want - lengthF).coerceIn(-cap, cap)
        val whole = lengthF.toInt().coerceIn(Tune.MIN_SEGMENTS, Tune.MAX_SEGMENTS)
        val frac = lengthF - whole
        if (frac > 1e-3f && whole < Tune.MAX_SEGMENTS) {
            length = whole + 1
            tailT = frac
        } else {
            length = whole
            tailT = 1f
        }
    }

    private fun rebuildBox() {
        var x0 = bx[0]
        var x1 = x0
        var y0 = by[0]
        var y1 = y0
        for (i in 1 until length) {
            val px = bx[i]
            val py = by[i]
            if (px < x0) x0 = px else if (px > x1) x1 = px
            if (py < y0) y0 = py else if (py > y1) y1 = py
        }
        val r = radius
        boxMinX = x0 - r
        boxMaxX = x1 + r
        boxMinY = y0 - r
        boxMaxY = y1 + r
    }

    private fun layTrail() {
        val step = Tune.spacing(radius) * 0.5f
        val count = minOf(Tune.TRAIL_CAPACITY, length * 2 + 8)
        val cx = cos(heading)
        val cy = sin(heading)
        for (j in 0 until count) {
            val slot = count - 1 - j
            tx[slot] = hx - cx * step * j
            ty[slot] = hy - cy * step * j
        }
        newest = count - 1
        stored = count
    }

    private fun push(x: Float, y: Float) {
        newest = (newest + 1) % Tune.TRAIL_CAPACITY
        tx[newest] = x
        ty[newest] = y
        if (stored < Tune.TRAIL_CAPACITY) stored++
    }

    private fun rebuildBody() {
        val gap = Tune.spacing(radius)
        // The last point sits a fraction of a gap past the one before it: that is the piece of tail still growing out.
        val last = length - 1
        bx[0] = hx
        by[0] = hy
        var placed = 1
        var need = if (placed == last) gap * tailT else gap
        var ax = hx
        var ay = hy
        var used = 0
        var backX = -cos(heading)
        var backY = -sin(heading)
        while (used < stored && placed < length) {
            val slot = (newest - used + Tune.TRAIL_CAPACITY) % Tune.TRAIL_CAPACITY
            val qx = tx[slot]
            val qy = ty[slot]
            var run = sqrt(Mathx.d2(ax, ay, qx, qy))
            if (run > 1e-3f) {
                backX = (qx - ax) / run
                backY = (qy - ay) / run
            }
            while (run >= need && placed < length) {
                val t = need / run
                ax += (qx - ax) * t
                ay += (qy - ay) * t
                bx[placed] = ax
                by[placed] = ay
                placed++
                run -= need
                need = if (placed == last) gap * tailT else gap
            }
            if (placed < length) {
                need -= run
                ax = qx
                ay = qy
            }
            used++
        }
        // Grew faster than the head has travelled: carry on straight back along the body's own last direction, so the
        // new tail never kinks off sideways on whichever way the trail happened to wobble.
        if (placed < length && placed >= 2) {
            val dx = bx[placed - 2] - bx[placed - 1]
            val dy = by[placed - 2] - by[placed - 1]
            val d = sqrt(dx * dx + dy * dy)
            if (d > 1e-3f) {
                backX = -dx / d
                backY = -dy / d
            }
        }
        while (placed < length) {
            ax += backX * need
            ay += backY * need
            bx[placed] = ax
            by[placed] = ay
            placed++
            need = if (placed == last) gap * tailT else gap
        }
    }
}
