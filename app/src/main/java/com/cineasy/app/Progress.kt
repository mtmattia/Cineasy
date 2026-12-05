package com.cineasy.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.TimeZone

/** Cosa è appena successo: XP guadagnati, combo, livello nuovo, missione o forziere completati. */
data class RewardEvent(
    val id: Int, val ok: Boolean, val gain: Int, val combo: Int,
    val levelUp: Int?, val quest: Quest?, val chest: Boolean, val newCard: Boolean, val answer: Boolean,
)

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
        val c = counters()
        if (c.session == 0) update(c.copy(session = 1), 0, true)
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
        answer(ok, skill == Skill.PARLATO)
    }

    // --- Gioco: XP, combo, missioni del giorno ---
    /** Ultima ricompensa: l'overlay la mostra e fa suonare/vibrare il telefono. */
    var reward by mutableStateOf<RewardEvent?>(null)
        private set
    private var eventId = 0

    /** Risposte giuste di fila nella schermata corrente (non salvate). */
    var combo = 0
        private set

    fun resetCombo() { combo = 0 }

    val xp: Int get() = p.getInt("xp", 0)

    fun counters(): DayCounters {
        val parts = p.getString("dc", null)?.split("|")
        return if (parts?.size == 2 && parts[0].toLongOrNull() == today()) DayCounters.decode(parts[1]) else DayCounters()
    }

    private fun claimed(): Set<Int> {
        val parts = p.getString("qc", null)?.split("|")
        if (parts?.size != 2 || parts[0].toLongOrNull() != today()) return emptySet()
        return parts[1].split(",").mapNotNull { it.toIntOrNull() }.toSet()
    }

    fun quests(): List<Pair<Quest, Boolean>> {
        val c = claimed()
        return Rewards.questsOf(today()).mapIndexed { i, q -> q to (i in c) }
    }

    private fun answer(ok: Boolean, spoken: Boolean) {
        combo = if (ok) combo + 1 else 0
        val c = counters()
        update(
            c.copy(
                right = c.right + if (ok) 1 else 0,
                maxCombo = maxOf(c.maxCombo, combo),
                spoken = c.spoken + if (ok && spoken) 1 else 0,
            ),
            Rewards.gain(combo), ok, answer = true,
        )
    }

    /** Voce nuova scoperta: entra nell'album. */
    fun learnedNew() {
        val c = counters()
        update(c.copy(learned = c.learned + 1), Rewards.XP_LEARN, true, newCard = true)
    }

    private fun update(c: DayCounters, gain: Int, ok: Boolean, newCard: Boolean = false, answer: Boolean = false) {
        val before = xp
        var total = before + gain
        val done = claimed().toMutableSet()
        var quest: Quest? = null
        Rewards.questsOf(today()).forEachIndexed { i, q ->
            if (i !in done && c.get(q.kind) >= q.goal) { done += i; total += Rewards.XP_QUEST; quest = q }
        }
        val chest = quest != null && done.size == 3
        if (chest) total += Rewards.XP_CHEST
        p.edit()
            .putInt("xp", total)
            .putString("dc", "${today()}|${c.encode()}")
            .putString("qc", "${today()}|${done.joinToString(",")}")
            .apply()
        val lvBefore = Rewards.level(before)
        val lvAfter = Rewards.level(total)
        reward = RewardEvent(++eventId, ok, total - before, combo, if (lvAfter > lvBefore) lvAfter else null, quest, chest, newCard, answer)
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
        val c = counters()
        update(c.copy(games = c.games + 1), 0, true)
    }

    fun best(game: String): Int = p.getInt("best:$game", 0)
    fun setBest(game: String, v: Int) { if (v > best(game)) p.edit().putInt("best:$game", v).apply() }

    var sounds: Boolean
        get() = p.getBoolean("sounds", true)
        set(v) { p.edit().putBoolean("sounds", v).apply(); version++ }

    // --- Aggiornamenti ---
    var autoUpdate: Boolean
        get() = p.getBoolean("autoUpdate", true)
        set(v) { p.edit().putBoolean("autoUpdate", v).apply(); version++ }
    var lastUpdateCheck: Long
        get() = p.getLong("lastUpdateCheck", 0)
        set(v) { p.edit().putLong("lastUpdateCheck", v).apply() }
}
