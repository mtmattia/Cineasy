package com.cineasy.app

import android.content.Context
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable data class Frame(val emoji: String, val testo: String)

@Serializable data class Example(val hanzi: String, val pinyin: String, val significato: String)

@Serializable data class Hanzi(
    val hanzi: String, val pinyin: String, val significato: String,
    val componenti: List<String> = emptyList(), val logica: String = "", val icona: String = "",
    val esempio: Example? = null,
)

@Serializable data class Word(
    val hanzi: String, val pinyin: String, val significato: String,
    @SerialName("alla_lettera") val allaLettera: String = "", val nota: String = "",
    val scena: List<Frame> = emptyList(),
)

@Serializable data class Phrase(
    val hanzi: String, val pinyin: String, val traduzione: String,
    @SerialName("alla_lettera") val allaLettera: String = "", val nota: String = "",
    val scena: List<Frame> = emptyList(),
)

@Serializable data class Lesson(
    val n: Int, val titolo: String,
    val caratteri: List<Hanzi> = emptyList(),
    val parole: List<Word> = emptyList(),
    val frasi: List<Phrase> = emptyList(),
)

@Serializable data class Course(val titolo: String, val lezioni: List<Lesson>)

/** Voce unica per quiz e schede: carattere, parola o frase. */
data class Entry(
    val hanzi: String, val pinyin: String, val meaning: String,
    val emoji: String, val scene: List<Frame>, val lesson: Int,
    val logic: String = "", val example: Example? = null,
)

fun Lesson.entries(): List<Entry> =
    caratteri.map { Entry(it.hanzi, it.pinyin, it.significato, it.icona, emptyList(), n, it.logica, it.esempio) } +
        parole.map { Entry(it.hanzi, it.pinyin, it.significato, it.scena.lastOrNull()?.emoji ?: "", it.scena, n) } +
        frasi.map { Entry(it.hanzi, it.pinyin, it.traduzione, it.scena.lastOrNull()?.emoji ?: "", it.scena, n) }

/** Parole e frasi: le voci con una scena, adatte al parlato. */
fun Lesson.sceneEntries(): List<Entry> = entries().filter { it.scene.isNotEmpty() }

/** Tutte le voci in ordine di corso: è l'ordine in cui arrivano le novità. */
fun Course.allEntries(): List<Entry> = lezioni.flatMap { it.entries() }.distinctBy { it.hanzi }

/** Voci su cui allenarsi: quelle già imparate, o le prime lezioni se sono ancora poche. */
fun Course.practicePool(learned: Set<String>): List<Entry> {
    val all = allEntries()
    val known = all.filter { it.hanzi in learned }
    if (known.size >= 8) return known
    val upTo = maxOf(2, known.maxOfOrNull { it.lesson } ?: 0)
    return all.filter { it.lesson <= upTo }
}

/** Lezione più avanzata toccata finora (almeno 2). */
fun Course.reachedLesson(learned: Set<String>): Int =
    maxOf(2, allEntries().filter { it.hanzi in learned }.maxOfOrNull { it.lesson } ?: 0)

object CourseRepo {
    private val json = Json { ignoreUnknownKeys = true }
    @Volatile private var cache: Course? = null

    fun load(ctx: Context): Course = cache ?: ctx.assets.open("corso.json").bufferedReader().use {
        json.decodeFromString(Course.serializer(), it.readText())
    }.also { cache = it }
}
