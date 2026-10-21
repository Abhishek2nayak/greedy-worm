package com.greedyworm.snakebattle.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import com.greedyworm.snakebattle.sim.Look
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

    var boxed = true

    private val dp = resources.displayMetrics.density
    private val ball = Paint(Paint.ANTI_ALIAS_FLAG)
    private val box = Paint(Paint.ANTI_ALIAS_FLAG)
    private val eye = Paint(Paint.ANTI_ALIAS_FLAG)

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
        val count = 22
        val r = h * 0.13f
        val left = w * 0.16f
        val right = w * 0.84f
        for (k in count - 1 downTo 0) {
            val t = k.toFloat() / (count - 1)
            val x = right - (right - left) * t
            val y = h * 0.5f + sin(t * 6.3f) * h * 0.16f
            val c = look.colorAt(k, count)
            ball.shader = RadialGradient(x - r * 0.3f, y - r * 0.35f, r * 1.2f,
                intArrayOf(Look.mix(c, 0xFFFFFFFF.toInt(), 0.35f), c, Look.mix(c, 0xFF000000.toInt(), 0.35f)),
                floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
            canvas.drawCircle(x, y, if (k == 0) r * 1.1f else r, ball)
            if (k == 0) {
                val dir = 1f
                for (s in intArrayOf(-1, 1)) {
                    val ex = x + r * 0.35f * dir
                    val ey = y + r * 0.45f * s
                    eye.color = 0xFFFFFFFF.toInt()
                    canvas.drawCircle(ex, ey, r * 0.38f, eye)
                    eye.color = 0xFF14101F.toInt()
                    canvas.drawCircle(ex + r * 0.15f, ey, r * 0.2f, eye)
                }
            }
        }
    }
}
