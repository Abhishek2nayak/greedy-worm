package com.greedyworm.snakebattle.ui

import android.content.SharedPreferences
import com.greedyworm.snakebattle.Score
import com.greedyworm.snakebattle.sim.Mode
import com.greedyworm.snakebattle.stage.RunSummary
import java.util.Calendar
import kotlin.random.Random

// One challenge a day, the same for everyone on that date. Finishing it pays coins, more for every day in a row.
class Daily(private val sp: SharedPreferences) {

    enum class Kind { LENGTH, TAKEDOWNS, ROUNDS, COINS, TIME_RUSH_TOP, ZONE_TOP, BOSS }

    class Task(val kind: Kind, val target: Int)

    val task: Task
        get() {
            roll()
            return Task(Kind.values()[sp.getInt(K_KIND, 0)], sp.getInt(K_TARGET, 1))
        }

    val progress: Int
        get() {
            roll()
            return sp.getInt(K_PROGRESS, 0)
        }

    val done: Boolean
        get() {
            roll()
            return sp.getBoolean(K_DONE, false)
        }

    // Days in a row with the challenge finished, counting today if it is done or yesterday's if not yet.
    val streak: Int
        get() {
            val last = sp.getInt(K_LAST_DONE, 0)
            return if (last == today() || last == yesterday()) sp.getInt(K_STREAK, 0) else 0
        }

    val reward: Int get() = BASE_REWARD + minOf(STREAK_CAP, streak) * STREAK_BONUS

    // Counts a finished round toward today's challenge. Returns the coins earned if this round completed it, else 0.
    fun record(s: RunSummary): Int {
        roll()
        if (sp.getBoolean(K_DONE, false)) return 0
        val t = task
        val before = sp.getInt(K_PROGRESS, 0)
        val now = when (t.kind) {
            Kind.LENGTH -> maxOf(before, Score.of(s.length.toFloat()).toInt())
            Kind.TAKEDOWNS -> before + s.takedowns
            Kind.ROUNDS -> before + 1
            Kind.COINS -> before + s.coins
            Kind.TIME_RUSH_TOP -> if (s.mode == Mode.TIME_RUSH && s.finished && s.rank <= t.target) 1 else before
            Kind.ZONE_TOP -> if (s.mode == Mode.ZONE_ROYALE && s.rank <= t.target) 1 else before
            Kind.BOSS -> before + s.bosses
        }
        val e = sp.edit().putInt(K_PROGRESS, now)
        if (now < goal(t)) {
            e.apply()
            return 0
        }
        // Paid at the rate shown on the card before this round, then the streak grows.
        val pay = reward
        val streak = if (sp.getInt(K_LAST_DONE, 0) == yesterday()) sp.getInt(K_STREAK, 0) + 1 else 1
        e.putBoolean(K_DONE, true).putInt(K_STREAK, streak).putInt(K_LAST_DONE, today()).apply()
        return pay
    }

    // How much progress finishes a task: placement tasks count a single qualifying round.
    fun goal(t: Task): Int = when (t.kind) {
        Kind.TIME_RUSH_TOP, Kind.ZONE_TOP -> 1
        else -> t.target
    }

    // A new day picks a new challenge from the date, so it is the same all day and for every player.
    private fun roll() {
        val d = today()
        if (sp.getInt(K_DATE, 0) == d) return
        val rng = Random(d * 31L + 7L)
        val kind = Kind.values()[rng.nextInt(Kind.values().size)]
        val target = when (kind) {
            Kind.LENGTH -> intArrayOf(3_000, 5_000, 10_000)[rng.nextInt(3)]
            Kind.TAKEDOWNS -> intArrayOf(3, 5, 8)[rng.nextInt(3)]
            Kind.ROUNDS -> intArrayOf(3, 5)[rng.nextInt(2)]
            Kind.COINS -> intArrayOf(20, 40)[rng.nextInt(2)]
            Kind.TIME_RUSH_TOP -> intArrayOf(10, 20)[rng.nextInt(2)]
            Kind.ZONE_TOP -> intArrayOf(10, 20)[rng.nextInt(2)]
            Kind.BOSS -> 1
        }
        sp.edit().putInt(K_DATE, d).putInt(K_KIND, kind.ordinal).putInt(K_TARGET, target)
            .putInt(K_PROGRESS, 0).putBoolean(K_DONE, false).apply()
    }

    private fun today(): Int = stamp(Calendar.getInstance())

    private fun yesterday(): Int = stamp(Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) })

    private fun stamp(c: Calendar): Int = c.get(Calendar.YEAR) * 10_000 + (c.get(Calendar.MONTH) + 1) * 100 + c.get(Calendar.DAY_OF_MONTH)

    private companion object {
        const val K_DATE = "daily_date"
        const val K_KIND = "daily_kind"
        const val K_TARGET = "daily_target"
        const val K_PROGRESS = "daily_progress"
        const val K_DONE = "daily_done"
        const val K_STREAK = "daily_streak"
        const val K_LAST_DONE = "daily_last_done"
        const val BASE_REWARD = 100
        const val STREAK_BONUS = 20
        const val STREAK_CAP = 5
    }
}
