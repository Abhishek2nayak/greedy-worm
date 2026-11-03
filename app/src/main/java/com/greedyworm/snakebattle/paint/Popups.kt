package com.greedyworm.snakebattle.paint

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import com.greedyworm.snakebattle.Score
import com.greedyworm.snakebattle.sim.Snake
import com.greedyworm.snakebattle.stage.Viewport

// Floating "+N" for food eaten and "-N" for length burned sprinting, rising from the player's head.
class Popups {

    private val label = Array(MAX) { "" }
    private val age = FloatArray(MAX) { LIFE }
    private val gain = BooleanArray(MAX)
    private var nextSlot = 0

    private var eatenSeen = 0f
    private var spentSeen = 0f
    private var gainPts = 0f
    private var spendPts = 0f
    private var gainClock = 0f
    private var spendClock = 0f

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
    }
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = fill.typeface
        textAlign = Paint.Align.CENTER
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        color = OUTLINE
    }

    fun reset(s: Snake) {
        age.fill(LIFE)
        eatenSeen = s.eaten
        spentSeen = s.spent
        gainPts = 0f
        spendPts = 0f
    }

    fun track(s: Snake, dt: Float) {
        if (s.eaten < eatenSeen || s.spent < spentSeen) reset(s)
        gainPts += (s.eaten - eatenSeen) * Score.SCALE
        spendPts += (s.spent - spentSeen) * Score.SCALE
        eatenSeen = s.eaten
        spentSeen = s.spent
        gainClock += dt
        spendClock += dt
        if (gainClock >= GAIN_EVERY && gainPts >= 1f) {
            val n = gainPts.toLong()
            add("+" + Score.indian(n), true)
            gainPts -= n
            gainClock = 0f
        }
        if (spendClock >= SPEND_EVERY && spendPts >= 1f) {
            val n = spendPts.toLong()
            add("-" + Score.indian(n), false)
            spendPts -= n
            spendClock = 0f
        }
        for (i in 0 until MAX) if (age[i] < LIFE) age[i] += dt
    }

    private fun add(text: String, up: Boolean) {
        label[nextSlot] = text
        gain[nextSlot] = up
        age[nextSlot] = 0f
        nextSlot = (nextSlot + 1) % MAX
    }

    fun draw(c: Canvas, s: Snake, v: Viewport) {
        if (!s.alive) return
        val u = v.ui
        val hx = v.sx(s.hx)
        val hy = v.sy(s.hy) - s.radius * v.scale - 10f * u
        for (i in 0 until MAX) {
            val t = age[i]
            if (t >= LIFE) continue
            val k = t / LIFE
            val pop = if (t < 0.12f) 0.7f + 0.3f * (t / 0.12f) else 1f
            val alpha = if (k < 0.6f) 255 else (255 * (1f - (k - 0.6f) / 0.4f)).toInt()
            fill.textSize = (if (gain[i]) 22f else 19f) * u * pop
            fill.color = if (gain[i]) GAIN else SPEND
            fill.alpha = alpha
            edge.textSize = fill.textSize
            edge.strokeWidth = 4f * u
            edge.alpha = alpha
            val x = hx + (if (gain[i]) -18f else 22f) * u
            val y = hy - k * RISE * u
            c.drawText(label[i], x, y, edge)
            c.drawText(label[i], x, y, fill)
        }
    }

    private companion object {
        const val MAX = 12
        const val LIFE = 0.9f
        const val RISE = 46f
        const val GAIN_EVERY = 0.2f
        const val SPEND_EVERY = 0.45f
        const val GAIN = 0xFF8CFF5A.toInt()
        const val SPEND = 0xFFFF6B6B.toInt()
        const val OUTLINE = 0xCC1C1033.toInt()
    }
}
