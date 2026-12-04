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

    // --- Statistiche: precisione scritto / ascolto / parlato ---
    private var statsCache: MutableMap<Long, DayStat>? = null

    fun stats(): MutableMap<Long, DayStat> =
        statsCache ?: Stats.decode(p.getString("stats", null)).also { statsCache = it }

    fun record(skill: Skill, ok: Boolean) {
        val m = stats()
        Stats.add(m, today(), skill, ok)
        p.edit().putString("stats", Stats.encode(m)).apply()
        version++
    }

    fun tests(): List<Int> = p.getString("tests", "").orEmpty().split(",").mapNotNull { it.toIntOrNull() }

    fun addTest(percent: Int) {
        p.edit().putString("tests", (tests() + percent).takeLast(20).joinToString(",")).apply()
        version++
    }

    // --- Riprendi da dove eri rimasto ---
    var lastRoute: String?
        get() = p.getString("route", null)
        set(v) { p.edit().putString("route", v).apply() }

    fun tab(lesson: Int): Int = p.getInt("tab:$lesson", 0)
    fun setTab(lesson: Int, tab: Int) { p.edit().putInt("tab:$lesson", tab).apply() }

    fun saveSession(pos: Int, queue: List<Pair<String, Boolean>>) {
        val q = queue.joinToString(",") { (if (it.second) "+" else "-") + it.first }
        p.edit().putString("sess", "${today()}|$pos|$q").apply()
    }

    /** Sessione di oggi lasciata a metà: (posizione, coda). */
    fun loadSession(): Pair<Int, List<Pair<String, Boolean>>>? {
        val parts = p.getString("sess", null)?.split("|") ?: return null
        if (parts.size != 3 || parts[0].toLongOrNull() != today()) return null
        val q = parts[2].split(",").filter { it.length > 1 }.map { it.substring(1) to (it[0] == '+') }
        val pos = parts[1].toIntOrNull() ?: return null
        return if (pos < q.size) pos to q else null
    }

    fun clearSession() { p.edit().remove("sess").apply() }

    // --- Giochi del giorno ---
    fun gamesDone(): Set<String> =
        if (p.getLong("gamesDay", -1) == today()) p.getStringSet("games", emptySet()).orEmpty() else emptySet()

    fun gameDone(id: String) {
        p.edit().putLong("gamesDay", today()).putStringSet("games", gamesDone() + id).apply()
        version++
    }

    fun best(game: String): Int = p.getInt("best:$game", 0)
    fun setBest(game: String, v: Int) { if (v > best(game)) p.edit().putInt("best:$game", v).apply() }

    // --- Aggiornamenti ---
    var autoUpdate: Boolean
        get() = p.getBoolean("autoUpdate", true)
        set(v) { p.edit().putBoolean("autoUpdate", v).apply(); version++ }
    var lastUpdateCheck: Long
        get() = p.getLong("lastUpdateCheck", 0)
        set(v) { p.edit().putLong("lastUpdateCheck", v).apply() }
}
