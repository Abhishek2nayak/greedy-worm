package com.greedyworm.snakebattle.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Path
import android.graphics.PathMeasure
import android.util.AttributeSet
import android.view.View
import com.greedyworm.snakebattle.paint.SnakePainter
import com.greedyworm.snakebattle.sim.Aura
import com.greedyworm.snakebattle.sim.Look
import com.greedyworm.snakebattle.sim.Tune

/** A stationary in-game snake. Swatches on one screen share its renderer and sprite cache. */
class LookSwatch @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    lateinit var painter: SnakePainter
    var look: Look = Look.byId(0)
        set(value) {
            field = value
            invalidate()
        }

    /** A glow worn over the skin; animates while shown so its light flickers like in a round. */
    var aura: Aura = Aura.NONE
        set(value) {
            field = value
            invalidate()
        }
    private val born = System.nanoTime()

    /** Shows just the head, large and clipped to a circle, for avatar rings. */
    var headOnly = false
        set(value) {
            field = value
            layoutPoints(width, height)
            invalidate()
        }

    private val xs = FloatArray(Tune.MAX_SEGMENTS)
    private val ys = FloatArray(Tune.MAX_SEGMENTS)
    private var radius = 0f
    private var count = 0
    private val clip = Path()

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) = layoutPoints(w, h)

    private fun layoutPoints(w: Int, h: Int) {
        if (w <= 0 || h <= 0) { count = 0; return }
        if (headOnly) {
            // Head near the centre facing up-right; the neck trails off past the lower-left edge and is clipped.
            radius = minOf(w, h) * .27f
            val step = Tune.spacing(radius)
            count = 6
            for (i in 0 until count) {
                xs[i] = w * .55f - i * step * .72f
                ys[i] = h * .47f + i * step * .69f
            }
            clip.reset()
            clip.addCircle(w / 2f, h / 2f, minOf(w, h) / 2f, Path.Direction.CW)
            return
        }
        radius = minOf(w * .075f, h * .125f)
        if (radius <= 0f) { count = 0; return }
        val path = Path().apply {
            moveTo(w * .77f, h * .34f)
            cubicTo(w * .52f, h * .03f, w * .49f, h * .85f, w * .19f, h * .48f)
        }
        val curve = PathMeasure(path, false)
        count = (curve.length / Tune.spacing(radius)).toInt().plus(1).coerceIn(2, xs.size)
        val point = FloatArray(2)
        for (i in 0 until count) {
            curve.getPosTan(curve.length * i / (count - 1), point, null)
            xs[i] = point[0]
            ys[i] = point[1]
        }
    }

    override fun onDraw(canvas: Canvas) {
        if (!::painter.isInitialized || count < 2) return
        if (headOnly) {
            canvas.save()
            canvas.clipPath(clip)
            painter.preview(canvas, look, xs, ys, count, radius, 0f)
            canvas.restore()
        } else {
            val time = if (aura == Aura.NONE) 0f else (System.nanoTime() - born) / 1e9f
            painter.preview(canvas, look, xs, ys, count, radius, time, aura)
            if (aura != Aura.NONE && isShown) postInvalidateOnAnimation()
        }
    }
}
