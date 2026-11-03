package com.greedyworm.snakebattle.ui

import android.content.Context
import com.greedyworm.snakebattle.sim.Look

class Profile(context: Context) {

    private val sp = context.getSharedPreferences("greedy_profile", Context.MODE_PRIVATE)

    var nickname: String
        get() = sp.getString("nickname", "") ?: ""
        set(v) = sp.edit().putString("nickname", v.trim().take(16)).apply()

    var lookId: Int
        get() {
            val look = Look.byId(sp.getInt("look", 0))
            return if (owns(look)) look.id else 0
        }
        set(v) = sp.edit().putInt("look", v).apply()

    private val owned: Set<Int>
        get() = (sp.getString("owned_looks", "") ?: "").split(',').mapNotNull { it.toIntOrNull() }.toSet()

    fun owns(look: Look): Boolean = look.price == 0 || look.id in owned

    fun buy(look: Look): Boolean {
        if (owns(look)) return true
        if (coins < look.price) return false
        coins -= look.price
        sp.edit().putString("owned_looks", (owned + look.id).joinToString(",")).apply()
        return true
    }

    var soundOn: Boolean
        get() = sp.getBoolean("sound", true)
        set(v) = sp.edit().putBoolean("sound", v).apply()

    var coins: Int
        get() = sp.getInt("coins", 0)
        set(v) = sp.edit().putInt("coins", v.coerceAtLeast(0)).apply()

    var bestLength: Int
        get() = sp.getInt("best_length", 0)
        set(v) = sp.edit().putInt("best_length", v).apply()

    var takedowns: Int
        get() = sp.getInt("takedowns", 0)
        set(v) = sp.edit().putInt("takedowns", v).apply()

    var rounds: Int
        get() = sp.getInt("rounds", 0)
        set(v) = sp.edit().putInt("rounds", v).apply()
}
