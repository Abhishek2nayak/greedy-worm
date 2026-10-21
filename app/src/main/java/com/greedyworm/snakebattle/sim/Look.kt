package com.greedyworm.snakebattle.sim

import kotlin.random.Random

enum class Pattern { BANDS, FADE }

class Look(
    val id: Int,
    val title: String,
    val colors: IntArray,
    val pattern: Pattern,
    val band: Int = 3
) {
    fun colorAt(i: Int, count: Int): Int = when (pattern) {
        Pattern.BANDS -> colors[(i / band) % colors.size]
        Pattern.FADE -> {
            val t = if (count <= 1) 0f else (i * FADE_STEPS / (count - 1)).toFloat() / FADE_STEPS
            val pos = t * (colors.size - 1)
            val k = pos.toInt().coerceAtMost(colors.size - 2)
            mix(colors[k], colors[k + 1], pos - k)
        }
    }

    companion object {
        private const val FADE_STEPS = 8

        val PLAYABLE: List<Look> = listOf(
            Look(0, "Sunny Stripe", intArrayOf(0xFFFFC83D.toInt(), 0xFFFF8A1F.toInt()), Pattern.BANDS, 3),
            Look(1, "Ocean Glow", intArrayOf(0xFF2EE6D6.toInt(), 0xFF1FA2FF.toInt(), 0xFF2547EB.toInt()), Pattern.FADE),
            Look(2, "Berry Blast", intArrayOf(0xFFB54BFF.toInt(), 0xFFFF4FA3.toInt(), 0xFFFFD1F0.toInt()), Pattern.BANDS, 2)
        )

        private val WILD = intArrayOf(
            0xFFFF6B6B.toInt(), 0xFFFFA94D.toInt(), 0xFFFFD43B.toInt(), 0xFF8CE99A.toInt(),
            0xFF38D9A9.toInt(), 0xFF4DABF7.toInt(), 0xFF748FFC.toInt(), 0xFFDA77F2.toInt(),
            0xFFF783AC.toInt(), 0xFFE9ECEF.toInt(), 0xFF495057.toInt(), 0xFF20C997.toInt()
        )

        fun byId(id: Int): Look = PLAYABLE.getOrElse(id) { PLAYABLE[0] }

        fun wild(rng: Random): Look {
            if (rng.nextFloat() < 0.3f) return PLAYABLE[rng.nextInt(PLAYABLE.size)]
            val a = WILD[rng.nextInt(WILD.size)]
            var b = WILD[rng.nextInt(WILD.size)]
            if (b == a) b = WILD[(WILD.indexOf(a) + 3) % WILD.size]
            return if (rng.nextBoolean()) {
                Look(-1, "", intArrayOf(a, b), Pattern.BANDS, 2 + rng.nextInt(3))
            } else {
                Look(-1, "", intArrayOf(a, b), Pattern.FADE)
            }
        }

        fun mix(a: Int, b: Int, t: Float): Int {
            fun ch(c: Int, s: Int) = (c shr s) and 0xFF
            val r = (ch(a, 16) + (ch(b, 16) - ch(a, 16)) * t).toInt()
            val g = (ch(a, 8) + (ch(b, 8) - ch(a, 8)) * t).toInt()
            val bl = (ch(a, 0) + (ch(b, 0) - ch(a, 0)) * t).toInt()
            return (0xFF shl 24) or (r shl 16) or (g shl 8) or bl
        }
    }
}
