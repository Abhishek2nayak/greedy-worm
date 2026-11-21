package com.greedyworm.snakebattle.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Outline
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.widget.LinearLayout

// One choice in a picker row (Backgrounds, Glow FX): its art, name and status. The one being looked at wears a thick
// gold ring; the one currently worn carries a green tick, so both are clear at a glance.
@SuppressLint("ViewConstructor")
class OptionCard(context: Context, private val kit: Kit, art: View, title: String) : FrameLayout(context) {

    private val status = kit.text("", 11f, 0xFFFFD66B.toInt(), shadow = false)
    private val tick = kit.text("✓", 13f, Kit.WHITE, shadow = false)

    init {
        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(kit.px(6), kit.px(6), kit.px(6), kit.px(6))
        }
        val frame = FrameLayout(context).apply {
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) =
                    outline.setRoundRect(0, 0, view.width, view.height, 10 * kit.dp)
            }
            clipToOutline = true
            addView(art, LayoutParams(-1, -1))
        }
        column.addView(frame, LinearLayout.LayoutParams(-1, 0, 1f))
        column.addView(kit.text(title, 13f).apply { gravity = Gravity.CENTER; kit.fitLabel(this, 13) },
            LinearLayout.LayoutParams(-1, kit.px(18)).apply { topMargin = kit.px(5) })
        status.gravity = Gravity.CENTER
        column.addView(status, LinearLayout.LayoutParams(-1, kit.px(15)))
        addView(column, LayoutParams(-1, -1))
        tick.gravity = Gravity.CENTER
        tick.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(0xFF2FAE4E.toInt())
            setStroke(kit.px(2), 0xFFFFFFFF.toInt())
        }
        addView(tick, LayoutParams(kit.px(22), kit.px(22), Gravity.TOP or Gravity.END).apply { setMargins(0, kit.px(2), kit.px(2), 0) })
        Juice.pressable(this)
    }

    fun show(selected: Boolean, worn: Boolean, label: String, owned: Boolean) {
        background = GradientDrawable().apply {
            cornerRadius = 14 * kit.dp
            setColor(if (selected) 0xFF3A2A1C.toInt() else 0xD9241A2C.toInt())
            setStroke(kit.px(if (selected) 3 else 1), if (selected) Kit.SUN else 0x40FFFFFF)
        }
        status.text = label
        status.setTextColor(if (worn) 0xFF6BE58A.toInt() else if (owned) 0xCCFFF1CF.toInt() else 0xFFFFD66B.toInt())
        tick.visibility = if (worn) View.VISIBLE else View.GONE
        isSelected = selected
        scaleX = if (selected) 1.04f else 1f
        scaleY = scaleX
    }
}
