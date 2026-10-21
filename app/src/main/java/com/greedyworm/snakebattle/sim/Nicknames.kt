package com.greedyworm.snakebattle.sim

import kotlin.random.Random

object Nicknames {
    private val moods = arrayOf(
        "Zesty", "Sneaky", "Hungry", "Wobbly", "Turbo", "Sleepy", "Crispy", "Jolly",
        "Spicy", "Fuzzy", "Mighty", "Lucky", "Grumpy", "Sparkly", "Cosmic", "Silent",
        "Bouncy", "Rusty", "Swift", "Tiny"
    )
    private val critters = arrayOf(
        "Noodle", "Pretzel", "Comet", "Pickle", "Taco", "Wiggle", "Mango", "Biscuit",
        "Pebble", "Dumpling", "Rocket", "Waffle", "Nugget", "Bean", "Sprout", "Zigzag",
        "Muffin", "Pepper", "Gecko", "Ribbon"
    )
    private val titles = arrayOf("Captain", "Lord", "Agent", "Doctor", "Professor", "Sir", "Lady", "Chef")
    private val starts = arrayOf("Zor", "Kip", "Mo", "Lu", "Ra", "Vee", "Tam", "Jo", "Nix", "Bo", "Sa", "Ki")
    private val ends = arrayOf("bo", "zy", "ra", "lix", "mo", "ni", "tek", "va", "rp", "lo", "ki", "dan")

    fun make(rng: Random): String = when (rng.nextInt(10)) {
        0, 1, 2, 3 -> moods.pick(rng) + " " + critters.pick(rng)
        4, 5 -> titles.pick(rng) + " " + critters.pick(rng)
        6, 7 -> (starts.pick(rng) + ends.pick(rng)).let { if (rng.nextBoolean()) it else it + "_" + (10 + rng.nextInt(90)) }
        else -> critters.pick(rng) + "Lord" + (rng.nextInt(9) + 1)
    }

    private fun Array<String>.pick(rng: Random): String = this[rng.nextInt(size)]
}
