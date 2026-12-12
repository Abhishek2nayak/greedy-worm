package com.greedyworm.snakebattle.store

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.greedyworm.snakebattle.BuildConfig

// Google Play Billing. Connects once for the whole app, loads prices for every catalog product, replays purchases the
// app has not finished (paid while offline, or pending when it closed), and pays out each purchase exactly once.
// Grants are made on the device only: there is no server to verify receipts yet, so a determined cheat could fake
// one. Add server-side verification (Play Developer API) before selling anything expensive.
class PlayStore private constructor(private val app: Context) : Store, PurchasesUpdatedListener {

    private val main = Handler(Looper.getMainLooper())
    private val details = HashMap<String, ProductDetails>()
    private val client = BillingClient.newBuilder(app)
        .setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    override var listener: ((Store.Outcome?) -> Unit)? = null

    private fun connect() {
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode != BillingClient.BillingResponseCode.OK) return
                loadPrices()
                replay()
            }

            override fun onBillingServiceDisconnected() {}
        })
    }

    private fun loadPrices() {
        val products = Catalog.ALL.map {
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(it.id)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder().setProductList(products).build()
        client.queryProductDetailsAsync(params) { result, found ->
            if (result.responseCode != BillingClient.BillingResponseCode.OK) return@queryProductDetailsAsync
            main.post {
                for (d in found.productDetailsList) details[d.productId] = d
                listener?.invoke(null)
            }
        }
    }

    // Purchases Play still holds for us: unconsumed coin packs, unacknowledged or kept products.
    private fun replay() {
        val params = QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        client.queryPurchasesAsync(params) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) main.post { purchases.forEach { settle(it, false) } }
        }
    }

    override fun price(p: Product): String =
        details[p.id]?.oneTimePurchaseOfferDetails?.formattedPrice ?: p.fallbackPrice

    override fun buy(activity: Activity, p: Product) {
        val d = details[p.id]
        if (d == null) {
            if (BuildConfig.DEBUG) {
                // Not set up in the Play Console yet: debug builds hand it over so the shop can be tested end to end.
                Grants.apply(app, p, "debug-${p.id}-${System.nanoTime()}")
                listener?.invoke(Store.Outcome.Granted(p))
            } else {
                listener?.invoke(Store.Outcome.Failed("store"))
            }
            return
        }
        val flow = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(d).build()))
            .build()
        client.launchBillingFlow(activity, flow)
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        main.post {
            when (result.responseCode) {
                BillingClient.BillingResponseCode.OK -> purchases?.forEach { settle(it, true) }
                BillingClient.BillingResponseCode.USER_CANCELED -> listener?.invoke(Store.Outcome.Cancelled)
                // Owned already (a kept product bought on another install): restore it.
                BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> replay()
                else -> listener?.invoke(Store.Outcome.Failed(result.debugMessage))
            }
        }
    }

    private fun settle(purchase: Purchase, fresh: Boolean) {
        for (id in purchase.products) {
            val p = Catalog.byId(id) ?: continue
            when (purchase.purchaseState) {
                Purchase.PurchaseState.PENDING -> if (fresh) listener?.invoke(Store.Outcome.Pending(p))
                Purchase.PurchaseState.PURCHASED -> {
                    val paid = Grants.apply(app, p, purchase.purchaseToken)
                    finish(purchase, p)
                    if (paid || fresh) listener?.invoke(Store.Outcome.Granted(p))
                }
                else -> Unit
            }
        }
    }

    // Coin packs are consumed so they can be bought again; kept products are acknowledged. Play refunds a purchase
    // that is neither within three days, so this runs again on every replay until it succeeds.
    private fun finish(purchase: Purchase, p: Product) {
        if (p.kind == Kind.COINS) {
            client.consumeAsync(ConsumeParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build()) { _, _ -> }
        } else if (!purchase.isAcknowledged) {
            client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build()) { }
        }
    }

    companion object {
        fun start(context: Context): Store {
            Store.current?.let { return it }
            val store = PlayStore(context.applicationContext)
            Store.current = store
            store.connect()
            return store
        }
    }
}
