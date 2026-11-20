package com.greedyworm.snakebattle

import com.greedyworm.snakebattle.ui.SpinRules
import org.junit.Assert.*
import org.junit.Test

class SpinRulesTest {
    @Test fun aClaimCannotBeRepeatedTodayOrByMovingTheDateBack() {
        assertTrue(SpinRules.available(20261115, 0))
        assertFalse(SpinRules.available(20261115, 20261115))
        assertFalse(SpinRules.available(20261114, 20261115))
        assertTrue(SpinRules.available(20261116, 20261115))
        assertTrue(SpinRules.available(20270101, 20261231))
    }

    @Test fun eachPrizeLandsExactlyUnderTheFixedPointer() {
        for (i in SpinRules.rewards.indices) {
            // Segment i is centred 45*i degrees clockwise from the top.
            val position = (i * 45f + SpinRules.landingAngle(i)) % 360f
            assertEquals(0f, position, 0.0001f)
            assertTrue(SpinRules.reward(i) in 25..500)
        }
        assertEquals(8, SpinRules.rewards.toSet().size)
    }

    @Test(expected = IllegalArgumentException::class)
    fun anInvalidRewardCannotBeAnimatedAsARealPrize() { SpinRules.landingAngle(8) }
}
