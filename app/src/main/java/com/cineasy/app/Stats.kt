package com.cineasy.app

/** Abilità misurate: scritto (leggere i caratteri), ascolto e parlato (insieme = orale). */
enum class Skill { SCRITTO, ASCOLTO, PARLATO }

/** Risposte per giorno: per ogni abilità [giuste, totali]. */
class DayStat(val right: IntArray = IntArray(3), val total: IntArray = IntArray(3)) {
    val answers get() = total.sum()
}

object Stats {
    fun encode(m: Map<Long, DayStat>): String = m.entries.sortedBy { it.key }.joinToString(";") { (d, s) ->
        "$d:" + (0 until 3).joinToString(",") { "${s.right[it]}/${s.total[it]}" }
    }

    fun decode(s: String?): MutableMap<Long, DayStat> {
        val out = mutableMapOf<Long, DayStat>()
        if (s.isNullOrBlank()) return out
        for (part in s.split(";")) runCatching {
            val (d, rest) = part.split(":")
            val st = DayStat()
            rest.split(",").forEachIndexed { i, rt ->
                val (r, t) = rt.split("/")
                st.right[i] = r.toInt(); st.total[i] = t.toInt()
            }
            out[d.toLong()] = st
        }
        return out
    }

    fun add(m: MutableMap<Long, DayStat>, day: Long, skill: Skill, ok: Boolean) {
        val s = m.getOrPut(day) { DayStat() }
        s.total[skill.ordinal]++
        if (ok) s.right[skill.ordinal]++
    }

    /** Precisione (0..1) sulle abilità date negli ultimi [days] giorni; null se nessuna risposta. */
    fun accuracy(m: Map<Long, DayStat>, skills: Set<Skill>, today: Long, days: Int = 30): Float? {
        var r = 0; var t = 0
        for ((d, s) in m) if (d > today - days) for (k in skills) { r += s.right[k.ordinal]; t += s.total[k.ordinal] }
        return if (t == 0) null else r.toFloat() / t
    }

    /** Risposte date in ciascuno degli ultimi [n] giorni, dal più vecchio a oggi. */
    fun lastDays(m: Map<Long, DayStat>, today: Long, n: Int = 14): List<Int> =
        (n - 1 downTo 0).map { m[today - it]?.answers ?: 0 }

    /** Livello dal ripasso medio di tutte le voci del corso (0 = non ancora vista). */
    fun level(boxes: Collection<Int>, totalItems: Int): Pair<String, String> {
        val avg = if (totalItems == 0) 0.0 else boxes.sum().toDouble() / totalItems
        return when {
            avg < 0.3 -> "Apprendista" to "学徒"
            avg < 1.0 -> "Studente" to "学生"
            avg < 2.0 -> "Scriba" to "书生"
            avg < 3.5 -> "Letterato" to "秀才"
            avg < 5.0 -> "Erudito" to "举人"
            else -> "Maestro" to "大师"
        }
    }
}
