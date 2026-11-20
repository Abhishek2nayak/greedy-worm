package com.greedyworm.snakebattle

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.greedyworm.snakebattle.paint.SkinSprites
import com.greedyworm.snakebattle.sim.Look
import com.greedyworm.snakebattle.store.Catalog
import com.greedyworm.snakebattle.store.Kind
import com.greedyworm.snakebattle.store.PlayStore
import com.greedyworm.snakebattle.store.Product
import com.greedyworm.snakebattle.store.Store
import com.greedyworm.snakebattle.store.Tag
import com.greedyworm.snakebattle.ui.DiscoRoom
import com.greedyworm.snakebattle.ui.Juice
import com.greedyworm.snakebattle.ui.Kit
import com.greedyworm.snakebattle.ui.LookSwatch
import com.greedyworm.snakebattle.ui.Profile


/** Existing billing/reward pages, hosted by the unified shop. Purchase grants stay in Store. */
class ShopPanel(private val activity: AppCompatActivity, private val profile: Profile,
                private val kit: Kit, private val onChanged: () -> Unit) : android.content.ContextWrapper(activity) {
    private val store: Store = PlayStore.start(activity)
    private val buttons = HashMap<String, TextView>()
    private lateinit var adButton: TextView
    private lateinit var adLeft: TextView
    private lateinit var giftButton: TextView
    val pages: List<View> = listOf(coinsPage(), offersPage(), freePage())
    fun resume() { store.listener = { outcome -> settled(outcome) }; refresh() }
    fun pause() { store.listener = null }
    private fun settled(outcome: Store.Outcome?) {
        when (outcome) {
            is Store.Outcome.Granted -> {
                val p = outcome.product
                val msg = when {
                    p.looks.isNotEmpty() || p.removeAds -> getString(R.string.shop_unlocked, p.title)
                    else -> getString(R.string.shop_got, groupDigits(p.coins))
                }
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            }
            is Store.Outcome.Pending -> Toast.makeText(this, R.string.shop_pending, Toast.LENGTH_LONG).show()
            is Store.Outcome.Failed -> Toast.makeText(this, R.string.shop_failed, Toast.LENGTH_SHORT).show()
            Store.Outcome.Cancelled, null -> Unit
        }
        refresh()
    }

    private fun refresh() {
        onChanged()
        val bought = profile.offers
        for ((id, b) in buttons) {
            val p = Catalog.byId(id) ?: continue
            val owned = p.kind == Kind.ONCE && id in bought
            b.text = if (owned) getString(R.string.shop_owned) else store.price(p)
            b.isEnabled = !owned
            b.setPadding(0, 0, 0, kit.px(6))
        }
        val left = Profile.MAX_AD_COINS_PER_DAY - profile.adCoinsWatchedToday
        adLeft.text = getString(R.string.shop_watch_left, left, Profile.MAX_AD_COINS_PER_DAY)
        adButton.isEnabled = profile.canWatchAdForCoins
        giftButton.isEnabled = profile.canClaimGift
        giftButton.text = getString(if (profile.canClaimGift) R.string.shop_claim else R.string.shop_tomorrow)
        for (b in listOf(adButton, giftButton)) b.setPadding(0, 0, 0, kit.px(6))
    }

    // ---- Coins ----

    private fun coinsPage(): View {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; clipChildren = false }
        Catalog.COINS.forEachIndexed { i, p ->
            row.addView(coinCard(p, i), LinearLayout.LayoutParams(kit.px(150), ViewGroup.LayoutParams.MATCH_PARENT).apply {
                if (i > 0) marginStart = kit.px(10)
            })
        }
        return android.widget.HorizontalScrollView(this).apply { isFillViewport = true; addView(row) }
    }

    private fun coinCard(p: Product, i: Int): View {
        val frame = FrameLayout(this).apply { clipChildren = false }
        val face = Kit.PALETTE[intArrayOf(0, 1, 3, 5, 2, 0)[i]]
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = kit.card(face)
            setPadding(kit.px(8), kit.px(18), kit.px(8), kit.px(14))
        }
        // Bigger packs get bigger piles.
        val art = ImageView(this).apply { setImageResource(p.art); scaleType = ImageView.ScaleType.FIT_CENTER }
        col.addView(art, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply {
            val shrink = kit.px(intArrayOf(26, 18, 10, 6, 2, 0)[i])
            setMargins(shrink, shrink, shrink, kit.px(4))
        })
        col.addView(kit.text(p.title, 22f, Kit.INK, false).apply { gravity = Gravity.CENTER })
        val bonus = kit.text(if (p.bonus > 0) getString(R.string.shop_bonus, p.bonus) else " ", 12f, Kit.WHITE, false).apply {
            gravity = Gravity.CENTER
            setPadding(kit.px(8), kit.px(2), kit.px(8), kit.px(2))
            if (p.bonus > 0) background = kit.pill(0xFFFF4A4A.toInt())
        }
        col.addView(bonus, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = kit.px(4)
        })
        col.addView(priceButton(p), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, kit.px(50)).apply { topMargin = kit.px(10) })
        frame.addView(col, match())
        p.tag?.let { tag ->
            val label = kit.text(getString(if (tag == Tag.POPULAR) R.string.shop_popular else R.string.shop_best), 11f).apply {
                gravity = Gravity.CENTER
                background = kit.pill(if (tag == Tag.POPULAR) 0xFFB22C35.toInt() else 0xFF82521A.toInt())
                setPadding(kit.px(10), kit.px(4), kit.px(10), kit.px(4))
            }
            frame.addView(label, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply { topMargin = -kit.px(11) })
        }
        frame.setOnClickListener { store.buy(activity, p) }
        Juice.pressable(frame)
        return frame
    }

    private fun priceButton(p: Product): TextView = kit.text(p.fallbackPrice, 18f).apply {
        setBackgroundResource(R.drawable.btn_green)
        gravity = Gravity.CENTER
        setPadding(0, 0, 0, kit.px(6))
        setOnClickListener { store.buy(activity, p) }
        buttons[p.id] = this
    }

    // ---- Offers ----

    private fun offersPage(): View {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; clipChildren = false }
        Catalog.OFFERS.forEachIndexed { i, p ->
            row.addView(offerCard(p, i), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
                if (i > 0) marginStart = kit.px(14)
            })
        }
        return row
    }

    private fun offerCard(p: Product, i: Int): View {
        val face = Kit.PALETTE[intArrayOf(0, 3, 1)[i]]
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = kit.card(face, radius = 24)
            setPadding(kit.px(14), kit.px(12), kit.px(14), kit.px(16))
        }
        col.addView(kit.text(p.title.uppercase(), 22f, Kit.INK, false).apply { gravity = Gravity.CENTER })
        val show = FrameLayout(this)
        if (p.removeAds) {
            // A struck-out AD tag.
            show.addView(kit.text("AD", 40f).apply {
                gravity = Gravity.CENTER
                background = kit.card(0xFFFF4A4A.toInt(), radius = 18, lip = 5)
                paintFlags = paintFlags or android.graphics.Paint.STRIKE_THRU_TEXT_FLAG
                setPadding(kit.px(22), kit.px(6), kit.px(22), kit.px(12))
            }, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        } else if (p.looks.isEmpty()) {
            show.addView(ImageView(this).apply { setImageResource(p.art); scaleType = ImageView.ScaleType.FIT_CENTER },
                FrameLayout.LayoutParams(kit.px(90), kit.px(90), Gravity.CENTER))
        } else {
            // The skins in the bundle, one above the other, each drawn as its worm (cards with their own backdrop,
            // like Doomsday's poster, would clash).
            val skins = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
            for (id in p.looks) {
                val look = Look.byId(id)
                skins.addView(LookSwatch(this).apply {
                    boxed = false
                    this.look = look
                    card = SkinSprites.card(resources, look)?.takeIf { it.hasAlpha() && look.id != DOOMSDAY }
                }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
            }
            show.addView(skins, match())
        }
        col.addView(show, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply { setMargins(0, kit.px(6), 0, kit.px(6)) })
        val lines = ArrayList<String>()
        if (p.looks.size == 1) lines.add(getString(R.string.shop_skin_one, Look.byId(p.looks[0]).title))
        if (p.looks.size > 1) lines.add(getString(R.string.shop_skins_count, p.looks.size))
        if (p.coins > 0) lines.add("+ " + getString(R.string.shop_coins_amount, groupDigits(p.coins)))
        if (p.removeAds) lines.add(getString(R.string.shop_no_ads_text))
        col.addView(kit.text(lines.joinToString("\n"), 14f, Kit.INK, false).apply {
            gravity = Gravity.CENTER
            setLineSpacing(kit.px(3).toFloat(), 1f)
        })
        col.addView(priceButton(p), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, kit.px(54)).apply { topMargin = kit.px(12) })
        return col
    }

    // ---- Free ----

    private fun freePage(): View {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        val ad = freeCard(R.drawable.pic_coins, getString(R.string.lobby_watch_ad), Profile.AD_COIN_REWARD, R.drawable.btn_power)
        adButton = ad.second
        adLeft = ad.third
        adButton.setOnClickListener { watchAd() }
        val gift = freeCard(R.drawable.pic_gift, getString(R.string.shop_gift), Profile.FREE_GIFT, R.drawable.btn_green)
        giftButton = gift.second
        gift.third.visibility = View.GONE
        giftButton.setOnClickListener {
            if (profile.claimGift()) {
                Toast.makeText(this, getString(R.string.shop_got, groupDigits(Profile.FREE_GIFT)), Toast.LENGTH_SHORT).show()
            }
            refresh()
        }
        row.addView(ad.first, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
        row.addView(gift.first, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply { marginStart = kit.px(20) })
        val spin = freeCard(R.drawable.icon_crown, "Daily Spin", 500, R.drawable.btn_green)
        spin.second.text = "OPEN SPIN"
        spin.third.text = "Up to 500 coins daily"
        spin.second.setOnClickListener { activity.startActivity(android.content.Intent(activity, SpinActivity::class.java)) }
        row.addView(spin.first, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply { marginStart = kit.px(12) })
        return row
    }

    private fun freeCard(art: Int, name: String, coins: Int, button: Int): Triple<View, TextView, TextView> {
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = kit.card(Kit.PALETTE[if (button == R.drawable.btn_power) 1 else 0], radius = 24)
            setPadding(kit.px(14), kit.px(14), kit.px(14), kit.px(16))
        }
        col.addView(kit.text(name.uppercase(), 18f, Kit.INK, false).apply { gravity = Gravity.CENTER })
        col.addView(ImageView(this).apply { setImageResource(art); scaleType = ImageView.ScaleType.FIT_CENTER },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply { setMargins(0, kit.px(8), 0, kit.px(8)) })
        val amount = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        amount.addView(ImageView(this).apply { setImageResource(R.drawable.coin) }, LinearLayout.LayoutParams(kit.px(28), kit.px(28)))
        amount.addView(kit.text(if (name == "Daily Spin") "25–500" else "+$coins", 24f, Kit.INK, false), LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginStart = kit.px(6) })
        col.addView(amount)
        val left = kit.text("", 12f, Kit.INK, false).apply { gravity = Gravity.CENTER }
        col.addView(left, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = kit.px(4)
        })
        val b = kit.text(getString(R.string.shop_watch), 18f).apply {
            setBackgroundResource(button)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, kit.px(6))
        }
        Juice.pressable(b)
        col.addView(b, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, kit.px(54)).apply { topMargin = kit.px(10) })
        return Triple(col, b, left)
    }

    private fun watchAd() {
        if (!profile.canWatchAdForCoins) return
        if (!Ads.current.coinRewardReady) {
            Toast.makeText(this, R.string.ad_not_ready, Toast.LENGTH_SHORT).show()
            return
        }
        Ads.current.showCoinReward(activity, rewarded = {
            profile.recordAdCoinWatch()
            profile.coins += Profile.AD_COIN_REWARD
            Toast.makeText(this, getString(R.string.ad_coins_earned, Profile.AD_COIN_REWARD), Toast.LENGTH_SHORT).show()
            refresh()
        }, closed = { refresh() })
    }

    private fun match() = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)

    private companion object { const val DOOMSDAY = 19 }
}
