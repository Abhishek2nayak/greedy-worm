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
import com.greedyworm.snakebattle.paint.Art
import com.greedyworm.snakebattle.paint.SkinSprites
import com.greedyworm.snakebattle.paint.SnakeArt
import com.greedyworm.snakebattle.paint.StickerArt
import com.greedyworm.snakebattle.paint.VectorSkin
import com.greedyworm.snakebattle.sim.Face
import com.greedyworm.snakebattle.sim.Fin
import com.greedyworm.snakebattle.sim.Look
import com.greedyworm.snakebattle.sim.Motif
import com.greedyworm.snakebattle.sim.Rarity
import com.greedyworm.snakebattle.sim.VEdge
import com.greedyworm.snakebattle.sim.VHead
import com.greedyworm.snakebattle.sim.VMotif
import com.greedyworm.snakebattle.sim.Vec
import com.greedyworm.snakebattle.ui.Design
import com.greedyworm.snakebattle.ui.CarnivalRoom
import com.greedyworm.snakebattle.ui.CarnivalPreview
import com.greedyworm.snakebattle.ui.Juice
import com.greedyworm.snakebattle.ui.Kit
import com.greedyworm.snakebattle.ui.Profile
import com.greedyworm.snakebattle.ui.SkinCard
import com.greedyworm.snakebattle.ui.WormPreview
import kotlin.random.Random

// Skins: EXPLORE every skin on sale, MY SKINS for the ones you own, CUSTOMIZE to build your own worm (face, head, body,
// pattern, spikes). The stage on the left always shows the worm in question, crawling, with the action that applies.
class SkinsActivity : AppCompatActivity() {

    private lateinit var kit: Kit
    private lateinit var profile: Profile
    private var design = Design()
    private var tab = TAB_EXPLORE
    private var browsing = 0
    private var filter: Rarity? = null

    private lateinit var showTab: (Int) -> Unit
    private lateinit var stageView: View
    private lateinit var shop: ShopPanel
    private lateinit var coinsView: TextView
    private lateinit var stageName: TextView
    private lateinit var stageRarity: TextView
    private lateinit var preview: WormPreview
    private lateinit var action: TextView
    private lateinit var studioButtons: View
    private val pages = ArrayList<View>()

    private val art = HashMap<Int, Bitmap?>()
    private val exploreCards = ArrayList<SkinCard>()
    private lateinit var exploreGrid: GridLayout
    private lateinit var mineGrid: GridLayout
    private lateinit var showFilter: (Int) -> Unit

    // Customize: a set of options and how to tell which one is chosen, so every set refreshes after any change.
    private class Group(val views: List<View>, val chosen: () -> Int, val style: (View, Boolean) -> Unit)
    private val groups = ArrayList<Group>()
    private val studioPages = ArrayList<View>()
    private lateinit var showStudioPage: (Int) -> Unit
    private val icons = ArrayList<Bitmap>()
    private val vectors = VectorSkin()
    private val snakeArt = SnakeArt()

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
        root.addView(CarnivalRoom(this).apply { wormVisible = false }, match())
        root.addView(View(this).apply { setBackgroundColor(0x5521040B.toInt()) }, match())
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(kit.px(14), kit.px(8), kit.px(14), kit.px(10))
            clipChildren = false
        }
        val (tabRow, show) = kit.tabs(listOf(getString(R.string.skins_explore), getString(R.string.skins_mine),
            getString(R.string.skins_customize), getString(R.string.shop_free))) { pickTab(it) }
        showTab = show
        val (bar, coins) = kit.topBar(tabRow) { finish() }
        coinsView = coins
        column.addView(bar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        val body = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        stageView = stage()
        body.addView(stageView, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.78f))
        val holder = FrameLayout(this).apply {
            setBackgroundResource(R.drawable.panel_modal)
            setPadding(kit.px(12), kit.px(12), kit.px(12), kit.px(18))
        }
        shop = ShopPanel(this, profile, kit) { refreshCollection(); showStage() }
        (listOf(explorePage(), minePage(), customizePage()) + listOf(shop.pages.last())).forEach {
            pages.add(it)
            holder.addView(it, match())
        }
        body.addView(holder, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.42f).apply { marginStart = kit.px(12) })
        column.addView(body, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = kit.px(8) })
        root.addView(column, match())
        setContentView(root)
        goFullscreen(root)
        pickTab(tab.coerceIn(0, 3))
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
        for (b in art.values) b?.recycle()
        art.clear()
        super.onDestroy()
    }

    private fun pickTab(i: Int) {
        tab = i
        stageView.visibility = if (i < 3) View.VISIBLE else View.GONE
        showTab(i)
        pages.forEachIndexed { k, v -> v.visibility = if (k == i) View.VISIBLE else View.GONE }
        if (i == TAB_MINE) fillMine()
        refreshStudio()
        showStage()
    }

    // ---- Stage ----

    private fun stage(): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundResource(R.drawable.panel_modal)
            setPadding(kit.px(12), kit.px(10), kit.px(12), kit.px(18))
        }
        stageName = kit.text("", 21f).apply { gravity = Gravity.CENTER; maxLines = 1 }
        box.addView(stageName)
        stageRarity = kit.text("", 11f, Kit.WHITE, false).apply { setPadding(kit.px(10), kit.px(3), kit.px(10), kit.px(3)) }
        box.addView(stageRarity, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = kit.px(4)
        })
        preview = CarnivalPreview(this).apply {
            floorVisible = false
            size = .065f
            setBackgroundResource(R.drawable.stage_dark)
        }
        box.addView(preview, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply {
            setMargins(0, kit.px(8), 0, kit.px(10))
        })
        action = kit.text("", 19f).apply {
            gravity = Gravity.CENTER
            setOnClickListener { act() }
        }
        Juice.pressable(action)
        box.addView(action, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, kit.px(58)))

        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val random = kit.text(getString(R.string.studio_random), 16f).apply {
            setBackgroundResource(R.drawable.btn_power)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, kit.px(6))
            setOnClickListener { randomise() }
        }
        val save = kit.text(getString(R.string.studio_save), 18f).apply {
            setBackgroundResource(R.drawable.btn_green)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, kit.px(6))
            setOnClickListener { saveDesign() }
        }
        Juice.pressable(random, save)
        row.addView(random, LinearLayout.LayoutParams(0, kit.px(58), 1f))
        row.addView(save, LinearLayout.LayoutParams(0, kit.px(58), 1.1f).apply { marginStart = kit.px(8) })
        studioButtons = row
        box.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        return box
    }

    private fun showStage() {
        kit.coins(coinsView, profile.coins)
        val custom = tab == TAB_CUSTOMIZE
        action.visibility = if (custom) View.GONE else View.VISIBLE
        studioButtons.visibility = if (custom) View.VISIBLE else View.GONE
        if (custom) {
            stageName.text = getString(R.string.my_worm).uppercase()
            stageRarity.visibility = View.GONE
            preview.look = design.toLook()
            return
        }
        val look = Look.byId(browsing)
        stageName.text = look.title.uppercase()
        stageRarity.visibility = View.VISIBLE
        stageRarity.text = getString(rarityName(look.rarity))
        stageRarity.background = kit.pill(0xFF932030.toInt())
        preview.look = look
        val equipped = profile.lookId == look.id
        val owned = profile.owns(look)
        action.isEnabled = !equipped
        when {
            equipped -> {
                action.setBackgroundResource(R.drawable.btn_green)
                action.text = getString(R.string.skin_equipped_big)
            }
            owned -> {
                action.setBackgroundResource(R.drawable.btn_green)
                action.text = getString(R.string.skin_equip_big)
            }
            profile.coins >= look.price -> {
                action.setBackgroundResource(R.drawable.btn_gold)
                action.text = getString(R.string.skin_buy_short, groupDigits(look.price))
            }
            else -> {
                action.setBackgroundResource(R.drawable.btn_gold)
                action.text = getString(R.string.skin_get_coins)
            }
        }
        action.setPadding(0, 0, 0, kit.px(6))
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
        showStage()
    }

    // ---- Explore and My Skins ----

    private fun artFor(look: Look): Bitmap? = art.getOrPut(look.id) { SkinSprites.card(resources, look) ?: StickerArt.card(resources, look) }

    private fun card(look: Look, title: String = look.title): SkinCard = SkinCard(this, kit, look, artFor(look), title).apply {
        setOnClickListener { browse(look.id) }
    }

    private fun explorePage(): View {
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val names = listOf(getString(R.string.filter_all)) + Rarity.values().map { getString(rarityName(it)) }
        val (row, show) = kit.tabs(names, 12f, 40) { i ->
            filter = if (i == 0) null else Rarity.values()[i - 1]
            showFilter(i)
            fillExplore()
        }
        showFilter = show
        col.addView(row)
        exploreGrid = grid(if (resources.configuration.screenWidthDp < 800) 2 else 3)
        for (look in Look.SHOP.sortedBy { it.price }) exploreCards.add(card(look))
        col.addView(scroller(exploreGrid), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = kit.px(8) })
        showFilter(0)
        fillExplore()
        return col
    }

    private fun fillExplore() {
        exploreGrid.removeAllViews()
        for (c in exploreCards) if (filter == null || c.look.rarity == filter) exploreGrid.addView(c, cell())
        refreshCollection()
    }

    private fun minePage(): View {
        mineGrid = grid(if (resources.configuration.screenWidthDp < 800) 2 else 3)
        return scroller(mineGrid)
    }

    private fun fillMine() {
        mineGrid.removeAllViews()
        // Your own worm first: tapping it opens the Customize tab.
        val mine = SkinCard(this, kit, design.toLook(), null, getString(R.string.my_worm)).apply {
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
        refreshCollection()
        showStage()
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
        height = kit.px(((resources.configuration.screenHeightDp - 190) / 2 - 14).coerceIn(84, 156))
        columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
        setMargins(kit.px(6), kit.px(8), kit.px(6), kit.px(6))
    }

    private fun scroller(content: View) = ScrollView(this).apply {
        isVerticalScrollBarEnabled = false
        setBackgroundResource(R.drawable.stage_dark)
        setPadding(kit.px(6), kit.px(4), kit.px(6), kit.px(8))
        clipToPadding = false
        addView(content)
    }

    // ---- Customize ----

    private fun customizePage(): View {
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val names = listOf(R.string.studio_tab_face, R.string.studio_tab_head, R.string.studio_tab_body,
            R.string.studio_tab_pattern, R.string.studio_tab_spikes).map { getString(it) }
        val (row, show) = kit.tabs(names, 12f, 40) { showStudio(it) }
        showStudioPage = show
        col.addView(row)
        val holder = FrameLayout(this)
        listOf(facePage(), headPage(), bodyPage(), patternPage(), spikesPage()).forEach {
            studioPages.add(it)
            holder.addView(it, match())
        }
        col.addView(holder, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = kit.px(8) })
        showStudio(0)
        return col
    }

    private fun showStudio(i: Int) {
        showStudioPage(i)
        studioPages.forEachIndexed { k, v -> v.visibility = if (k == i) View.VISIBLE else View.GONE }
    }

    // Faces sit on the classic round head, so choosing one also switches back to it from a themed head.
    private fun facePage(): View = scrolling { col ->
        val tiles = Face.values().map { f ->
            drawnTile(f.title, 82) { c, x, y, s ->
                // Facing down the screen, so it reads like a portrait: brows on top, mouth below.
                snakeArt.head(c, design.copy(face = f, head = null).toLook(), 1, x, y, s * 0.24f, DOWN, DOWN, 0.3f, 3)
            }.apply { setOnClickListener { design = design.copy(face = f, head = null); refreshStudio() } }
        }
        grid(col, tiles, 4, { if (design.head == null) design.face.ordinal else -1 }, ::styleTile)
    }

    // Heads are drawn live in the chosen body colour, so the tile shows exactly the head the worm will have.
    private fun headPage(): View = scrolling { col ->
        val options: List<VHead?> = listOf(null) + VHead.values()
        val tiles = options.map { h ->
            val name = h?.title ?: getString(R.string.studio_classic_head)
            drawnTile(name) { c, x, y, s ->
                val look = design.toLook()
                if (h == null) {
                    snakeArt.head(c, design.copy(head = null).toLook(), 1, x, y, s * 0.17f, 0f, 0f, 0.3f, 3)
                } else {
                    vectors.head(c, look, look.vec ?: Vec(), h, 1, x + s * 0.04f, y, s * 0.15f, 0f, 0.6f, h.ordinal)
                }
            }.apply { setOnClickListener { design = design.copy(head = h); refreshStudio() } }
        }
        grid(col, tiles, 3, { options.indexOf(design.head) }, ::styleTile)
    }

    private fun bodyPage(): View = scrolling { col ->
        val dots = Design.BODIES.mapIndexed { i, pair ->
            Dot(this, pair).apply { setOnClickListener { design = design.copy(body = i); refreshStudio() } }
        }
        grid(col, dots, 6, { design.body }, NO_STYLE)
        val styles = listOf(R.string.studio_smooth, R.string.studio_stripes).mapIndexed { i, res ->
            kit.text(getString(res), 16f).apply {
                gravity = Gravity.CENTER
                setOnClickListener { design = design.copy(stripes = i == 1); refreshStudio() }
            }
        }
        grid(col, styles, 2, { if (design.stripes) 1 else 0 }, ::styleChip, height = kit.px(46), top = kit.px(14))
    }

    private fun patternPage(): View = scrolling { col ->
        val options: List<String?> = listOf(null) + Design.PATTERNS
        val tiles = options.map { key ->
            val v = key?.takeIf { it.startsWith("v:") }?.let { VMotif.valueOf(it.removePrefix("v:")) }
            val s = key?.takeIf { it.startsWith("s:") }?.let { Motif.valueOf(it.removePrefix("s:")) }
            when {
                v != null -> drawnTile(v.title) { c, x, y, size -> vectors.motifIcon(c, v, x, y, size * 0.8f, design.motifColor) }
                s != null -> tile(Art.load(resources, StickerArt.motifRes(s)), s.title)
                else -> tile(null, null)
            }.apply { setOnClickListener { design = design.copy(pattern = key); refreshStudio() } }
        }
        grid(col, tiles, 3, { options.indexOf(design.pattern) }, ::styleTile)
        tints(col, { design.motifColor }) { design = design.copy(motifColor = it) }
    }

    private fun spikesPage(): View = scrolling { col ->
        val options: List<String?> = listOf(null) + Design.SPIKES
        val tiles = options.map { key ->
            val v = key?.takeIf { it.startsWith("v:") }?.let { VEdge.valueOf(it.removePrefix("v:")) }
            val s = key?.takeIf { it.startsWith("s:") }?.let { Fin.valueOf(it.removePrefix("s:")) }
            when {
                v != null -> drawnTile(v.title) { c, x, y, size ->
                    vectors.edgeIcon(c, v, x, y, size * 0.13f, design.finColor, Design.BODIES[design.body][0])
                }
                s != null -> tile(Art.load(resources, StickerArt.finRes(s)), s.title)
                else -> tile(null, null)
            }.apply { setOnClickListener { design = design.copy(spikes = key); refreshStudio() } }
        }
        grid(col, tiles, 3, { options.indexOf(design.spikes) }, ::styleTile)
        tints(col, { design.finColor }) { design = design.copy(finColor = it) }
    }

    private fun drawnTile(name: String, height: Int = 46, draw: (Canvas, Float, Float, Float) -> Unit): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(kit.px(6), kit.px(8), kit.px(6), kit.px(10))
        }
        box.addView(Drawn(this, draw), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, kit.px(height)))
        box.addView(kit.text(name, 12f).apply { gravity = Gravity.CENTER; maxLines = 1 },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = kit.px(4) })
        Juice.pressable(box)
        return box
    }

    private class Drawn(context: Context, private val draw: (Canvas, Float, Float, Float) -> Unit) : View(context) {
        override fun onDraw(canvas: Canvas) {
            draw(canvas, width / 2f, height / 2f, minOf(width, height * 2).toFloat())
        }
    }

    private fun scrolling(build: (LinearLayout) -> Unit): View {
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        build(col)
        return ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            setBackgroundResource(R.drawable.stage_dark)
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

    private fun tints(col: LinearLayout, current: () -> Int, pick: (Int) -> Unit) {
        val dots = Design.TINTS.map { color ->
            Dot(this, intArrayOf(color, color)).apply { setOnClickListener { pick(color); refreshStudio() } }
        }
        grid(col, dots, 6, { Design.TINTS.indexOf(current()) }, NO_STYLE, top = kit.px(14))
    }

    private fun tile(image: Bitmap?, name: String?): View {
        image?.let { icons.add(it) }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(kit.px(6), kit.px(8), kit.px(6), kit.px(10))
        }
        if (image != null) {
            box.addView(ImageView(this).apply { setImageBitmap(image); scaleType = ImageView.ScaleType.FIT_CENTER },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, kit.px(46)))
        } else {
            box.addView(kit.text("✕", 28f).apply { gravity = Gravity.CENTER },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, kit.px(46)))
        }
        box.addView(kit.text(name ?: getString(R.string.studio_none), 12f).apply { gravity = Gravity.CENTER; maxLines = 1 },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = kit.px(4) })
        Juice.pressable(box)
        return box
    }

    private fun styleTile(v: View, selected: Boolean) {
        v.background = kit.card(if (selected) 0xFFA22B36.toInt() else 0xFF591323.toInt(), radius = 16, lip = 5,
            ring = if (selected) Kit.SUN else Kit.INK, ringWidth = if (selected) 3 else 2)
    }

    private fun styleChip(v: View, selected: Boolean) {
        v.setBackgroundResource(if (selected) R.drawable.chip_on else R.drawable.chip_off)
        (v as? TextView)?.apply {
            setTextColor(if (selected) Kit.INK else Kit.WHITE)
            setShadowLayer(if (selected) 0f else 0.01f, 0f, 2.5f * kit.dp, Kit.INK)
            setPadding(0, 0, 0, kit.px(4))
        }
    }

    private fun refreshStudio() {
        for (g in groups) {
            val pick = g.chosen()
            g.views.forEachIndexed { i, v ->
                v.isSelected = i == pick
                g.style(v, i == pick)
                v.invalidate()
            }
        }
        // Tint the pattern and spike art to the chosen colours so the tiles show what the worm will wear.
        (studioPages.getOrNull(3) as? ViewGroup)?.let { tintImages(it, PorterDuffColorFilter(design.motifColor, PorterDuff.Mode.MULTIPLY)) }
        (studioPages.getOrNull(4) as? ViewGroup)?.let { tintImages(it, PorterDuffColorFilter(design.finColor, PorterDuff.Mode.MULTIPLY)) }
        for (p in studioPages) invalidateAll(p)
        if (tab == TAB_CUSTOMIZE) preview.look = design.toLook()
    }

    private fun invalidateAll(v: View) {
        v.invalidate()
        if (v is ViewGroup) for (i in 0 until v.childCount) invalidateAll(v.getChildAt(i))
    }

    private fun tintImages(group: ViewGroup, filter: PorterDuffColorFilter) {
        for (i in 0 until group.childCount) {
            when (val c = group.getChildAt(i)) {
                is ImageView -> c.colorFilter = filter
                is ViewGroup -> tintImages(c, filter)
            }
        }
    }

    private fun randomise() {
        val r = Random
        design = Design(
            body = r.nextInt(Design.BODIES.size),
            stripes = r.nextBoolean(),
            head = (listOf(null, null) + VHead.values()).random(r),
            pattern = (listOf(null) + Design.PATTERNS).random(r),
            motifColor = Design.TINTS.random(r),
            spikes = (listOf(null) + Design.SPIKES).random(r),
            finColor = Design.TINTS.random(r),
            face = Face.values().random(r)
        )
        refreshStudio()
    }

    private fun saveDesign() {
        profile.design = design
        profile.lookId = Look.CUSTOM_ID
        Toast.makeText(this, R.string.studio_saved, Toast.LENGTH_SHORT).show()
        refreshCollection()
    }

    private fun rarityName(r: Rarity): Int = when (r) {
        Rarity.COMMON -> R.string.rarity_common
        Rarity.RARE -> R.string.rarity_rare
        Rarity.EPIC -> R.string.rarity_epic
        Rarity.LEGENDARY -> R.string.rarity_legendary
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
            setMeasuredDimension(resolveSize(s, widthMeasureSpec), s)
        }

        override fun onDraw(canvas: Canvas) {
            val cx = width / 2f
            val cy = height / 2f
            val r = height * 0.36f
            oval.set(cx - r, cy - r, cx + r, cy + r)
            fill.color = colors[0]
            canvas.drawArc(oval, 90f, 180f, true, fill)
            fill.color = colors[1]
            canvas.drawArc(oval, 270f, 180f, true, fill)
            ring.strokeWidth = 3f * dp
            ring.color = Kit.INK
            canvas.drawCircle(cx, cy, r, ring)
            if (isSelected) {
                ring.strokeWidth = 3.5f * dp
                ring.color = Kit.SUN
                canvas.drawCircle(cx, cy, height * 0.47f, ring)
            }
        }
    }

    companion object {
        const val EXTRA_TAB = "tab"
        const val TAB_EXPLORE = 0
        const val TAB_MINE = 1
        const val TAB_CUSTOMIZE = 2

        private val NO_STYLE: (View, Boolean) -> Unit = { _, _ -> }
        private const val DOWN = 1.5707964f
    }
}
