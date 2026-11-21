package com.greedyworm.snakebattle.ui

import android.content.Context
import com.greedyworm.snakebattle.BuildConfig
import com.greedyworm.snakebattle.sim.Face
import com.greedyworm.snakebattle.sim.Aura
import com.greedyworm.snakebattle.sim.Kitbash
import com.greedyworm.snakebattle.sim.Look
import com.greedyworm.snakebattle.sim.VHead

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
            finColor = sp.getInt("design_fin_color", 0xFFFFFFFF.toInt()),
            face = enumOrNull<Face>(sp.getString("design_face", null)) ?: Face.ROUND,
            kitbash = if (sp.getInt("kit_body", -1) < 0) null else Kitbash(
                sp.getInt("kit_head", 0), sp.getInt("kit_body", 0), sp.getInt("kit_tail", 0),
                sp.getInt("kit_hue", Kitbash.ORIGINAL))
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
                .putString("design_face", d.face.name)
                .putInt("kit_head", d.kitbash?.head ?: -1)
                .putInt("kit_body", d.kitbash?.body ?: -1)
                .putInt("kit_tail", d.kitbash?.tail ?: -1)
                .putInt("kit_hue", d.kitbash?.hue ?: Kitbash.ORIGINAL)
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
            // New players start in a painted premium skin instead of a plain striped worm.
            val look = Look.byId(sp.getInt("look", Look.STARTER_ID))
            val offered = look.id == Look.CUSTOM_ID || look in Look.SHOP
            return if (offered && owns(look)) look.id else Look.STARTER_ID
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

    // The shop's free gift, once a day.
    val canClaimGift: Boolean get() = sp.getString("gift_date", "") != today

    fun claimGift(): Boolean {
        if (!canClaimGift) return false
        sp.edit().putString("gift_date", today).apply()
        coins += FREE_GIFT
        return true
    }

    // Credit and record the spin together, before its presentation animation starts.
    // A pending result is displayed again after interruption, never paid twice.
    val canSpin: Boolean get() = SpinRules.available(spinDay(), sp.getInt("spin_day", 0))
    val spinPending: Boolean get() = sp.getBoolean("spin_pending", false)
    val lastSpinIndex: Int get() = sp.getInt("spin_index", 0).coerceIn(0, 7)

    fun claimSpin(): Int? = synchronized(SPIN_LOCK) {
        if (!canSpin || spinPending) return@synchronized null
        val index = kotlin.random.Random.nextInt(SpinRules.rewards.size)
        val saved = sp.edit().putInt("spin_day", spinDay()).putInt("spin_index", index)
            .putBoolean("spin_pending", true).putInt("coins", coins + SpinRules.reward(index)).commit()
        if (saved) index else null
    }

    fun acknowledgeSpin() { sp.edit().putBoolean("spin_pending", false).apply() }

    private fun spinDay(): Int = java.util.Calendar.getInstance().let {
        it.get(java.util.Calendar.YEAR) * 10000 + (it.get(java.util.Calendar.MONTH) + 1) * 100 + it.get(java.util.Calendar.DAY_OF_MONTH)
    }

    val nextSpinMillis: Long get() {
        val midnight = java.util.Calendar.getInstance().apply {
            add(java.util.Calendar.DAY_OF_MONTH, 1)
            set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
        }
        return (midnight.timeInMillis - System.currentTimeMillis()).coerceAtLeast(0)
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

    val arenaBackground: ArenaBackground
        get() = enumOrNull<ArenaBackground>(sp.getString("arena_background", null))
            ?.takeIf(::ownsBackground) ?: ArenaBackground.CLASSIC

    fun ownsBackground(floor: ArenaBackground) = floor.price == 0 ||
        sp.getBoolean("owns_bg_${floor.name}", false) ||
        (floor == ArenaBackground.CIRCUIT && sp.getBoolean("owns_circuit", false))

    // Buys the floor if needed, then wears it. False when the player can't afford it.
    fun equipBackground(floor: ArenaBackground): Boolean {
        val edit = sp.edit()
        if (!ownsBackground(floor)) {
            if (coins < floor.price) return false
            edit.putInt("coins", coins - floor.price).putBoolean("owns_bg_${floor.name}", true)
        }
        edit.putString("arena_background", floor.name).apply()
        return true
    }

    // The glow worn over the skin (Skins → Glow FX).
    var aura: Aura
        get() = Aura.byName(sp.getString("aura", null)).takeIf(::ownsAura) ?: Aura.NONE
        set(v) = sp.edit().putString("aura", v.name).apply()

    fun ownsAura(a: Aura) = a.price == 0 || sp.getBoolean("owns_aura_${a.name}", false)

    // Buys the glow if needed, then wears it. False when the player can't afford it.
    fun equipAura(a: Aura): Boolean {
        val edit = sp.edit()
        if (!ownsAura(a)) {
            if (coins < a.price) return false
            edit.putInt("coins", coins - a.price).putBoolean("owns_aura_${a.name}", true)
        }
        edit.putString("aura", a.name).apply()
        return true
    }

    val hasBestKills: Boolean get() = sp.contains("best_kills")

    var bestKills: Int
        get() = sp.getInt("best_kills", 0)
        set(value) = sp.edit().putInt("best_kills", value).apply()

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

    private val today: String get() = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())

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
        private val SPIN_LOCK = Any()
        const val MAX_AD_COINS_PER_DAY = 5
        const val AD_COIN_REWARD = 50
        const val FREE_GIFT = 50

        // Experience for one round: a share of the length reached, a bonus per takedown and a little for playing.
        fun roundXp(length: Int, takedowns: Int): Int = length / 10 + takedowns * 100 + 50
    }
}
