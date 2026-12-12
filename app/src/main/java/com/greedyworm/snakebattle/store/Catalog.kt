package com.greedyworm.snakebattle.store

import com.greedyworm.snakebattle.R

// Everything sold for real money. Each [id] must exist as an in-app product with the same ID in the Play Console
// (Monetize > Products > In-app products); until it does, the shop shows [fallbackPrice] and, in debug builds only,
// a tap grants the product at once so the flow can be tried.
class Product(
    val id: String,
    val kind: Kind,
    val title: String,
    val art: Int,
    val fallbackPrice: String,
    val coins: Int = 0,
    val looks: List<Int> = emptyList(),
    val removeAds: Boolean = false,
    // Extra coins compared with the smallest pack's rate, in percent. 0 shows no bonus tag.
    val bonus: Int = 0,
    val tag: Tag? = null
)

// COINS packs are consumed and can be bought again; ONCE products are kept forever and can be restored.
enum class Kind { COINS, ONCE }

enum class Tag { POPULAR, BEST_VALUE }

object Catalog {

    // Prices are set for India first (Play converts for other countries). The base rate is the ₹19 pack: ~53 coins per
    // rupee; bigger packs pay a bonus on top. A typical skin costs 1,800–5,000 coins.
    val COINS: List<Product> = listOf(
        Product("coins_1000", Kind.COINS, "1,000", R.drawable.coin, "₹19", coins = 1_000),
        Product("coins_2800", Kind.COINS, "2,800", R.drawable.coin, "₹49", coins = 2_800, bonus = 10),
        Product("coins_6000", Kind.COINS, "6,000", R.drawable.pic_coins, "₹99", coins = 6_000, bonus = 15, tag = Tag.POPULAR),
        Product("coins_13000", Kind.COINS, "13,000", R.drawable.pic_coins, "₹199", coins = 13_000, bonus = 24),
        Product("coins_35000", Kind.COINS, "35,000", R.drawable.pic_chest, "₹499", coins = 35_000, bonus = 33),
        Product("coins_75000", Kind.COINS, "75,000", R.drawable.pic_chest, "₹999", coins = 75_000, bonus = 43, tag = Tag.BEST_VALUE)
    )

    val OFFERS: List<Product> = listOf(
        // Doodle Blue (32) plus coins, for a new player's first purchase.
        Product("starter_pack", Kind.ONCE, "Starter Pack", R.drawable.pic_gift, "₹29", coins = 2_500, looks = listOf(108)),
        Product("no_ads", Kind.ONCE, "No Ads", R.drawable.icon_check, "₹149", removeAds = true),
        // Galaxy Naag (9), Doomsday (19) and Surya Dev (30): 13,500 coins of skins, plus 5,000 coins.
        Product("legend_bundle", Kind.ONCE, "Legend Bundle", R.drawable.icon_crown, "₹249", coins = 5_000, looks = listOf(101, 105, 110))
    )

    val ALL: List<Product> = COINS + OFFERS

    fun byId(id: String): Product? = ALL.firstOrNull { it.id == id }
}
