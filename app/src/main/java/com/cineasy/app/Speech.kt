package com.cineasy.app

import android.content.Context
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/** Voce cinese del telefono (TTS). */
class ChineseVoice(ctx: Context) : TextToSpeech.OnInitListener {
    enum class State { LOADING, READY, MISSING }

    var state by mutableStateOf(State.LOADING)
        private set
    private val tts = TextToSpeech(ctx.applicationContext, this)

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) { state = State.MISSING; return }
        val r = tts.setLanguage(Locale.SIMPLIFIED_CHINESE)
        state = if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) State.MISSING else State.READY
        tts.setSpeechRate(0.8f)
    }

    fun speak(text: String, slow: Boolean = false) {
        if (state != State.READY) return
        tts.setSpeechRate(if (slow) 0.5f else 0.8f)
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, text)
    }

    fun shutdown() { tts.stop(); tts.shutdown() }
}
