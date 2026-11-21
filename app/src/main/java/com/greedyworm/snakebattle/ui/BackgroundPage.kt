package com.greedyworm.snakebattle.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Outline
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.greedyworm.snakebattle.R
import com.greedyworm.snakebattle.groupDigits
import com.greedyworm.snakebattle.paint.SnakePainter
import com.greedyworm.snakebattle.sim.Look

// Skins → Backgrounds: a big preview of the arena floor with your worm on it, a row of themes to pick from and one
// button to unlock or equip the chosen theme.
@SuppressLint("ViewConstructor")
class BackgroundPage(
    context: Context, private val profile: Profile, private val kit: Kit, painter: SnakePainter,
    private val needCoins: () -> Unit, private val changed: () -> Unit
) : LinearLayout(context) {

    private val floors = ArenaBackground.available(resources)
    private var selected = profile.arenaBackground
    private val stage = FrameLayout(context)
    private val snake = LookSwatch(context).also { it.painter = painter }
    private val name = kit.text("", 22f)
    private val action = kit.text("", 16f)
    private val cards = mutableListOf<OptionCard>()
    private val tiles = HashMap<Pair<ArenaBackground, Float>, BitmapDrawable>()

    init {
        orientation = VERTICAL
        stage.outlineProvider = rounded(14f)
        stage.clipToOutline = true
        addView(stage, LayoutParams(-1, 0, 1f))
        val food = intArrayOf(R.drawable.food_mango, R.drawable.food_samosa, R.drawable.food_lollipop, R.drawable.food_mushroom,
            R.drawable.food_jalebi, R.drawable.food_star_fruit, R.drawable.food_gummy_bear, R.drawable.food_fish)
        val positions = listOf(.10 to .25, .23 to .70, .58 to .16, .80 to .76, .90 to .40, .40 to .84, .66 to .62, .14 to .48)
        stage.addView(snake, FrameLayout.LayoutParams(1, 1, Gravity.CENTER))
        val foods = food.map { id -> ImageView(context).apply { setImageResource(id); stage.addView(this, FrameLayout.LayoutParams(1, 1)) } }
        stage.addView(name.apply { setPadding(kit.px(12), kit.px(10), 0, 0) }, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.START))
        stage.addOnLayoutChangeListener { _, l, t, r, b, ol, ot, orr, ob ->
            val w = r - l; val h = b - t
            if (w != orr - ol || h != ob - ot) stage.post {
                snake.layoutParams = FrameLayout.LayoutParams(w * 11 / 20, h * 3 / 4, Gravity.CENTER)
                val side = minOf(w / 16, h / 6)
                foods.forEachIndexed { i, image ->
                    image.layoutParams = FrameLayout.LayoutParams(side, side).apply {
                        leftMargin = (positions[i].first * w).toInt() - side / 2
                        topMargin = (positions[i].second * h).toInt() - side / 2
                    }
                }
            }
        }

        val row = LinearLayout(context).apply { setPadding(kit.px(2), kit.px(4), kit.px(2), kit.px(2)) }
        for (floor in floors) {
            val thumb = View(context).apply { background = tiled(floor, 0.5f) }
            val card = OptionCard(context, kit, thumb, floor.title).apply { setOnClickListener { selected = floor; refresh() } }
            cards.add(card)
            row.addView(card, LayoutParams(kit.px(104), -1).apply { marginEnd = kit.px(8) })
        }
        addView(HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            clipToPadding = false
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
            profile.arenaBackground == selected -> return
            !profile.ownsBackground(selected) && profile.coins < selected.price -> needCoins()
            profile.equipBackground(selected) -> { changed(); refresh() }
        }
    }

    fun refresh() {
        snake.look = Look.byId(profile.lookId)
        snake.aura = profile.aura
        stage.background = tiled(selected, 1f)
        name.text = selected.title.uppercase()
        floors.forEachIndexed { i, floor ->
            val worn = profile.arenaBackground == floor
            val owned = profile.ownsBackground(floor)
            cards[i].show(floor == selected, worn, when {
                worn -> "EQUIPPED"
                owned -> "OWNED"
                else -> "● ${groupDigits(floor.price)}"
            }, owned)
        }
        val worn = profile.arenaBackground == selected
        val owned = profile.ownsBackground(selected)
        styleAction(action, kit, when {
            worn -> "✓  EQUIPPED"
            owned -> "EQUIP"
            profile.coins >= selected.price -> "UNLOCK  ● ${groupDigits(selected.price)}"
            else -> "GET COINS  ·  NEED ● ${groupDigits(selected.price - profile.coins)}"
        }, enabled = !worn, buy = !owned && profile.coins >= selected.price)
    }

    private fun tiled(floor: ArenaBackground, zoom: Float): BitmapDrawable = tiles.getOrPut(floor to zoom) {
        val bmp = (context.getDrawable(floor.tile(resources)) as BitmapDrawable).bitmap
        // Shown about as big as in a round, scaled down for the small thumbnails.
        val size = (kit.dp * 240 * zoom).toInt().coerceAtLeast(16)
        val scaled = android.graphics.Bitmap.createScaledBitmap(bmp, size, size, true)
        BitmapDrawable(resources, scaled).apply { setTileModeXY(Shader.TileMode.REPEAT, Shader.TileMode.REPEAT) }
    }

    private fun rounded(radius: Float) = object : ViewOutlineProvider() {
        override fun getOutline(view: View, outline: Outline) = outline.setRoundRect(0, 0, view.width, view.height, radius * kit.dp)
    }

    companion object {
        // The big button under a picker: green to equip, gold to buy, dim once the choice is already worn.
        fun styleAction(v: TextView, kit: Kit, label: String, enabled: Boolean, buy: Boolean) {
            v.text = label
            v.isEnabled = enabled
            v.setBackgroundResource(if (!enabled) R.drawable.lobby_glass else if (buy) R.drawable.arcade_yellow else R.drawable.arcade_green)
            v.setTextColor(if (buy && enabled) 0xFF3A1C00.toInt() else Kit.WHITE)
            v.setShadowLayer(if (buy && enabled) 0f else 0.01f, 0f, if (buy && enabled) 0f else 2.5f * kit.dp, Kit.INK)
            v.alpha = if (enabled) 1f else 0.85f
        }
    }
}
