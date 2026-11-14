package com.greedyworm.snakebattle.paint

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.greedyworm.snakebattle.sim.Tune
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

// The living glow round a glowing skin. Not one even outline: many soft blobs of light in the skin's own colours,
// pinned along the body, each swelling, flickering and wandering on its own beat, added together as light so they
// brighten where they overlap and a wave of brightness keeps running from head to tail. Sparks drift off the body and
// fade. Blobs are one small pre-blurred bitmap per colour, so a crowd of glowing worms costs bitmap draws, not blurs.
class GlowFx {

    private val blobs = HashMap<Int, Bitmap>()
    private val light = Paint(Paint.FILTER_BITMAP_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD) }
    private val dst = RectF()

    // Soft glow along the whole body, drawn before it so the body sits in its light.
    fun aura(
        c: Canvas, palette: IntArray, n: Int, xs: FloatArray, ys: FloatArray, rs: FloatArray, idx: IntArray,
        time: Float, seed: Int, sprint: Float
    ) {
        if (n < 2 || palette.isEmpty()) return
        val total = idx[n - 1] + 1
        // Pinned to fixed places along the body, so a blob keeps its colour and beat as the worm moves.
        val gap = max(AURA_GAP / Tune.spacing(1f), total / MAX_BLOBS.toFloat())
        val boost = 1f + sprint * 0.9f
        var j = (idx[n - 1] / gap).toInt()
        for (k in n - 1 downTo 1) {
            val a = idx[k]
            val b = idx[k - 1]
            val span = (a - b).toFloat()
            if (span <= 0f) continue
            val dx = xs[k - 1] - xs[k]
            val dy = ys[k - 1] - ys[k]
            val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1e-3f)
            val nx = -dy / len
            val ny = dx / len
            while (j >= 0 && j * gap >= b) {
                val seg = j * gap
                val t = (a - seg) / span
                val r = rs[k] + (rs[k - 1] - rs[k]) * t
                val h = hash(j * 31 + seed)
                val u = (h and 1023) / 1023f
                // A swell running down the body, plus each blob's own flicker and drift across it.
                val wave = sin(seg * 0.22f - time * 4.2f)
                val flicker = 0.6f + 0.4f * sin(time * (2.1f + u * 2.4f) + u * 40f)
                val size = r * (2.7f + 0.7f * wave + 0.8f * u) * (1f + sprint * 0.15f)
                val drift = r * 0.5f * sin(time * (1.1f + u) + u * 25f)
                val tailward = 1f - 0.45f * (seg / total)
                val alpha = AURA_ALPHA * flicker * (0.75f + 0.25f * wave) * tailward * boost
                stamp(c, palette[h % palette.size], xs[k] + dx * t + nx * drift, ys[k] + dy * t + ny * drift, size, alpha)
                j--
            }
        }
        // A brighter flare round the head, breathing.
        val hr = rs[0]
        val pulse = 0.5f + 0.5f * sin(time * 3.1f + seed)
        stamp(c, palette[0], xs[0], ys[0], hr * (3.2f + 0.5f * pulse) * (1f + sprint * 0.2f), (0.45f + 0.25f * pulse) * boost)
    }

    // Embers, stars or sparks lifting off the body and fading, drawn over it.
    fun sparks(
        c: Canvas, palette: IntArray, n: Int, xs: FloatArray, ys: FloatArray, rs: FloatArray, idx: IntArray,
        time: Float, seed: Int, sprint: Float
    ) {
        if (n < 2 || palette.isEmpty()) return
        val total = idx[n - 1] + 1
        val count = min(MAX_SPARKS, 4 + total / 12) + (sprint * 6f).toInt()
        for (i in 0 until count) {
            // Each spark slot loops on its own clock; every loop it rises from a fresh place on the body.
            val hi = hash(i * 977 + seed)
            val life = SPARK_LIFE * (0.7f + (hi and 255) / 255f * 0.6f)
            val clock = time / life + (hi and 1023) / 1023f
            val cycle = floor(clock).toInt()
            val p = clock - cycle
            val h = hash(hi + cycle * 7919)
            val seg = (h % total).toFloat()
            var k = n - 1
            while (k > 0 && idx[k - 1] > seg) k--
            if (k == 0) k = 1
            val a = idx[k]
            val b = idx[k - 1]
            val t = if (a == b) 0f else (a - seg) / (a - b)
            val x = xs[k] + (xs[k - 1] - xs[k]) * t
            val y = ys[k] + (ys[k - 1] - ys[k]) * t
            val r = rs[k]
            val ang = (h ushr 8 and 1023) / 1023f * 6.2832f
            val out = r * (1.0f + 2.2f * p)
            val fade = (1f - p) * (1f - p) * min(1f, p * 8f)
            val size = r * (0.75f + 0.45f * ((h ushr 4) and 15) / 15f) * (1f - 0.4f * p)
            stamp(c, palette[(h ushr 3) % palette.size], x + cos(ang) * out, y + sin(ang) * out, size, 0.9f * fade)
            stamp(c, WHITE, x + cos(ang) * out, y + sin(ang) * out, size * 0.35f, 0.5f * fade)
        }
    }

    private fun stamp(c: Canvas, color: Int, x: Float, y: Float, radius: Float, alpha: Float) {
        if (alpha <= 0.01f || radius < 0.5f) return
        val bmp = blob(color)
        light.alpha = (alpha.coerceAtMost(1f) * 255f).toInt()
        dst.set(x - radius, y - radius, x + radius, y + radius)
        c.drawBitmap(bmp, null, dst, light)
    }

    // A round blob of light in [color], brightest in the middle and gone by the edge.
    private fun blob(color: Int): Bitmap = blobs.getOrPut(color) {
        val bmp = Bitmap.createBitmap(BLOB_PX, BLOB_PX, Bitmap.Config.ARGB_8888)
        val rgb = color and 0xFFFFFF
        val half = BLOB_PX / 2f
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(
            half, half, half,
            intArrayOf(0xFF000000.toInt() or rgb, 0xB3000000.toInt() or rgb, 0x4D000000 or rgb, rgb),
            floatArrayOf(0f, 0.3f, 0.65f, 1f), Shader.TileMode.CLAMP
        )
        Canvas(bmp).drawCircle(half, half, half, p)
        bmp
    }

    fun release() {
        for (b in blobs.values) b.recycle()
        blobs.clear()
    }

    private companion object {
        fun hash(i: Int): Int {
            var h = i * 0x45d9f3b
            h = (h xor (h ushr 16)) * 0x45d9f3b
            h = h xor (h ushr 16)
            return h and 0x7fffffff
        }

        const val BLOB_PX = 64
        // Blobs every this many body radii, at most this many per worm.
        const val AURA_GAP = 1.1f
        const val MAX_BLOBS = 70
        const val AURA_ALPHA = 0.55f
        const val MAX_SPARKS = 14
        const val SPARK_LIFE = 1.3f
        const val WHITE = 0xFFFFFFFF.toInt()
    }
}
