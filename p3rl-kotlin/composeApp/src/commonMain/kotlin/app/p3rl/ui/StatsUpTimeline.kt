package app.p3rl.ui

import app.p3rl.model.Stat
import app.p3rl.model.StatsUpEvent
import app.p3rl.model.progressOf
import app.p3rl.model.rankOf

/**
 * When each beat of the Stats Up screen happens (ms from the screen opening), worked out once per event.
 * The drawing code only reads these numbers, so a frame is a pure function of time.
 */
internal class StatsUpTimeline(val event: StatsUpEvent) {
    /** One point flying into a stat's gauge. */
    class Hit(val stat: Stat, val index: Int, val launch: Float) {
        val impact: Float get() = launch + TRAVEL
    }

    /** Displayed gauge fill for a stat: piecewise keyframes of (time, from, to). */
    class Fill(val time: Float, val from: Float, val to: Float, val dur: Float)

    val hits: List<Hit>
    val rankUpAt: Map<Stat, Float>
    val fills: Map<Stat, List<Fill>>
    val end: Float

    init {
        val hs = mutableListOf<Hit>()
        var i = 0
        for (s in event.gained) for (k in 0 until event.hits(s)) hs += Hit(s, k, FIRST_HIT + GAP * i++)
        hits = hs

        val ru = mutableMapOf<Stat, Float>()
        val fl = mutableMapOf<Stat, List<Fill>>()
        for (s in Stat.entries) {
            val sh = hs.filter { it.stat == s }
            val list = mutableListOf<Fill>()
            val before = event.before[s]
            val after = event.after[s]
            val total = event.hits(s)
            var prev = progressOf(before)
            val ranked = s in event.rankedUp
            sh.forEachIndexed { k, h ->
                // the last hit carries whatever is left so 1..3 hits always add up to the real points gained
                val pts = if (k == total - 1) after else before + (k + 1) * (after - before) / total
                val crossed = rankOf(pts) > rankOf(before)
                val to = if (crossed) 1f else progressOf(pts)
                list += Fill(h.impact, prev, to, 320f)
                prev = to
            }
            if (ranked) {
                val at = sh.last().impact + RANK_UP_DELAY
                ru[s] = at
                list += Fill(at + FLIP_HALF, 0f, progressOf(after), 520f)
            }
            fl[s] = list
        }
        rankUpAt = ru
        fills = fl
        val lastImpact = hs.maxOfOrNull { it.impact } ?: FIRST_HIT
        end = maxOf(lastImpact + 650f, (ru.values.maxOrNull() ?: 0f) + 950f)
    }

    fun fillAt(s: Stat, t: Float): Float {
        val list = fills[s].orEmpty()
        var v = progressOf(event.before[s])
        for (f in list) {
            if (t < f.time) break
            v = Motion.lerp(f.from, f.to, Motion.eased(t, f.time, f.dur, Motion.OutCubic))
        }
        return v
    }

    /** Rank shown on the gauge: flips to the new rank halfway through the card flip. */
    fun rankShown(s: Stat, t: Float): Int {
        val at = rankUpAt[s] ?: return rankOf(event.before[s])
        return if (t >= at + FLIP_HALF) rankOf(event.after[s]) else rankOf(event.before[s])
    }

    /** Number of points that have landed on a stat so far. */
    fun landed(s: Stat, t: Float): Int = hits.count { it.stat == s && t >= it.impact }

    companion object {
        const val WIPE = 0f
        const val WIPE_DUR = 460f
        const val SLAB_IN = 220f
        const val ROWS_IN = 620f
        const val ROW_STAGGER = 90f
        const val FIRST_HIT = 1250f
        const val GAP = 470f
        const val TRAVEL = 360f
        const val RANK_UP_DELAY = 220f
        const val FLIP_HALF = 190f
        const val EXIT = 320f
    }
}

/** Ring radius in design units for a rank: the gauge grows a little with each rank. */
internal fun gaugeRadius(rank: Int): Float = 44f + rank * 3f
