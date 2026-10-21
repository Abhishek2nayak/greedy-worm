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
}
