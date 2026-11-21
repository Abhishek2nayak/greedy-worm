package com.greedyworm.snakebattle.sim

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// A heading is chosen once per target and held until the bot eats something; between targets it is only bent by
// pushes from nearby bodies and the rim. Bots see bodies through lagging boxes, so they don't always see in time.
class Pilot(private val rng: Random) {

    enum class Kind { COMMON, GLUTTON, BULLY }

    var kind = Kind.COMMON
        private set
    // A sharp bot (about one in five) watches its path every step, dodges bodies ahead, reaches further for food
    // and cuts off the player at any size. It stays sharp for every life of this slot.
    var sharp = false
        private set
    var hunting = false
        private set
    private var huntLeft = 0f

    // Reach for sprinting at the player, avoid margin, a hunter's avoid push. Each death raises one of them.
    private val trait = FloatArray(3)
    private val traitMax = FloatArray(3)
    private var traitCursor = 0

    private var needTarget = true
    private var wandering = false
    private var chasing = false
    private var restLeft = 0f
    private var wanderX = Tune.CENTER
    private var wanderY = Tune.CENTER
    private var sprintLeft = 0f
    private var goalPellet = -1
    private var goalX = 0f
    private var goalY = 0f
    private var recheckLeft = 0f

    private var forceX = 0f
    private var forceY = 0f
    private var forceOn = false

    init {
        rollPersonality()
    }

    fun rollPersonality() {
        val u = rng.nextFloat()
        kind = if (u < 0.6f) Kind.COMMON else if (u < 0.85f) Kind.GLUTTON else Kind.BULLY
        when (kind) {
            Kind.COMMON -> roll(100f, 300f, 100f, 150f, 35f, 60f)
            Kind.GLUTTON -> roll(100f, 300f, 80f, 120f, 35f, 60f)
            Kind.BULLY -> roll(150f, 300f, 100f, 150f, 45f, 60f)
        }
        sharp = rng.nextFloat() < Tune.SHARP_SHARE
        if (sharp) {
            trait[0] = maxOf(trait[0], 250f)
            traitMax[0] = maxOf(traitMax[0], 400f)
            trait[1] = maxOf(trait[1], 130f)
            traitMax[1] = maxOf(traitMax[1], 180f)
        }
        traitCursor = 0
        respawn()
    }

    private fun roll(a0: Float, a1: Float, b0: Float, b1: Float, c0: Float, c1: Float) {
        trait[0] = a0 + rng.nextFloat() * (a1 - a0)
        trait[1] = b0 + rng.nextFloat() * (b1 - b0)
        trait[2] = c0 + rng.nextFloat() * (c1 - c0)
        traitMax[0] = a1
        traitMax[1] = b1
        traitMax[2] = c1
    }

    // A fresh life: targeting starts over, the traits carry on.
    fun respawn() {
        needTarget = true
        wandering = false
        chasing = false
        restLeft = 0f
        sprintLeft = 0f
        goalPellet = -1
        recheckLeft = 0f
        forceOn = false
        forceX = 0f
        forceY = 0f
    }

    fun drop(arena: Arena) {
        stopHunting(arena)
        val k = traitCursor
        trait[k] = minOf(traitMax[k], trait[k] + 1f + rng.nextFloat() * (TRAIT_STEP[k] - 1f))
        traitCursor = (k + 1) % 3
    }

    fun hunt(arena: Arena, seconds: Float) {
        if (!hunting) {
            hunting = true
            arena.chasers++
        }
        huntLeft = seconds
    }

    private fun stopHunting(arena: Arena) {
        if (!hunting) return
        hunting = false
        arena.chasers--
    }

    fun ate() {
        needTarget = true
    }

    fun rushTo(me: Snake, x: Float, y: Float) {
        aimAt(me, x, y, -1)
    }

    fun steer(arena: Arena, me: Snake, dt: Float) {
        if (hunting) {
            huntLeft -= dt
            if (huntLeft <= 0f) stopHunting(arena)
        }
        recheckLeft -= dt
        if (recheckLeft <= 0f) {
            recheckLeft = Tune.BOT_RECHECK
            val p = arena.pantry
            val g = goalPellet
            if (g >= 0 && (!p.live[g] || p.x[g] != goalX || p.y[g] != goalY)) needTarget = true
        }
        if (needTarget) {
            pickTarget(arena, me)
            needTarget = false
        }

        var alert = sharp || alert(arena, me)
        if (hunting) {
            if (!moveToPlayer(arena, me)) needTarget = true
            alert = true
        } else if (!wandering) {
            restLeft -= dt
            if (restLeft <= 0f) {
                wandering = true
                val a = rng.nextFloat() * Mathx.TAU
                val r = sqrt(rng.nextFloat()) * arena.safeR * Tune.BOT_WANDER_SPAN
                wanderX = arena.safeX + cos(a) * r
                wanderY = arena.safeY + sin(a) * r
                aimAt(me, wanderX, wanderY, -1)
            }
        } else if (Mathx.d2(me.hx, me.hy, wanderX, wanderY) <= Tune.BOT_WANDER_ARRIVE * Tune.BOT_WANDER_ARRIVE) {
            wandering = false
            restLeft = Tune.BOT_WANDER_REST + rng.nextFloat() * Tune.BOT_WANDER_REST_SPREAD
        }

        if (alert) bounceBodies(arena, me)
        if (sharp) dodgeAhead(arena, me)
        sprint(arena, me, dt)
        bounceRim(arena, me)
        fleeRedZone(arena, me)
        applyForce(me, dt)
    }

    // Close to the player, or a low slot, every step; everyone else one step in four.
    private fun alert(arena: Arena, me: Snake): Boolean {
        if (me.id <= Tune.BOT_ALWAYS_ALERT) return true
        if (me.id % Tune.BOT_CADENCE == arena.tick % Tune.BOT_CADENCE) return true
        val p = arena.player
        return p.alive && Mathx.d2(me.hx, me.hy, p.hx, p.hy) < Tune.BOT_FOCUS_RANGE * Tune.BOT_FOCUS_RANGE
    }

    private fun aimAt(me: Snake, x: Float, y: Float, pellet: Int) {
        me.aim = Mathx.heading(me.hx, me.hy, x, y)
        goalPellet = pellet
        goalX = x
        goalY = y
    }

    private fun pickTarget(arena: Arena, me: Snake) {
        val sense = if (sharp) Tune.SHARP_SEEK else 1f
        if (seek(arena, me, Tune.BOT_DROP_SEEK * sense, LOOK_DROPS)) return
        if (seek(arena, me, Tune.BOT_LOOT_SEEK, LOOK_LOOT)) return
        var reach = me.radius * Tune.BOT_FOOD_SEEK * sense
        if (kind == Kind.GLUTTON) reach *= Tune.GLUTTON_SEEK
        if (me.has(Perk.MAGNET) || me.has(Perk.FEAST5) || me.has(Perk.FEAST10)) reach *= Tune.PERK_SEEK
        if (seek(arena, me, reach, LOOK_FOOD)) return
        if (wandering) {
            aimAt(me, wanderX, wanderY, -1)
            return
        }
        val i = randomFood(arena.pantry)
        if (i >= 0) aimAt(me, arena.pantry.x[i], arena.pantry.y[i], i) else farSide(me)
    }

    private fun seek(arena: Arena, me: Snake, range: Float, look: Int): Boolean {
        val pantry = arena.pantry
        var bestD = range * range
        var best = -1
        pantry.forEachNear(me.hx, me.hy, range) { i ->
            if (pantry.live[i] && wanted(pantry.kind(i), look)) {
                val d = Mathx.d2(me.hx, me.hy, pantry.x[i], pantry.y[i])
                if (d < bestD) {
                    bestD = d
                    best = i
                }
            }
        }
        if (best < 0) return false
        aimAt(me, pantry.x[best], pantry.y[best], best)
        return true
    }

    private fun wanted(k: Morsel, look: Int): Boolean = when (look) {
        LOOK_DROPS -> k == Morsel.DROP
        LOOK_LOOT -> k == Morsel.COIN || k == Morsel.FLASK || k == Morsel.TREAT
        else -> k == Morsel.FOOD
    }

    private fun randomFood(pantry: Pantry): Int {
        repeat(8) {
            val i = rng.nextInt(pantry.capacity)
            if (pantry.live[i] && pantry.kind(i) == Morsel.FOOD) return i
        }
        return -1
    }

    // Somewhere across the arena from where the bot is now.
    private fun farSide(me: Snake) {
        val a = Mathx.heading(Tune.CENTER, Tune.CENTER, me.hx, me.hy) + Mathx.PI + (rng.nextFloat() - 0.5f) * 1.2f
        val r = Tune.ARENA_RADIUS * (0.3f + rng.nextFloat() * 0.5f)
        aimAt(me, Tune.CENTER + cos(a) * r, Tune.CENTER + sin(a) * r, -1)
    }

    // Head for where the player is going, until close enough to fight; a shielded player isn't chased.
    private fun moveToPlayer(arena: Arena, me: Snake): Boolean {
        chasing = false
        val p = arena.player
        if (!p.alive || p.guarded) return false
        val d = Mathx.dist(me.hx, me.hy, p.hx, p.hy)
        if (d <= Tune.HUNT_CLOSE) return false
        chasing = true
        val lead = min(Tune.HUNT_LEAD + d * Tune.HUNT_LEAD_SCALE, Tune.HUNT_LEAD_MAX)
        aimAt(me, p.hx + cos(p.heading) * lead, p.hy + sin(p.heading) * lead, -1)
        return true
    }

    private fun sprint(arena: Arena, me: Snake, dt: Float) {
        val can = canSprint(arena, me)
        if (sprintLeft > 0f) {
            var t = sprintLeft - dt
            if (!can) t = min(t, Tune.BOT_SPRINT_CUT)
            sprintLeft = t
            me.wantsSprint = t > 0f
        } else {
            me.wantsSprint = false
            if (can) sprintLeft = if (kind == Kind.BULLY) 1.5f + rng.nextFloat() else 1f + rng.nextFloat()
        }
    }

    private fun canSprint(arena: Arena, me: Snake): Boolean {
        if (me.mass <= Tune.BOT_SPRINT_MASS) return false
        if (chasing) return true
        val p = arena.player
        val heavy = when {
            sharp -> Tune.SHARP_CUT_MASS
            kind == Kind.BULLY -> Tune.BOT_SPRINT_NEAR_MASS * 0.5f
            else -> Tune.BOT_SPRINT_NEAR_MASS
        }
        if (!p.alive || p.mass <= heavy) return false
        val reach = trait[0]
        if (Mathx.d2(me.hx, me.hy, p.hx, p.hy) >= reach * reach) return false
        // Cut across the player's body ahead, not into it.
        val ax = me.hx + cos(me.heading) * reach
        val ay = me.hy + sin(me.heading) * reach
        var best = Float.MAX_VALUE
        var i = 0
        while (i < p.length) {
            val d = Mathx.d2(ax, ay, p.bx[i], p.by[i])
            if (d < best) best = d
            i += 2
        }
        val far = reach * 2f
        return best < far * far && best > reach * reach
    }

    // Only bodies whose box overlaps this bot's own box along X (widened by part of the margin) are considered,
    // so a body met side-on is often noticed too late.
    private fun bounceBodies(arena: Arena, me: Snake) {
        val hx = me.hx
        val hy = me.hy
        // Clearance scales with how much wider worms are than they used to be, so bots keep the same room to turn.
        val margin = me.radius + trait[1] * maxOf(1f, me.girth / Tune.slimGirth(me.mass))
        val k = if (hunting) trait[2] else Tune.BOT_PUSH
        for (o in arena.snakes) {
            if (o === me || !o.alive || o.guarded) continue
            val r = margin + o.radius
            val pad = r * Tune.BOT_BLIND_PAD
            if (!sharp && (o.boxMaxX < me.boxMinX - pad || o.boxMinX > me.boxMaxX + pad)) continue
            if (o.boxMaxX < hx - r || o.boxMinX > hx + r || o.boxMaxY < hy - r || o.boxMinY > hy + r) continue
            var best = Float.MAX_VALUE
            var bxp = 0f
            var byp = 0f
            for (i in 0 until o.length) {
                val d = Mathx.d2(hx, hy, o.bx[i], o.by[i])
                if (d < best) {
                    best = d
                    bxp = o.bx[i]
                    byp = o.by[i]
                }
            }
            val r2 = r * r
            if (best < r2 && best > 0f) {
                val d = sqrt(best)
                val s = (1f - best / r2) * k
                forceX += (hx - bxp) / d * s
                forceY += (hy - byp) / d * s
                forceOn = true
            }
        }
    }

    // Probes three points along the path ahead in the body grid (last step's bodies) and pushes sideways, away
    // from any body found there; nearer probes push harder.
    private fun dodgeAhead(arena: Arena, me: Snake) {
        val b = arena.bodies
        val cx = cos(me.heading)
        val cy = sin(me.heading)
        val look = me.speed * Tune.SHARP_LOOKAHEAD + me.radius * 2f
        val room = me.radius * 1.6f
        for (step in 1..3) {
            val f = look * step / 3f
            val px = me.hx + cx * f
            val py = me.hy + cy * f
            b.forEachNear(px, py, room + b.widest) { k ->
                val o = b.owner[k]
                if (o != null && o !== me && o.alive && !o.guarded) {
                    val lim = room + b.pr[k]
                    val dx = px - b.px[k]
                    val dy = py - b.py[k]
                    val d2 = dx * dx + dy * dy
                    if (d2 < lim * lim) {
                        // Which side of our path the body sits on; swerve to the other side.
                        val side = -cy * (b.px[k] - me.hx) + cx * (b.py[k] - me.hy)
                        val away = if (side > 0f) -1f else 1f
                        val s = (1f - sqrt(d2) / lim) * Tune.SHARP_PUSH / step
                        forceX += -cy * away * s
                        forceY += cx * away * s
                        forceOn = true
                    }
                }
            }
        }
    }

    // The margin grows with speed so a sprinting bot still has room to turn.
    // Inside a closing zone the margin is wider, and a bot caught outside heads straight back in.
    private fun bounceRim(arena: Arena, me: Snake) {
        val dx = me.hx - arena.safeX
        val dy = me.hy - arena.safeY
        val d = sqrt(dx * dx + dy * dy)
        val zoned = arena.mode == Mode.ZONE_ROYALE
        var margin = Tune.BOT_RIM_MARGIN * me.speed / Tune.CRUISE_SPEED
        if (zoned) margin += ZONE_MARGIN + me.radius * 4f
        val edge = arena.safeR
        if (d < edge - margin || d < 1f) return
        val push = if (zoned && d > edge) Tune.BOT_RIM_PUSH * ZONE_OUTSIDE_PUSH else Tune.BOT_RIM_PUSH
        forceX -= dx / d * push
        forceY -= dy / d * push
        forceOn = true
        if (zoned && d > edge && wandering) {
            wanderX = arena.safeX
            wanderY = arena.safeY
        }
    }

    // Most bots leave a red zone as soon as it warns; gluttons stay for the bait and only run in its last seconds,
    // which is how some of them get caught.
    private fun fleeRedZone(arena: Arena, me: Snake) {
        val z = arena.redZone
        if (!z.showing) return
        if (kind == Kind.GLUTTON && !sharp && (z.phase == RedZone.Phase.WARN || z.left > GLUTTON_STAYS)) return
        val dx = me.hx - z.x
        val dy = me.hy - z.y
        val d = sqrt(dx * dx + dy * dy)
        if (d > z.r + me.radius * 3f + 150f || d < 1f) return
        forceX += dx / d * Tune.BOT_RIM_PUSH * 2f
        forceY += dy / d * Tune.BOT_RIM_PUSH * 2f
        forceOn = true
        if (wandering) {
            wanderX = me.hx + dx / d * (z.r + 600f)
            wanderY = me.hy + dy / d * (z.r + 600f)
        }
    }

    private fun applyForce(me: Snake, dt: Float) {
        if (!forceOn) return
        forceOn = false
        val agile = if (me.has(Perk.AGILITY)) Tune.AGILITY_FACTOR else 1f
        val turn = Tune.turnRate(me.girth) * agile
        me.aim = atan2(sin(me.heading) + forceY * turn * dt, cos(me.heading) + forceX * turn * dt)
        forceX = 0f
        forceY = 0f
    }

    private companion object {
        val TRAIT_STEP = floatArrayOf(10f, 5f, 5f)
        const val LOOK_DROPS = 0
        const val LOOK_LOOT = 1
        const val LOOK_FOOD = 2
        const val ZONE_MARGIN = 250f
        const val GLUTTON_STAYS = 2.2f
        const val ZONE_OUTSIDE_PUSH = 4f
    }
}
