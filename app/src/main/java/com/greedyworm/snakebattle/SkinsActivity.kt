package com.greedyworm.snakebattle

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.greedyworm.snakebattle.paint.Art
import com.greedyworm.snakebattle.paint.SkinSprites
import com.greedyworm.snakebattle.paint.Recolor
import com.greedyworm.snakebattle.sim.Kitbash
import com.greedyworm.snakebattle.paint.SnakePainter
import com.greedyworm.snakebattle.paint.SnakeArt
import com.greedyworm.snakebattle.paint.StickerArt
import com.greedyworm.snakebattle.paint.VectorSkin
import com.greedyworm.snakebattle.sim.Face
import com.greedyworm.snakebattle.sim.Fin
import com.greedyworm.snakebattle.sim.Look
import com.greedyworm.snakebattle.sim.Motif
import com.greedyworm.snakebattle.sim.VEdge
import com.greedyworm.snakebattle.sim.VHead
import com.greedyworm.snakebattle.sim.VMotif
import com.greedyworm.snakebattle.sim.Vec
import com.greedyworm.snakebattle.ui.Design
import com.greedyworm.snakebattle.ui.BackgroundPage
import com.greedyworm.snakebattle.ui.CarnivalPreview
import com.greedyworm.snakebattle.ui.Juice
import com.greedyworm.snakebattle.ui.Kit
import com.greedyworm.snakebattle.ui.Profile
import com.greedyworm.snakebattle.ui.SkinCard
import com.greedyworm.snakebattle.ui.WormPreview
import com.greedyworm.snakebattle.ui.GlowPage
import com.greedyworm.snakebattle.ui.LookSwatch
import kotlin.random.Random

// Skins: EXPLORE every skin on sale, MY SKINS for the ones you own, CUSTOMIZE to build your own worm (face, head, body,
// pattern, spikes).
class SkinsActivity : AppCompatActivity() {

    private lateinit var kit: Kit
    private lateinit var profile: Profile
    private var design = Design()
    private var tab = TAB_EXPLORE
    private var browsing = 0
    private var category = 0
    private lateinit var backgrounds: BackgroundPage
    private lateinit var glows: GlowPage
    private lateinit var detail: FrameLayout
    private lateinit var detailSwatch: LookSwatch
    private lateinit var detailName: TextView
    private lateinit var detailRarity: TextView
    private lateinit var detailStatus: TextView
    private lateinit var detailAction: TextView

    private lateinit var showTab: (Int) -> Unit
    private var studioCategory = -1
    private lateinit var shop: ShopPanel
    private lateinit var coinsView: TextView
    private lateinit var preview: WormPreview
    private val pages = ArrayList<View>()

    private val snakePainter by lazy { SnakePainter(resources) }
    private val exploreCards = ArrayList<SkinCard>()
    private lateinit var exploreGrid: GridLayout
    private lateinit var mineGrid: GridLayout
    private lateinit var showFilter: (Int) -> Unit

    // Customize: a set of options and how to tell which one is chosen, so every set refreshes after any change.
    private class Group(val views: List<View>, val chosen: () -> Int, val style: (View, Boolean) -> Unit)
    private val groups = ArrayList<Group>()
    private val studioPages = ArrayList<View>()
    private val icons = ArrayList<Bitmap>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        kit = Kit(this)
        profile = Profile(this)
        design = profile.design
        browsing = profile.lookId.takeIf { it != Look.CUSTOM_ID } ?: Look.SHOP.first().id
        tab = savedInstanceState?.getInt("shop_tab") ?: intent.getIntExtra(EXTRA_TAB, TAB_EXPLORE)
        browsing = savedInstanceState?.getInt("shop_browsing") ?: browsing
        if (profile.lookId == Look.CUSTOM_ID && tab == TAB_EXPLORE && !intent.hasExtra(EXTRA_TAB)) tab = TAB_MINE

        val root = FrameLayout(this).apply { clipChildren = false }
        root.addView(ImageView(this).apply { setImageResource(R.drawable.lobby_blurred); scaleType = ImageView.ScaleType.CENTER_CROP }, match())
        root.addView(View(this).apply { setBackgroundColor(0xC51A101E.toInt()) }, match())
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(kit.px(14), kit.px(8), kit.px(14), kit.px(10))
            clipChildren = false
        }
        val (bar, coins) = kit.topBar { finish() }
        coinsView = coins
        column.addView(bar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        val body = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val rail = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        // Customize lives inside My Skins (the "My Worm" card): ready-made skins come first, glows sit beside them.
        val entries = listOf(
            Triple(TAB_EXPLORE, "Explore", R.drawable.pic_chest),
            Triple(TAB_MINE, "My Skins", R.drawable.icon_tshirt),
            Triple(TAB_GLOW, "Glow FX", R.drawable.icon_streak),
            Triple(TAB_BACKGROUNDS, "Backgrounds", R.drawable.icon_themes),
            Triple(3, "Free", R.drawable.icon_watch_ad)
        )
        val railButtons = mutableMapOf<Int, TextView>()
        val railHeight = kit.px((resources.configuration.screenHeightDp / 8).coerceIn(36, 52))
        for ((i, label, icon) in entries) {
            val button = kit.text(label, 14f).apply {
                kit.fitLabel(this, 14)
                gravity = Gravity.CENTER_VERTICAL
                setOnClickListener { pickTab(i) }
                ContextCompat.getDrawable(context, icon)?.let { d ->
                    val side = (railHeight * 0.6f).toInt()
                    d.setBounds(0, 0, side, side)
                    setCompoundDrawablesRelative(d, null, null, null)
                }
                compoundDrawablePadding = kit.px(6)
                setPadding(kit.px(8), 0, kit.px(6), 0)
            }
            Juice.pressable(button)
            railButtons[i] = button
            rail.addView(button, LinearLayout.LayoutParams(-1, railHeight).apply { bottomMargin = kit.px(6) })
        }
        showTab = { selected ->
            railButtons.forEach { (i, button) ->
                val active = selected == i || (selected == TAB_STORE && i == 3) || (selected == TAB_CUSTOMIZE && i == TAB_MINE)
                kit.styleTab(button, active)
                button.setPadding(kit.px(8), 0, kit.px(6), if (active) kit.px(3) else 0)
            }
        }
        body.addView(rail, LinearLayout.LayoutParams(kit.px((resources.configuration.screenWidthDp / 6).coerceIn(110,170)), -1).apply { marginEnd = kit.px(14) })
        val holder = FrameLayout(this).apply {
            setBackgroundResource(R.drawable.lobby_glass)
            setPadding(kit.px(12), kit.px(12), kit.px(12), kit.px(18))
        }
        shop = ShopPanel(this, profile, kit, snakePainter) { refreshCollection(); showStage() }
        backgrounds = BackgroundPage(this, profile, kit, snakePainter, { pickTab(TAB_STORE) }) { kit.coins(coinsView, profile.coins) }
        glows = GlowPage(this, profile, kit, snakePainter, { pickTab(TAB_STORE) }) { kit.coins(coinsView, profile.coins) }
        val storePage = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val storePages = shop.pages.take(2)
        lateinit var selectStore: (Int) -> Unit
        val (storeTabs, highlight) = kit.tabs(listOf("Coins","Offers"), 14f, 36) { selectStore(it) }
        storePage.addView(storeTabs)
        storePages.forEach { storePage.addView(it,LinearLayout.LayoutParams(-1,0,1f)) }
        selectStore = { index -> highlight(index); storePages.forEachIndexed { i,v -> v.visibility = if(i==index) View.VISIBLE else View.GONE } }
        selectStore(0)
        listOf(explorePage(), minePage(), customizePage(), shop.pages.last(), backgrounds, storePage, glows).forEach {
            pages.add(it)
            holder.addView(it, match())
        }
        body.addView(holder, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
        column.addView(body, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = kit.px(8) })
        root.addView(column, match())
        root.addView(detailPanel(), match())
        setContentView(root)
        onBackPressedDispatcher.addCallback(this, object : androidx.activity.OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (detail.visibility == View.VISIBLE) detail.visibility = View.GONE else finish()
            }
        })
        protectCutout(root)
        goFullscreen(root)
        pickTab(tab.coerceIn(0, TAB_GLOW))
    }

    override fun onResume() {
        super.onResume()
        goFullscreen(window.decorView)
        // Back from the shop: coins and owned skins may have changed.
        shop.resume()
        refreshCollection()
        showStage()
    }

    override fun onPause() { shop.pause(); super.onPause() }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("shop_tab", tab)
        outState.putInt("shop_browsing", browsing)
    }

    override fun onDestroy() {
        for (b in icons) b.recycle()
        icons.clear()
        snakePainter.release()
        super.onDestroy()
    }

    private fun pickTab(i: Int) {
        tab = i
        showTab(i)
        pages.forEachIndexed { k, v -> v.visibility = if (k == i) View.VISIBLE else View.GONE }
        if (i == TAB_MINE) fillMine()
        if (i == TAB_BACKGROUNDS) backgrounds.refresh()
        if (i == TAB_GLOW) glows.refresh()
        refreshStudio()
        showStage()
    }

    // ---- Stage ----

    private fun showStage() {
        kit.coins(coinsView, profile.coins)
        if (tab == TAB_CUSTOMIZE) preview.look = design.toLook()
    }

    private fun act() {
        val look = Look.byId(browsing)
        when {
            profile.lookId == look.id -> return
            profile.owns(look) -> profile.lookId = look.id
            profile.coins >= look.price -> {
                if (!profile.buy(look)) return
                profile.lookId = look.id
                Toast.makeText(this, getString(R.string.skin_unlocked, look.title), Toast.LENGTH_SHORT).show()
            }
            else -> {
                pickTab(3)
                return
            }
        }
        refreshCollection()
        refreshStudio()
        showStage()
    }

    // ---- Explore and My Skins ----


    private fun card(look: Look, title: String = look.title): SkinCard = SkinCard(this, kit, look, snakePainter, title).apply {
        setOnClickListener { browse(look.id) }
    }

    private fun explorePage(): View {
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val names = listOf("Featured", "Free", "Monster", "Hero", "All")
        val (row, show) = kit.tabs(names, 13f, 38) { i ->
            category = i
            showFilter(i)
            fillExplore()
        }
        showFilter = show
        col.addView(row)
        exploreGrid = grid(if (resources.configuration.screenWidthDp < 620) 3 else 4)
        for (look in Look.SHOP.sortedBy { it.price }) exploreCards.add(card(look))
        col.addView(scroller(exploreGrid), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = kit.px(8) })
        showFilter(0)
        fillExplore()
        return col
    }

    private fun fillExplore() {
        exploreGrid.removeAllViews()
        val featured = listOf(43, 42, 40, 41, 19, 9, 10, 30, 25, 38)
        val monsters = setOf(7,8,9,10,11,19,24,28,35,36,38,40,41,42,43)
        val cards = when (category) {
            0 -> featured.mapNotNull { id -> exploreCards.find { it.look.id == id } }
            1 -> exploreCards.filter { it.look.price == 0 }
            2 -> exploreCards.filter { it.look.id in monsters }
            3 -> exploreCards.filter { it.look.id !in monsters }
            else -> exploreCards
        }
        for (card in cards) exploreGrid.addView(card, cell())
        refreshCollection()
    }

    private fun minePage(): View {
        mineGrid = grid(if (resources.configuration.screenWidthDp < 800) 2 else 3)
        return scroller(mineGrid)
    }

    private fun fillMine() {
        mineGrid.removeAllViews()
        // Your own worm first: tapping it opens the Customize tab.
        val mine = SkinCard(this, kit, design.toLook(), snakePainter, getString(R.string.my_worm)).apply {
            setOnClickListener {
                if (profile.lookId != Look.CUSTOM_ID) {
                    profile.lookId = Look.CUSTOM_ID
                    refreshCollection()
                }
                pickTab(TAB_CUSTOMIZE)
            }
        }
        mineGrid.addView(mine, cell())
        for (look in Look.SHOP) if (profile.owns(look)) mineGrid.addView(card(look), cell())
        refreshCollection()
    }

    private fun browse(id: Int) {
        browsing = id
        showDetail()
        refreshCollection()
        showStage()
    }

    // A skin's own panel over the grid: the worm big and wearing your glow, its rarity, name and one clear action.
    private fun detailPanel(): View {
        detail = FrameLayout(this).apply {
            setBackgroundColor(0xB3000000.toInt())
            visibility = View.GONE
            isClickable = true
            setOnClickListener { visibility = View.GONE }
        }
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = kit.card(0xFF2A1E33.toInt(), radius = 18, lip = 5, ring = 0xFF6E5A78.toInt(), ringWidth = 2)
            setPadding(kit.px(12), kit.px(12), kit.px(16), kit.px(16))
            isClickable = true
        }
        val stage = FrameLayout(this).apply {
            background = android.graphics.drawable.GradientDrawable().apply {
                gradientType = android.graphics.drawable.GradientDrawable.RADIAL_GRADIENT
                colors = intArrayOf(0xFF3A2950.toInt(), 0xFF120C1A.toInt())
                gradientRadius = 260 * kit.dp
                cornerRadius = 14 * kit.dp
            }
        }
        detailSwatch = LookSwatch(this).apply { painter = snakePainter }
        stage.addView(detailSwatch, FrameLayout.LayoutParams(-1, -1).apply { setMargins(kit.px(8), kit.px(8), kit.px(8), kit.px(8)) })
        panel.addView(stage, LinearLayout.LayoutParams(0, -1, 1.35f))
        val info = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(kit.px(16), 0, 0, 0)
        }
        detailRarity = kit.text("", 12f, Kit.WHITE, shadow = false).apply { setPadding(kit.px(10), kit.px(4), kit.px(10), kit.px(4)) }
        info.addView(detailRarity, LinearLayout.LayoutParams(-2, -2))
        detailName = kit.text("", 26f).apply { maxLines = 2 }
        info.addView(detailName, LinearLayout.LayoutParams(-1, -2).apply { topMargin = kit.px(8) })
        detailStatus = kit.text("", 14f, 0xCCFFF1CF.toInt(), shadow = false)
        info.addView(detailStatus, LinearLayout.LayoutParams(-1, -2).apply { topMargin = kit.px(6) })
        detailAction = kit.text("", 17f).apply {
            gravity = Gravity.CENTER
            setOnClickListener { if (!profile.owns(Look.byId(browsing)) && profile.coins < Look.byId(browsing).price) { detail.visibility = View.GONE; pickTab(TAB_STORE) } else { act(); showDetail() } }
        }
        Juice.pressable(detailAction)
        info.addView(detailAction, LinearLayout.LayoutParams(-1, kit.px(50)).apply { topMargin = kit.px(18) })
        panel.addView(info, LinearLayout.LayoutParams(0, -1, 1f))
        val holder = FrameLayout(this)
        holder.addView(panel, FrameLayout.LayoutParams(-1, -1))
        val close = kit.text("✕", 20f).apply {
            gravity = Gravity.CENTER
            setBackgroundResource(R.drawable.btn_close_round)
            contentDescription = getString(R.string.back)
            setOnClickListener { detail.visibility = View.GONE }
        }
        holder.addView(close, FrameLayout.LayoutParams(kit.px(40), kit.px(40), Gravity.TOP or Gravity.END).apply { setMargins(0, -kit.px(12), -kit.px(12), 0) })
        detail.addView(holder, FrameLayout.LayoutParams(-1, -1).apply {
            val w = resources.displayMetrics.widthPixels
            val h = resources.displayMetrics.heightPixels
            setMargins(w / 7, h / 8, w / 7, h / 8)
        })
        return detail
    }

    private fun showDetail() {
        val look = Look.byId(browsing)
        detailSwatch.look = look
        detailSwatch.aura = profile.aura
        detailName.text = look.title.uppercase()
        val rarity = look.rarity
        detailRarity.text = if (look.price == 0) "STARTER" else rarity.name
        detailRarity.background = kit.pill(if (look.price == 0) 0xFF2FAE4E.toInt() else rarity.color)
        val equipped = profile.lookId == look.id
        val owned = profile.owns(look)
        detailStatus.text = when {
            equipped -> "You're wearing this skin"
            owned -> "In your collection"
            else -> "Unlock for ● ${groupDigits(look.price)} coins"
        }
        BackgroundPage.styleAction(detailAction, kit, when {
            equipped -> "✓  EQUIPPED"
            owned -> "EQUIP"
            profile.coins >= look.price -> "UNLOCK  ● ${groupDigits(look.price)}"
            else -> "GET COINS"
        }, enabled = !equipped, buy = !owned && profile.coins >= look.price)
        detail.visibility = View.VISIBLE
    }

    private fun refreshCollection() {
        val equipped = profile.lookId
        val grids = listOfNotNull(if (::exploreGrid.isInitialized) exploreGrid else null,
            if (::mineGrid.isInitialized) mineGrid else null)
        for (g in grids) {
            for (i in 0 until g.childCount) {
                val c = g.getChildAt(i) as? SkinCard ?: continue
                val custom = c.look.id == Look.CUSTOM_ID
                c.show(owned = custom || profile.owns(c.look), equipped = c.look.id == equipped,
                    selected = !custom && c.look.id == browsing)
            }
        }
        kit.coins(coinsView, profile.coins)
    }

    private fun grid(columns: Int) = GridLayout(this).apply { columnCount = columns; useDefaultMargins = false }

    private fun cell() = GridLayout.LayoutParams().apply {
        width = 0
        height = kit.px((resources.configuration.screenHeightDp - 164).coerceIn(100, 300))
        columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
        setMargins(kit.px(6), kit.px(8), kit.px(6), kit.px(6))
    }

    private fun scroller(content: View) = ScrollView(this).apply {
        isVerticalScrollBarEnabled = false
        setBackgroundResource(R.drawable.lobby_glass)
        setPadding(kit.px(6), kit.px(4), kit.px(6), kit.px(8))
        clipToPadding = false
        addView(content)
    }

    // ---- Customize: the Skin Studio ----
    // Mix the painted head, body and tail of any skin you own, then repaint the whole worm in one colour. Parts are
    // the same art the premium skins use, so a Studio worm looks just as good.

    private class PartTile(val view: View, val image: ImageView, val thumb: Bitmap?, val lock: View, val skin: Int)
    private val partTiles = ArrayList<PartTile>()
    private var studioBuilt = false
    private lateinit var studioDrawer: FrameLayout
    private lateinit var studioNames: List<String>

    private val kitbash: Kitbash get() = design.kitbash ?: starterKit()

    private fun starterKit() = Kitbash(Look.STARTER_ID, Look.STARTER_ID, Look.STARTER_ID)

    private fun customizePage(): View {
        val stage = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }

        val left = FrameLayout(this).apply {
            background = android.graphics.drawable.GradientDrawable().apply {
                gradientType = android.graphics.drawable.GradientDrawable.RADIAL_GRADIENT
                colors = intArrayOf(0xFF33244A.toInt(), 0xFF110B19.toInt())
                gradientRadius = 300 * kit.dp
                cornerRadius = 14 * kit.dp
            }
        }
        preview = WormPreview(this).apply {
            floorVisible = false
            size = .085f
            lengthScale = 1.1f
        }
        left.addView(preview, FrameLayout.LayoutParams(-1, -1).apply { setMargins(0, kit.px(36), 0, kit.px(54)) })
        left.addView(kit.text(getString(R.string.my_worm).uppercase(), 20f).apply { setPadding(kit.px(12), kit.px(10), 0, 0) },
            FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.START))
        val actions = LinearLayout(this).apply { setPadding(kit.px(8), 0, kit.px(8), kit.px(8)) }
        listOf(R.string.studio_random to R.drawable.arcade_blue, R.string.studio_save to R.drawable.arcade_green).forEach { (label, button) ->
            val action = kit.text(getString(label).uppercase(), 16f).apply {
                gravity = Gravity.CENTER
                setBackgroundResource(button)
                setPadding(0, 0, 0, kit.px(3))
                setOnClickListener { if (label == R.string.studio_random) randomise() else saveDesign() }
            }
            Juice.pressable(action)
            actions.addView(action, LinearLayout.LayoutParams(0, kit.px(44), 1f).apply { marginStart = kit.px(6) })
        }
        left.addView(actions, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM))
        stage.addView(left, LinearLayout.LayoutParams(0, -1, 1.15f))

        val right = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(kit.px(10), 0, 0, 0)
        }
        studioNames = listOf("Head", "Body", "Tail", "Colour")
        lateinit var select: (Int) -> Unit
        val (toolbar, show) = kit.tabs(studioNames, 14f, 38) { select(it) }
        right.addView(toolbar, LinearLayout.LayoutParams(-1, -2))
        studioDrawer = FrameLayout(this)
        right.addView(studioDrawer, LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = kit.px(8) })
        stage.addView(right, LinearLayout.LayoutParams(0, -1, 1f))
        select = { index ->
            studioCategory = index
            show(index)
            studioPages.forEachIndexed { i, page -> page.visibility = if (i == index) View.VISIBLE else View.GONE }
        }
        // The part tiles load a lot of art, so they are built the first time the Studio opens (buildStudio).
        selectStudio = select
        return stage
    }

    private var selectStudio: (Int) -> Unit = {}

    private fun buildStudio() {
        if (studioBuilt) return
        studioBuilt = true
        if (design.kitbash == null) design = design.copy(kitbash = starterKit())
        listOf(partPage(0), partPage(1), partPage(2), colourPage()).forEach {
            studioPages.add(it)
            studioDrawer.addView(it, match())
        }
        selectStudio(0)
    }

    // Every painted skin's head (0), body (1) or tail (2). Parts of skins you don't own show a lock and their price.
    private fun partPage(part: Int): View = scrolling { col ->
        val ids = SkinSprites.PAINTED
        val tiles = ids.map { id -> partTile(id, part) }
        grid(col, tiles, 3, {
            val k = kitbash
            ids.indexOf(when (part) { 0 -> k.head; 1 -> k.body; else -> k.tail })
        }, ::styleTile)
    }

    private fun partTile(id: Int, part: Int): View {
        val look = Look.byId(id)
        val res = SkinSprites.partImages(id)?.get(part) ?: 0
        val full = Art.load(resources, res)
        // A small copy for the tile: the full pieces are large and the grid shows dozens of them.
        val thumb = full?.let {
            val w = kit.px(96)
            val scaled = Bitmap.createScaledBitmap(it, w, (w * it.height / it.width.toFloat()).toInt().coerceAtLeast(1), true)
            if (scaled !== it) it.recycle()
            scaled
        }
        thumb?.let { icons.add(it) }
        val box = FrameLayout(this).apply { setPadding(kit.px(6), kit.px(6), kit.px(6), kit.px(6)) }
        val column = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        val image = ImageView(this).apply { setImageBitmap(thumb); scaleType = ImageView.ScaleType.FIT_CENTER }
        column.addView(image, LinearLayout.LayoutParams(-1, kit.px(50)))
        column.addView(kit.text(look.title, 11f).apply { gravity = Gravity.CENTER; kit.fitLabel(this, 11) },
            LinearLayout.LayoutParams(-1, kit.px(16)).apply { topMargin = kit.px(4) })
        box.addView(column, FrameLayout.LayoutParams(-1, -2))
        val lock = kit.text("🔒 ${groupDigits(look.price)}", 10f, Kit.ACTIVE_INK, shadow = false).apply {
            gravity = Gravity.CENTER
            background = kit.pill(Kit.SUN)
            setPadding(kit.px(6), kit.px(2), kit.px(6), kit.px(2))
        }
        box.addView(lock, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.END))
        box.setOnClickListener {
            if (!profile.owns(look)) { browse(id); return@setOnClickListener }
            val k = kitbash
            design = design.copy(kitbash = when (part) {
                0 -> k.copy(head = id)
                1 -> k.copy(body = id)
                else -> k.copy(tail = id)
            })
            refreshStudio()
        }
        Juice.pressable(box)
        partTiles.add(PartTile(box, image, thumb, lock, id))
        return box
    }

    // One colour for the whole worm, so parts from different skins match. "Original" keeps each part's own colours.
    private fun colourPage(): View = scrolling { col ->
        col.addView(kit.text("Repaint every part in one colour", 12f, 0xB3FFF1CF.toInt(), shadow = false),
            LinearLayout.LayoutParams(-1, -2).apply { setMargins(kit.px(4), kit.px(4), 0, kit.px(4)) })
        val original = kit.text("ORIGINAL COLOURS", 14f).apply {
            gravity = Gravity.CENTER
            setOnClickListener { design = design.copy(kitbash = kitbash.copy(hue = Kitbash.ORIGINAL)); refreshStudio() }
        }
        grid(col, listOf(original), 1, { if (kitbash.hue == Kitbash.ORIGINAL) 0 else -1 }, ::styleChip, height = kit.px(40))
        val hues = Design.HUES.drop(1)
        val dots = hues.map { hue ->
            val c = android.graphics.Color.HSVToColor(floatArrayOf(hue.toFloat(), 0.85f, 0.95f))
            Dot(this, intArrayOf(c, c)).apply { setOnClickListener { design = design.copy(kitbash = kitbash.copy(hue = hue)); refreshStudio() } }
        }
        grid(col, dots, 4, { hues.indexOf(kitbash.hue) }, NO_STYLE, height = kit.px(52), top = kit.px(6))
    }

    private fun styleTile(v: View, selected: Boolean) {
        v.background = kit.card(if (selected) 0xFF5A3F26.toInt() else 0xFF2E2238.toInt(), radius = 12, lip = 3,
            ring = if (selected) Kit.SUN else 0xFF5A4A64.toInt(), ringWidth = if (selected) 3 else 1)
    }

    private fun styleChip(v: View, selected: Boolean) {
        (v as? TextView)?.let { kit.styleTab(it, selected) }
    }

    private fun refreshStudio() {
        if (tab == TAB_CUSTOMIZE) buildStudio()
        for (g in groups) {
            val pick = g.chosen()
            g.views.forEachIndexed { i, v ->
                v.isSelected = i == pick
                g.style(v, i == pick)
                v.invalidate()
            }
        }
        // Tiles show each part already repainted in the chosen colour, and a lock on parts you don't own yet.
        val hue = kitbash.hue
        for (t in partTiles) {
            t.image.colorFilter = if (hue == Kitbash.ORIGINAL || t.thumb == null) null else Recolor.filter(t.thumb, hue)
            val owned = profile.owns(Look.byId(t.skin))
            t.lock.visibility = if (owned) View.GONE else View.VISIBLE
            t.image.alpha = if (owned) 1f else 0.55f
        }
        if (tab == TAB_CUSTOMIZE) preview.look = design.toLook()
    }

    private fun randomise() {
        val owned = SkinSprites.PAINTED.filter { profile.owns(Look.byId(it)) }.ifEmpty { listOf(Look.STARTER_ID) }
        val r = Random
        val hue = if (r.nextFloat() < 0.3f) Kitbash.ORIGINAL else Design.HUES.drop(1).random(r)
        design = design.copy(kitbash = Kitbash(owned.random(r), owned.random(r), owned.random(r), hue))
        refreshStudio()
    }

    private fun saveDesign() {
        profile.design = design
        profile.lookId = Look.CUSTOM_ID
        Toast.makeText(this, R.string.studio_saved, Toast.LENGTH_SHORT).show()
        refreshCollection()
    }

    private fun scrolling(build: (LinearLayout) -> Unit): View {
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        build(col)
        return ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            setBackgroundResource(R.drawable.lobby_glass)
            setPadding(kit.px(8), kit.px(6), kit.px(8), kit.px(10))
            addView(col)
        }
    }

    private fun grid(col: LinearLayout, views: List<View>, columns: Int, chosen: () -> Int,
                     style: (View, Boolean) -> Unit, height: Int = 0, top: Int = 0) {
        val g = GridLayout(this).apply { columnCount = columns }
        for (v in views) {
            g.addView(v, GridLayout.LayoutParams().apply {
                width = 0
                this.height = if (height > 0) height else ViewGroup.LayoutParams.WRAP_CONTENT
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(kit.px(4), kit.px(5), kit.px(4), kit.px(5))
            })
        }
        col.addView(g, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = top })
        groups.add(Group(views, chosen, style))
    }

    private fun match() = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)

    // A round colour swatch: two halves for a body's head and tail colours, one colour for a tint. Ringed when chosen.
    private class Dot(context: Context, private val colors: IntArray) : View(context) {
        private val dp = context.resources.displayMetrics.density
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        private val oval = RectF()

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val s = (44 * dp).toInt()
            setMeasuredDimension(resolveSize(s, widthMeasureSpec), resolveSize(s, heightMeasureSpec))
        }

        override fun onDraw(canvas: Canvas) {
            val cx = width / 2f
            val cy = height / 2f
            val diameter = minOf(height, width).toFloat()
            val r = diameter * 0.34f
            oval.set(cx - r, cy - r, cx + r, cy + r)
            fill.color = colors[0]
            if (colors[0] == colors[1]) canvas.drawCircle(cx, cy, r, fill) else {
                canvas.drawArc(oval, 90f, 180f, true, fill)
                fill.color = colors[1]
                canvas.drawArc(oval, 270f, 180f, true, fill)
            }
            ring.strokeWidth = 3f * dp
            ring.color = Kit.INK
            canvas.drawCircle(cx, cy, r, ring)
            if (isSelected) {
                ring.strokeWidth = 3.5f * dp
                ring.color = Kit.SUN
                canvas.drawCircle(cx, cy, diameter * 0.43f, ring)
            }
        }
    }

    companion object {
        const val EXTRA_TAB = "tab"
        const val TAB_EXPLORE = 0
        const val TAB_BACKGROUNDS = 4
        const val TAB_STORE = 5
        const val TAB_MINE = 1
        const val TAB_CUSTOMIZE = 2
        const val TAB_GLOW = 6

        private val NO_STYLE: (View, Boolean) -> Unit = { _, _ -> }
        private const val DOWN = 1.5707964f
    }
}
