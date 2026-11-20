package com.greedyworm.snakebattle.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.greedyworm.snakebattle.R
import com.greedyworm.snakebattle.groupDigits
import com.greedyworm.snakebattle.sim.Look
import com.greedyworm.snakebattle.sim.Rarity

// One skin in the collection: its name in heavy ink type on a loud flat card, the worm standing on an ink shadow,
// and a footer with its rarity and price (or a tick once it is yours).
@SuppressLint("ViewConstructor")
class SkinCard(context: Context, private val kit: Kit, val look: Look, art: Bitmap?, title: String = look.title) :
    FrameLayout(context) {

    private val face = Kit.cardColor(look.id, look.colors[0])
    private val price: TextView
    private val coin: ImageView
    private val badge: TextView
    private val lock: ImageView

    init {
        clipChildren = false
        val col = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(kit.px(10), kit.px(6), kit.px(10), kit.px(10))
        }
        col.addView(kit.text(title.uppercase(), 12f, Kit.INK, false).apply {
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(0, 0, kit.px(20), 0)
            setLineSpacing(0f, 0.9f)
        })
        val stage = FrameLayout(context)
        stage.addView(Shadow(context), LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, kit.px(14), Gravity.BOTTOM).apply {
            setMargins(kit.px(14), 0, kit.px(14), kit.px(2))
        })
        stage.addView(LookSwatch(context).apply {
            boxed = false
            this.look = this@SkinCard.look
            card = art
            isClickable = false
        }, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT).apply { bottomMargin = kit.px(4) })
        col.addView(stage, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        val footer = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val rarity = look.rarity
        footer.addView(kit.text(rarityName(rarity), 9f, Kit.WHITE, false).apply {
            background = kit.pill(0xFF932030.toInt())
            setPadding(kit.px(7), kit.px(2), kit.px(7), kit.px(2))
        })
        footer.addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
        lock = ImageView(context).apply { setImageResource(R.drawable.icon_lock) }
        footer.addView(lock, LinearLayout.LayoutParams(kit.px(16), kit.px(16)).apply { marginEnd = kit.px(2) })
        coin = ImageView(context).apply { setImageResource(R.drawable.coin) }
        footer.addView(coin, LinearLayout.LayoutParams(kit.px(18), kit.px(18)))
        price = kit.text("", 10f, Kit.INK, false)
        footer.addView(price, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            marginStart = kit.px(3)
        })
        col.addView(footer)
        addView(col, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        badge = kit.text("✓", 15f, Kit.WHITE).apply {
            gravity = Gravity.CENTER
            background = kit.pill(0xFF2FD36A.toInt())
            visibility = View.GONE
        }
        addView(badge, LayoutParams(kit.px(28), kit.px(28), Gravity.TOP or Gravity.END).apply { setMargins(0, kit.px(4), kit.px(4), 0) })
        Juice.pressable(this)
        contentDescription = title
        show(owned = false, equipped = false, selected = false)
    }

    fun show(owned: Boolean, equipped: Boolean, selected: Boolean) {
        background = if (selected) kit.card(face, ring = Kit.SUN, ringWidth = 4) else kit.card(face)
        lock.visibility = if (owned) View.GONE else View.VISIBLE
        coin.visibility = if (owned || look.price == 0) View.GONE else View.VISIBLE
        price.text = when {
            equipped -> context.getString(R.string.skin_equipped).uppercase()
            owned -> context.getString(R.string.skin_owned).uppercase()
            look.price == 0 -> context.getString(R.string.skin_free).uppercase()
            else -> groupDigits(look.price)
        }
        badge.visibility = if (equipped) View.VISIBLE else View.GONE
        isSelected = selected
    }

    private fun rarityName(r: Rarity): String = context.getString(when (r) {
        Rarity.COMMON -> R.string.rarity_common
        Rarity.RARE -> R.string.rarity_rare
        Rarity.EPIC -> R.string.rarity_epic
        Rarity.LEGENDARY -> R.string.rarity_legendary
    })

    // The flat ink ellipse every character stands on.
    private class Shadow(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x44400D16 }
        override fun onDraw(canvas: Canvas) {
            canvas.drawOval(0f, 0f, width.toFloat(), height.toFloat(), paint)
        }
    }
}
