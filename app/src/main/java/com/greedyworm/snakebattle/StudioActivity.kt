package com.greedyworm.snakebattle

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.greedyworm.snakebattle.paint.Art
import com.greedyworm.snakebattle.paint.StickerArt
import com.greedyworm.snakebattle.paint.VectorSkin
import com.greedyworm.snakebattle.sim.Fin
import com.greedyworm.snakebattle.sim.Look
import com.greedyworm.snakebattle.sim.Motif
import com.greedyworm.snakebattle.sim.VEdge
import com.greedyworm.snakebattle.sim.VHead
import com.greedyworm.snakebattle.sim.VMotif
import com.greedyworm.snakebattle.sim.Vec
import com.greedyworm.snakebattle.ui.Design
import com.greedyworm.snakebattle.ui.Juice
import com.greedyworm.snakebattle.ui.Profile
import com.greedyworm.snakebattle.ui.SpaceBackdrop
import com.greedyworm.snakebattle.ui.WormPreview
import kotlin.random.Random

// The Skin Studio: build your own worm from body colours, a pattern icon and spikes, watch it move, save and wear it.
// Laid out like the lobby: a stage on the left, a tabbed panel of options on the right. Every part is open for now;
// unlocks by level and coins come later.
class StudioActivity : AppCompatActivity() {

    private lateinit var profile: Profile
    private lateinit var preview: WormPreview
    private var design = Design()
    private var previewSize = WormPreview.SIZE_MEDIUM

    // A set of options and how to tell which one is chosen, so every set can be refreshed after any change.
    private class Group(val views: List<View>, val chosen: () -> Int, val style: (View, Boolean) -> Unit)
    private val groups = ArrayList<Group>()

    private val pages = ArrayList<View>()
    private val tabs = ArrayList<TextView>()
    private var page = 0
    private val icons = ArrayList<Bitmap>()

    private val dp by lazy { resources.displayMetrics.density }
    private val vectors = VectorSkin()
    private val snakeArt = com.greedyworm.snakebattle.paint.SnakeArt()
    private val heavy = Typeface.create("sans-serif-black", Typeface.NORMAL)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        profile = Profile(this)
        design = profile.design

        val root = FrameLayout(this).apply { clipChildren = false }
        root.addView(SpaceBackdrop(this), match())
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(14), px(8), px(14), px(12))
            clipChildren = false
        }
        column.addView(topBar(), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        val body = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        body.addView(stage(), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
        body.addView(panel(), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.1f).apply { marginStart = px(14) })
        column.addView(body, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = px(8) })
        root.addView(column, match())
        setContentView(root)
        goFullscreen(root)
        showPage(0)
        refresh()
    }

    override fun onResume() {
        super.onResume()
        goFullscreen(window.decorView)
    }

    override fun onDestroy() {
        for (b in icons) b.recycle()
        icons.clear()
        super.onDestroy()
    }

    private fun topBar(): View {
        val bar = FrameLayout(this)
        val back = label("←", 26f).apply {
            setBackgroundResource(R.drawable.tile_blue)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, px(5))
            setOnClickListener { finish() }
        }
        Juice.pressable(back)
        bar.addView(back, FrameLayout.LayoutParams(px(64), px(52), Gravity.START or Gravity.CENTER_VERTICAL))
        val title = label(getString(R.string.studio_title), 24f).apply {
            setBackgroundResource(R.drawable.ribbon_blue)
            gravity = Gravity.CENTER
            setPadding(px(30), 0, px(30), px(4))
        }
        bar.addView(title, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, px(52), Gravity.CENTER))
        val coins = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundResource(R.drawable.pill_profile)
            setPadding(px(5), 0, px(16), 0)
            minimumWidth = px(130)
        }
        coins.addView(ImageView(this).apply { setImageResource(R.drawable.coin) }, LinearLayout.LayoutParams(px(32), px(32)))
        coins.addView(label(groupDigits(profile.coins), 18f).apply { gravity = Gravity.CENTER },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = px(8) })
        bar.addView(coins, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, px(44), Gravity.END or Gravity.CENTER_VERTICAL))
        return bar
    }

    private fun stage(): View {
        val frame = FrameLayout(this).apply { setBackgroundResource(R.drawable.stage_dark) }
        preview = WormPreview(this).apply { floorVisible = false }
        frame.addView(preview, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT).apply {
            bottomMargin = px(70)
        })

        val sizes = listOf("S" to WormPreview.SIZE_SMALL, "M" to WormPreview.SIZE_MEDIUM, "L" to WormPreview.SIZE_LARGE)
        val sizeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val sizeViews = sizes.map { (text, value) ->
            label(text, 15f).apply {
                gravity = Gravity.CENTER
                setOnClickListener {
                    previewSize = value
                    preview.size = value
                    refresh()
                }
            }
        }
        sizeViews.forEach { sizeRow.addView(it, LinearLayout.LayoutParams(px(40), px(36)).apply { marginEnd = px(6) }) }
        groups.add(Group(sizeViews, { sizes.indexOfFirst { it.second == previewSize } }, ::styleChip))
        frame.addView(sizeRow, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.START).apply { setMargins(px(12), px(12), 0, 0) })

        val buttons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val random = label(getString(R.string.studio_random), 18f).apply {
            setBackgroundResource(R.drawable.btn_power)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, px(5))
            setOnClickListener { randomise() }
        }
        val save = label(getString(R.string.studio_save), 20f).apply {
            setBackgroundResource(R.drawable.btn_green)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, px(5))
            setOnClickListener { save() }
        }
        Juice.pressable(random, save)
        buttons.addView(random, LinearLayout.LayoutParams(0, px(56), 1f))
        buttons.addView(save, LinearLayout.LayoutParams(0, px(56), 1.2f).apply { marginStart = px(10) })
        frame.addView(buttons, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM).apply { setMargins(px(12), 0, px(12), px(12)) })
        return frame
    }

    private fun panel(): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.panel_modal)
            setPadding(px(12), px(12), px(12), px(18))
        }
        val tabRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf(R.string.studio_tab_head, R.string.studio_tab_body, R.string.studio_tab_pattern, R.string.studio_tab_spikes).forEachIndexed { i, res ->
            val tab = label(getString(res), 12f).apply {
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, px(5))
                setOnClickListener { showPage(i) }
            }
            Juice.pressable(tab)
            tabs.add(tab)
            tabRow.addView(tab, LinearLayout.LayoutParams(0, px(54), 1f).apply { if (i > 0) marginStart = px(6) })
        }
        box.addView(tabRow)

        val pageHolder = FrameLayout(this)
        listOf(headPage(), bodyPage(), patternPage(), spikesPage()).forEach {
            pages.add(it)
            pageHolder.addView(it, match())
        }
        box.addView(pageHolder, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = px(10) })
        return box
    }

    private fun bodyPage(): View = scrolling { col ->
        heading(col, R.string.studio_body_colour)
        val dots = Design.BODIES.mapIndexed { i, pair ->
            Dot(this, pair).apply { setOnClickListener { design = design.copy(body = i); refresh() } }
        }
        grid(col, dots, 6, { design.body }, NO_STYLE)
        heading(col, R.string.studio_body_style)
        val styles = listOf(R.string.studio_smooth, R.string.studio_stripes).mapIndexed { i, res ->
            label(getString(res), 16f).apply {
                gravity = Gravity.CENTER
                setOnClickListener { design = design.copy(stripes = i == 1); refresh() }
            }
        }
        grid(col, styles, 2, { if (design.stripes) 1 else 0 }, ::styleChip, height = px(46))
    }

    // Heads are drawn live in the chosen body colour, so the tile shows exactly the head the worm will have.
    private fun headPage(): View = scrolling { col ->
        heading(col, R.string.studio_head)
        val options: List<VHead?> = listOf(null) + VHead.values()
        val tiles = options.map { h ->
            val name = h?.title ?: getString(R.string.studio_classic_head)
            drawnTile(name) { c, x, y, s ->
                val look = design.toLook()
                if (h == null) {
                    classicHead(c, look, x, y, s * 0.17f)
                } else {
                    vectors.head(c, look, look.vec ?: Vec(), h, 1, x + s * 0.04f, y, s * 0.15f, 0f, 0.6f, h.ordinal)
                }
            }.apply { setOnClickListener { design = design.copy(head = h); refresh() } }
        }
        grid(col, tiles, 3, { options.indexOf(design.head) }, ::styleTile)
    }

    private fun patternPage(): View = scrolling { col ->
        heading(col, R.string.studio_pattern)
        val options: List<String?> = listOf(null) + Design.PATTERNS
        val tiles = options.map { key ->
            val v = key?.takeIf { it.startsWith("v:") }?.let { VMotif.valueOf(it.removePrefix("v:")) }
            val s = key?.takeIf { it.startsWith("s:") }?.let { Motif.valueOf(it.removePrefix("s:")) }
            when {
                v != null -> drawnTile(v.title) { c, x, y, size -> vectors.motifIcon(c, v, x, y, size * 0.8f, design.motifColor) }
                s != null -> tile(Art.load(resources, StickerArt.motifRes(s)), s.title)
                else -> tile(null, null)
            }.apply { setOnClickListener { design = design.copy(pattern = key); refresh() } }
        }
        grid(col, tiles, 3, { options.indexOf(design.pattern) }, ::styleTile)
        heading(col, R.string.studio_colour)
        tints(col, { design.motifColor }) { design = design.copy(motifColor = it) }
    }

    private fun spikesPage(): View = scrolling { col ->
        heading(col, R.string.studio_spikes)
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
            }.apply { setOnClickListener { design = design.copy(spikes = key); refresh() } }
        }
        grid(col, tiles, 3, { options.indexOf(design.spikes) }, ::styleTile)
        heading(col, R.string.studio_colour)
        tints(col, { design.finColor }) { design = design.copy(finColor = it) }
    }

    // The game's own round worm face, for the "classic" head tile.
    private fun classicHead(c: Canvas, look: Look, x: Float, y: Float, r: Float) {
        snakeArt.head(c, look, 1, x, y, r, 0f, 0f, 0.3f, 3)
    }

    // A tile whose picture is drawn in code each time it is shown, over its name.
    private fun drawnTile(name: String, draw: (Canvas, Float, Float, Float) -> Unit): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(px(6), px(8), px(6), px(8))
        }
        box.addView(Drawn(this, draw), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(46)))
        box.addView(label(name, 12f).apply {
            gravity = Gravity.CENTER
            maxLines = 1
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = px(4) })
        Juice.pressable(box)
        return box
    }

    private class Drawn(context: Context, private val draw: (Canvas, Float, Float, Float) -> Unit) : View(context) {
        override fun onDraw(canvas: Canvas) {
            draw(canvas, width / 2f, height / 2f, minOf(width, height * 2).toFloat())
        }
    }

    private fun showPage(i: Int) {
        page = i
        pages.forEachIndexed { k, v -> v.visibility = if (k == i) View.VISIBLE else View.GONE }
        tabs.forEachIndexed { k, t ->
            t.setBackgroundResource(if (k == i) R.drawable.chip_on else R.drawable.chip_off)
        }
    }

    private fun scrolling(build: (LinearLayout) -> Unit): View {
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        build(col)
        return ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            setBackgroundResource(R.drawable.stage_dark)
            setPadding(px(10), px(4), px(10), px(10))
            addView(col)
        }
    }

    private fun heading(col: LinearLayout, res: Int) {
        col.addView(TextView(this).apply {
            setText(res)
            typeface = heavy
            textSize = 13f
            letterSpacing = 0.08f
            setTextColor(SOFT)
            setPadding(px(4), px(10), 0, px(6))
        })
    }

    private fun grid(col: LinearLayout, views: List<View>, columns: Int, chosen: () -> Int,
                     style: (View, Boolean) -> Unit, height: Int = 0) {
        val g = GridLayout(this).apply { columnCount = columns }
        for (v in views) {
            g.addView(v, GridLayout.LayoutParams().apply {
                width = 0
                this.height = if (height > 0) height else ViewGroup.LayoutParams.WRAP_CONTENT
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(px(4), px(4), px(4), px(4))
            })
        }
        col.addView(g, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        groups.add(Group(views, chosen, style))
    }

    private fun tints(col: LinearLayout, current: () -> Int, pick: (Int) -> Unit) {
        val dots = Design.TINTS.map { color ->
            Dot(this, intArrayOf(color, color)).apply { setOnClickListener { pick(color); refresh() } }
        }
        grid(col, dots, 6, { Design.TINTS.indexOf(current()) }, NO_STYLE)
    }

    // A square option tile: the part's white art (or a cross for "none") over its name.
    private fun tile(art: Bitmap?, name: String?): View {
        art?.let { icons.add(it) }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(px(6), px(8), px(6), px(8))
        }
        if (art != null) {
            box.addView(ImageView(this).apply { setImageBitmap(art); scaleType = ImageView.ScaleType.FIT_CENTER },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(46)))
        } else {
            box.addView(label("✕", 30f).apply { gravity = Gravity.CENTER },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(46)))
        }
        box.addView(label(name ?: getString(R.string.studio_none), 12f).apply {
            gravity = Gravity.CENTER
            maxLines = 1
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = px(4) })
        Juice.pressable(box)
        return box
    }

    private fun styleTile(v: View, selected: Boolean) {
        v.background = GradientDrawable().apply {
            cornerRadius = 18 * dp
            setColor(if (selected) 0xFF5A2BC2.toInt() else 0xFF2A1A5E.toInt())
            setStroke(px(if (selected) 4 else 2), if (selected) SUN else 0xFF4A3A8A.toInt())
        }
    }

    private fun styleChip(v: View, selected: Boolean) {
        v.background = GradientDrawable().apply {
            cornerRadius = 999f
            setColor(if (selected) SUN else 0xFF2C2250.toInt())
            setStroke(px(2), if (selected) 0xFFFFE08A.toInt() else 0xFF3D3170.toInt())
        }
        (v as? TextView)?.setTextColor(if (selected) INK else 0xFFFFFFFF.toInt())
    }

    private fun refresh() {
        for (g in groups) {
            val pick = g.chosen()
            g.views.forEachIndexed { i, v ->
                v.isSelected = i == pick
                g.style(v, i == pick)
                v.invalidate()
            }
        }
        // Tint the pattern and spike art to the chosen colours so the tiles show what the worm will wear.
        tintTiles()
        preview.look = design.toLook()
    }

    private fun tintTiles() {
        val motifFilter = PorterDuffColorFilter(design.motifColor, PorterDuff.Mode.MULTIPLY)
        val finFilter = PorterDuffColorFilter(design.finColor, PorterDuff.Mode.MULTIPLY)
        (pages.getOrNull(2) as? ViewGroup)?.let { tintImages(it, motifFilter) }
        (pages.getOrNull(3) as? ViewGroup)?.let { tintImages(it, finFilter) }
        for (p in pages) invalidateAll(p)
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
            head = (listOf(null) + VHead.values()).random(r),
            pattern = (listOf(null) + Design.PATTERNS).random(r),
            motifColor = Design.TINTS.random(r),
            spikes = (listOf(null) + Design.SPIKES).random(r),
            finColor = Design.TINTS.random(r)
        )
        refresh()
    }

    private fun save() {
        profile.design = design
        profile.lookId = Look.CUSTOM_ID
        Toast.makeText(this, R.string.studio_saved, Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun label(text: String, size: Float): TextView = TextView(this).apply {
        this.text = text
        typeface = heavy
        textSize = size
        setTextColor(0xFFFFFFFF.toInt())
        setShadowLayer(1f, 0f, 2f * dp, 0xFF1C1033.toInt())
    }

    private fun match() = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)

    private fun px(v: Int): Int = (v * dp).toInt()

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
            ring.strokeWidth = 2.5f * dp
            ring.color = INK
            canvas.drawCircle(cx, cy, r, ring)
            if (isSelected) {
                ring.strokeWidth = 3.5f * dp
                ring.color = SUN
                canvas.drawCircle(cx, cy, height * 0.47f, ring)
            }
        }
    }

    private companion object {
        const val SUN = 0xFFFFC83D.toInt()
        const val INK = 0xFF1C1033.toInt()
        const val SOFT = 0xCCFFFFFF.toInt()

        // Swatches draw their own chosen ring.
        val NO_STYLE: (View, Boolean) -> Unit = { _, _ -> }
    }
}
