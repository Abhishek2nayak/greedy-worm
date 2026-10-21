package com.greedyworm.snakebattle.sim

import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class Pilot(private val rng: Random) {

    enum class Mode { ROAM, FEED, CHASE }

    var reflex = 0f
        private set
    var sight = 0f
        private set
    private var greed = 0f
    private var temper = 0f
    private var nerve = 0f
    private var thinkEvery = 0f

    var mode = Mode.ROAM
        private set
    private var clock = 0f
    private var dodgeLeft = 0f
    private var chaseLeft = 0f
    private var roamLeft = 0f
    private var goalX = Tune.CENTER
    private var goalY = Tune.CENTER

    init {
        rollPersonality()
    }

    fun rollPersonality() {
        reflex = 0.9f + rng.nextFloat() * 0.09f
        sight = 160f + rng.nextFloat() * 140f
        greed = rng.nextFloat()
        temper = rng.nextFloat()
        nerve = rng.nextFloat()
        thinkEvery = 0.08f + rng.nextFloat() * 0.08f
        clock = rng.nextFloat() * thinkEvery
        mode = Mode.ROAM
        dodgeLeft = 0f
        chaseLeft = 0f
        roamLeft = 0f
    }

    fun drop(arena: Arena) {
        if (mode == Mode.CHASE) arena.chasers--
        mode = Mode.ROAM
    }

    fun steer(arena: Arena, me: Snake, dt: Float) {
        if (dodgeLeft > 0f) dodgeLeft -= dt
        if (chaseLeft > 0f) chaseLeft -= dt
        if (roamLeft > 0f) roamLeft -= dt
        if (emergency(arena, me)) return
        clock -= dt
        if (clock > 0f) return
        clock = thinkEvery

        if (avoidRim(me)) return
        if (avoidBodies(arena, me)) return
        if (dodgeLeft > 0f) return

        me.wantsSprint = false
        when {
            keepChasing(arena, me) -> return
            startChase(arena, me) -> return
            seekLoot(arena, me) -> Unit
            seekFood(arena, me) -> Unit
            else -> roam(me)
        }
        val want = Mathx.heading(me.hx, me.hy, goalX, goalY)
        if (!rayHits(arena, me, want, reachOf(me) * 0.8f, 2)) me.aim = want
    }

    private fun avoidRim(me: Snake): Boolean {
        val d = Mathx.dist(me.hx, me.hy, Tune.CENTER, Tune.CENTER)
        if (d < Tune.ARENA_RADIUS - sight * 1.3f - me.radius) return false
        if (rng.nextFloat() > 0.97f) return false
        me.aim = Mathx.heading(me.hx, me.hy, Tune.CENTER, Tune.CENTER) + (rng.nextFloat() - 0.5f) * 0.8f
        me.wantsSprint = false
        pickRoamGoal()
        if (mode == Mode.FEED) mode = Mode.ROAM
        return true
    }

    private fun alertness(): Float = if (mode == Mode.CHASE) reflex * CHASE_FOCUS else reflex

    private fun reachOf(me: Snake): Float = (sight + me.radius * 2.5f) * (if (me.sprinting) 1.4f else 1f)

    private fun emergency(arena: Arena, me: Snake): Boolean {
        val near = me.radius * 3f + me.speed * 0.25f
        if (!rayHits(arena, me, me.heading, near, 1)) return false
        if (dodgeLeft > 0f && !rayHits(arena, me, me.aim, near, 1)) return false
        if (rng.nextFloat() > alertness()) return false
        return avoidBodies(arena, me, force = true)
    }

    private fun avoidBodies(arena: Arena, me: Snake, force: Boolean = false): Boolean {
        val reach = reachOf(me)
        var blocked = false
        for (off in WHISKERS) {
            if (rayHits(arena, me, me.heading + off, reach, 3)) {
                blocked = true
                break
            }
        }
        if (!force && (!blocked || rng.nextFloat() > alertness())) return false

        val toGoal = Mathx.wrap(Mathx.heading(me.hx, me.hy, goalX, goalY) - me.heading)
        val side = if (toGoal >= 0f) 1f else -1f
        var chosen = me.heading + Mathx.PI
        for (turn in ESCAPES) {
            val a = me.heading + turn * side
            if (!rayHits(arena, me, a, reach * 0.8f, 2)) {
                chosen = a
                break
            }
            val b = me.heading - turn * side
            if (!rayHits(arena, me, b, reach * 0.8f, 2)) {
                chosen = b
                break
            }
        }
        me.aim = chosen
        dodgeLeft = 0.35f
        me.wantsSprint = nerve > 0.6f && me.mass > 80f && rng.nextFloat() < nerve * 0.5f
        return true
    }

    private fun rayHits(arena: Arena, me: Snake, angle: Float, length: Float, samples: Int): Boolean {
        val cx = cos(angle)
        val cy = sin(angle)
        val bodies = arena.bodies
        val probe = me.radius * 1.25f + 14f
        for (s in 1..samples) {
            val f = s.toFloat() / samples
            val px = me.hx + cx * length * f
            val py = me.hy + cy * length * f
            var hit = false
            bodies.forEachNear(px, py, probe + bodies.widest) { k ->
                if (!hit && bodies.owner[k] !== me) {
                    val lead = if (bodies.part[k] < HEAD_ZONE) HEAD_LEAD else 0f
                    val r = bodies.pr[k] + probe + lead
                    if (Mathx.d2(px, py, bodies.px[k], bodies.py[k]) < r * r) hit = true
                }
            }
            if (hit) return true
            if (Mathx.dist(px, py, Tune.CENTER, Tune.CENTER) > Tune.ARENA_RADIUS - me.radius) return true
        }
        return false
    }

    private fun keepChasing(arena: Arena, me: Snake): Boolean {
        if (mode != Mode.CHASE) return false
        val p = arena.player
        val d = Mathx.dist(me.hx, me.hy, p.hx, p.hy)
        if (!p.alive || p.guarded || chaseLeft <= 0f || d > 1800f) {
            drop(arena)
            return false
        }
        val lead = 200f + d * 0.3f
        goalX = p.hx + cos(p.heading) * lead
        goalY = p.hy + sin(p.heading) * lead
        me.aim = Mathx.heading(me.hx, me.hy, goalX, goalY)
        me.wantsSprint = d < 550f && me.mass > 120f
        return true
    }

    private fun startChase(arena: Arena, me: Snake): Boolean {
        val p = arena.player
        if (!p.alive || p.guarded || arena.chasers >= Tune.CHASERS_MAX) return false
        if (p.aliveFor < Tune.CHASE_GRACE) return false
        if (me.mass < p.mass * 0.3f) return false
        if (Mathx.d2(me.hx, me.hy, p.hx, p.hy) > 1300f * 1300f) return false
        if (rng.nextFloat() > temper * 0.12f) return false
        mode = Mode.CHASE
        arena.chasers++
        chaseLeft = 6f + rng.nextFloat() * 8f
        return keepChasing(arena, me)
    }

    private fun seekLoot(arena: Arena, me: Snake): Boolean {
        val pantry = arena.pantry
        val range = 400f + greed * 400f
        var best = -1f
        var bxp = 0f
        var byp = 0f
        pantry.forEachNear(me.hx, me.hy, range) { i ->
            if (pantry.live[i] && pantry.kind(i) != Morsel.FOOD) {
                val d = sqrt(Mathx.d2(me.hx, me.hy, pantry.x[i], pantry.y[i]))
                if (d < range) {
                    val score = (pantry.worth[i] + 2f) / (d + 60f)
                    if (score > best) {
                        best = score
                        bxp = pantry.x[i]
                        byp = pantry.y[i]
                    }
                }
            }
        }
        if (best < 0f) return false
        mode = Mode.FEED
        goalX = bxp
        goalY = byp
        return true
    }

    private fun seekFood(arena: Arena, me: Snake): Boolean {
        val pantry = arena.pantry
        val range = 420f
        var bestD = range * range
        var found = false
        pantry.forEachNear(me.hx, me.hy, range) { i ->
            if (pantry.live[i]) {
                val d = Mathx.d2(me.hx, me.hy, pantry.x[i], pantry.y[i])
                if (d < bestD && d > me.radius * me.radius) {
                    bestD = d
                    goalX = pantry.x[i]
                    goalY = pantry.y[i]
                    found = true
                }
            }
        }
        if (found) mode = Mode.FEED
        return found
    }

    private fun roam(me: Snake) {
        if (mode != Mode.ROAM || roamLeft <= 0f || Mathx.d2(me.hx, me.hy, goalX, goalY) < 120f * 120f) pickRoamGoal()
        mode = Mode.ROAM
    }

    private fun pickRoamGoal() {
        val a = rng.nextFloat() * Mathx.TAU
        val r = sqrt(rng.nextFloat()) * Tune.ARENA_RADIUS * 0.8f
        goalX = Tune.CENTER + cos(a) * r
        goalY = Tune.CENTER + sin(a) * r
        roamLeft = 8f + rng.nextFloat() * 7f
    }

    private companion object {
        val WHISKERS = floatArrayOf(0f, -0.35f, 0.35f, -0.75f, 0.75f)
        val ESCAPES = floatArrayOf(0.5f, 0.9f, 1.4f, 2.0f, 2.6f)
        const val HEAD_ZONE = 4
        const val HEAD_LEAD = 45f
        const val CHASE_FOCUS = 0.75f
    }
}
