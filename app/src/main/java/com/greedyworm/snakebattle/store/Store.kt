package com.greedyworm.snakebattle.store

import android.app.Activity
import android.content.Context
import com.greedyworm.snakebattle.AdMobAds
import com.greedyworm.snakebattle.ui.Profile

// The one place a payment system plugs in. PlayStore talks to Google Play Billing; screens only see this.
interface Store {

    // What happened to a purchase, reported on the main thread.
    sealed class Outcome {
        class Granted(val product: Product) : Outcome()
        class Pending(val product: Product) : Outcome()
        object Cancelled : Outcome()
        class Failed(val reason: String) : Outcome()
    }

    // Called whenever prices arrive or a purchase settles, so an open shop can refresh.
    var listener: ((Outcome?) -> Unit)?

    // The price to show, in the player's currency once Play has answered, else the catalog's fallback.
    fun price(p: Product): String

    fun buy(activity: Activity, p: Product)

    companion object {
        var current: Store? = null
    }
}

// Turns a paid product into what the player gets. Every grant is keyed by its purchase token so it pays once.
object Grants {

    fun apply(context: Context, p: Product, token: String): Boolean {
        val profile = Profile(context)
        if (!profile.creditedOnce(token)) {
            // Already paid; a kept product still needs its entitlements in place (a restore after clearing data).
            entitle(profile, p)
            return false
        }
        profile.coins += p.coins
        entitle(profile, p)
        return true
    }

    private fun entitle(profile: Profile, p: Product) {
        profile.grantLooks(p.looks)
        if (p.removeAds) profile.noAds = true
        if (p.kind == Kind.ONCE) profile.recordOffer(p.id)
        sync(profile)
    }

    // Pushes saved entitlements to the parts of the game that read them.
    fun sync(profile: Profile) {
        AdMobAds.noAds = profile.noAds
    }
}
