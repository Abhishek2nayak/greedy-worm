package com.greedyworm.snakebattle.ui

/** Independent daily reward rules; no gameplay, skin prices or other rewards depend on this. */
object SpinRules {
    val rewards: List<Int> = listOf(25, 50, 75, 100, 150, 200, 300, 500)
    fun available(today: Int, lastDay: Int): Boolean = today > lastDay
    fun reward(index: Int): Int = rewards[index]
    fun landingAngle(index: Int): Float {
        require(index in rewards.indices)
        return ((360 - index * 45) % 360).toFloat()
    }
}
