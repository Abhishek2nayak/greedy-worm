package com.greedyworm.snakebattle.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import com.greedyworm.snakebattle.paint.SnakePainter
import com.greedyworm.snakebattle.sim.Look
import com.greedyworm.snakebattle.sim.Tune
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

// A worm slithering in a loop on an arena floor, drawn exactly as in a round, for the Skin Studio.
open class WormPreview @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    // Off when the worm is shown over a backdrop of its own, like the lobby's stage.
    var floorVisible = true
        set(v) {
            field = v
            invalidate()
        }

    var look: Look = Look.byId(0)
        set(v) {
            field = v
            painter.preload(listOf(v))
            invalidate()
        }

    // Body width as a share of the view's height: small, medium or large worm.
    var size = SIZE_MEDIUM
        set(v) {
            field = v
            restart()
        }

    // Body length as a multiple of the view's longer side.
    var lengthScale = 1.25f
        set(v) {
            field = v
            restart()
        }

    // Where the head wanders, as shares of the view: the disco room keeps its worm on the dance floor.
    var roam = android.graphics.RectF(0f, 0f, 1f, 1f)
        set(v) {
            field = v
            restart()
        }

    var wormVisible = true

    // Seconds the worm has been crawling, for anything drawn in step with it.
    protected val clock: Float get() = t

    private val painter = SnakePainter(resources)
    private val hx = FloatArray(TRAIL)
    private val hy = FloatArray(TRAIL)
    private var newest = -1
    private var count = 0
    private val px = FloatArray(Tune.MAX_SEGMENTS)
    private val py = FloatArray(Tune.MAX_SEGMENTS)
    private var t = 0f
    private var lastNanos = 0L
    private var radius = 0f
    private var segments = 0
    private var floor: Bitmap? = null
    private val blit = Paint(Paint.FILTER_BITMAP_FLAG)

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        floor?.recycle()
        floor = if (w > 0 && h > 0) makeFloor(w, h) else null
        restart()
    }

    private fun restart() {
        if (width == 0 || height == 0) return
        radius = height * size
        val length = max(width, height) * lengthScale
        segments = (length / Tune.spacing(radius)).toInt().coerceIn(8, Tune.MAX_SEGMENTS)
        newest = -1
        count = 0
        t = 0f
        for (i in 0 until WARMUP) advance(1f / 60f)
        invalidate()
    }

    private fun advance(dt: Float) {
        t += dt * SPEED
        val margin = radius * 3.2f
        val left = width * roam.left
        val top = height * roam.top
        val halfW = (width * roam.width() / 2f - margin).coerceAtLeast(0f)
        val halfH = (height * roam.height() / 2f - margin).coerceAtLeast(0f)
        val x = left + width * roam.width() / 2f + halfW * sin(t * 0.5f)
        val y = top + height * roam.height() / 2f + halfH * sin(t * 0.83f + 1f)
        if (newest >= 0 && hypot(x - hx[newest], y - hy[newest]) < 0.75f) return
        newest = (newest + 1) % TRAIL
        hx[newest] = x
        hy[newest] = y
        if (count < TRAIL) count++
    }

    // Walks back along the trail laying a point every segment's spacing, head first.
    private fun resample(): Int {
        if (count < 2) return 0
        val gap = Tune.spacing(radius)
        var n = 0
        px[0] = hx[newest]
        py[0] = hy[newest]
        n = 1
        var need = gap
        var i = newest
        for (step in 1 until count) {
            val j = (i - 1 + TRAIL) % TRAIL
            var ax = hx[i]
            var ay = hy[i]
            val bx = hx[j]
            val by = hy[j]
            var seg = hypot(bx - ax, by - ay)
            while (seg >= need && n < segments) {
                val f = need / seg
                ax += (bx - ax) * f
                ay += (by - ay) * f
                px[n] = ax
                py[n] = ay
                n++
                seg -= need
                need = gap
            }
            if (n >= segments) break
            need -= seg
            i = j
        }
        return n
    }

    override fun onDraw(canvas: Canvas) {
        val now = System.nanoTime()
        val dt = if (lastNanos == 0L) 0f else min(0.05f, (now - lastNanos) / 1e9f)
        lastNanos = now
        advance(dt)
        if (floorVisible) floor?.let { canvas.drawBitmap(it, 0f, 0f, blit) }
        drawBehind(canvas)
        val n = resample()
        if (wormVisible && n >= 2) painter.preview(canvas, look, px, py, n, radius, t)
        drawFront(canvas, if (n > 0) px[0] else -1f, if (n > 0) py[0] else -1f)
        postInvalidateOnAnimation()
    }

    // Hooks for a room drawn round the worm: behind it, and in front of it given where its head is.
    protected open fun drawBehind(canvas: Canvas) {}

    protected open fun drawFront(canvas: Canvas, headX: Float, headY: Float) {}

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        painter.release()
        floor?.recycle()
        floor = null
    }

    private fun makeFloor(w: Int, h: Int): Bitmap {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        c.drawColor(0xFF1B1530.toInt())
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
            color = 0x14FFFFFF
        }
        val s = h / 14f
        val hh = sqrt(3f) * s
        var col = -1
        while (col * 1.5f * s < w + s * 2) {
            var row = -1
            while (row * hh < h + hh) {
                val cx = col * 1.5f * s
                val cy = row * hh + if (col and 1 == 1) hh / 2 else 0f
                for (k in 0 until 6) {
                    val a0 = k * Math.PI.toFloat() / 3f
                    val a1 = (k + 1) * Math.PI.toFloat() / 3f
                    c.drawLine(cx + s * cos(a0), cy + s * sin(a0), cx + s * cos(a1), cy + s * sin(a1), line)
                }
                row++
            }
            col++
        }
        val glow = Paint().apply {
            shader = RadialGradient(w * 0.3f, h * 0.3f, max(w, h) * 0.6f, 0x337B4DFF, 0x007B4DFF, Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), glow)
        val vignette = Paint().apply {
            shader = RadialGradient(w / 2f, h / 2f, max(w, h) * 0.75f, 0x00000000, 0x88000000.toInt(), Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), vignette)
        return b
    }

    companion object {
        const val SIZE_SMALL = 0.025f
        const val SIZE_MEDIUM = 0.05f
        const val SIZE_LARGE = 0.09f
        private const val TRAIL = 4096
        private const val WARMUP = 900
        private const val SPEED = 1.3f
    }
}
