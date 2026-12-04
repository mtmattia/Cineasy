package com.cineasy.app

/** Scheda di ripetizione spaziata: livello (box) e giorno in cui ripassarla (epoch day). */
data class Card(val box: Int, val due: Long)

object Srs {
    /** Giorni di attesa per livello: più la sai, più tardi torna. */
    val intervals = intArrayOf(0, 1, 2, 4, 7, 15, 30, 60)

    fun learn(today: Long) = Card(1, today + 1)

    fun review(c: Card, correct: Boolean, today: Long): Card =
        if (correct) {
            val b = minOf(c.box + 1, intervals.size - 1)
            Card(b, today + intervals[b])
        } else Card(1, today + 1)

    /** Serie di giorni consecutivi dopo aver completato la sessione di oggi. */
    fun streak(lastDay: Long, streak: Int, today: Long): Int = when (lastDay) {
        today -> streak
        today - 1 -> streak + 1
        else -> 1
    }

    /** Serie valida da mostrare oggi (si azzera se ieri hai saltato). */
    fun visibleStreak(lastDay: Long, streak: Int, today: Long): Int =
        if (lastDay >= today - 1) streak else 0

    /** Piano della sessione: prima i ripassi scaduti, poi qualche novità in ordine di corso. true = nuova. */
    fun plan(order: List<String>, cards: Map<String, Card>, today: Long,
             maxReview: Int = 15, maxNew: Int = 5): List<Pair<String, Boolean>> {
        val idx = order.withIndex().associate { it.value to it.index }
        val due = cards.filter { it.value.due <= today && it.key in idx }
            .entries.sortedWith(compareBy({ it.value.due }, { idx[it.key] }))
            .take(maxReview).map { it.key to false }
        val fresh = order.filter { it !in cards }.take(maxNew).map { it to true }
        return due + fresh
    }
}
