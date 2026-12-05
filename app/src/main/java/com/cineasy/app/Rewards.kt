package com.cineasy.app

/** Rarità di una carta dell'album: cresce con il livello SRS della voce. */
enum class Rarity(val it: String, val zh: String) {
    LOCKED("Da scoprire", "未知"), COMMON("Carta", "纸"), BRONZE("Bronzo", "铜"),
    SILVER("Argento", "银"), GOLD("Oro", "金"), JADE("Giada", "玉");

    companion object {
        fun of(box: Int?): Rarity = when {
            box == null || box <= 0 -> LOCKED
            box == 1 -> COMMON
            box <= 3 -> BRONZE
            box <= 5 -> SILVER
            box == 6 -> GOLD
            else -> JADE
        }
    }
}

/** Contatori del giorno usati dalle missioni. */
data class DayCounters(
    val right: Int = 0, val maxCombo: Int = 0, val learned: Int = 0,
    val games: Int = 0, val session: Int = 0, val spoken: Int = 0,
) {
    fun get(k: QuestKind) = when (k) {
        QuestKind.RIGHT -> right; QuestKind.COMBO -> maxCombo; QuestKind.LEARN -> learned
        QuestKind.GAMES -> games; QuestKind.SESSION -> session; QuestKind.SPEAK -> spoken
    }

    fun encode() = "$right,$maxCombo,$learned,$games,$session,$spoken"

    companion object {
        fun decode(s: String?): DayCounters {
            val v = s?.split(",")?.mapNotNull { it.toIntOrNull() } ?: return DayCounters()
            if (v.size != 6) return DayCounters()
            return DayCounters(v[0], v[1], v[2], v[3], v[4], v[5])
        }
    }
}

enum class QuestKind { RIGHT, COMBO, LEARN, GAMES, SESSION, SPEAK }

data class Quest(val kind: QuestKind, val goal: Int, val it: String, val zh: String, val emoji: String)

object Rewards {
    const val XP_LEARN = 5
    const val XP_QUEST = 50
    const val XP_CHEST = 100

    /** XP per una risposta giusta: 10 + 2 per ogni risposta di fila oltre la prima, fino a +10. */
    fun gain(combo: Int): Int = if (combo <= 0) 0 else 10 + minOf(combo - 1, 5) * 2

    /** XP totali per arrivare al livello [lv] (livello 1 = 0 XP): 100, 250, 450, 700… */
    fun xpFor(lv: Int): Int = (1 until lv).sumOf { 50 + 50 * it }

    fun level(xp: Int): Int {
        var lv = 1
        while (xpFor(lv + 1) <= xp) lv++
        return lv
    }

    /** Titolo del livello, dalla gerarchia degli esami imperiali. */
    fun title(lv: Int): Pair<String, String> = when {
        lv < 3 -> "Apprendista" to "学徒"
        lv < 6 -> "Studente" to "学生"
        lv < 10 -> "Scriba" to "书生"
        lv < 15 -> "Letterato" to "秀才"
        lv < 22 -> "Erudito" to "举人"
        lv < 30 -> "Accademico" to "进士"
        else -> "Maestro" to "大师"
    }

    private val POOL = listOf(
        Quest(QuestKind.RIGHT, 20, "Dai 20 risposte giuste", "答对二十个", "✅"),
        Quest(QuestKind.RIGHT, 35, "Dai 35 risposte giuste", "答对三十五个", "✅"),
        Quest(QuestKind.COMBO, 5, "Fai una combo da 5", "连对五个", "🔥"),
        Quest(QuestKind.COMBO, 10, "Fai una combo da 10", "连对十个", "🔥"),
        Quest(QuestKind.LEARN, 3, "Scopri 3 carte nuove", "学三个新的", "🎴"),
        Quest(QuestKind.LEARN, 5, "Scopri 5 carte nuove", "学五个新的", "🎴"),
        Quest(QuestKind.GAMES, 2, "Gioca 2 giochi", "玩两个游戏", "🎲"),
        Quest(QuestKind.SPEAK, 5, "Pronuncia bene 5 volte", "说对五次", "🗣️"),
    )

    /** Tre missioni del giorno: sempre la sessione, più due diverse a rotazione. */
    fun questsOf(day: Long): List<Quest> {
        val session = Quest(QuestKind.SESSION, 1, "Completa la sessione", "完成今日练习", "🏮")
        val r = java.util.Random(day * 7919)
        val picks = POOL.shuffled(r).distinctBy { it.kind }.take(2)
        return listOf(session) + picks
    }
}
