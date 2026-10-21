package com.greedyworm.snakebattle.ui

import android.content.Context

class Profile(context: Context) {

    private val sp = context.getSharedPreferences("greedy_profile", Context.MODE_PRIVATE)

    var nickname: String
        get() = sp.getString("nickname", "") ?: ""
        set(v) = sp.edit().putString("nickname", v.trim().take(16)).apply()

    var lookId: Int
        get() = sp.getInt("look", 0)
        set(v) = sp.edit().putInt("look", v).apply()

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
