package com.greedyworm.snakebattle.paint

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.greedyworm.snakebattle.R
import com.greedyworm.snakebattle.sim.Perk
import com.greedyworm.snakebattle.sim.Treat

object Art {
    const val ITEM_FILL = 0.88f
    const val ICON_FILL = 0.94f

    val FOODS = intArrayOf(
        R.drawable.food_00, R.drawable.food_01, R.drawable.food_02, R.drawable.food_03,
        R.drawable.food_04, R.drawable.food_05, R.drawable.food_06, R.drawable.food_07,
        R.drawable.food_08, R.drawable.food_09, R.drawable.food_10, R.drawable.food_11,
        R.drawable.food_12, R.drawable.food_13, R.drawable.food_14, R.drawable.food_15,
        R.drawable.food_16, R.drawable.food_17, R.drawable.food_jelly_bean, R.drawable.food_gummy_bear
    )

    fun flask(res: Resources, p: Perk): Bitmap? = when (p) {
        Perk.MAGNET -> load(res, R.drawable.bottle_magnet)
        Perk.FEAST5 -> load(res, R.drawable.bottle_multiply)
        Perk.TURBO -> load(res, R.drawable.bottle_speedup)
        Perk.EAGLE_EYE -> load(res, R.drawable.bottle_zoom)
        Perk.RADAR -> load(res, R.drawable.bottle_radar)
        Perk.AGILITY -> load(res, R.drawable.bottle_turn)
        Perk.FEAST10 -> load(res, R.drawable.bottle_multiply10)
        Perk.SHIELD -> load(res, R.drawable.bottle_shield)
    }

    fun treat(res: Resources, t: Treat): Bitmap? = load(res, when (t) {
        Treat.MEAT -> R.drawable.food_meat
        Treat.FISH -> R.drawable.food_fish
        Treat.CHILI -> R.drawable.food_chili
        Treat.HONEY -> R.drawable.food_honey
        Treat.EGG -> R.drawable.food_golden_egg
        Treat.SAMOSA -> R.drawable.food_samosa
        Treat.LOLLIPOP -> R.drawable.food_lollipop
        Treat.KULFI -> R.drawable.food_kulfi
        Treat.MYSTERY -> R.drawable.food_mystery_box
        Treat.JALEBI -> R.drawable.food_jalebi
        Treat.MUSHROOM -> R.drawable.food_mushroom
        Treat.MAGNET -> R.drawable.food_magnet
        Treat.STAR_FRUIT -> R.drawable.food_star_fruit
        Treat.MANGO -> R.drawable.food_mango
        Treat.CHILI_BOMB -> R.drawable.food_chili_bomb
    })

    fun badge(res: Resources, p: Perk): Bitmap? = when (p) {
        Perk.MAGNET -> load(res, R.drawable.icon_magnet)
        Perk.FEAST5 -> load(res, R.drawable.icon_x5)
        Perk.TURBO -> load(res, R.drawable.icon_speed)
        Perk.EAGLE_EYE -> load(res, R.drawable.icon_zoom)
        Perk.RADAR -> load(res, R.drawable.icon_radar)
        Perk.AGILITY -> load(res, R.drawable.icon_turn)
        Perk.FEAST10 -> load(res, R.drawable.bottle_multiply10)
        Perk.SHIELD -> load(res, R.drawable.icon_shield)
    }

    fun load(res: Resources, id: Int): Bitmap? = try {
        BitmapFactory.decodeResource(res, id, BitmapFactory.Options().apply { inScaled = false })
    } catch (e: Exception) {
        null
    }
}
