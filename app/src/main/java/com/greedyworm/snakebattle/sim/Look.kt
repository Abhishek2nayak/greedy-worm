package com.greedyworm.snakebattle.sim

import kotlin.random.Random

enum class Pattern { BANDS, FADE }

enum class Marks { NONE, SCALES, DIAMONDS, STRIPES, SPOTS, SPINES, STARS }

// WORM is the game's own round-faced worm; the rest are themed heads, and VIPER, COBRA and DRAGON keep a snake's head.
enum class Crest { WORM, VIPER, COBRA, DRAGON, TIGER, DOG;

    val snakeHead: Boolean get() = this == VIPER || this == COBRA || this == DRAGON
}

class Look(
    val id: Int,
    val title: String,
    val colors: IntArray,
    val pattern: Pattern,
    val band: Int = 3,
    val marks: Marks = Marks.SCALES,
    val crest: Crest = Crest.WORM,
    val accent: Int = mix(colors[0], 0xFF000000.toInt(), 0.55f),
    val price: Int = 0,
    // How much further forward than a standard head this skin's head reaches, in body radii.
    val snout: Float = 0f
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

        val ALL: List<Look> = listOf(
            Look(0, "Sunny Stripe", intArrayOf(0xFFFFC83D.toInt(), 0xFFFF8A1F.toInt()), Pattern.BANDS, 3),
            Look(1, "Ocean Glow", intArrayOf(0xFF2EE6D6.toInt(), 0xFF1FA2FF.toInt(), 0xFF2547EB.toInt()), Pattern.FADE),
            Look(2, "Berry Blast", intArrayOf(0xFFB54BFF.toInt(), 0xFFFF4FA3.toInt(), 0xFFFFD1F0.toInt()), Pattern.BANDS, 2),
            Look(3, "Jungle Python", intArrayOf(0xFF8FB339.toInt(), 0xFF5E7D1E.toInt()), Pattern.FADE,
                marks = Marks.DIAMONDS, accent = 0xFF2E3B12.toInt(), price = 400),
            Look(4, "Coral Snake", intArrayOf(0xFFE53935.toInt(), 0xFF1A1A1A.toInt(), 0xFFFFD54F.toInt(), 0xFF1A1A1A.toInt()),
                Pattern.BANDS, 2, marks = Marks.NONE, accent = 0xFF1A1A1A.toInt(), price = 600),
            Look(5, "Royal Tiger", intArrayOf(0xFFFF9A2E.toInt(), 0xFFFF7A12.toInt()), Pattern.FADE,
                marks = Marks.STRIPES, crest = Crest.TIGER, accent = 0xFF1A1208.toInt(), price = 900),
            Look(6, "Good Boy", intArrayOf(0xFFE8C48A.toInt(), 0xFFF6E7C8.toInt()), Pattern.FADE,
                marks = Marks.SPOTS, crest = Crest.DOG, accent = 0xFF6B3E1E.toInt(), price = 900),
            Look(7, "Snow Leopard", intArrayOf(0xFFEEF1F4.toInt(), 0xFFC4CBD3.toInt()), Pattern.FADE,
                marks = Marks.SPOTS, crest = Crest.TIGER, accent = 0xFF4A4F57.toInt(), price = 1200),
            Look(8, "Midnight Cobra", intArrayOf(0xFF3A2A5C.toInt(), 0xFF17121F.toInt()), Pattern.FADE,
                marks = Marks.SCALES, crest = Crest.COBRA, accent = 0xFFC08CFF.toInt(), price = 1500),
            Look(9, "Galaxy Serpent", intArrayOf(0xFF7B2FF7.toInt(), 0xFF1FA2FF.toInt(), 0xFFFF4FA3.toInt()), Pattern.FADE,
                marks = Marks.STARS, accent = 0xFFFFFFFF.toInt(), price = 1800),
            Look(10, "Fire Dragon", intArrayOf(0xFFE0281E.toInt(), 0xFFFF7A1A.toInt()), Pattern.FADE,
                marks = Marks.SPINES, crest = Crest.DRAGON, accent = 0xFFFFD43B.toInt(), price = 2500, snout = 1.2f),
            Look(11, "Frost Dragon", intArrayOf(0xFF4DD0E1.toInt(), 0xFF1E5BD8.toInt()), Pattern.FADE,
                marks = Marks.SPINES, crest = Crest.DRAGON, accent = 0xFFE0F7FF.toInt(), price = 2500),
            // Striped worms: bold bands that blend softly at their edges along the glossy tube.
            Look(12, "Candy Cane", intArrayOf(0xFFE8283C.toInt(), 0xFFFFF4F4.toInt()), Pattern.BANDS, 2,
                marks = Marks.NONE, price = 300),
            Look(13, "Tiranga", intArrayOf(0xFFFF9933.toInt(), 0xFFF7F7F2.toInt(), 0xFF138808.toInt()), Pattern.BANDS, 3,
                marks = Marks.NONE, price = 500),
            Look(14, "Bumblebee", intArrayOf(0xFFFFC61A.toInt(), 0xFF2A2A2A.toInt()), Pattern.BANDS, 3,
                marks = Marks.NONE, price = 400),
            Look(15, "Ocean Wave", intArrayOf(0xFFFF8A1F.toInt(), 0xFFF4F8FA.toInt(), 0xFF22C6E8.toInt()), Pattern.BANDS, 2,
                marks = Marks.NONE, price = 500),
            Look(16, "Zebra", intArrayOf(0xFFF2F2F2.toInt(), 0xFF222222.toInt()), Pattern.BANDS, 2,
                marks = Marks.NONE, price = 600),
            Look(17, "Watermelon", intArrayOf(
                0xFFE8344A.toInt(), 0xFFE8344A.toInt(), 0xFFE8344A.toInt(), 0xFFE8344A.toInt(),
                0xFF1E7B34.toInt(), 0xFF8BD45A.toInt()
            ), Pattern.BANDS, 2, marks = Marks.SPOTS, accent = 0xFF1A1A1A.toInt(), price = 700),
            Look(18, "Rainbow", intArrayOf(
                0xFFE53935.toInt(), 0xFFFF8F1F.toInt(), 0xFFFFD43B.toInt(), 0xFF4CC94C.toInt(),
                0xFF2EA8FF.toInt(), 0xFF5B5BE8.toInt(), 0xFFB04DE8.toInt()
            ), Pattern.BANDS, 3, marks = Marks.NONE, price = 1000)
        )

        private val WILD = intArrayOf(
            0xFFFF6B6B.toInt(), 0xFFFFA94D.toInt(), 0xFFFFD43B.toInt(), 0xFF8CE99A.toInt(),
            0xFF38D9A9.toInt(), 0xFF4DABF7.toInt(), 0xFF748FFC.toInt(), 0xFFDA77F2.toInt(),
            0xFFF783AC.toInt(), 0xFFE9ECEF.toInt(), 0xFF495057.toInt(), 0xFF20C997.toInt()
        )

        private val WILD_MARKS = arrayOf(Marks.SCALES, Marks.SCALES, Marks.DIAMONDS, Marks.STRIPES, Marks.SPOTS, Marks.NONE)

        fun byId(id: Int): Look = ALL.getOrElse(id) { ALL[0] }

        fun wild(rng: Random): Look {
            if (rng.nextFloat() < 0.35f) return ALL[rng.nextInt(ALL.size)]
            val a = WILD[rng.nextInt(WILD.size)]
            var b = WILD[rng.nextInt(WILD.size)]
            if (b == a) b = WILD[(WILD.indexOf(a) + 3) % WILD.size]
            val marks = WILD_MARKS[rng.nextInt(WILD_MARKS.size)]
            return if (rng.nextBoolean()) {
                Look(-1, "", intArrayOf(a, b), Pattern.BANDS, 2 + rng.nextInt(3), marks)
            } else {
                Look(-1, "", intArrayOf(a, b), Pattern.FADE, marks = marks)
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
