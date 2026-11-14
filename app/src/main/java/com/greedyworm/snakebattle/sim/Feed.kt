package com.greedyworm.snakebattle.sim

enum class Beat { ATE, COIN, PERK, TREAT, PLAYER_KILL, PLAYER_FELL, FELL, MEGA_FLASK, ZONE_SHRINK, RED_WARN, RED_ARMED, RED_BLAST, BOSS_IN, BOSS_DOWN }

class Happening {
    var beat = Beat.ATE
    var who = -1
    var other = -1
    var x = 0f
    var y = 0f
    var morsel = Morsel.FOOD
    var art = 0
    var amount = 0f
    var label = ""
    var perk: Perk? = null
}

class Feed : Iterable<Happening> {
    private val pool = ArrayList<Happening>()
    var size = 0
        private set

    fun clear() {
        size = 0
    }

    fun post(beat: Beat, who: Int): Happening {
        if (size == pool.size) pool.add(Happening())
        val h = pool[size++]
        h.beat = beat
        h.who = who
        h.other = -1
        h.amount = 0f
        h.label = ""
        h.perk = null
        return h
    }

    override fun iterator(): Iterator<Happening> = object : Iterator<Happening> {
        var i = 0
        override fun hasNext() = i < size
        override fun next() = pool[i++]
    }
}
