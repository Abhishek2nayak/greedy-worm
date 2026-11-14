package com.greedyworm.snakebattle.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import com.greedyworm.snakebattle.paint.GlowFx
import com.greedyworm.snakebattle.paint.SnakeArt
import com.greedyworm.snakebattle.paint.VectorSkin
import com.greedyworm.snakebattle.sim.Look
import com.greedyworm.snakebattle.sim.Tune
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sin

class LookSwatch @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var look: Look = Look.byId(0)
        set(v) {
            field = v
            invalidate()
        }

    var card: Bitmap? = null
        set(v) {
            field = v
            invalidate()
        }

    var boxed = true
    var locked = false
        set(v) {
            field = v
            invalidate()
        }

    private val dp = resources.displayMetrics.density
    private val box = Paint(Paint.ANTI_ALIAS_FLAG)
    private val snake = SnakeArt()
    private val vectors = VectorSkin()
    private val glowFx = GlowFx()
    private var glowFor: Look? = null
    private var glowSet = IntArray(0)
    private val blit = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val dst = RectF()
    private val xs = FloatArray(COUNT)
    private val ys = FloatArray(COUNT)
    private val rs = FloatArray(COUNT)
    private val idx = IntArray(COUNT)

    override fun setSelected(selected: Boolean) {
        super.setSelected(selected)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (boxed) {
            val inset = 3f * dp
            box.style = Paint.Style.FILL
            box.color = if (isSelected) 0x55FFC83D else 0x33FFFFFF
            canvas.drawRoundRect(inset, inset, w - inset, h - inset, 18f * dp, 18f * dp, box)
            box.style = Paint.Style.STROKE
            box.strokeWidth = (if (isSelected) 3f else 1.2f) * dp
            box.color = if (isSelected) 0xFFFFC83D.toInt() else 0x44FFFFFF
            canvas.drawRoundRect(inset, inset, w - inset, h - inset, 18f * dp, 18f * dp, box)
        }
        val art = card
        if (art != null) {
            val pad = (if (boxed) 8f else 2f) * dp
            val k = minOf((w - pad * 2) / art.width, (h - pad * 2) / art.height)
            val dw = art.width * k
            val dh = art.height * k
            dst.set((w - dw) / 2, (h - dh) / 2, (w + dw) / 2, (h + dh) / 2)
            canvas.drawBitmap(art, null, dst, blit)
            dimIfLocked(canvas, w, h)
            return
        }
        val r = h * (if (boxed) 0.12f else 0.16f)
        val left = w * 0.14f
        val right = w * 0.8f
        var along = 0f
        for (k in 0 until COUNT) {
            val t = k.toFloat() / (COUNT - 1)
            xs[k] = right - (right - left) * t
            ys[k] = h * 0.52f + sin(t * 6.3f) * h * 0.16f
            rs[k] = r
            // Segment numbers from the real spacing of a worm this thick, so icons and spikes keep their in-game gaps.
            if (k > 0) along += hypot(xs[k] - xs[k - 1], ys[k] - ys[k - 1]) / Tune.spacing(r)
            idx[k] = along.toInt().coerceAtLeast(if (k > 0) idx[k - 1] + 1 else 0)
        }
        val total = idx[COUNT - 1] + 1
        val heading = atan2(ys[0] - ys[1], xs[0] - xs[1])
        val vec = look.vec
        if (vec != null) {
            glowFx.aura(canvas, glowColors(vec.glow, look), COUNT, xs, ys, rs, idx, 0f, look.id, 0f)
            vectors.begin(canvas, look, vec, xs, ys, rs, idx, COUNT, 0f)
            snake.body(canvas, look, total, COUNT, xs, ys, rs, idx, 0f, 0f, vectors)
            val head = vec.head
            if (head != null) vectors.head(canvas, look, vec, head, total, xs[0], ys[0], r, heading, 0.5f, look.id)
            else snake.head(canvas, look, total, xs[0], ys[0], r, heading, heading, 0.05f, look.id)
        } else {
            snake.body(canvas, look, total, COUNT, xs, ys, rs, idx, 0f)
            snake.head(canvas, look, total, xs[0], ys[0], r, heading, heading, 0.05f, look.id)
        }
        dimIfLocked(canvas, w, h)
    }

    private fun dimIfLocked(canvas: Canvas, w: Float, h: Float) {
        if (!locked) return
        box.style = Paint.Style.FILL
        box.color = 0x661C1033
        canvas.drawRoundRect(3f * dp, 3f * dp, w - 3f * dp, h - 3f * dp, 18f * dp, 18f * dp, box)
    }

    // The same glow colours a code-drawn skin wears in a round.
    private fun glowColors(glow: Int, look: Look): IntArray {
        if (glowFor !== look) {
            glowFor = look
            glowSet = intArrayOf(glow, Look.mix(glow, 0xFFFFFFFF.toInt(), 0.4f), Look.mix(look.colors[0], 0xFFFFFFFF.toInt(), 0.3f))
        }
        return glowSet
    }

    private companion object {
        const val COUNT = 22
    }
}
