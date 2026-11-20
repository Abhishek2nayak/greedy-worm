package com.greedyworm.snakebattle.ui

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.greedyworm.snakebattle.R
import com.greedyworm.snakebattle.groupDigits

// Building blocks for the screens laid out in code (Skins, Shop), in the lobby's sticker style:
// flat colour faces, thick ink outlines and a darker lip underneath.
class Kit(private val ctx: Context) {

    val dp = ctx.resources.displayMetrics.density
    val heavy: Typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)

    fun px(v: Int): Int = (v * dp).toInt()

    fun text(s: CharSequence, size: Float, color: Int = WHITE, shadow: Boolean = color == WHITE): TextView =
        TextView(ctx).apply {
            text = s
            typeface = heavy
            textSize = size
            setTextColor(color)
            includeFontPadding = false
            if (shadow) setShadowLayer(0.01f, 0f, 2.5f * dp, INK)
        }

    // A sticker card: [face] colour with an ink outline sitting on a darker lip. [ring] replaces the outline when chosen.
    fun card(face: Int, radius: Int = 20, lip: Int = 6, ring: Int = SUN, ringWidth: Int = 3): Drawable {
        val under = GradientDrawable().apply {
            cornerRadius = radius * dp
            setColor(shade(face, 0.55f))
            setStroke(px(ringWidth), ring)
        }
        val top = GradientDrawable().apply {
            cornerRadius = radius * dp
            colors = intArrayOf(face, shade(face, 0.82f))
            orientation = GradientDrawable.Orientation.TOP_BOTTOM
            setStroke(px(ringWidth), ring)
        }
        return LayerDrawable(arrayOf(under, top)).apply { setLayerInset(1, 0, 0, 0, px(lip)) }
    }

    fun pill(color: Int): Drawable = GradientDrawable().apply {
        cornerRadius = 999f
        setColor(color)
        setStroke(px(2), INK)
    }

    // A back button, a row of tabs in the middle and the coin pill; returns the bar and the coin count's view.
    fun topBar(tabs: View, onBack: () -> Unit): Pair<View, TextView> {
        val column = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        val bar = FrameLayout(ctx)
        val title = text("WORM SHOP", 24f).apply { gravity = Gravity.CENTER }
        bar.addView(title, FrameLayout.LayoutParams(px(250), px(48), Gravity.CENTER))
        val back = text("←", 26f).apply {
            setBackgroundResource(R.drawable.btn_dark)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, px(6))
            contentDescription = ctx.getString(R.string.back)
            setOnClickListener { onBack() }
        }
        Juice.pressable(back)
        bar.addView(back, FrameLayout.LayoutParams(px(60), px(52), Gravity.START or Gravity.CENTER_VERTICAL))

        val coins = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundResource(R.drawable.pill_profile)
            setPadding(px(5), 0, px(16), 0)
            minimumWidth = px(124)
        }
        coins.addView(ImageView(ctx).apply { setImageResource(R.drawable.coin) }, LinearLayout.LayoutParams(px(32), px(32)))
        val count = text("0", 18f).apply { gravity = Gravity.CENTER }
        coins.addView(count, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = px(8) })
        bar.addView(coins, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, px(44), Gravity.END or Gravity.CENTER_VERTICAL))
        column.addView(bar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(52)))
        column.addView(tabs, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(44)).apply { topMargin = px(6) })
        return column to count
    }

    // Pill tabs; [pick] is told the index tapped. Returns the row and a function that shows which tab is chosen.
    fun tabs(names: List<String>, size: Float = 15f, height: Int = 48, pick: (Int) -> Unit): Pair<LinearLayout, (Int) -> Unit> {
        val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val views = names.mapIndexed { i, name ->
            text(name, size).apply {
                gravity = Gravity.CENTER
                maxLines = 1
                androidx.core.widget.TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(this, 9, size.toInt(), 1, android.util.TypedValue.COMPLEX_UNIT_SP)
                setPadding(px(4), 0, px(4), px(4))
                setOnClickListener { pick(i) }
            }
        }
        views.forEachIndexed { i, v ->
            Juice.pressable(v)
            row.addView(v, LinearLayout.LayoutParams(0, px(height), 1f).apply { if (i > 0) marginStart = px(6) })
        }
        val show: (Int) -> Unit = { chosen ->
            views.forEachIndexed { i, v ->
                v.setBackgroundResource(if (i == chosen) R.drawable.chip_on else R.drawable.chip_off)
                v.setPadding(px(4), 0, px(4), px(4))
                v.setTextColor(if (i == chosen) INK else WHITE)
                v.setShadowLayer(if (i == chosen) 0f else 0.01f, 0f, 2.5f * dp, INK)
            }
        }
        return row to show
    }

    fun coins(view: TextView, amount: Int) {
        view.text = groupDigits(amount)
    }

    companion object {
        const val INK = 0xFF400D16.toInt()
        const val WHITE = 0xFFFFF1CF.toInt()
        const val SUN = 0xFFFFC21F.toInt()

        // The card colours, flat and loud like a sticker sheet.
        val PALETTE = intArrayOf(
            0xFFFFE5AD.toInt(), 0xFFFFECCD.toInt(), 0xFFF1CF92.toInt(), 0xFFFFF3D5.toInt(),
            0xFFE5BB76.toInt(), 0xFFFFD898.toInt(), 0xFFF7DEB0.toInt()
        )

        fun shade(c: Int, k: Float): Int {
            val r = ((c shr 16) and 0xFF) * k
            val g = ((c shr 8) and 0xFF) * k
            val b = (c and 0xFF) * k
            return (0xFF shl 24) or (r.toInt() shl 16) or (g.toInt() shl 8) or b.toInt()
        }

        // A card colour for skin [id] whose main colour is [c]: walks the palette from a place set by the id, so the
        // grid varies, and skips any colour too close to the skin for it to stand out.
        fun cardColor(id: Int, c: Int): Int {
            val start = Math.floorMod(id * 3, PALETTE.size)
            for (k in PALETTE.indices) {
                val p = PALETTE[(start + k) % PALETTE.size]
                if (distance(p, c) > 22_000) return p
            }
            return PALETTE[3]
        }

        private fun distance(p: Int, c: Int): Int {
            val dr = ((p shr 16) and 0xFF) - ((c shr 16) and 0xFF)
            val dg = ((p shr 8) and 0xFF) - ((c shr 8) and 0xFF)
            val db = (p and 0xFF) - (c and 0xFF)
            return dr * dr * 2 + dg * dg * 4 + db * db * 3
        }
    }
}
