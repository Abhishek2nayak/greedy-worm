package com.greedyworm.snakebattle.sim

import kotlin.math.atan2
import kotlin.math.sqrt

object Mathx {
    const val PI = 3.1415927f
    const val TAU = 6.2831855f

    fun wrap(a: Float): Float {
        var r = a % TAU
        if (r > PI) r -= TAU else if (r <= -PI) r += TAU
        return r
    }

    fun turnToward(from: Float, to: Float, maxStep: Float): Float {
        val d = wrap(to - from)
        return when {
            d > maxStep -> wrap(from + maxStep)
            d < -maxStep -> wrap(from - maxStep)
            else -> wrap(to)
        }
    }

    fun heading(x0: Float, y0: Float, x1: Float, y1: Float): Float = atan2(y1 - y0, x1 - x0)

    fun d2(ax: Float, ay: Float, bx: Float, by: Float): Float {
        val dx = ax - bx
        val dy = ay - by
        return dx * dx + dy * dy
    }

    fun dist(ax: Float, ay: Float, bx: Float, by: Float): Float = sqrt(d2(ax, ay, bx, by))

    fun clamp(v: Float, lo: Float, hi: Float): Float = if (v < lo) lo else if (v > hi) hi else v

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    fun approach(current: Float, target: Float, step: Float): Float =
        if (current < target) minOf(target, current + step) else maxOf(target, current - step)

    fun ease(current: Float, target: Float, rate: Float, dt: Float): Float {
        val t = (rate * dt).coerceAtMost(1f)
        return current + (target - current) * t
    }
}
