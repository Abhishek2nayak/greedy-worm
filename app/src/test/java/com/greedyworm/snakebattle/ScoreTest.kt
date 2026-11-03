package com.greedyworm.snakebattle

import org.junit.Assert.assertEquals
import org.junit.Test

class ScoreTest {

    @Test
    fun scoresReadInLakhsAndCrores() {
        assertEquals("100", Score.full(10f))
        assertEquals("1,23,450", Score.full(12_345f))
        assertEquals("4,560", Score.short(456f))
        assertEquals("1.2L", Score.short(12_345f))
        assertEquals("1L", Score.short(10_000f))
        assertEquals("15L", Score.short(150_000f))
        assertEquals("1.5Cr", Score.short(1_500_000f))
        assertEquals("0", Score.full(-3f))
    }
}
