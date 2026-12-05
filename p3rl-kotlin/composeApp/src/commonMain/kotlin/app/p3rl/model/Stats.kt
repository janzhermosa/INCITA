package app.p3rl.model

/** The three social stats an activity can raise. */
enum class Stat(val label: String, val titles: List<String>) {
    Charm("CHARM", listOf("Low-key", "Pleasant", "Likable", "Magnetic", "Radiant", "Iconic")),
    Courage("COURAGE", listOf("Hesitant", "Steady", "Bold", "Gutsy", "Heroic", "Unshakable")),
    Academics("ACADEMICS", listOf("Curious", "Studious", "Sharp", "Learned", "Brilliant", "Visionary"));

    companion object {
        const val MAX_RANK = 6

        /** Points needed to reach rank 1..6 (index 0 is rank 1). */
        val THRESHOLDS = listOf(0, 6, 16, 30, 50, 80)
    }
}

/** Rank (1..6) for a point total. */
fun rankOf(points: Int): Int = Stat.THRESHOLDS.indexOfLast { points >= it } + 1

/** 0..1 progress from the current rank's threshold to the next one; 1 at max rank. */
fun progressOf(points: Int): Float {
    val r = rankOf(points)
    if (r >= Stat.MAX_RANK) return 1f
    val lo = Stat.THRESHOLDS[r - 1]
    val hi = Stat.THRESHOLDS[r]
    return ((points - lo).toFloat() / (hi - lo)).coerceIn(0f, 1f)
}

/** A logged activity: a name and the points it gives to one or more stats (1..3 each). */
data class Activity(val name: String, val points: Map<Stat, Int>)

/** Total points per stat. */
data class Stats(val points: Map<Stat, Int> = Stat.entries.associateWith { 0 }) {
    operator fun get(s: Stat): Int = points[s] ?: 0
    fun plus(a: Activity): Stats = Stats(Stat.entries.associateWith { this[it] + (a.points[it] ?: 0) })
}

/** What the Stats Up screen has to show for one activity. */
data class StatsUpEvent(val before: Stats, val after: Stats, val activity: Activity) {
    val gained: List<Stat> = Stat.entries.filter { (activity.points[it] ?: 0) > 0 }
    val rankedUp: List<Stat> = gained.filter { rankOf(after[it]) > rankOf(before[it]) }
    val isRankUp: Boolean get() = rankedUp.isNotEmpty()
    fun hits(s: Stat): Int = (activity.points[s] ?: 0).coerceIn(0, 3)
}
