package com.greedyworm.snakebattle.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import com.greedyworm.snakebattle.groupDigits
import com.greedyworm.snakebattle.paint.SnakePainter
import com.greedyworm.snakebattle.sim.Aura
import com.greedyworm.snakebattle.sim.Look
import kotlin.math.cos
import kotlin.math.sin

// Skins → Glow FX: glows are worn over any skin. A live preview of your worm wearing the chosen glow, the row of
// glows, and one button to unlock or equip.
@SuppressLint("ViewConstructor")
class GlowPage(
    context: Context, private val profile: Profile, private val kit: Kit, painter: SnakePainter,
    private val needCoins: () -> Unit, private val changed: () -> Unit
) : LinearLayout(context) {

    private var selected = profile.aura
    private val snake = LookSwatch(context).also { it.painter = painter }
    private val name = kit.text("", 22f)
    private val hint = kit.text("Works with every skin", 12f, 0xB3FFF1CF.toInt(), shadow = false)
    private val action = kit.text("", 16f)
    private val cards = mutableListOf<OptionCard>()

    init {
        orientation = VERTICAL
        val stage = FrameLayout(context).apply {
            background = GradientDrawable().apply {
                gradientType = GradientDrawable.RADIAL_GRADIENT
                colors = intArrayOf(0xFF2A1D3D.toInt(), 0xFF0E0A16.toInt())
                gradientRadius = 420 * kit.dp
                cornerRadius = 14 * kit.dp
            }
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) =
                    outline.setRoundRect(0, 0, view.width, view.height, 14 * kit.dp)
            }
            clipToOutline = true
        }
        stage.addView(snake, FrameLayout.LayoutParams(-1, -1).apply { setMargins(kit.px(40), kit.px(20), kit.px(40), kit.px(8)) })
        val heading = LinearLayout(context).apply {
            orientation = VERTICAL
            setPadding(kit.px(12), kit.px(10), 0, 0)
            addView(name)
            addView(hint, LayoutParams(-2, -2).apply { topMargin = kit.px(3) })
        }
        stage.addView(heading, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.START))
        addView(stage, LayoutParams(-1, 0, 1f))

        val row = LinearLayout(context).apply { setPadding(kit.px(2), kit.px(4), kit.px(2), kit.px(2)) }
        for (aura in Aura.values()) {
            val card = OptionCard(context, kit, Orb(context, aura), aura.title).apply { setOnClickListener { selected = aura; refresh() } }
            cards.add(card)
            row.addView(card, LayoutParams(kit.px(96), -1).apply { marginEnd = kit.px(8) })
        }
        addView(HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            addView(row, LayoutParams(-2, -1))
        }, LayoutParams(-1, kit.px(104)).apply { topMargin = kit.px(8) })

        action.gravity = Gravity.CENTER
        action.setOnClickListener { act() }
        Juice.pressable(action)
        addView(action, LayoutParams(-1, kit.px(46)).apply { topMargin = kit.px(6) })
        refresh()
    }

    private fun act() {
        when {
            profile.aura == selected -> return
            !profile.ownsAura(selected) && profile.coins < selected.price -> needCoins()
            profile.equipAura(selected) -> { changed(); refresh() }
        }
    }

    fun refresh() {
        snake.look = Look.byId(profile.lookId)
        snake.aura = selected
        name.text = selected.title.uppercase()
        hint.text = if (selected == Aura.NONE) "Your skin's own look" else "Works with every skin"
        Aura.values().forEachIndexed { i, aura ->
            val worn = profile.aura == aura
            val owned = profile.ownsAura(aura)
            cards[i].show(aura == selected, worn, when {
                worn -> "EQUIPPED"
                owned -> if (aura.price == 0) "FREE" else "OWNED"
                else -> "● ${groupDigits(aura.price)}"
            }, owned)
        }
        val worn = profile.aura == selected
        val owned = profile.ownsAura(selected)
        BackgroundPage.styleAction(action, kit, when {
            worn -> "✓  EQUIPPED"
            owned -> "EQUIP"
            profile.coins >= selected.price -> "UNLOCK  ● ${groupDigits(selected.price)}"
            else -> "GET COINS  ·  NEED ● ${groupDigits(selected.price - profile.coins)}"
        }, enabled = !worn, buy = !owned && profile.coins >= selected.price)
    }

    // A glow's swatch: a ring of soft lights in its colours round a bright core, on the dark it will glow against.
    private class Orb(context: Context, private val aura: Aura) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun onDraw(c: Canvas) {
            c.drawColor(0xFF120C1A.toInt())
            val cx = width / 2f
            val cy = height / 2f
            val r = minOf(width, height) * 0.42f
            val colors = aura.palette
            if (colors.isEmpty()) {
                paint.shader = null
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = r * 0.12f
                paint.color = 0x80FFFFFF.toInt()
                c.drawCircle(cx, cy, r * 0.6f, paint)
                c.drawLine(cx - r * 0.42f, cy + r * 0.42f, cx + r * 0.42f, cy - r * 0.42f, paint)
                paint.style = Paint.Style.FILL
                return
            }
            for (i in colors.indices) {
                val a = i * 6.2832f / colors.size - 1.2f
                val x = cx + cos(a) * r * 0.45f
                val y = cy + sin(a) * r * 0.45f
                glow(c, x, y, r * 0.8f, colors[i], 0xD0)
            }
            glow(c, cx, cy, r * 0.45f, 0xFFFFFFFF.toInt(), 0xF0)
        }

        private fun glow(c: Canvas, x: Float, y: Float, radius: Float, color: Int, alpha: Int) {
            val rgb = color and 0xFFFFFF
            paint.shader = RadialGradient(x, y, radius, intArrayOf((alpha shl 24) or rgb, rgb), null, Shader.TileMode.CLAMP)
            c.drawCircle(x, y, radius, paint)
        }
    }
}
