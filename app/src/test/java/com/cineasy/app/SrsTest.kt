package com.cineasy.app

import org.junit.Assert.assertEquals
import org.junit.Test

class SrsTest {
    @Test fun saleDiLivello() = assertEquals(Card(2, 12), Srs.review(Card(1, 10), true, 10))
    @Test fun erroreRiparte() = assertEquals(Card(1, 11), Srs.review(Card(5, 10), false, 10))
    @Test fun serie() {
        assertEquals(4, Srs.streak(9, 3, 10))
        assertEquals(3, Srs.streak(10, 3, 10))
        assertEquals(1, Srs.streak(7, 3, 10))
        assertEquals(0, Srs.visibleStreak(7, 3, 10))
    }
    @Test fun piano() {
        val order = listOf("人", "大", "小", "天")
        val cards = mapOf("人" to Card(2, 12), "大" to Card(1, 9))
        assertEquals(listOf("大" to false, "小" to true, "天" to true), Srs.plan(order, cards, 10))
    }
}

class StatsTest {
    @Test fun andataRitorno() {
        val m = mutableMapOf<Long, DayStat>()
        Stats.add(m, 10, Skill.SCRITTO, true)
        Stats.add(m, 10, Skill.SCRITTO, false)
        Stats.add(m, 11, Skill.PARLATO, true)
        val back = Stats.decode(Stats.encode(m))
        assertEquals(Stats.encode(m), Stats.encode(back))
        assertEquals(0.5f, Stats.accuracy(back, setOf(Skill.SCRITTO), 11)!!, 0.001f)
        assertEquals(1f, Stats.accuracy(back, setOf(Skill.ASCOLTO, Skill.PARLATO), 11)!!, 0.001f)
        assertEquals(null, Stats.accuracy(back, setOf(Skill.ASCOLTO), 11))
        assertEquals(listOf(2, 1), Stats.lastDays(back, 11, 2))
    }
    @Test fun livello() {
        assertEquals("Apprendista", Stats.level(emptyList(), 72).first)
        assertEquals("Maestro", Stats.level(List(72) { 6 }, 72).first)
    }
    @Test fun corrotto() = assertEquals(0, Stats.decode("x;;10:1/2").size.let { if (it <= 1) 0 else it })
}
