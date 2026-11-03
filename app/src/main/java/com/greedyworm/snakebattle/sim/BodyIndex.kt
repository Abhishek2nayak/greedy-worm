package com.greedyworm.snakebattle.sim

class BodyIndex {

    private val cellSize = 128f
    private val cols = (Tune.ARENA_SIZE / cellSize).toInt() + 1
    private val firstIn = IntArray(cols * cols)
    private val touched = IntArray(cols * cols)
    private var touchedCount = 0

    private var cap = 4096
    @PublishedApi internal var px = FloatArray(cap)
    @PublishedApi internal var py = FloatArray(cap)
    @PublishedApi internal var pr = FloatArray(cap)
    @PublishedApi internal var owner = arrayOfNulls<Snake>(cap)
    @PublishedApi internal var part = IntArray(cap)
    @PublishedApi internal var next = IntArray(cap)
    private var used = 0

    var widest = Tune.BASE_RADIUS
        private set

    init {
        firstIn.fill(-1)
    }

    fun rebuild(snakes: List<Snake>) {
        for (t in 0 until touchedCount) firstIn[touched[t]] = -1
        touchedCount = 0
        used = 0
        widest = Tune.BASE_RADIUS
        for (s in snakes) {
            if (!s.alive) continue
            if (s.radius > widest) widest = s.radius
            for (k in 0 until s.length) insert(s, k, s.bx[k], s.by[k], s.radiusAt(k))
        }
    }

    private fun insert(s: Snake, k: Int, x: Float, y: Float, r: Float) {
        if (used == cap) grow()
        val i = used++
        px[i] = x
        py[i] = y
        pr[i] = r
        owner[i] = s
        part[i] = k
        val c = col(y) * cols + col(x)
        if (firstIn[c] == -1) touched[touchedCount++] = c
        next[i] = firstIn[c]
        firstIn[c] = i
    }

    private fun grow() {
        cap *= 2
        px = px.copyOf(cap)
        py = py.copyOf(cap)
        pr = pr.copyOf(cap)
        owner = owner.copyOf(cap)
        part = part.copyOf(cap)
        next = next.copyOf(cap)
    }

    inline fun forEachNear(cx: Float, cy: Float, r: Float, action: (Int) -> Unit) {
        val c0 = col(cx - r)
        val c1 = col(cx + r)
        val r0 = col(cy - r)
        val r1 = col(cy + r)
        for (row in r0..r1) {
            for (c in c0..c1) {
                var k = head(row * span + c)
                while (k != -1) {
                    action(k)
                    k = next[k]
                }
            }
        }
    }

    @PublishedApi internal val span: Int get() = cols

    @PublishedApi internal fun head(cell: Int): Int = firstIn[cell]

    @PublishedApi internal fun col(v: Float): Int {
        val g = (v / cellSize).toInt()
        return if (g < 0) 0 else if (g >= cols) cols - 1 else g
    }
}
