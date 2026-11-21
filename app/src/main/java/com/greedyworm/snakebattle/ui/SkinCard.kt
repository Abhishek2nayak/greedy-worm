package com.greedyworm.snakebattle.ui

import android.annotation.SuppressLint
import android.content.Context
import com.greedyworm.snakebattle.paint.SnakePainter
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.greedyworm.snakebattle.R
import com.greedyworm.snakebattle.groupDigits
import com.greedyworm.snakebattle.sim.Look

// One skin in the collection: its name in heavy ink type on a loud flat card, the worm standing on an ink shadow,
// and a footer with its rarity and price (or a tick once it is yours).
@SuppressLint("ViewConstructor")
class SkinCard(context: Context, private val kit: Kit, val look: Look, painter: SnakePainter, title: String = look.title) :
    FrameLayout(context) {

    private val price = kit.text("", 13f)
    private val badge = kit.text("✓", 12f)
    private val rarity = kit.text("", 10f, Kit.WHITE, shadow = false)

    init {
        val column = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val stage = FrameLayout(context)
        stage.addView(LookSwatch(context).apply {
            this.painter = painter
            this.look = this@SkinCard.look
        }, LayoutParams(-1, -1))
        rarity.text = if (look.price == 0) "STARTER" else look.rarity.name
        rarity.background = kit.pill(if (look.price == 0) 0xFF2FAE4E.toInt() else look.rarity.color)
        rarity.setPadding(kit.px(7), kit.px(2), kit.px(7), kit.px(2))
        rarity.visibility = if (look.id == Look.CUSTOM_ID) View.GONE else View.VISIBLE
        stage.addView(rarity, LayoutParams(-2, -2, Gravity.TOP or Gravity.START).apply { setMargins(kit.px(6), kit.px(6), 0, 0) })
        stage.addView(kit.text(title,15f).apply {
            setBackgroundResource(R.drawable.card_caption)
            setPadding(kit.px(6),kit.px(8),kit.px(4),kit.px(4))
        }, LayoutParams(-1,-2,Gravity.BOTTOM))
        column.addView(stage, LinearLayout.LayoutParams(-1,0,1f))
        price.gravity = Gravity.CENTER
        price.setBackgroundResource(R.drawable.arcade_gold)
        column.addView(price, LinearLayout.LayoutParams(-1,kit.px(32)))
        addView(column,LayoutParams(-1,-1))
        badge.gravity=Gravity.CENTER
        badge.background=kit.pill(0xFF487139.toInt())
        addView(badge, LayoutParams(kit.px(22), kit.px(22), Gravity.TOP or Gravity.END))
        clipToOutline=true
        contentDescription=title
        Juice.pressable(this)
        show(false,false,false)
    }

    fun show(owned: Boolean, equipped: Boolean, selected: Boolean) {
        background = android.graphics.drawable.GradientDrawable().apply {
            cornerRadius = kit.px(8).toFloat()
            setColor(0xFF302437.toInt())
            setStroke(kit.px(if (selected || equipped) 3 else 2), if (selected) Kit.SUN else if (equipped) 0xFF4FD16E.toInt() else 0xFF635163.toInt())
        }
        setPadding(kit.px(2),kit.px(2),kit.px(2),kit.px(2))
        price.text = when {
            equipped -> "✓ " + context.getString(R.string.skin_equipped).uppercase()
            owned -> context.getString(R.string.skin_owned).uppercase()
            look.price == 0 -> context.getString(R.string.skin_free).uppercase()
            else -> "● ${groupDigits(look.price)}"
        }
        // Equipped green, owned dim, for sale gold with dark type: the state reads from the colour alone.
        when {
            equipped -> { price.setBackgroundResource(R.drawable.arcade_green); price.setTextColor(Kit.WHITE) }
            owned -> { price.setBackgroundResource(R.drawable.lobby_glass); price.setTextColor(0xCCFFF1CF.toInt()) }
            else -> { price.setBackgroundResource(R.drawable.arcade_yellow); price.setTextColor(Kit.ACTIVE_INK) }
        }
        price.setShadowLayer(if (equipped) 0.01f else 0f, 0f, if (equipped) 2f * kit.dp else 0f, Kit.INK)
        badge.visibility = if (equipped) View.VISIBLE else View.GONE
        isSelected = selected
    }

}
