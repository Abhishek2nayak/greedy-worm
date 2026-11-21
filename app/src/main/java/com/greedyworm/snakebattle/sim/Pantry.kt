package com.greedyworm.snakebattle.sim

enum class Morsel { FOOD, DROP, COIN, FLASK, TREAT }

class Pantry(val capacity: Int = 60_000) {

    val x = FloatArray(capacity)
    val y = FloatArray(capacity)
    val worth = FloatArray(capacity)
    val art = IntArray(capacity)
    val bornAt = FloatArray(capacity)
    val expireAt = FloatArray(capacity)
    val wobble = FloatArray(capacity)
    val live = BooleanArray(capacity)
    private val kindOf = IntArray(capacity)

    private val cellSize = 160f
    private val cols = (Tune.ARENA_SIZE / cellSize).toInt() + 1
    private val firstIn = IntArray(cols * cols) { -1 }
    private val cellOf = IntArray(capacity)
    private val next = IntArray(capacity)
    private val prev = IntArray(capacity)

    private val free = IntArray(capacity) { capacity - 1 - it }
    private var freeTop = capacity
    private val counts = IntArray(Morsel.values().size)

    private val expiring = IntArray(capacity)
    private var expiringCount = 0

    var size = 0
        private set

    fun kind(i: Int): Morsel = MORSELS[kindOf[i]]

    fun count(k: Morsel): Int = counts[k.ordinal]

    fun clear() {
        firstIn.fill(-1)
        live.fill(false)
        counts.fill(0)
        for (i in 0 until capacity) free[i] = capacity - 1 - i
        freeTop = capacity
        expiringCount = 0
        size = 0
    }

    fun add(px: Float, py: Float, k: Morsel, artIndex: Int, value: Float, now: Float, life: Float, phase: Float): Int {
        if (freeTop == 0) return -1
        val i = free[--freeTop]
        x[i] = px
        y[i] = py
        kindOf[i] = k.ordinal
        art[i] = artIndex
        worth[i] = value
        bornAt[i] = now
        expireAt[i] = if (life <= 0f) Float.MAX_VALUE else now + life
        wobble[i] = phase
        live[i] = true
        link(i, cellIndex(px, py))
        counts[k.ordinal]++
        size++
        if (life > 0f) expiring[expiringCount++] = i
        return i
    }

    fun remove(i: Int) {
        if (!live[i]) return
        unlink(i)
        live[i] = false
        counts[kindOf[i]]--
        size--
        free[freeTop++] = i
    }

    fun relocate(i: Int, nx: Float, ny: Float) {
        x[i] = nx
        y[i] = ny
        val c = cellIndex(nx, ny)
        if (c != cellOf[i]) {
            unlink(i)
            link(i, c)
        }
    }

    fun sweepExpired(now: Float) {
        var w = 0
        for (r in 0 until expiringCount) {
            val i = expiring[r]
            if (!live[i]) continue
            if (expireAt[i] <= now) {
                remove(i)
            } else {
                expiring[w++] = i
            }
        }
        expiringCount = w
    }

    fun edible(i: Int, now: Float): Boolean = live[i] && now - bornAt[i] >= Tune.PELLET_EDIBLE_AFTER

    inline fun forEachNear(cx: Float, cy: Float, r: Float, action: (Int) -> Unit) {
        val c0 = col(cx - r)
        val c1 = col(cx + r)
        val r0 = col(cy - r)
        val r1 = col(cy + r)
        for (row in r0..r1) {
            for (c in c0..c1) {
                var k = head(row * span + c)
                while (k != -1) {
                    val nk = after(k)
                    action(k)
                    k = nk
                }
            }
        }
    }

    @PublishedApi internal val span: Int get() = cols

    @PublishedApi internal fun col(v: Float): Int {
        val g = (v / cellSize).toInt()
        return if (g < 0) 0 else if (g >= cols) cols - 1 else g
    }

    @PublishedApi internal fun head(cell: Int): Int = firstIn[cell]

    @PublishedApi internal fun after(i: Int): Int = next[i]

    private fun cellIndex(px: Float, py: Float): Int = col(py) * cols + col(px)

    private fun link(i: Int, c: Int) {
        cellOf[i] = c
        val h = firstIn[c]
        next[i] = h
        prev[i] = -1
        if (h != -1) prev[h] = i
        firstIn[c] = i
    }

    private fun unlink(i: Int) {
        val c = cellOf[i]
        val p = prev[i]
        val n = next[i]
        if (p != -1) next[p] = n else firstIn[c] = n
        if (n != -1) prev[n] = p
    }

    private companion object {
        val MORSELS = Morsel.values()
    }
}
