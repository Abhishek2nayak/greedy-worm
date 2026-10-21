package com.greedyworm.snakebattle.sim

import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class Arena(seed: Long) {

    val rng = Random(seed)
    val snakes = ArrayList<Snake>()
    lateinit var player: Snake
        private set
    val pantry = Pantry()
    val bodies = BodyIndex()
    val feed = Feed()
    val ranking = ArrayList<Snake>()

    var clock = 0f
        private set
    var chasers = 0
    var playerRank = 1
        private set
    var killerName: String? = null
        private set
    var megaFlask = -1
        private set

    private var nextId = 0
    private var crowdTarget = Tune.BOTS_LOW
    private var crowdClock = 0f
    private var rankClock = 0f
    private var expiryClock = 0f
    private var megaClock = 0f
    private val doomed = ArrayList<Snake>()
    private val doomedBy = ArrayList<Snake?>()

    val playerGone: Boolean get() = !player.alive

    fun start(name: String, lookId: Int, warmup: Boolean = true) {
        snakes.clear()
        ranking.clear()
        pantry.clear()
        feed.clear()
        clock = 0f
        chasers = 0
        megaFlask = -1
        megaClock = 0f
        killerName = null
        nextId = 0

        player = Snake(nextId++, name, Look.byId(lookId), true)
        snakes.add(player)
        crowdTarget = Tune.BOTS_LOW + rng.nextInt(Tune.BOTS_HIGH - Tune.BOTS_LOW + 1)
        repeat(crowdTarget) { spawnBot(newBot(), firstWave = true) }
        val spot = safeSpot(0f, Tune.PLAYER_ROOM)
        player.spawn(spot[0], spot[1], rng.nextFloat() * Mathx.TAU, 10f)

        while (pantry.count(Morsel.FOOD) < Tune.FOOD_TARGET) scatterCluster(ignoreHeads = true)
        while (pantry.count(Morsel.COIN) < Tune.COIN_TARGET) placeCoin()
        while (pantry.count(Morsel.FLASK) < Tune.FLASK_TARGET) placeFlask(Perk.random(rng), 0f)

        if (warmup) repeat(WARMUP_STEPS) { step(Tune.STEP, holdPlayer = true) }
        feed.clear()
        refreshRanking()
    }

    fun step(dt: Float, holdPlayer: Boolean = false) {
        feed.clear()
        clock += dt

        for (s in snakes) {
            if (!s.alive) continue
            s.pilot?.steer(this, s, dt)
            if (holdPlayer && s.isPlayer) continue
            s.advance(dt)
        }

        bodies.rebuild(snakes)
        findCrashes()
        for (s in snakes) if (s.alive) feedSnake(s, dt)
        settleCrashes()

        upkeep(dt, holdPlayer)
        respawnBots(dt)

        rankClock -= dt
        if (rankClock <= 0f) {
            rankClock = Tune.RANK_REFRESH
            refreshRanking()
        }
    }

    fun revivePlayer() {
        val keep = player.mass * Tune.REVIVE_KEEP
        val spot = safeSpot(0f, Tune.PLAYER_ROOM)
        player.revive(spot[0], spot[1], rng.nextFloat() * Mathx.TAU, keep)
        killerName = null
        refreshRanking()
    }

    fun leader(): Snake? = ranking.firstOrNull()

    private fun newBot(): Snake {
        val s = Snake(nextId++, Nicknames.make(rng), Look.wild(rng), false)
        s.pilot = Pilot(rng)
        snakes.add(s)
        return s
    }

    private fun spawnBot(s: Snake, firstWave: Boolean) {
        val spot = safeSpot(if (firstWave) 0f else 900f)
        val u = rng.nextFloat()
        val mass = if (firstWave) 10f + u * u * u * 12_000f else 10f + u * u * u * u * 3_000f
        s.name = Nicknames.make(rng)
        s.look = Look.wild(rng)
        s.pilot?.rollPersonality()
        s.spawn(spot[0], spot[1], rng.nextFloat() * Mathx.TAU, mass)
    }

    private fun safeSpot(awayFromPlayer: Float, room: Float = 0f): FloatArray {
        val out = FloatArray(2)
        repeat(24) {
            val a = rng.nextFloat() * Mathx.TAU
            val r = sqrt(rng.nextFloat()) * Tune.ARENA_RADIUS * 0.85f
            val x = Tune.CENTER + cos(a) * r
            val y = Tune.CENTER + sin(a) * r
            out[0] = x
            out[1] = y
            var ok = true
            for (s in snakes) {
                if (!s.alive) continue
                if (Mathx.d2(x, y, s.hx, s.hy) < 500f * 500f) { ok = false; break }
                if (room > 0f && bodyWithin(s, x, y, room)) { ok = false; break }
            }
            if (ok && awayFromPlayer > 0f && player.alive &&
                Mathx.d2(x, y, player.hx, player.hy) < awayFromPlayer * awayFromPlayer) ok = false
            if (ok) return out
        }
        return out
    }

    private fun bodyWithin(s: Snake, x: Float, y: Float, room: Float): Boolean {
        val lim = room * room
        var i = 0
        while (i < s.length) {
            if (Mathx.d2(x, y, s.bx[i], s.by[i]) < lim) return true
            i += 4
        }
        return false
    }

    private fun findCrashes() {
        doomed.clear()
        doomedBy.clear()
        for (s in snakes) {
            if (!s.alive || s.guarded) continue
            if (Mathx.dist(s.hx, s.hy, Tune.CENTER, Tune.CENTER) + s.radius * 0.5f > Tune.ARENA_RADIUS) {
                doomed.add(s)
                doomedBy.add(null)
                continue
            }
            var by: Snake? = null
            var bumpFrom = -1
            val hx = s.hx
            val hy = s.hy
            bodies.forEachNear(hx, hy, s.radius + bodies.widest) { k ->
                val o = bodies.owner[k]!!
                if (o !== s) {
                    val lim = (s.radius + bodies.pr[k]) * Tune.HIT_FACTOR
                    if (Mathx.d2(hx, hy, bodies.px[k], bodies.py[k]) < lim * lim) {
                        if (bodies.part[k] < Tune.NECK) {
                            if (bumpFrom < 0 || bodies.part[k] < bodies.part[bumpFrom]) bumpFrom = k
                        } else if (by == null) {
                            by = o
                        }
                    }
                }
            }
            if (bumpFrom >= 0) {
                s.bump(Mathx.heading(bodies.px[bumpFrom], bodies.py[bumpFrom], hx, hy))
                continue
            }
            if (by != null) {
                doomed.add(s)
                doomedBy.add(by)
            }
        }
    }

    private fun settleCrashes() {
        for (i in doomed.indices) {
            val s = doomed[i]
            if (!s.alive) continue
            kill(s, doomedBy[i])
        }
    }

    private fun kill(s: Snake, by: Snake?) {
        val pieces = (s.length / 2).coerceIn(6, 160)
        val each = maxOf(1f, s.mass * Tune.DROP_SHARE / pieces)
        val stride = maxOf(1, s.length / pieces)
        var k = 0
        var placed = 0
        while (placed < pieces) {
            val idx = minOf(k, s.length - 1)
            val jx = (rng.nextFloat() - 0.5f) * s.radius * 1.2f
            val jy = (rng.nextFloat() - 0.5f) * s.radius * 1.2f
            pantry.add(s.bx[idx] + jx, s.by[idx] + jy, Morsel.DROP, rng.nextInt(FOOD_ART), each, clock,
                Tune.DROP_LIFE_MIN + rng.nextFloat() * Tune.DROP_LIFE_SPREAD, rng.nextFloat() * Mathx.TAU)
            k += stride
            placed++
        }

        val f = feed.post(Beat.FELL, s.id)
        f.other = by?.id ?: -1
        f.x = s.hx
        f.y = s.hy
        f.amount = s.mass

        if (by != null) {
            by.kills++
            if (by.isPlayer) {
                val h = feed.post(Beat.PLAYER_KILL, by.id)
                h.other = s.id
                h.label = s.name
                h.amount = s.mass
            }
        }
        if (s.isPlayer) {
            killerName = by?.name
            val h = feed.post(Beat.PLAYER_FELL, s.id)
            h.label = by?.name ?: ""
        }
        s.perish()
        s.pilot?.drop(this)
        if (!s.isPlayer) s.respawnIn = Tune.BOT_RESPAWN_MIN + rng.nextFloat() * Tune.BOT_RESPAWN_SPREAD
    }

    private fun feedSnake(s: Snake, dt: Float) {
        val hx = s.hx
        val hy = s.hy
        if (s.has(Perk.MAGNET)) {
            val pull = s.radius * Tune.MAGNET_PULL_RANGE
            val move = Tune.MAGNET_PULL_SPEED * dt
            pantry.forEachNear(hx, hy, pull) { i ->
                if (pantry.live[i] && pantry.kind(i) != Morsel.FLASK) {
                    val d = Mathx.dist(hx, hy, pantry.x[i], pantry.y[i])
                    if (d < pull && d > 1f) {
                        val t = minOf(1f, move / d)
                        pantry.relocate(i, pantry.x[i] + (hx - pantry.x[i]) * t, pantry.y[i] + (hy - pantry.y[i]) * t)
                    }
                }
            }
        }
        val reach = s.eatReach
        pantry.forEachNear(hx, hy, reach) { i ->
            if (pantry.edible(i, clock) && Mathx.d2(hx, hy, pantry.x[i], pantry.y[i]) < reach * reach) consume(s, i)
        }
    }

    private fun consume(s: Snake, i: Int) {
        val kind = pantry.kind(i)
        when (kind) {
            Morsel.FOOD, Morsel.DROP -> {
                var factor = 1f
                if (s.has(Perk.FEAST10)) factor = Perk.FEAST10.feastFactor
                else if (s.has(Perk.FEAST5)) factor = Perk.FEAST5.feastFactor
                s.mass += pantry.worth[i] * factor
                s.morsels++
            }
            Morsel.COIN -> {
                s.coins++
                if (s.isPlayer) feed.post(Beat.COIN, s.id)
            }
            Morsel.FLASK -> {
                val perk = Perk.ALL[pantry.art[i]]
                s.perks[perk.ordinal] = perk.seconds
                if (s.isPlayer) feed.post(Beat.PERK, s.id).perk = perk
                if (i == megaFlask) megaFlask = -1
            }
        }
        val h = feed.post(Beat.ATE, s.id)
        h.x = pantry.x[i]
        h.y = pantry.y[i]
        h.morsel = kind
        h.art = pantry.art[i]
        h.amount = pantry.worth[i]
        pantry.remove(i)
    }

    private fun upkeep(dt: Float, holdPlayer: Boolean) {
        expiryClock -= dt
        if (expiryClock <= 0f) {
            expiryClock = 0.25f
            for (i in 0 until pantry.capacity) {
                if (pantry.live[i] && pantry.expireAt[i] <= clock) pantry.remove(i)
            }
        }
        var clusters = 0
        while (clusters < Tune.CLUSTERS_PER_STEP && pantry.count(Morsel.FOOD) < Tune.FOOD_TARGET) {
            scatterCluster(ignoreHeads = false)
            clusters++
        }
        if (pantry.count(Morsel.COIN) < Tune.COIN_TARGET) placeCoin()
        val flasks = pantry.count(Morsel.FLASK) - (if (megaFlask >= 0) 1 else 0)
        if (flasks < Tune.FLASK_TARGET) placeFlask(Perk.random(rng), 0f)

        if (!holdPlayer && player.alive) {
            megaClock += dt
            if (megaClock >= Tune.MEGA_FLASK_EVERY) {
                megaClock = 0f
                dropMegaFlask()
            }
        }
    }

    private fun dropMegaFlask() {
        if (megaFlask >= 0) pantry.remove(megaFlask)
        var x = Tune.CENTER
        var y = Tune.CENTER
        for (attempt in 0 until 16) {
            val a = rng.nextFloat() * Mathx.TAU
            val d = Tune.MEGA_FLASK_NEAR + rng.nextFloat() * (Tune.MEGA_FLASK_FAR - Tune.MEGA_FLASK_NEAR)
            x = player.hx + cos(a) * d
            y = player.hy + sin(a) * d
            if (Mathx.dist(x, y, Tune.CENTER, Tune.CENTER) < Tune.ARENA_RADIUS * 0.9f) break
        }
        val r = Mathx.dist(x, y, Tune.CENTER, Tune.CENTER)
        val limit = Tune.ARENA_RADIUS * 0.9f
        if (r > limit) {
            x = Tune.CENTER + (x - Tune.CENTER) * limit / r
            y = Tune.CENTER + (y - Tune.CENTER) * limit / r
        }
        megaFlask = placeFlask(Perk.FEAST10, 0f, x, y)
        val h = feed.post(Beat.MEGA_FLASK, player.id)
        h.x = x
        h.y = y
    }

    private fun scatterCluster(ignoreHeads: Boolean) {
        var cx = Tune.CENTER
        var cy = Tune.CENTER
        for (attempt in 0 until 4) {
            val a = rng.nextFloat() * Mathx.TAU
            val r = sqrt(rng.nextFloat()) * Tune.ARENA_RADIUS * 0.95f
            cx = Tune.CENTER + cos(a) * r
            cy = Tune.CENTER + sin(a) * r
            if (ignoreHeads || clearOfHeads(cx, cy)) break
        }
        val n = Tune.CLUSTER_MIN + rng.nextInt(Tune.CLUSTER_SPREAD)
        for (j in 0 until n) {
            val a = rng.nextFloat() * Mathx.TAU
            val r = sqrt(rng.nextFloat()) * Tune.CLUSTER_RADIUS
            val roll = rng.nextFloat()
            val worth = if (roll < 0.6f) 1f else if (roll < 0.9f) 2f else 4f
            pantry.add(cx + cos(a) * r, cy + sin(a) * r, Morsel.FOOD, rng.nextInt(FOOD_ART), worth,
                clock, 0f, rng.nextFloat() * Mathx.TAU)
        }
    }

    private fun clearOfHeads(x: Float, y: Float): Boolean {
        val lim = Tune.CLUSTER_CLEARANCE * Tune.CLUSTER_CLEARANCE
        for (s in snakes) if (s.alive && Mathx.d2(x, y, s.hx, s.hy) < lim) return false
        return true
    }

    private fun randomInside(scale: Float): FloatArray {
        val a = rng.nextFloat() * Mathx.TAU
        val r = sqrt(rng.nextFloat()) * Tune.ARENA_RADIUS * scale
        return floatArrayOf(Tune.CENTER + cos(a) * r, Tune.CENTER + sin(a) * r)
    }

    private fun placeCoin() {
        val p = randomInside(0.92f)
        pantry.add(p[0], p[1], Morsel.COIN, 0, 0f, clock, 0f, rng.nextFloat() * Mathx.TAU)
    }

    private fun placeFlask(perk: Perk, life: Float, x: Float = Float.NaN, y: Float = Float.NaN): Int {
        val px: Float
        val py: Float
        if (x.isNaN()) {
            val p = randomInside(0.9f)
            px = p[0]
            py = p[1]
        } else {
            px = x
            py = y
        }
        return pantry.add(px, py, Morsel.FLASK, perk.ordinal, 0f, clock, life, rng.nextFloat() * Mathx.TAU)
    }

    private fun respawnBots(dt: Float) {
        crowdClock += dt
        if (crowdClock >= Tune.CROWD_REROLL) {
            crowdClock = 0f
            crowdTarget = Tune.BOTS_LOW + rng.nextInt(Tune.BOTS_HIGH - Tune.BOTS_LOW + 1)
        }
        var living = 0
        for (s in snakes) if (!s.isPlayer && s.alive) living++
        for (s in snakes) {
            if (s.isPlayer || s.alive) continue
            s.respawnIn -= dt
            if (s.respawnIn <= 0f && living < crowdTarget) {
                spawnBot(s, firstWave = false)
                living++
            }
        }
        var total = snakes.size - 1
        while (total < crowdTarget) {
            val s = newBot()
            s.respawnIn = rng.nextFloat() * 2f
            total++
        }
    }

    fun refreshRanking() {
        ranking.clear()
        for (s in snakes) if (s.alive) ranking.add(s)
        ranking.sortByDescending { it.mass }
        val i = ranking.indexOf(player)
        playerRank = if (i >= 0) i + 1 else ranking.size + 1
    }

    companion object {
        const val FOOD_ART = 18
        private const val WARMUP_STEPS = 240
    }
}
