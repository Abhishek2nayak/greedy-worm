package com.greedyworm.snakebattle.sim

import kotlin.math.abs
import kotlin.math.atan2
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

    var camLeft = 0f
    var camRight = 0f
    var camTop = 0f
    var camBottom = 0f

    var clock = 0f
        private set
    var chasers = 0
    var tick = 0
        private set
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
    private var huntClock = 0f
    private val doomed = ArrayList<Snake>()
    private val doomedBy = ArrayList<Snake?>()
    private val doomedAt = ArrayList<Int>()
    private val doomedRam = ArrayList<Float>()
    private val spared = ArrayList<Snake>()
    private val called = ArrayList<Snake>()
    private val tmpPoint = FloatArray(2)

    var mode = Mode.CLASSIC
        private set
    val zone = Zone(rng)
    val redZone = RedZone(rng)
    // The boss worm hunting the player in Classic, by snake id, or -1.
    var bossId = -1
        private set
    private var bossClock = 0f
    var lostToRed = false
        private set
    // Bosses the player has brought down this round.
    var bossKills = 0
        private set
    // Seconds of real play, not counting the warm-up before the countdown ends.
    var playTime = 0f
        private set
    // Time Rush ran out, or Zone Royale has a winner: the round is decided and the world stops.
    var over = false
        private set
    var won = false
        private set
    // The player was lost outside the zone rather than to another worm or the edge.
    var lostToZone = false
        private set
    // Zone Royale: the player's place when they fell, counted from the worms still alive at that moment.
    var placeAtDeath = 0
        private set

    val timeLeft: Float get() = maxOf(0f, mode.seconds - playTime)

    // The circle worms should stay inside: the zone in Zone Royale, the arena's edge otherwise.
    val safeX: Float get() = if (mode == Mode.ZONE_ROYALE) zone.x else Tune.CENTER
    val safeY: Float get() = if (mode == Mode.ZONE_ROYALE) zone.y else Tune.CENTER
    val safeR: Float get() = if (mode == Mode.ZONE_ROYALE) minOf(zone.r, Tune.ARENA_RADIUS) else Tune.ARENA_RADIUS

    val playerGone: Boolean get() = !player.alive

    fun start(name: String, lookId: Int, warmup: Boolean = true, mode: Mode = Mode.CLASSIC, aura: Aura = Aura.NONE) {
        this.mode = mode
        zone.reset()
        redZone.reset()
        bossId = -1
        bossClock = 0f
        bossesSeen = 0
        bossKills = 0
        lostToRed = false
        playTime = 0f
        over = false
        won = false
        lostToZone = false
        snakes.clear()
        ranking.clear()
        pantry.clear()
        feed.clear()
        clock = 0f
        chasers = 0
        tick = 0
        huntClock = 0f
        megaFlask = -1
        megaClock = 0f
        killerName = null
        nextId = 0

        player = Snake(nextId++, name, Look.byId(lookId), true)
        player.aura = aura
        snakes.add(player)
        crowdTarget = if (mode.bots > 0) mode.bots else Tune.BOTS_LOW + rng.nextInt(Tune.BOTS_HIGH - Tune.BOTS_LOW + 1)
        repeat(crowdTarget) { spawnBot(newBot(), firstWave = true) }
        val spot = safeSpot(0f, Tune.PLAYER_ROOM)
        player.spawn(spot[0], spot[1], rng.nextFloat() * Mathx.TAU, 10f)

        while (pantry.count(Morsel.FOOD) < Tune.FOOD_TARGET) scatterCluster(ignoreHeads = true)
        while (pantry.count(Morsel.COIN) < Tune.COIN_TARGET) placeCoin()
        while (pantry.count(Morsel.FLASK) < Tune.FLASK_TARGET) placeFlask(Perk.random(rng), 0f)
        while (pantry.count(Morsel.TREAT) < Tune.TREAT_TARGET) placeTreat()

        if (warmup) repeat(WARMUP_STEPS) { step(Tune.STEP, holdPlayer = true) }
        feed.clear()
        refreshRanking()
    }

    fun step(dt: Float, holdPlayer: Boolean = false) {
        feed.clear()
        if (over) return
        clock += dt
        tick++
        if (!holdPlayer) {
            playTime += dt
            if (mode == Mode.ZONE_ROYALE && zone.step(dt)) feed.post(Beat.ZONE_SHRINK, player.id)
        }
        recruitHunters(dt)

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
        if (mode == Mode.ZONE_ROYALE && !holdPlayer) drainOutsiders(dt)
        if (mode == Mode.CLASSIC && !holdPlayer) {
            runRedZone(dt)
            runBoss(dt)
        }

        upkeep(dt, holdPlayer)
        if (mode != Mode.ZONE_ROYALE) respawnBots(dt)
        if (!holdPlayer) checkFinish()

        rankClock -= dt
        if (rankClock <= 0f) {
            rankClock = Tune.RANK_REFRESH
            refreshRanking()
        }
    }

    // Worms outside the zone shrink each second, and die once there's almost nothing left of them.
    private fun drainOutsiders(dt: Float) {
        for (s in snakes) {
            if (!s.alive || zone.outside(s.hx, s.hy) <= 0f) continue
            s.mass -= (Zone.DRAIN_BASE + s.mass * Zone.DRAIN_SHARE) * dt
            if (s.mass < Zone.DEAD_BELOW) {
                if (s.isPlayer) lostToZone = true
                kill(s, null)
            }
        }
    }

    private fun runRedZone(dt: Float) {
        val z = redZone
        val ev = z.step(dt, player.hx, player.hy, player.radius, player.alive)
        when (ev) {
            RedZone.Event.NONE -> Unit
            RedZone.Event.WARNED -> feed.post(Beat.RED_WARN, player.id).also { it.x = z.x; it.y = z.y }
            RedZone.Event.ARMED -> {
                // Bait: rich food scattered through the circle, so staying a moment longer is tempting.
                for (k in 0 until RedZone.BAIT_PIECES) {
                    val a = rng.nextFloat() * Mathx.TAU
                    val d = sqrt(rng.nextFloat()) * z.r * 0.85f
                    pantry.add(z.x + cos(a) * d, z.y + sin(a) * d, Morsel.DROP, rng.nextInt(FOOD_ART), RedZone.BAIT_WORTH,
                        clock, RedZone.ARMED_SECONDS + 20f, rng.nextFloat() * Mathx.TAU)
                }
                feed.post(Beat.RED_ARMED, player.id)
            }
            RedZone.Event.BLAST -> {
                var caught = 0
                for (s in snakes) {
                    if (!s.alive || s.guarded || !z.insideAt(s.hx, s.hy)) continue
                    if (s.isPlayer) lostToRed = true
                    kill(s, null)
                    caught++
                }
                val h = feed.post(Beat.RED_BLAST, player.id)
                h.x = z.x
                h.y = z.y
                h.amount = caught.toFloat()
            }
        }
    }

    // Every few minutes a giant bot arrives just out of sight and hunts the player. Bringing it down pays a jackpot.
    private fun runBoss(dt: Float) {
        val boss = snakes.getOrNull(bossId)
        if (boss != null && !boss.alive) bossId = -1
        if (bossId >= 0 || !player.alive) return
        bossClock += dt
        if (bossClock < (if (bossesSeen == 0) BOSS_FIRST else BOSS_EVERY)) return
        bossClock = 0f
        val s = snakes.firstOrNull { !it.isPlayer && !it.alive } ?: newBot()
        var x = player.hx
        var y = player.hy
        for (attempt in 0 until 12) {
            val a = rng.nextFloat() * Mathx.TAU
            val d = Tune.SPAWN_OUT_OF_SIGHT + rng.nextFloat() * 700f
            x = player.hx + cos(a) * d
            y = player.hy + sin(a) * d
            if (Mathx.dist(x, y, Tune.CENTER, Tune.CENTER) < Tune.ARENA_RADIUS * 0.85f) break
        }
        s.name = BOSS_NAMES[rng.nextInt(BOSS_NAMES.size)]
        s.look = Look.byId(BOSS_LOOKS[rng.nextInt(BOSS_LOOKS.size)])
        s.pilot?.respawn()
        s.spawn(x, y, atan2(player.hy - y, player.hx - x), minOf(BOSS_MAX_MASS, maxOf(BOSS_MIN_MASS, player.mass * BOSS_FACTOR)))
        s.pilot?.hunt(this, BOSS_HUNT)
        bossId = s.id
        bossesSeen++
        val h = feed.post(Beat.BOSS_IN, s.id)
        h.label = s.name
    }

    private var bossesSeen = 0

    private fun checkFinish() {
        when (mode) {
            Mode.CLASSIC -> Unit
            Mode.TIME_RUSH -> if (playTime >= mode.seconds) {
                refreshRanking()
                over = true
                won = player.alive && playerRank == 1
            }
            Mode.ZONE_ROYALE -> {
                var bots = 0
                for (s in snakes) if (s.alive && !s.isPlayer) bots++
                if (player.alive && bots == 0) {
                    refreshRanking()
                    over = true
                    won = true
                }
            }
        }
    }

    // Test builds: jumps the round's clock forward, moving the zone with it.
    fun debugSkip(seconds: Float) {
        if (mode == Mode.CLASSIC) {
            redZone.skip(seconds)
            bossClock += seconds
        }
        var left = seconds
        while (left > 0f) {
            val d = minOf(left, 0.5f)
            playTime += d
            if (mode == Mode.ZONE_ROYALE && zone.step(d)) feed.post(Beat.ZONE_SHRINK, player.id)
            left -= d
        }
    }

    // Worms still alive in Zone Royale, the player included if alive.
    fun survivors(): Int {
        var n = 0
        for (s in snakes) if (s.alive) n++
        return n
    }

    fun revivePlayer() {
        val keep = player.mass * Tune.REVIVE_KEEP
        val spot = safeSpot(0f, Tune.PLAYER_ROOM)
        player.revive(spot[0], spot[1], rng.nextFloat() * Mathx.TAU, keep)
        killerName = null
        lostToZone = false
        lostToRed = false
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
        val spot = safeSpot(if (firstWave) 0f else Tune.SPAWN_OUT_OF_SIGHT)
        val u = rng.nextFloat()
        // A ranked round is a fair race: everyone starts about the player's size instead of joining a world of giants.
        val mass = when {
            mode != Mode.CLASSIC -> 10f + u * u * 40f
            firstWave -> 10f + u * u * u * 12_000f
            else -> 10f + u * u * u * u * 3_000f
        }
        s.name = Nicknames.make(rng)
        s.look = Look.wild(rng)
        // A few bots show off a glow, so players see what Glow FX look like in a real round.
        s.aura = if (rng.nextFloat() < 0.12f) Aura.values()[1 + rng.nextInt(Aura.values().size - 1)] else Aura.NONE
        s.pilot?.respawn()
        s.spawn(spot[0], spot[1], rng.nextFloat() * Mathx.TAU, mass)
    }

    private fun safeSpot(awayFromPlayer: Float, room: Float = 0f): FloatArray {
        val out = tmpPoint
        repeat(24) {
            val a = rng.nextFloat() * Mathx.TAU
            val r = sqrt(rng.nextFloat()) * safeR * 0.85f
            val x = safeX + cos(a) * r
            val y = safeY + sin(a) * r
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
        doomedAt.clear()
        doomedRam.clear()
        spared.clear()
        for (s in snakes) {
            if (!s.alive) continue
            val hx = s.noseX
            val hy = s.noseY
            val pastRim = Mathx.dist(hx, hy, Tune.CENTER, Tune.CENTER) + s.radius * 0.2f > Tune.ARENA_RADIUS
            if (s.guarded) {
                if (pastRim) s.pushInside(Tune.ARENA_RADIUS - s.radius * 0.6f)
                continue
            }
            if (pastRim) {
                doomed.add(s)
                doomedBy.add(null)
                doomedAt.add(-1)
                doomedRam.add(0f)
                continue
            }
            var nearest = -1
            var nearestD2 = Float.MAX_VALUE
            bodies.forEachNear(hx, hy, s.radius + bodies.widest) { k ->
                if (bodies.owner[k] !== s) {
                    val lim = (s.radius + bodies.pr[k]) * Tune.HIT_FACTOR
                    val d2 = Mathx.d2(hx, hy, bodies.px[k], bodies.py[k])
                    if (d2 < lim * lim && d2 < nearestD2) {
                        nearest = k
                        nearestD2 = d2
                    }
                }
            }
            if (nearest < 0) continue
            doomed.add(s)
            doomedBy.add(bodies.owner[nearest])
            doomedAt.add(bodies.part[nearest])
            val d = sqrt(nearestD2).coerceAtLeast(1e-3f)
            doomedRam.add(((bodies.px[nearest] - hx) * cos(s.heading) + (bodies.py[nearest] - hy) * sin(s.heading)) / d)
        }
        pairHeadOns()
        for (i in doomed.indices) {
            val s = doomed[i]
            val by = doomedBy[i] ?: continue
            val j = doomed.indexOf(by)
            if (j >= 0 && doomedBy[j] === s && keeps(s, i, by, j)) spared.add(s)
        }
    }

    // A wider worm's snout sits further ahead, so in a head-on it touches the other head a step before the other
    // touches it back. When a nose struck a head whose own nose is that snout gap short of contact, the struck worm is
    // counted as crashing too, so keeps() settles it like any other head-on.
    private fun pairHeadOns() {
        val n = doomed.size
        for (i in 0 until n) {
            if (doomedAt[i] != 0) continue
            val s = doomed[i]
            val o = doomedBy[i] ?: continue
            if (!o.alive || o.guarded || o in doomed) continue
            val lim = (s.radius + o.radius) * Tune.HIT_FACTOR + abs(s.radius - o.radius) * Tune.SNOUT
            val d2 = Mathx.d2(o.noseX, o.noseY, s.hx, s.hy)
            if (d2 >= lim * lim) continue
            val d = sqrt(d2).coerceAtLeast(1e-3f)
            doomed.add(o)
            doomedBy.add(s)
            doomedAt.add(0)
            doomedRam.add(((s.hx - o.noseX) * cos(o.heading) + (s.hy - o.noseY) * sin(o.heading)) / d)
        }
    }

    // Both heads hit each other this step. At fault, in order: whoever struck further down the other's body,
    // whoever was driving more squarely into the contact, the lighter worm.
    private fun keeps(a: Snake, i: Int, b: Snake, j: Int): Boolean = when {
        doomedAt[i] != doomedAt[j] -> doomedAt[i] < doomedAt[j]
        doomedRam[i] != doomedRam[j] -> doomedRam[i] < doomedRam[j]
        a.mass != b.mass -> a.mass > b.mass
        else -> a.id < b.id
    }

    private fun settleCrashes() {
        for (i in doomed.indices) {
            val s = doomed[i]
            if (!s.alive || s in spared) continue
            kill(s, doomedBy[i])
        }
    }

    private fun kill(s: Snake, by: Snake?) {
        // One piece on every segment, spread across the body's width, so a big worm leaves an unbroken trail of food in
        // its own shape instead of scattered pellets a body-width apart.
        val pieces = s.length.coerceIn(8, Tune.MAX_SEGMENTS)
        val each = maxOf(1f, s.mass * Tune.DROP_SHARE / pieces)
        for (placed in 0 until pieces) {
            val idx = minOf(placed, s.length - 1)
            val jx = (rng.nextFloat() - 0.5f) * s.radius * 1.8f
            val jy = (rng.nextFloat() - 0.5f) * s.radius * 1.8f
            pantry.add(s.bx[idx] + jx, s.by[idx] + jy, Morsel.DROP, rng.nextInt(FOOD_ART), each, clock,
                Tune.DROP_LIFE_MIN + rng.nextFloat() * Tune.DROP_LIFE_SPREAD, rng.nextFloat() * Mathx.TAU)
        }

        val f = feed.post(Beat.FELL, s.id)
        f.other = by?.id ?: -1
        f.x = s.hx
        f.y = s.hy
        f.amount = s.mass

        if (s.id == bossId) {
            bossId = -1
            if (by != null && by.isPlayer) {
                by.coins += BOSS_COINS
                bossKills++
                feed.post(Beat.BOSS_DOWN, by.id).label = s.name
            }
        }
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
            placeAtDeath = survivors()
            if (by != null) {
                lostToZone = false
                lostToRed = false
            }
            killerName = by?.name
            val h = feed.post(Beat.PLAYER_FELL, s.id)
            h.label = by?.name ?: ""
        }
        callToCorpse(s)
        if (by != null && by.isPlayer && !s.isPlayer) revenge(s)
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
        // Eat along the whole head, not just around its centre: a long-snouted skin reaches as far as its snout.
        val reach = s.eatReach
        val snout = s.look.snout * s.radius
        val fx = cos(s.heading)
        val fy = sin(s.heading)
        pantry.forEachNear(hx + fx * snout * 0.5f, hy + fy * snout * 0.5f, reach + snout * 0.5f) { i ->
            if (!pantry.edible(i, clock)) return@forEachNear
            val px = pantry.x[i] - hx
            val py = pantry.y[i] - hy
            val along = if (snout > 0f) Mathx.clamp(px * fx + py * fy, 0f, snout) else 0f
            val dx = px - fx * along
            val dy = py - fy * along
            if (dx * dx + dy * dy < reach * reach) consume(s, i)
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
                s.eaten += pantry.worth[i] * factor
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
            Morsel.TREAT -> {
                val t = Treat.ALL[pantry.art[i]]
                var factor = 1f
                if (s.has(Perk.FEAST10)) factor = Perk.FEAST10.feastFactor
                else if (s.has(Perk.FEAST5)) factor = Perk.FEAST5.feastFactor
                s.mass += t.worth * factor
                s.eaten += t.worth * factor
                s.morsels++
                s.coins += t.coins
                t.perk?.let { s.perks[it.ordinal] = maxOf(s.perks[it.ordinal], t.perkSeconds) }
                val surprise = if (t == Treat.MYSTERY) Perk.random(rng) else null
                surprise?.let { s.perks[it.ordinal] = maxOf(s.perks[it.ordinal], it.seconds) }
                if (t == Treat.CHILI_BOMB) burst(pantry.x[i], pantry.y[i], s.radius)
                if (s.isPlayer) {
                    val h = feed.post(Beat.TREAT, s.id)
                    h.art = t.ordinal
                    h.perk = surprise
                }
            }
        }
        val h = feed.post(Beat.ATE, s.id)
        h.x = pantry.x[i]
        h.y = pantry.y[i]
        h.morsel = kind
        h.art = pantry.art[i]
        h.amount = pantry.worth[i]
        pantry.remove(i)
        s.pilot?.ate()
    }

    // A ring of short-lived food a few body widths out, so the eater has to sweep round to collect it.
    private fun burst(x: Float, y: Float, radius: Float) {
        val ring = maxOf(160f, radius * 4f)
        for (k in 0 until BURST_PIECES) {
            val a = k * Mathx.TAU / BURST_PIECES + rng.nextFloat() * 0.3f
            val r = ring * (0.6f + rng.nextFloat() * 0.6f)
            val px = x + cos(a) * r
            val py = y + sin(a) * r
            if (Mathx.dist(px, py, Tune.CENTER, Tune.CENTER) > Tune.ARENA_RADIUS - BURST_RIM) continue
            pantry.add(px, py, Morsel.DROP, rng.nextInt(FOOD_ART), BURST_WORTH, clock,
                Tune.DROP_LIFE_MIN, rng.nextFloat() * Mathx.TAU)
        }
    }

    // The nearest bot hunts first, bullies counted as half as far; the player gets a grace period after joining.
    private fun recruitHunters(dt: Float) {
        huntClock -= dt
        if (huntClock > 0f) return
        huntClock = Tune.HUNT_RECRUIT_EVERY
        val p = player
        if (!p.alive || p.aliveFor < Tune.CHASE_GRACE) return
        while (chasers < Tune.CHASERS_MAX) {
            val s = nearestBot(p.hx, p.hy, Float.MAX_VALUE, allowGluttons = true) ?: return
            s.pilot!!.hunt(this, Float.MAX_VALUE)
        }
    }

    // A bot near one the player just killed takes up the chase for a while, one over the usual hunter count.
    private fun revenge(dead: Snake) {
        if (chasers >= Tune.CHASERS_MAX + Tune.REVENGE_EXTRA) return
        val s = nearestBot(dead.hx, dead.hy, Tune.REVENGE_RANGE, allowGluttons = false, skip = dead) ?: return
        s.pilot!!.hunt(this, Tune.REVENGE_SECONDS)
    }

    private fun nearestBot(x: Float, y: Float, range: Float, allowGluttons: Boolean, skip: Snake? = null): Snake? {
        var best: Snake? = null
        var bestScore = range * range
        for (s in snakes) {
            val pilot = s.pilot ?: continue
            if (!s.alive || s === skip || pilot.hunting) continue
            if (!allowGluttons && pilot.kind == Pilot.Kind.GLUTTON) continue
            var score = Mathx.d2(x, y, s.hx, s.hy)
            if (score > range * range) continue
            if (pilot.kind == Pilot.Kind.BULLY) score *= 0.25f
            if (pilot.sharp) score *= 0.5f
            if (score < bestScore) {
                bestScore = score
                best = s
            }
        }
        return best
    }

    // Worms whose boxes touch a square around the fallen head are sorted by distance and the nearest few (the
    // fallen one among them) turn toward it.
    private fun callToCorpse(dead: Snake) {
        val hx = dead.hx
        val hy = dead.hy
        val half = Tune.CORPSE_CALL
        called.clear()
        for (o in snakes) {
            if (!o.alive) continue
            if (o.boxMaxX < hx - half || o.boxMinX > hx + half || o.boxMaxY < hy - half || o.boxMinY > hy + half) continue
            called.add(o)
        }
        called.sortBy { Mathx.d2(it.hx, it.hy, hx, hy) }
        for (i in 0 until minOf(Tune.CORPSE_CALLED, called.size)) {
            val o = called[i]
            if (o === dead) continue
            o.pilot?.rushTo(o, hx, hy)
        }
    }

    private fun upkeep(dt: Float, holdPlayer: Boolean) {
        expiryClock -= dt
        if (expiryClock <= 0f) {
            expiryClock = 0.25f
            pantry.sweepExpired(clock)
        }
        var clusters = 0
        while (clusters < Tune.CLUSTERS_PER_STEP && pantry.count(Morsel.FOOD) < Tune.FOOD_TARGET) {
            scatterCluster(ignoreHeads = false)
            clusters++
        }
        if (pantry.count(Morsel.COIN) < Tune.COIN_TARGET) placeCoin()
        val flasks = pantry.count(Morsel.FLASK) - (if (megaFlask >= 0) 1 else 0)
        if (flasks < Tune.FLASK_TARGET) placeFlask(Perk.random(rng), 0f)
        if (pantry.count(Morsel.TREAT) < Tune.TREAT_TARGET) placeTreat()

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
        for (attempt in 0 until 8) {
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
        val sight = Tune.FOOD_OUT_OF_SIGHT
        return !player.alive || Mathx.d2(x, y, player.hx, player.hy) >= sight * sight
    }

    private fun randomInside(scale: Float): FloatArray {
        val a = rng.nextFloat() * Mathx.TAU
        val r = sqrt(rng.nextFloat()) * Tune.ARENA_RADIUS * scale
        tmpPoint[0] = Tune.CENTER + cos(a) * r
        tmpPoint[1] = Tune.CENTER + sin(a) * r
        return tmpPoint
    }

    private fun placeCoin() {
        val p = randomInside(0.92f)
        pantry.add(p[0], p[1], Morsel.COIN, 0, 0f, clock, 0f, rng.nextFloat() * Mathx.TAU)
    }

    private fun placeTreat() {
        val t = Treat.random(rng)
        val p = randomInside(0.92f)
        pantry.add(p[0], p[1], Morsel.TREAT, t.ordinal, t.worth, clock, 0f, rng.nextFloat() * Mathx.TAU)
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
        ranking.sortWith(MASS_DESC)
        val i = ranking.indexOf(player)
        playerRank = if (i >= 0) i + 1 else ranking.size + 1
    }

    private object MASS_DESC : Comparator<Snake> {
        override fun compare(a: Snake, b: Snake): Int = b.mass.compareTo(a.mass)
    }

    fun updateCamera(left: Float, right: Float, top: Float, bottom: Float) {
        camLeft = left
        camRight = right
        camTop = top
        camBottom = bottom
    }

    private fun nearCamera(s: Snake): Boolean {
        val pad = CAM_PAD
        return s.hx + pad >= camLeft && s.hx - pad <= camRight &&
                s.hy + pad >= camTop && s.hy - pad <= camBottom
    }

    companion object {
        private const val CAM_PAD = 2000f
        const val FOOD_ART = 20
        const val BURST_PIECES = 24
        const val BURST_WORTH = 6f
        const val BURST_RIM = 60f
        private const val WARMUP_STEPS = 240
        const val BOSS_FIRST = 100f
        const val BOSS_EVERY = 160f
        const val BOSS_HUNT = 75f
        const val BOSS_MIN_MASS = 2500f
        const val BOSS_FACTOR = 5f
        const val BOSS_COINS = 100
        const val BOSS_MAX_MASS = 30_000f
        private val BOSS_NAMES = arrayOf("BOSS Kaal", "BOSS Raavan", "BOSS Titan", "BOSS Bhaukaal", "BOSS Dracula")
        // Only skins from Look.READY: a boss wearing a half-finished skin is the worm the player stares at longest.
        private val BOSS_LOOKS = intArrayOf(40, 43, 44, 45, 36)
    }
}
