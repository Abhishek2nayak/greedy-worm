package com.greedyworm.snakebattle.paint

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.greedyworm.snakebattle.R
import com.greedyworm.snakebattle.sim.Perk

object Art {
    const val ITEM_FILL = 0.88f
    const val ICON_FILL = 0.94f

    val FOODS = intArrayOf(
        R.drawable.food_00, R.drawable.food_01, R.drawable.food_02, R.drawable.food_03,
        R.drawable.food_04, R.drawable.food_05, R.drawable.food_06, R.drawable.food_07,
        R.drawable.food_08, R.drawable.food_09, R.drawable.food_10, R.drawable.food_11,
        R.drawable.food_12, R.drawable.food_13, R.drawable.food_14, R.drawable.food_15,
        R.drawable.food_16, R.drawable.food_17
    )

    fun flaskId(p: Perk): Int = when (p) {
        Perk.MAGNET -> R.drawable.bottle_magnet
        Perk.FEAST5 -> R.drawable.bottle_multiply
        Perk.TURBO -> R.drawable.bottle_speedup
        Perk.EAGLE_EYE -> R.drawable.bottle_zoom
        Perk.RADAR -> R.drawable.bottle_radar
        Perk.AGILITY -> R.drawable.bottle_turn
        Perk.FEAST10 -> R.drawable.bottle_multiply10
    }

    fun badgeId(p: Perk): Int = when (p) {
        Perk.MAGNET -> R.drawable.icon_magnet
        Perk.FEAST5 -> R.drawable.icon_x5
        Perk.TURBO -> R.drawable.icon_speed
        Perk.EAGLE_EYE -> R.drawable.icon_zoom
        Perk.RADAR -> R.drawable.icon_radar
        Perk.AGILITY -> R.drawable.icon_turn
        Perk.FEAST10 -> R.drawable.bottle_multiply10
    }

    fun load(res: Resources, id: Int): Bitmap? = try {
        BitmapFactory.decodeResource(res, id, BitmapFactory.Options().apply { inScaled = false })
    } catch (e: Exception) {
        null
    }
}
