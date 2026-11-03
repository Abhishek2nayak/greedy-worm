package com.greedyworm.snakebattle

object Score {

    const val SCALE = 10L
    private const val LAKH = 100_000L
    private const val CRORE = 10_000_000L

    fun of(mass: Float): Long = (mass.coerceAtLeast(0f) * SCALE).toLong()

    fun full(mass: Float): String = indian(of(mass))

    fun short(mass: Float): String {
        val n = of(mass)
        return when {
            n >= CRORE -> tenths(n, CRORE) + "Cr"
            n >= 10 * LAKH -> "${n / LAKH}L"
            n >= LAKH -> tenths(n, LAKH) + "L"
            else -> indian(n)
        }
    }

    private fun tenths(n: Long, unit: Long): String {
        val t = n * 10 / unit
        return if (t % 10 == 0L) "${t / 10}" else "${t / 10}.${t % 10}"
    }

    fun indian(n: Long): String {
        val s = n.toString()
        if (s.length <= 3) return s
        val head = s.substring(0, s.length - 3)
        val sb = StringBuilder()
        for (i in head.indices) {
            if (i > 0 && (head.length - i) % 2 == 0) sb.append(',')
            sb.append(head[i])
        }
        return sb.append(',').append(s.takeLast(3)).toString()
    }
}
