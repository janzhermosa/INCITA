package app.p3rl

import app.p3rl.model.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StatsTest {
    @Test fun ranks() {
        assertEquals(1, rankOf(0))
        assertEquals(1, rankOf(5))
        assertEquals(2, rankOf(6))
        assertEquals(6, rankOf(80))
        assertEquals(6, rankOf(999))
    }

    @Test fun progress() {
        assertEquals(0f, progressOf(6))
        assertEquals(0.5f, progressOf(11))
        assertEquals(1f, progressOf(90))
    }

    @Test fun rankUpDetected() {
        val before = Stats(mapOf(Stat.Charm to 5, Stat.Courage to 0, Stat.Academics to 0))
        val act = Activity("Gym", mapOf(Stat.Charm to 2, Stat.Courage to 1))
        val e = StatsUpEvent(before, before.plus(act), act)
        assertEquals(listOf(Stat.Charm, Stat.Courage), e.gained)
        assertEquals(listOf(Stat.Charm), e.rankedUp)
        assertTrue(e.isRankUp)
    }
}
