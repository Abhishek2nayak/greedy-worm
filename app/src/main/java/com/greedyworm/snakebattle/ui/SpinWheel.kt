package com.greedyworm.snakebattle.ui

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import kotlin.math.*

/** Resolution-independent wheel. The pointer stays fixed; amounts rotate with their actual segments. */
class SpinWheel @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    var wheelAngle = 0f
        set(value) { field = value; invalidate() }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val pointer = Path()
    override fun onDraw(c: Canvas) {
        val cx = width / 2f; val cy = height / 2f
        val r = min(width, height) * .44f
        if (r <= 0) return
        paint.shader = LinearGradient(cx, cy-r, cx, cy+r, intArrayOf(0xFFFFF5B2.toInt(), Kit.SUN, 0xFFAA5A10.toInt()), null, Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, r * 1.1f, paint); paint.shader = null
        paint.color = 0xFF5A0B18.toInt(); c.drawCircle(cx, cy, r * 1.02f, paint)
        c.save(); c.rotate(wheelAngle, cx, cy)
        rect.set(cx-r, cy-r, cx+r, cy+r)
        for (i in SpinRules.rewards.indices) {
            paint.color = if (i % 2 == 0) 0xFF813BC2.toInt() else 0xFFC58BFA.toInt()
            c.drawArc(rect, -112.5f + i * 45, 45f, true, paint)
            paint.style = Paint.Style.STROKE; paint.strokeWidth = r * .012f; paint.color = Kit.SUN
            c.drawArc(rect, -112.5f + i * 45, 45f, true, paint); paint.style = Paint.Style.FILL
            c.save(); c.rotate(i * 45f, cx, cy)
            paint.color = if (i % 2 == 0) Kit.WHITE else Kit.INK
            paint.textAlign = Paint.Align.CENTER; paint.typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
            paint.textSize = r * .15f
            if (r > 70 * resources.displayMetrics.density) {
                c.drawText(SpinRules.rewards[i].toString(), cx, cy-r*.64f, paint)
                paint.textSize = r * .12f; paint.color = 0xFFE8AF2C.toInt()
                c.drawText("●", cx, cy-r*.82f, paint)
            }
            c.restore()
        }
        c.restore()
        for (i in 0 until 16) {
            val a = i * PI / 8
            paint.color = if (i % 2 == 0) 0xFFFFF5CF.toInt() else 0xFFFFCB42.toInt()
            c.drawCircle(cx + cos(a).toFloat()*r*1.055f, cy + sin(a).toFloat()*r*1.055f, r*.022f, paint)
        }
        paint.color = Kit.SUN; c.drawCircle(cx,cy,r*.24f,paint)
        paint.color = 0xFF7A0D1D.toInt(); c.drawCircle(cx,cy,r*.19f,paint)
        paint.textSize = r*.22f; paint.color = Kit.WHITE; paint.textAlign = Paint.Align.CENTER
        c.drawText("★",cx,cy+r*.075f,paint)
        pointer.reset(); pointer.moveTo(cx-r*.14f,cy-r*1.14f);pointer.lineTo(cx+r*.14f,cy-r*1.14f)
        pointer.lineTo(cx,cy-r*.80f);pointer.close()
        paint.color = 0xFFFFD14C.toInt();c.drawPath(pointer,paint)
        paint.style=Paint.Style.STROKE;paint.strokeWidth=r*.015f;paint.color=0xFFFFF4BD.toInt();c.drawPath(pointer,paint);paint.style=Paint.Style.FILL
    }
}
