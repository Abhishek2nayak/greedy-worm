package com.greedyworm.snakebattle.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// The lobby's room: a dark club with a dance floor, coloured beams swinging down from lamps along the ceiling and
// mirror-ball sparkles, and the player's worm crawling about the floor under the lights. Also used without the worm
// behind the Skins and Shop screens so every menu stands in the same room.
class DiscoRoom @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : WormPreview(context, attrs) {

    private class Beam(val x: Float, val color: Int, val swing: Float, val speed: Float, val phase: Float, val tilt: Float)

    private val beams = arrayOf(
        Beam(0.1f, 0xFFFF3DCB.toInt(), 0.32f, 0.55f, 0.0f, 0.38f),
        Beam(0.32f, 0xFF3DE8FF.toInt(), 0.36f, 0.42f, 1.7f, 0.12f),
        Beam(0.68f, 0xFFFFD23D.toInt(), 0.36f, 0.47f, 3.1f, -0.12f),
        Beam(0.9f, 0xFF8A5BFF.toInt(), 0.32f, 0.6f, 4.4f, -0.38f)
    )
    private val tileColors = intArrayOf(0xFFFF3DCB.toInt(), 0xFF3DE8FF.toInt(), 0xFFFFD23D.toInt(), 0xFF7CFF4A.toInt(), 0xFF8A5BFF.toInt())

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val add = Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD) }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val path = Path()
    private val oval = RectF()
    private val m = Matrix()

    private var wall: LinearGradient? = null
    private var floorShade: LinearGradient? = null
    private var vignette: RadialGradient? = null
    private val beamShaders = arrayOfNulls<LinearGradient>(4)
    private val poolShaders = arrayOfNulls<RadialGradient>(4)
    private var beamLength = 0f
    private var horizon = 0f

    init {
        floorVisible = false
        size = 0.04f
        lengthScale = 0.5f
        roam = RectF(0.06f, 0.5f, 0.94f, 1f)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w == 0 || h == 0) return
        horizon = h * HORIZON
        wall = LinearGradient(0f, 0f, 0f, horizon, 0xFF06040C.toInt(), 0xFF1A1030.toInt(), Shader.TileMode.CLAMP)
        floorShade = LinearGradient(0f, horizon, 0f, h.toFloat(), 0xFF120B22.toInt(), 0xFF07050D.toInt(), Shader.TileMode.CLAMP)
        vignette = RadialGradient(w / 2f, h * 0.55f, max(w, h) * 0.75f,
            intArrayOf(0x00000000, 0x00000000, 0xCC000000.toInt()), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        beamLength = h * 1.15f
        for ((i, b) in beams.withIndex()) {
            // Along the beam's own +y axis: bright at the lamp, gone by the floor.
            beamShaders[i] = LinearGradient(0f, 0f, 0f, beamLength,
                intArrayOf(alpha(b.color, 0.55f), alpha(b.color, 0.22f), alpha(b.color, 0f)), floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP)
            poolShaders[i] = RadialGradient(0f, 0f, 1f, intArrayOf(alpha(b.color, 0.42f), alpha(b.color, 0f)), null,
                Shader.TileMode.CLAMP)
        }
    }

    override fun drawBehind(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val t = clock
        fill.shader = wall
        canvas.drawRect(0f, 0f, w, horizon, fill)
        fill.shader = floorShade
        canvas.drawRect(0f, horizon, w, h, fill)
        fill.shader = null
        danceFloor(canvas, w, h, t)
        // Where each beam lands, a soft pool of its colour on the floor.
        for ((i, b) in beams.withIndex()) {
            val a = angle(b, t)
            val hitY = h * 0.86f
            val hitX = b.x * w + sin(a) * (hitY / cos(a))
            m.setScale(h * 0.32f, h * 0.1f)
            m.postTranslate(hitX, hitY)
            poolShaders[i]?.setLocalMatrix(m)
            add.shader = poolShaders[i]
            canvas.drawOval(hitX - h * 0.32f, hitY - h * 0.1f, hitX + h * 0.32f, hitY + h * 0.1f, add)
        }
        add.shader = null
        lamps(canvas, w, t)
    }

    override fun drawFront(canvas: Canvas, headX: Float, headY: Float) {
        val w = width.toFloat()
        val h = height.toFloat()
        val t = clock
        for ((i, b) in beams.withIndex()) {
            val a = angle(b, t)
            val spread = beamLength * 0.2f
            canvas.save()
            canvas.translate(b.x * w, -h * 0.02f)
            canvas.rotate(-Math.toDegrees(a.toDouble()).toFloat())
            path.reset()
            path.moveTo(-h * 0.015f, 0f)
            path.lineTo(h * 0.015f, 0f)
            path.lineTo(spread, beamLength)
            path.lineTo(-spread, beamLength)
            path.close()
            add.shader = beamShaders[i]
            canvas.drawPath(path, add)
            canvas.restore()
        }
        add.shader = null
        sparkles(canvas, w, h, t)
        fill.shader = vignette
        canvas.drawRect(0f, 0f, w, h, fill)
        fill.shader = null
    }

    // A perspective grid of floor tiles; a few at a time light up in the club's colours, rolling across the floor.
    private fun danceFloor(c: Canvas, w: Float, h: Float, t: Float) {
        val rows = 7
        val cols = 12
        val vx = w / 2f
        val vy = horizon - h * 0.9f
        fun rowY(k: Int): Float = horizon + (h - horizon) * (k.toFloat() / rows).let { it * it * 0.6f + it * 0.4f }
        // x at the floor's front edge for column line j, carried up toward the vanishing point.
        fun colX(j: Int, y: Float): Float {
            val front = -w * 0.35f + (w * 1.7f) * j / cols
            val f = (y - vy) / (h - vy)
            return vx + (front - vx) * f
        }
        for (k in 0 until rows) {
            val y0 = rowY(k)
            val y1 = rowY(k + 1)
            for (j in 0 until cols) {
                val wave = sin(t * 1.6f - j * 0.7f + k * 1.1f) * 0.5f + sin(t * 0.9f + j * 1.3f - k * 0.5f) * 0.5f
                val lit = ((wave - 0.35f) / 0.65f).coerceIn(0f, 1f)
                val color = tileColors[Math.floorMod(j * 3 + k * 2 + (t * 0.5f).toInt(), tileColors.size)]
                fill.color = alpha(color, 0.05f + 0.3f * lit * (0.4f + 0.6f * k / rows))
                path.reset()
                path.moveTo(colX(j, y0), y0)
                path.lineTo(colX(j + 1, y0), y0)
                path.lineTo(colX(j + 1, y1), y1)
                path.lineTo(colX(j, y1), y1)
                path.close()
                c.drawPath(path, fill)
            }
        }
        line.strokeWidth = max(1f, h * 0.002f)
        line.color = 0x332A1E4A
        for (k in 0..rows) c.drawLine(0f, rowY(k), w, rowY(k), line)
        for (j in 0..cols) c.drawLine(colX(j, horizon), horizon, colX(j, h), h, line)
    }

    // The lamp heads along the ceiling the beams come from, each glowing in its colour.
    private fun lamps(c: Canvas, w: Float, t: Float) {
        val h = height.toFloat()
        val r = h * 0.022f
        for (b in beams) {
            val x = b.x * w
            fill.color = 0xFF0B0814.toInt()
            oval.set(x - r * 1.6f, -r, x + r * 1.6f, r * 1.4f)
            c.drawRoundRect(oval, r * 0.6f, r * 0.6f, fill)
            val flicker = 0.75f + 0.25f * sin(t * 7f + b.phase * 3f)
            fill.color = alpha(b.color, flicker)
            c.drawCircle(x, r * 0.9f, r * 0.55f, fill)
            fill.color = alpha(0xFFFFFFFF.toInt(), 0.8f * flicker)
            c.drawCircle(x, r * 0.9f, r * 0.25f, fill)
        }
    }

    // Mirror-ball reflections: small specks circling the room, each twinkling on and off.
    private fun sparkles(c: Canvas, w: Float, h: Float, t: Float) {
        for (i in 0 until SPARKS) {
            val seed = i * 97.13f
            val turn = t * 0.06f + (i * 0.618f) % 1f
            val x = ((turn % 1f + 1f) % 1f) * w * 1.1f - w * 0.05f
            val y = h * (0.06f + 0.9f * ((sin(seed) * 0.5f + 0.5f)))
            val tw = sin(t * (2f + i % 5) + seed)
            if (tw < 0.2f) continue
            val s = h * 0.006f * (0.6f + tw)
            fill.color = alpha(tileColors[i % tileColors.size], 0.35f + 0.5f * tw)
            c.drawCircle(x, y, s, fill)
            if (tw > 0.85f) {
                line.color = alpha(0xFFFFFFFF.toInt(), (tw - 0.85f) * 5f)
                line.strokeWidth = max(1f, s * 0.35f)
                c.drawLine(x - s * 3f, y, x + s * 3f, y, line)
                c.drawLine(x, y - s * 3f, x, y + s * 3f, line)
            }
        }
    }

    // How far a beam leans off straight down right now, in radians.
    private fun angle(b: Beam, t: Float): Float = b.tilt + b.swing * sin(t * b.speed + b.phase)

    private fun alpha(color: Int, a: Float): Int = (min(255f, max(0f, a * 255f)).toInt() shl 24) or (color and 0xFFFFFF)

    private companion object {
        const val HORIZON = 0.46f
        const val SPARKS = 28
    }
}
