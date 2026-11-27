package com.greedyworm.snakebattle.ui

import android.content.Context

// The parts of the player's save the Android side still touches: purchases, Remove Ads and rewarded-coin limits.
// Everything else (skins, coins spent, settings, progress) belongs to the Godot game, which reads and writes the same
// SharedPreferences file ("greedy_profile" — the name stays so existing saves carry over). Keys match game.gd.
class Profile(context: Context) {

    private val sp = context.getSharedPreferences("greedy_profile", Context.MODE_PRIVATE)

    private val owned: Set<Int>
        get() = (sp.getString("owned_looks", "") ?: "").split(',').mapNotNull { it.toIntOrNull() }.toSet()

    // Gives skins without charging, for shop bundles.
    fun grantLooks(ids: Collection<Int>) {
        if (ids.isEmpty()) return
        sp.edit().putString("owned_looks", (owned + ids).joinToString(",")).apply()
    }

    // Bought "Remove Ads": no banner and no ads between rounds. Rewarded ads stay, since the player asks for those.
    var noAds: Boolean
        get() = sp.getBoolean("no_ads", false)
        set(v) = sp.edit().putBoolean("no_ads", v).apply()

    // One-time shop offers already bought, by product id.
    val offers: Set<String> get() = sp.getStringSet("offers", emptySet()) ?: emptySet()

    fun recordOffer(id: String) {
        sp.edit().putStringSet("offers", offers + id).apply()
    }

    // Store purchase tokens already paid out, so a purchase seen again on restore is never credited twice.
    fun creditedOnce(token: String): Boolean {
        val seen = (sp.getString("credited", "") ?: "").split('\n').filter { it.isNotEmpty() }
        if (token in seen) return false
        sp.edit().putString("credited", (seen + token).takeLast(64).joinToString("\n")).apply()
        return true
    }

    var coins: Int
        get() = sp.getInt("coins", 0)
        set(v) = sp.edit().putInt("coins", v.coerceAtLeast(0)).apply()

    private val today: String get() = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())

    private val adCoinsWatchedToday: Int
        get() = if (sp.getString("ad_coin_date", "") != today) 0 else sp.getInt("ad_coin_count", 0)

    val canWatchAdForCoins: Boolean get() = adCoinsWatchedToday < MAX_AD_COINS_PER_DAY

    fun recordAdCoinWatch() {
        val d = today
        val count = if (sp.getString("ad_coin_date", "") == d) sp.getInt("ad_coin_count", 0) else 0
        sp.edit().putString("ad_coin_date", d).putInt("ad_coin_count", count + 1).apply()
    }

    companion object {
        const val MAX_AD_COINS_PER_DAY = 5
        const val AD_COIN_REWARD = 50
    }
}
