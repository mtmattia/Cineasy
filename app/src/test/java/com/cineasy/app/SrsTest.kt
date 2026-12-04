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
