package com.greedyworm.snakebattle.sim

import org.junit.Assert.assertTrue
import org.junit.Test

class BalanceProbe {
    @Test
    fun botsDieAtAPlayableRate() {
        val a = Arena(1L)
        a.start("Probe", 0)
        val p = a.player
        p.guard = 1e9f
        var falls = 0
        val minutes = 3
        repeat(60 * 60 * minutes) { f ->
            if (f % 240 == 0) {
                p.aim = Mathx.heading(p.hx, p.hy, Tune.CENTER, Tune.CENTER) + (a.rng.nextFloat() - 0.5f) * 2.5f
            }
            a.step(Tune.STEP)
            for (h in a.feed) if (h.beat == Beat.FELL && h.who != p.id) falls++
        }
        val perMinute = falls / minutes
        println("BALANCE bot deaths per minute = $perMinute")
        assertTrue("deaths/min $perMinute", perMinute in 5..30)
    }

    // One match is too chaotic to judge density by, so this averages several.
    @Test
    fun thereIsAlwaysFoodOnScreen() {
        var seen = 0L
        var samples = 0
        var empty = 0
        for (seed in 1L..4L) {
            val a = Arena(seed)
            a.start("Probe", 0)
            val p = a.player
            p.guard = 1e9f
            repeat(60 * 90) { f ->
                if (f % 240 == 0) {
                    p.aim = Mathx.heading(p.hx, p.hy, Tune.CENTER, Tune.CENTER) + (a.rng.nextFloat() - 0.5f) * 2.5f
                }
                a.step(Tune.STEP)
                if (f % 30 == 0) {
                    var n = 0
                    a.pantry.forEachNear(p.hx, p.hy, 520f) { i ->
                        if (a.pantry.live[i] && a.pantry.kind(i) == Morsel.FOOD &&
                            kotlin.math.abs(a.pantry.x[i] - p.hx) < 510f && kotlin.math.abs(a.pantry.y[i] - p.hy) < 230f) n++
                    }
                    seen += n
                    samples++
                    if (n == 0) empty++
                }
            }
        }
        val avg = seen / samples
        println("BALANCE food on screen = $avg, empty screens = ${empty * 100 / samples}%")
        assertTrue("food on screen $avg", avg in 7..14)
        assertTrue("empty screens $empty of $samples", empty * 20 <= samples)
    }
}
