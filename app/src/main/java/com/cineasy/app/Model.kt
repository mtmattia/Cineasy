package com.cineasy.app

import android.content.Context
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable data class Frame(val emoji: String, val testo: String)

@Serializable data class Hanzi(
    val hanzi: String, val pinyin: String, val significato: String,
    val componenti: List<String> = emptyList(), val logica: String = "", val icona: String = "",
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
)

fun Lesson.entries(): List<Entry> =
    caratteri.map { Entry(it.hanzi, it.pinyin, it.significato, it.icona, emptyList(), n) } +
        parole.map { Entry(it.hanzi, it.pinyin, it.significato, it.scena.lastOrNull()?.emoji ?: "", it.scena, n) } +
        frasi.map { Entry(it.hanzi, it.pinyin, it.traduzione, it.scena.lastOrNull()?.emoji ?: "", it.scena, n) }

/** Parole e frasi: le voci con una scena, adatte al parlato. */
fun Lesson.sceneEntries(): List<Entry> = entries().filter { it.scene.isNotEmpty() }

object CourseRepo {
    private val json = Json { ignoreUnknownKeys = true }
    @Volatile private var cache: Course? = null

    fun load(ctx: Context): Course = cache ?: ctx.assets.open("corso.json").bufferedReader().use {
        json.decodeFromString(Course.serializer(), it.readText())
    }.also { cache = it }
}
