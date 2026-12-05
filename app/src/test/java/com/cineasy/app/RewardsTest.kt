package com.cineasy.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RewardsTest {
    @Test fun combo() {
        assertEquals(0, Rewards.gain(0))
        assertEquals(10, Rewards.gain(1))
        assertEquals(14, Rewards.gain(3))
        assertEquals(20, Rewards.gain(50))
    }
    @Test fun livelli() {
        assertEquals(0, Rewards.xpFor(1))
        assertEquals(100, Rewards.xpFor(2))
        assertEquals(250, Rewards.xpFor(3))
        assertEquals(1, Rewards.level(99))
        assertEquals(2, Rewards.level(100))
        assertEquals(3, Rewards.level(260))
    }
    @Test fun rarita() {
        assertEquals(Rarity.LOCKED, Rarity.of(null))
        assertEquals(Rarity.COMMON, Rarity.of(1))
        assertEquals(Rarity.GOLD, Rarity.of(6))
        assertEquals(Rarity.JADE, Rarity.of(7))
    }
    @Test fun missioni() {
        for (d in 0L..30L) {
            val q = Rewards.questsOf(d)
            assertEquals(3, q.size)
            assertEquals(QuestKind.SESSION, q[0].kind)
            assertEquals(3, q.map { it.kind }.toSet().size)
            assertTrue(q == Rewards.questsOf(d))
        }
    }
    @Test fun contatori() {
        val c = DayCounters(3, 5, 1, 2, 1, 4)
        assertEquals(c, DayCounters.decode(c.encode()))
        assertEquals(DayCounters(), DayCounters.decode("rotto"))
    }
}
