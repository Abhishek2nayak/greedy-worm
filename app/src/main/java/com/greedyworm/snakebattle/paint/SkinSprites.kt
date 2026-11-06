package com.greedyworm.snakebattle.paint

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import com.greedyworm.snakebattle.R
import com.greedyworm.snakebattle.sim.Look
import com.greedyworm.snakebattle.sim.Tune
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

// Image-based skins: a head, repeating body pieces and a tail laid along the snake's path.
// Skins without an entry here keep the drawn look from SnakeArt.
class SkinSprites(private val res: Resources) {

    // Geometry is measured on the art canvas (see tools/prep_art.py, which keeps these canvases uncropped).
    class Spec(
        val head: Int,
        val bodies: IntArray,
        val tail: Int,
        val card: Int,
        val bodyCore: Float = 0.86f,
        val headNeckX: Float = 0.195f,
        val headLength: Float = 4.4f,
        val headBack: Float = 0.7f,
        val pieceGap: Float = 1.2f,
        val tailCoreX: Float = 0.767f,
        val tailCoreR: Float = 0.169f
    )

    class Set(val spec: Spec, val head: Bitmap, val bodies: Array<Bitmap>, val tail: Bitmap)

    private val loaded = HashMap<Int, Set?>()
    private val m = Matrix()
    private val blit = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    fun get(look: Look): Set? {
        val spec = SPECS[look.id] ?: return null
        return loaded.getOrPut(look.id) { load(spec) }
    }

    fun preload(looks: Iterable<Look>) {
        for (l in looks) get(l)
    }

    private fun load(spec: Spec): Set? {
        val head = Art.load(res, spec.head) ?: return null
        val tail = Art.load(res, spec.tail) ?: return null
        val bodies = spec.bodies.map { Art.load(res, it) ?: return null }.toTypedArray()
        return Set(spec, head, bodies, tail)
    }

    fun body(c: Canvas, set: Set, n: Int, xs: FloatArray, ys: FloatArray, rs: FloatArray, idx: IntArray) {
        val spec = set.spec
        val last = n - 1
        val tail = set.tail
        val tailScale = rs[last] / (spec.tailCoreR * tail.width)
        val away = atan2(ys[last] - ys[last - 1], xs[last] - xs[last - 1])
        place(c, tail, spec.tailCoreX * tail.width, tail.height * 0.5f, tailScale, away + PI, xs[last], ys[last])

        // Pieces sit about 1.2 radii apart, so each scale ball and its frills read separately instead of merging.
        // They are pinned to fixed places along the body (every `gap` segments from the head) and slid between
        // whichever points were sampled, so a crowded, slow frame that samples the body more coarsely still shows
        // every piece instead of dropping some.
        val gap = spec.pieceGap / Tune.spacing(1f)
        var j = ceil(idx[last] / gap).toInt() - 1
        for (k in last downTo 1) {
            val a = idx[k]
            val b = idx[k - 1]
            val span = (a - b).toFloat()
            if (span <= 0f) continue
            val dx = xs[k - 1] - xs[k]
            val dy = ys[k - 1] - ys[k]
            val ahead = atan2(dy, dx)
            while (j >= 0 && j * gap >= b) {
                val t = (a - j * gap) / span
                val r = rs[k] + (rs[k - 1] - rs[k]) * t
                val bmp = set.bodies[j % set.bodies.size]
                place(c, bmp, bmp.width * 0.5f, bmp.height * 0.5f, r * 2f / (spec.bodyCore * bmp.width), ahead, xs[k] + dx * t, ys[k] + dy * t)
                j--
            }
        }
    }

    fun head(c: Canvas, set: Set, x: Float, y: Float, r: Float, heading: Float) {
        val spec = set.spec
        val bmp = set.head
        val scale = r * spec.headLength / bmp.width
        val bx = x - cos(heading) * r * spec.headBack
        val by = y - sin(heading) * r * spec.headBack
        place(c, bmp, spec.headNeckX * bmp.width, bmp.height * 0.5f, scale, heading, bx, by)
    }

    private fun place(c: Canvas, b: Bitmap, ax: Float, ay: Float, scale: Float, angle: Float, x: Float, y: Float) {
        m.reset()
        m.postTranslate(-ax, -ay)
        m.postScale(scale, scale)
        m.postRotate(Math.toDegrees(angle.toDouble()).toFloat())
        m.postTranslate(x, y)
        c.drawBitmap(b, m, blit)
    }

    fun release() {
        for (s in loaded.values) {
            if (s == null) continue
            s.head.recycle()
            s.tail.recycle()
            for (b in s.bodies) b.recycle()
        }
        loaded.clear()
    }

    companion object {
        private const val PI = 3.1415927f

        private val SPECS: Map<Int, Spec> = mapOf(
            10 to Spec(
                head = R.drawable.head_fire_dragon,
                bodies = intArrayOf(R.drawable.body_fire_dragon_1, R.drawable.body_fire_dragon_2),
                tail = R.drawable.tail_fire_dragon,
                card = R.drawable.card_fire_dragon
            )
        )

        fun card(res: Resources, look: Look): Bitmap? = SPECS[look.id]?.let { Art.load(res, it.card) }
    }
}
