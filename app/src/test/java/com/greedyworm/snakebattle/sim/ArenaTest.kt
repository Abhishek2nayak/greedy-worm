package com.greedyworm.snakebattle.sim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ArenaTest {

    private fun quietArena(seed: Long = 7L): Arena {
        val a = Arena(seed)
        a.start("Tester", 0, warmup = false)
        for (s in a.snakes) {
            if (s.isPlayer) continue
            s.perish()
            s.respawnIn = 1e6f
        }
        a.player.guard = 0f
        return a
    }

    private fun steps(a: Arena, seconds: Float) {
        repeat((seconds / Tune.STEP).toInt()) { a.step(Tune.STEP) }
    }

    @Test
    fun growingMassMakesTheSnakeLongerAndWider() {
        val s = Snake(1, "g", Look.byId(0), false)
        s.spawn(Tune.CENTER, Tune.CENTER, 0f, 10f)
        val len0 = s.length
        val r0 = s.radius
        s.mass = 5000f
        repeat(300) { s.advance(Tune.STEP) }
        assertTrue(s.length > len0 + 50)
        assertTrue(s.radius > r0 * 1.8f)
        assertTrue(s.length <= Tune.MAX_SEGMENTS)
    }

    @Test
    fun bodyTrailsTheHeadAtEvenSpacing() {
        val s = Snake(1, "t", Look.byId(0), false)
        s.spawn(Tune.CENTER, Tune.CENTER, 0f, 400f)
        repeat(180) {
            s.aim = s.heading + 0.02f
            s.advance(Tune.STEP)
        }
        val gap = Tune.spacing(s.radius)
        for (i in 1 until s.length) {
            val d = Mathx.dist(s.bx[i], s.by[i], s.bx[i - 1], s.by[i - 1])
            assertEquals("segment $i", gap, d, gap * 0.15f)
        }
    }

    @Test
    fun suddenGrowthNeverBunchesTheTail() {
        val s = Snake(1, "g", Look.byId(0), false)
        s.spawn(Tune.CENTER, Tune.CENTER, 0f, 10f)
        s.mass = 5000f
        repeat(300) {
            s.advance(Tune.STEP)
            val gap = Tune.spacing(s.radius)
            for (i in 1 until s.length) {
                val d = Mathx.dist(s.bx[i], s.by[i], s.bx[i - 1], s.by[i - 1])
                assertTrue("segment $i of ${s.length} at $d", d > gap * 0.5f)
            }
        }
    }

    @Test
    fun wormsKeepTheirWidthToTheTail() {
        val s = Snake(1, "t", Look.byId(0), false)
        s.spawn(Tune.CENTER, Tune.CENTER, 0f, 800f)
        assertEquals(s.radius, s.radiusAt(0), 1e-3f)
        assertEquals(s.radius, s.radiusAt(s.length / 2), 1e-3f)
        assertEquals(s.radius, s.radiusAt(s.length - 1), 1e-3f)
    }

    @Test
    fun aShieldSurvivesRunningIntoABody() {
        val a = quietArena()
        val bot = a.snakes.first { !it.isPlayer }
        bot.spawn(Tune.CENTER, Tune.CENTER, Mathx.PI / 2, 600f)
        bot.guard = 0f
        bot.respawnIn = 1e6f
        bot.pilot = null
        val p = a.player
        p.spawn(Tune.CENTER - 300f, Tune.CENTER - 40f, 0f, 10f)
        p.guard = 0f
        p.perks[Perk.SHIELD.ordinal] = 10f
        repeat(240) {
            p.aim = 0f
            bot.aim = Mathx.PI / 2
            a.step(Tune.STEP)
        }
        assertTrue(p.alive)
        assertTrue(bot.alive)
    }

    @Test
    fun aShieldGlancesOffTheEdge() {
        val a = quietArena()
        val p = a.player
        p.spawn(Tune.CENTER + Tune.ARENA_RADIUS - 150f, Tune.CENTER, 0f, 10f)
        p.guard = 0f
        p.perks[Perk.SHIELD.ordinal] = 10f
        repeat(120) {
            p.aim = 0f
            a.step(Tune.STEP)
            assertTrue(Mathx.dist(p.hx, p.hy, Tune.CENTER, Tune.CENTER) < Tune.ARENA_RADIUS)
        }
        assertTrue(p.alive)
    }

    @Test
    fun treatsFeedAndGrantTheirPower() {
        val a = quietArena()
        val p = a.player
        p.spawn(Tune.CENTER, Tune.CENTER, 0f, 100f)
        p.guard = 1e6f
        val before = p.mass
        a.pantry.add(p.hx + 5f, p.hy, Morsel.TREAT, Treat.FISH.ordinal, Treat.FISH.worth, a.clock - 1f, 0f, 0f)
        a.step(Tune.STEP)
        assertEquals(before + Treat.FISH.worth, p.mass, 0.5f)
        assertTrue(p.has(Perk.AGILITY))
        var told = false
        for (h in a.feed) if (h.beat == Beat.TREAT) told = true
        assertTrue(told)
    }

    @Test
    fun goldenEggsPayCoins() {
        val a = quietArena()
        val p = a.player
        p.spawn(Tune.CENTER, Tune.CENTER, 0f, 100f)
        p.guard = 1e6f
        a.pantry.add(p.hx + 5f, p.hy, Morsel.TREAT, Treat.EGG.ordinal, Treat.EGG.worth, a.clock - 1f, 0f, 0f)
        a.step(Tune.STEP)
        assertEquals(Treat.EGG.coins, p.coins)
    }

    @Test
    fun theArenaIsStockedWithPowerUpsAndTreats() {
        val a = quietArena()
        assertTrue(a.pantry.count(Morsel.FLASK) >= Tune.FLASK_TARGET)
        assertEquals(Tune.TREAT_TARGET, a.pantry.count(Morsel.TREAT))
    }

    @Test
    fun runningIntoAnotherBodyIsFatal() {
        val a = quietArena()
        val bot = a.snakes.first { !it.isPlayer }
        bot.spawn(Tune.CENTER, Tune.CENTER, Mathx.PI / 2, 600f)
        bot.guard = 0f
        bot.respawnIn = 1e6f
        val p = a.player
        p.spawn(Tune.CENTER - 300f, Tune.CENTER - 40f, 0f, 10f)
        p.guard = 0f
        var fell = false
        repeat(240) {
            p.aim = 0f
            bot.aim = Mathx.PI / 2
            a.step(Tune.STEP)
            for (h in a.feed) if (h.beat == Beat.PLAYER_FELL) fell = true
        }
        assertTrue(fell)
        assertFalse(p.alive)
        assertEquals(bot.name, a.killerName)
        assertEquals(1, bot.kills)
    }

    @Test
    fun aHeadOnCrashKillsOnlyTheLighterWorm() {
        val a = quietArena()
        val bot = a.snakes.first { !it.isPlayer }
        val p = a.player
        p.spawn(Tune.CENTER - 150f, Tune.CENTER, 0f, 300f)
        bot.spawn(Tune.CENTER + 150f, Tune.CENTER, Mathx.PI, 900f)
        p.guard = 0f
        bot.guard = 0f
        bot.respawnIn = 1e6f
        bot.pilot = null
        repeat(120) {
            p.aim = 0f
            bot.aim = Mathx.PI
            a.step(Tune.STEP)
        }
        assertFalse(p.alive)
        assertTrue(bot.alive)
        assertEquals(bot.name, a.killerName)
    }

    @Test
    fun cuttingAcrossInFrontKillsTheChaser() {
        val a = quietArena()
        val bot = a.snakes.first { !it.isPlayer }
        val p = a.player
        p.spawn(Tune.CENTER - 120f, Tune.CENTER, 0f, 300f)
        bot.spawn(Tune.CENTER, Tune.CENTER - 60f, Mathx.PI / 2, 300f)
        p.guard = 0f
        bot.guard = 0f
        bot.respawnIn = 1e6f
        bot.pilot = null
        repeat(180) {
            if (p.alive) p.aim = 0f
            bot.aim = Mathx.PI / 2
            a.step(Tune.STEP)
        }
        assertFalse(p.alive)
        assertTrue(bot.alive)
        assertEquals(bot.name, a.killerName)
    }

    @Test
    fun crossingPathsAlwaysEndsInADeath() {
        for (lead in listOf(30f, 45f, 60f, 90f, 130f, 180f)) {
            val a = quietArena()
            val bot = a.snakes.first { !it.isPlayer }
            val p = a.player
            p.spawn(Tune.CENTER - 200f, Tune.CENTER, 0f, 300f)
            bot.spawn(Tune.CENTER, Tune.CENTER - 200f + lead, Mathx.PI / 2, 300f)
            p.guard = 0f
            bot.guard = 0f
            bot.respawnIn = 1e6f
            bot.pilot = null
            repeat(240) {
                p.aim = 0f
                bot.aim = Mathx.PI / 2
                a.step(Tune.STEP)
            }
            assertFalse("lead $lead", p.alive)
        }
    }

    @Test
    fun aHeadVisiblyInsideABodyDies() {
        val a = quietArena()
        val bot = a.snakes.first { !it.isPlayer }
        val p = a.player
        bot.spawn(Tune.CENTER, Tune.CENTER, Mathx.PI / 2, 300f)
        bot.guard = 0f
        bot.respawnIn = 1e6f
        bot.pilot = null
        val k = bot.length / 2
        val inside = (p.radius + bot.radius) * 0.7f
        p.spawn(bot.bx[k] - inside, bot.by[k], Mathx.PI, 300f)
        p.guard = 0f
        a.step(Tune.STEP)
        assertFalse(p.alive)
        assertEquals(bot.name, a.killerName)
    }

    @Test
    fun theEdgeIsFatal() {
        val a = quietArena()
        val p = a.player
        p.spawn(Tune.CENTER + Tune.ARENA_RADIUS - 150f, Tune.CENTER, 0f, 10f)
        p.guard = 0f
        steps(a, 2f)
        assertFalse(p.alive)
        assertEquals(null, a.killerName)
    }

    @Test
    fun aDeathLeavesMostOfTheMassAsDrops() {
        val a = quietArena()
        val p = a.player
        p.spawn(Tune.CENTER + Tune.ARENA_RADIUS - 200f, Tune.CENTER, 0f, 2000f)
        p.guard = 0f
        val before = a.pantry.count(Morsel.DROP)
        val mass = p.mass
        steps(a, 1.5f)
        assertFalse(p.alive)
        var worth = 0f
        for (i in 0 until a.pantry.capacity) {
            if (a.pantry.live[i] && a.pantry.kind(i) == Morsel.DROP) worth += a.pantry.worth[i]
        }
        assertTrue(a.pantry.count(Morsel.DROP) > before + 5)
        assertEquals(mass * Tune.DROP_SHARE, worth, mass * 0.15f)
    }

    @Test
    fun foodIsToppedBackUp() {
        val a = quietArena()
        val p = a.player
        var removed = 0
        for (i in 0 until a.pantry.capacity) {
            if (removed < 1500 && a.pantry.live[i] && a.pantry.kind(i) == Morsel.FOOD) {
                a.pantry.remove(i)
                removed++
            }
        }
        p.guard = 1e6f
        repeat(600) {
            p.aim = p.heading + 0.03f
            a.step(Tune.STEP)
        }
        assertTrue(a.pantry.count(Morsel.FOOD) >= Tune.FOOD_TARGET - 20)
    }

    @Test
    fun feastPerksMultiplyFood() {
        val a = quietArena()
        val p = a.player
        p.spawn(Tune.CENTER, Tune.CENTER, 0f, 100f)
        p.guard = 1e6f
        p.perks[Perk.FEAST10.ordinal] = Perk.FEAST10.seconds
        val before = p.mass
        a.pantry.add(p.hx + 5f, p.hy, Morsel.FOOD, 0, 2f, a.clock - 1f, 0f, 0f)
        a.step(Tune.STEP)
        assertEquals(before + 20f, p.mass, 1.5f)
    }

    @Test
    fun foodTouchingTheHeadIsEaten() {
        val a = quietArena()
        val p = a.player
        p.spawn(Tune.CENTER, Tune.CENTER, 0f, 10f)
        p.guard = 1e6f
        val touching = p.radius * 1.08f + 22f
        val i = a.pantry.add(p.hx, p.hy + touching, Morsel.FOOD, 0, 1f, a.clock - 1f, 0f, 0f)
        val before = p.mass
        a.step(Tune.STEP)
        assertFalse(a.pantry.live[i])
        assertTrue(p.mass > before)
    }

    @Test
    fun aLongSnoutEatsAlongItsWholeLength() {
        for (look in listOf(Look.byId(0), Look.byId(10))) {
            val a = quietArena()
            val p = a.player
            p.look = look
            p.spawn(Tune.CENTER, Tune.CENTER, 0f, 10f)
            p.guard = 1e6f
            val r = p.radius
            val beside = a.pantry.add(p.hx + r * 2.2f, p.hy + p.eatReach * 0.9f, Morsel.FOOD, 0, 1f, a.clock - 1f, 0f, 0f)
            val behind = a.pantry.add(p.hx - p.eatReach * 1.1f, p.hy, Morsel.FOOD, 0, 1f, a.clock - 1f, 0f, 0f)
            p.aim = 0f
            a.step(Tune.STEP)
            assertEquals("snout ${look.snout}", look.snout == 0f, a.pantry.live[beside])
            assertTrue(a.pantry.live[behind])
        }
    }

    @Test
    fun megaFlaskAppearsNearThePlayerEveryTwoMinutes() {
        val a = quietArena()
        val p = a.player
        p.guard = 1e6f
        var seenAt = -1f
        var dist = 0f
        repeat(((Tune.MEGA_FLASK_EVERY + 1f) / Tune.STEP).toInt()) {
            p.aim = Mathx.heading(p.hx, p.hy, Tune.CENTER, Tune.CENTER) + 1.2f
            a.step(Tune.STEP)
            for (h in a.feed) if (h.beat == Beat.MEGA_FLASK && seenAt < 0f) {
                seenAt = a.clock
                dist = Mathx.dist(h.x, h.y, p.hx, p.hy)
            }
        }
        assertTrue(seenAt > 0f)
        assertEquals(Tune.MEGA_FLASK_EVERY, seenAt, 0.5f)
        assertTrue(dist in 900f..2600f)
        assertTrue(a.megaFlask >= 0)
        assertEquals(Perk.FEAST10.ordinal, a.pantry.art[a.megaFlask])
    }

    @Test
    fun nicknamesAreOurOwnStyle() {
        val rng = Random(3)
        repeat(500) {
            val n = Nicknames.make(rng)
            assertTrue(n.isNotBlank())
            assertFalse(n.startsWith("Player"))
        }
    }

    @Test
    fun aFullArenaRunsAndKeepsItsCrowd() {
        val a = Arena(11L)
        a.start("Tester", 1)
        a.player.guard = 1e6f
        repeat(60 * 30) {
            a.player.aim = a.player.heading + 0.02f
            a.step(Tune.STEP)
        }
        val alive = a.snakes.count { it.alive && !it.isPlayer }
        assertTrue("alive bots $alive", alive >= Tune.BOTS_LOW - 15)
        assertNotNull(a.leader())
    }
}
