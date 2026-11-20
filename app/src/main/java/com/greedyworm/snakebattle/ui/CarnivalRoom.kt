package com.greedyworm.snakebattle.ui

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import com.greedyworm.snakebattle.R

/** Painted lobby with the equipped worm drawn by the same painter as gameplay. */
class CarnivalRoom @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : WormPreview(context, attrs) {
    private val backdrop = context.getDrawable(R.drawable.carnival_backdrop)!!
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    init {
        floorVisible = false
        size = 0.037f
        lengthScale = 0.38f
        roam = RectF(0.29f, 0.30f, 0.71f, 0.69f)
    }
    override fun drawBehind(canvas: Canvas) {
        backdrop.setBounds(0, 0, width, height)
        backdrop.draw(canvas)
        if (wormVisible) drawStage(canvas, width * .29f, height * .52f, width * .71f, height * .73f, paint)
    }
}

/** A neutral warm stage; the live character retains all of its original colors. */
class CarnivalPreview(context: Context) : WormPreview(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    init { floorVisible = false; size = .065f; lengthScale = 1.05f }
    override fun drawBehind(canvas: Canvas) {
        drawStage(canvas, width * .08f, height * .64f, width * .92f, height * .91f, paint)
    }
}

private fun drawStage(c: Canvas, l: Float, t: Float, r: Float, b: Float, p: Paint) {
    val depth = (b - t) * .20f
    p.shader = LinearGradient(l, t, l, b + depth, intArrayOf(0xFFFFE697.toInt(), 0xFFDF8D12.toInt(), 0xFF883611.toInt()), null, Shader.TileMode.CLAMP)
    c.drawOval(l, t + depth, r, b + depth, p)
    p.shader = LinearGradient(l, t, l, b, 0xFFFFF1CA.toInt(), 0xFFE3AA45.toInt(), Shader.TileMode.CLAMP)
    c.drawOval(l, t, r, b, p)
    p.shader = null
    p.style = Paint.Style.STROKE; p.color = 0xFFFFE18B.toInt(); p.strokeWidth = 3f
    c.drawOval(l, t, r, b, p)
    p.style = Paint.Style.FILL
}
