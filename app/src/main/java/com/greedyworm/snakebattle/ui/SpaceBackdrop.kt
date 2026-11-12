package com.greedyworm.snakebattle.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

// The lobby flies through space: nebula clouds painted once, three layers of stars drifting past at different speeds
// so the near ones streak by and the far ones crawl, two planets slowly bobbing, and now and then a shooting star.
class SpaceBackdrop @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private class Star(var x: Float, var y: Float, val size: Float, val speed: Float, val phase: Float, val color: Int)

    private val rng = Random(7)
    private var nebula: Bitmap? = null
    private val stars = ArrayList<Star>()
    private val blit = Paint(Paint.FILTER_BITMAP_FLAG)
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG)
    private val planet = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val trail = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
    private val oval = RectF()
    private var t = 0f
    private var lastNanos = 0L

    // The current shooting star, if any: where it starts, how far along it is, and when the next one comes.
    private var shotX = 0f
    private var shotY = 0f
    private var shotT = -1f
    private var nextShot = 2.5f

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        nebula?.recycle()
        nebula = if (w > 0 && h > 0) paintNebula(w, h) else null
        stars.clear()
        if (w == 0 || h == 0) return
        val count = (w * h / 9000).coerceIn(80, 260)
        val dp = resources.displayMetrics.density
        for (i in 0 until count) {
            val layer = i % 3
            stars.add(Star(
                x = rng.nextFloat() * w,
                y = rng.nextFloat() * h,
                size = (0.6f + layer * 0.55f + rng.nextFloat() * 0.5f) * dp,
                speed = (6f + layer * 14f + rng.nextFloat() * 6f) * dp,
                phase = rng.nextFloat() * 6.28f,
                color = STAR_TINTS[rng.nextInt(STAR_TINTS.size)]
            ))
        }
    }

    override fun onDraw(canvas: Canvas) {
        val now = System.nanoTime()
        val dt = if (lastNanos == 0L) 0f else min(0.05f, (now - lastNanos) / 1e9f)
        lastNanos = now
        t += dt
        val w = width.toFloat()
        val h = height.toFloat()
        nebula?.let { canvas.drawBitmap(it, 0f, 0f, blit) }

        // Placed in the gaps the lobby leaves open: between the menu tiles and the stage, and under the coins.
        drawPlanet(canvas, w * 0.27f + sin(t * 0.15f) * 10f, h * 0.6f + sin(t * 0.2f) * 6f, h * 0.1f,
            0xFFFF9A5A.toInt(), 0xFF8A2A6A.toInt(), ringed = true)
        drawPlanet(canvas, w * 0.73f + sin(t * 0.12f + 1f) * 8f, h * 0.25f + sin(t * 0.17f) * 5f, h * 0.05f,
            0xFF7FE0FF.toInt(), 0xFF2A3F9E.toInt(), ringed = false)

        for (s in stars) {
            s.x -= s.speed * dt
            if (s.x < -4f) {
                s.x = w + 4f
                s.y = rng.nextFloat() * h
            }
            val twinkle = 0.55f + 0.45f * sin(t * 2.2f + s.phase)
            dot.color = s.color
            dot.alpha = (255 * twinkle).toInt()
            canvas.drawCircle(s.x, s.y, s.size, dot)
        }

        shootingStar(canvas, dt, w, h)
        postInvalidateOnAnimation()
    }

    private fun shootingStar(canvas: Canvas, dt: Float, w: Float, h: Float) {
        if (shotT < 0f) {
            nextShot -= dt
            if (nextShot > 0f) return
            shotX = w * (0.3f + rng.nextFloat() * 0.7f)
            shotY = h * rng.nextFloat() * 0.4f
            shotT = 0f
            nextShot = 4f + rng.nextFloat() * 5f
        }
        shotT += dt
        val k = shotT / SHOT_TIME
        if (k >= 1f) {
            shotT = -1f
            return
        }
        val travel = h * 0.9f * k
        val hx = shotX - travel
        val hy = shotY + travel * 0.45f
        val tail = h * 0.22f
        trail.strokeWidth = 2.5f * resources.displayMetrics.density
        trail.shader = LinearGradient(hx, hy, hx + tail, hy - tail * 0.45f,
            0xFFFFFFFF.toInt(), 0x00FFFFFF, Shader.TileMode.CLAMP)
        trail.alpha = (255 * (1f - k)).toInt()
        canvas.drawLine(hx, hy, hx + tail, hy - tail * 0.45f, trail)
    }

    private fun drawPlanet(c: Canvas, x: Float, y: Float, r: Float, light: Int, dark: Int, ringed: Boolean) {
        planet.shader = RadialGradient(x - r * 0.4f, y - r * 0.4f, r * 1.6f, light, dark, Shader.TileMode.CLAMP)
        if (ringed) {
            ring.strokeWidth = r * 0.12f
            ring.color = 0x66FFD9B0
            oval.set(x - r * 1.7f, y - r * 0.45f, x + r * 1.7f, y + r * 0.45f)
            c.drawArc(oval, 180f, 180f, false, ring)
        }
        c.drawCircle(x, y, r, planet)
        if (ringed) c.drawArc(oval, 0f, 180f, false, ring)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        nebula?.recycle()
        nebula = null
    }

    private fun paintNebula(w: Int, h: Int): Bitmap {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val fw = w.toFloat()
        val fh = h.toFloat()
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(0f, 0f, fw, fh, 0xFF070316.toInt(), 0xFF0E0830.toInt(), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, fw, fh, p)
        val m = max(fw, fh)
        fun cloud(x: Float, y: Float, r: Float, color: Int) {
            p.shader = RadialGradient(x, y, r, color, color and 0x00FFFFFF, Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, fw, fh, p)
        }
        cloud(fw * 0.25f, fh * 0.35f, m * 0.45f, 0x556B2FD1)
        cloud(fw * 0.7f, fh * 0.2f, m * 0.35f, 0x401E5BFF)
        cloud(fw * 0.55f, fh * 0.75f, m * 0.4f, 0x33FF3FA4)
        cloud(fw * 0.5f, fh * 0.5f, m * 0.25f, 0x30A77BFF)
        // Faint dust that never moves, so the drifting stars have something still to pass over.
        p.shader = null
        val dust = Random(3)
        for (i in 0 until (w * h / 2500)) {
            p.color = 0x22FFFFFF
            c.drawCircle(dust.nextFloat() * fw, dust.nextFloat() * fh, 0.8f, p)
        }
        return b
    }

    private companion object {
        const val SHOT_TIME = 0.9f
        val STAR_TINTS = intArrayOf(0xFFFFFFFF.toInt(), 0xFFFFF4D6.toInt(), 0xFFCFE3FF.toInt(), 0xFFE6D2FF.toInt())
    }
}
