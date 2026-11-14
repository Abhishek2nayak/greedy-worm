package com.greedyworm.snakebattle.ui

import android.content.Context
import com.greedyworm.snakebattle.BuildConfig
import com.greedyworm.snakebattle.sim.Look
import com.greedyworm.snakebattle.sim.VHead
import java.time.LocalDate

class Profile(context: Context) {

    private val sp = context.getSharedPreferences("greedy_profile", Context.MODE_PRIVATE)

    val daily = Daily(sp)

    init {
        Look.custom = design.toLook()
    }

    var design: Design
        get() = Design(
            body = sp.getInt("design_body", 0),
            stripes = sp.getBoolean("design_stripes", false),
            head = enumOrNull<VHead>(sp.getString("design_head", null)),
            // Designs saved before code-drawn parts kept only an image motif and fin under the old keys.
            pattern = sp.getString("design_pattern", null) ?: sp.getString("design_motif", null)?.let { "s:$it" },
            motifColor = sp.getInt("design_motif_color", 0xFFFFFFFF.toInt()),
            spikes = sp.getString("design_spikes", null) ?: sp.getString("design_fin", null)?.let { "s:$it" },
            finColor = sp.getInt("design_fin_color", 0xFFFFFFFF.toInt())
        )
        set(d) {
            sp.edit()
                .putInt("design_body", d.body)
                .putBoolean("design_stripes", d.stripes)
                .putString("design_head", d.head?.name)
                .putString("design_pattern", d.pattern)
                .remove("design_motif")
                .putInt("design_motif_color", d.motifColor)
                .putString("design_spikes", d.spikes)
                .remove("design_fin")
                .putInt("design_fin_color", d.finColor)
                .apply()
            Look.custom = d.toLook()
        }

    private inline fun <reified E : Enum<E>> enumOrNull(name: String?): E? =
        if (name == null) null else enumValues<E>().firstOrNull { it.name == name }

    var nickname: String
        get() = sp.getString("nickname", "") ?: ""
        set(v) = sp.edit().putString("nickname", v.trim().take(16)).apply()

    var lookId: Int
        get() {
            val look = Look.byId(sp.getInt("look", 0))
            val offered = look.id == Look.CUSTOM_ID || look in Look.SHOP
            return if (offered && owns(look)) look.id else 0
        }
        set(v) = sp.edit().putInt("look", v).apply()

    private val owned: Set<Int>
        get() = (sp.getString("owned_looks", "") ?: "").split(',').mapNotNull { it.toIntOrNull() }.toSet()

    // Test builds own every skin, so each one can be tried in a real round without earning coins first.
    fun owns(look: Look): Boolean = BuildConfig.DEBUG || look.price == 0 || look.id in owned

    fun buy(look: Look): Boolean {
        if (owns(look)) return true
        if (coins < look.price) return false
        coins -= look.price
        sp.edit().putString("owned_looks", (owned + look.id).joinToString(",")).apply()
        return true
    }

    // Sound effects and background music switch separately.
    var soundOn: Boolean
        get() = sp.getBoolean("sound", true)
        set(v) = sp.edit().putBoolean("sound", v).apply()

    // The mode PLAY starts, as a sim.Mode ordinal.
    var mode: Int
        get() = sp.getInt("mode", 0)
        set(v) = sp.edit().putInt("mode", v).apply()

    var musicOn: Boolean
        get() = sp.getBoolean("music", soundOn)
        set(v) = sp.edit().putBoolean("music", v).apply()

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

    // Experience across all rounds. Level n takes [xpToNext] of n more points to clear, so early levels come quickly.
    var xp: Int
        get() = sp.getInt("xp", 0)
        private set(v) = sp.edit().putInt("xp", v.coerceAtLeast(0)).apply()

    fun addXp(amount: Int) {
        xp += amount
    }

    val level: Int get() = levelAndRest().first

    // Points earned inside the current level; the level's size is xpToNext(level).
    val xpInLevel: Int get() = levelAndRest().second

    private fun levelAndRest(): Pair<Int, Int> {
        var lv = 1
        var left = xp
        while (left >= xpToNext(lv)) {
            left -= xpToNext(lv)
            lv++
        }
        return lv to left
    }

    fun xpToNext(level: Int): Int = 1000 + (level - 1) * 250

    private val today: String get() = LocalDate.now().toString()

    val adCoinsWatchedToday: Int
        get() {
            if (sp.getString("ad_coin_date", "") != today) return 0
            return sp.getInt("ad_coin_count", 0)
        }

    val canWatchAdForCoins: Boolean get() = adCoinsWatchedToday < MAX_AD_COINS_PER_DAY

    fun recordAdCoinWatch() {
        val d = today
        val count = if (sp.getString("ad_coin_date", "") == d) sp.getInt("ad_coin_count", 0) else 0
        sp.edit()
            .putString("ad_coin_date", d)
            .putInt("ad_coin_count", count + 1)
            .apply()
    }

    companion object {
        const val MAX_AD_COINS_PER_DAY = 5
        const val AD_COIN_REWARD = 50

        // Experience for one round: a share of the length reached, a bonus per takedown and a little for playing.
        fun roundXp(length: Int, takedowns: Int): Int = length / 10 + takedowns * 100 + 50
    }
}
