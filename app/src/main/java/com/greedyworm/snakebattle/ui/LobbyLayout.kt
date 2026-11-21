package com.greedyworm.snakebattle.ui

import android.content.Context
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import android.widget.FrameLayout
import kotlin.math.roundToInt

/** Positions lobby controls using percentages of the available landscape area (left, top, width, height). */
class LobbyLayout(context: Context, attrs: AttributeSet) : FrameLayout(context, attrs) {
    private val regions = mutableMapOf<View, RectF>()
    override fun onFinishInflate() {
        super.onFinishInflate()
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            val tag = child.tag as? String ?: continue
            val (x, y, w, h) = tag.split(",").map { it.toFloat() / 100 }
            regions[child] = RectF(x, y, x + w, y + h)
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = (MeasureSpec.getSize(widthMeasureSpec) - paddingLeft - paddingRight).coerceAtLeast(0)
        val h = (MeasureSpec.getSize(heightMeasureSpec) - paddingTop - paddingBottom).coerceAtLeast(0)
        for ((child, r) in regions) {
            val lp = child.layoutParams as LayoutParams
            lp.leftMargin = (w * r.left).roundToInt()
            lp.topMargin = (h * r.top).roundToInt()
            lp.width = (w * r.width()).roundToInt()
            lp.height = (h * r.height()).roundToInt()
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }
}
