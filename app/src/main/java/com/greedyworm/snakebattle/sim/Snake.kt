package com.greedyworm.snakebattle.sim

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

    private val tx = FloatArray(Tune.TRAIL_CAPACITY)
    private val ty = FloatArray(Tune.TRAIL_CAPACITY)
    private var newest = 0
    private var stored = 0

    val perks = FloatArray(Perk.ALL.size)
    var guard = 0f
    val guarded: Boolean get() = guard > 0f

    var kills = 0
    var coins = 0
    var morsels = 0
    var aliveFor = 0f
    var peakMass = 0f

    var pilot: Pilot? = null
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

    val eatReach: Float get() = radius * (if (isPlayer) Tune.EAT_REACH else Tune.BOT_EAT_REACH) * (if (has(Perk.MAGNET)) Tune.MAGNET_REACH else 1f)

    fun spawn(x: Float, y: Float, dir: Float, startMass: Float) {
        alive = true
        hx = x
        hy = y
        heading = dir
        aim = dir
        wantsSprint = false
        mass = startMass
        girth = Tune.girth(mass)
        length = Tune.segmentsFor(mass)
        perks.fill(0f)
        guard = Tune.SPAWN_GUARD
        kills = 0
        coins = 0
        morsels = 0
        aliveFor = 0f
        peakMass = mass
        sprintGlow = 0f
        layTrail()
        rebuildBody()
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

    fun bump(away: Float) {
        heading = away
        aim = away
    }

    fun perish() {
        alive = false
        wantsSprint = false
    }

    fun advance(dt: Float): Float {
        aliveFor += dt
        if (guard > 0f) guard = maxOf(0f, guard - dt)
        for (i in perks.indices) if (perks[i] > 0f) perks[i] = maxOf(0f, perks[i] - dt)

        val agile = if (has(Perk.AGILITY)) Tune.AGILITY_FACTOR else 1f
        heading = Mathx.turnToward(heading, aim, Tune.turnRate(girth) * agile * dt)

        val v = speed
        hx += cos(heading) * v * dt
        hy += sin(heading) * v * dt

        var burned = 0f
        if (sprinting) {
            burned = minOf(mass - Tune.SPRINT_MIN_MASS * 0.5f, Tune.sprintBurn(mass) * dt).coerceAtLeast(0f)
            mass -= burned
        }
        sprintGlow = Mathx.approach(sprintGlow, if (sprinting) 1f else 0f, dt * 4f)
        pulse = (pulse + dt * (if (sprinting) 9f else 4f)) % Mathx.TAU

        girth = Mathx.ease(girth, Tune.girth(mass), 3f, dt)
        val want = Tune.segmentsFor(mass)
        if (want > length) length++ else if (want < length) length--

        val step = Tune.spacing(radius) * 0.5f
        if (Mathx.d2(hx, hy, tx[newest], ty[newest]) >= step * step) push(hx, hy)
        rebuildBody()
        if (mass > peakMass) peakMass = mass
        return burned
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
        bx[0] = hx
        by[0] = hy
        var placed = 1
        var need = gap
        var ax = hx
        var ay = hy
        var used = 0
        while (used < stored && placed < length) {
            val slot = (newest - used + Tune.TRAIL_CAPACITY) % Tune.TRAIL_CAPACITY
            val qx = tx[slot]
            val qy = ty[slot]
            var run = sqrt(Mathx.d2(ax, ay, qx, qy))
            while (run >= need && placed < length) {
                val t = need / run
                ax += (qx - ax) * t
                ay += (qy - ay) * t
                bx[placed] = ax
                by[placed] = ay
                placed++
                run -= need
                need = gap
            }
            if (placed < length) {
                need -= run
                ax = qx
                ay = qy
            }
            used++
        }
        if (placed >= length) {
            stored = minOf(stored, used + TRAIL_SLACK)
        }
        while (placed < length) {
            bx[placed] = ax
            by[placed] = ay
            placed++
        }
    }

    private companion object {
        const val TRAIL_SLACK = 24
    }
}
