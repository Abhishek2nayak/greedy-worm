package com.greedyworm.snakebattle.ui

import android.content.res.Resources
import com.greedyworm.snakebattle.R

// Arena floors, picked in Skins → Backgrounds. [tileName] is a drawable in res/drawable-nodpi that repeats seamlessly;
// themes whose tile hasn't been added yet are left out of the list (see [available]). [rim] colours the arena's edge.
enum class ArenaBackground(val title: String, val tileName: String, val price: Int, val rim: Int) {
    CLASSIC("Classic", "floor_tile", 0, 0xFFFF6B5A.toInt()),
    LAVA("Lava", "floor_lava", 1500, 0xFFFF7A1A.toInt()),
    FROZEN("Frozen", "floor_frozen", 1500, 0xFF7FE8FF.toInt()),
    OCEAN("Ocean", "floor_ocean", 1500, 0xFF3DC8FF.toInt()),
    SPACE("Space", "floor_space", 2000, 0xFFB04DFF.toInt()),
    JUNGLE("Jungle", "floor_jungle", 1200, 0xFF8CE65A.toInt()),
    CRYSTAL("Crystal Cave", "floor_crystal", 2000, 0xFFFF6BD8.toInt()),
    CIRCUIT("Mint Circuit", "floor_circuit", 800, 0xFF3DFFB0.toInt()),
    DUNES("Amber Dunes", "floor_dunes", 800, 0xFFFFB13D.toInt());

    fun tile(res: Resources): Int = res.getIdentifier(tileName, "drawable", res.getResourcePackageName(R.drawable.floor_tile))

    companion object {
        fun available(res: Resources): List<ArenaBackground> = values().filter { it.tile(res) != 0 }
    }
}
