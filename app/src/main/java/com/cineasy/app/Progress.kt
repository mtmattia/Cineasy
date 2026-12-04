package com.cineasy.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import java.util.TimeZone

/** Progressi salvati sul telefono: schede SRS e serie di giorni. */
class Progress(ctx: Context) {
    private val p = ctx.applicationContext.getSharedPreferences("progress", Context.MODE_PRIVATE)

    /** Cambia a ogni salvataggio: chi lo legge si aggiorna. */
    var version by mutableIntStateOf(0)
        private set

    fun today(): Long {
        val now = System.currentTimeMillis()
        return (now + TimeZone.getDefault().getOffset(now)) / 86_400_000L
    }

    fun cards(): Map<String, Card> = p.all.mapNotNull { (k, v) ->
        if (!k.startsWith("c:") || v !is String) return@mapNotNull null
        val parts = v.split(",")
        if (parts.size != 2) null else k.removePrefix("c:") to Card(parts[0].toInt(), parts[1].toLong())
    }.toMap()

    fun put(hanzi: String, c: Card) {
        p.edit().putString("c:$hanzi", "${c.box},${c.due}").apply()
        version++
    }

    private val lastDay get() = p.getLong("lastDay", -10)

    fun streak(): Int = Srs.visibleStreak(lastDay, p.getInt("streak", 0), today())
    fun best(): Int = p.getInt("best", 0)
    fun doneToday(): Boolean = lastDay == today()

    fun finishDay() {
        val t = today()
        val s = Srs.streak(lastDay, p.getInt("streak", 0), t)
        p.edit().putLong("lastDay", t).putInt("streak", s).putInt("best", maxOf(s, best())).apply()
        version++
    }
}
