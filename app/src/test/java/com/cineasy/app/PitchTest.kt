package com.cineasy.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class PitchTest {
    /** Voce sintetica: armoniche su una curva di altezza che segue [f] (0..1 -> Hz). */
    private fun voice(f: (Double) -> Double, ms: Int = 600, sr: Int = 16000): ShortArray {
        val n = sr * ms / 1000
        var phase = 0.0
        val pad = sr / 10
        return ShortArray(n + 2 * pad) { i ->
            if (i < pad || i >= n + pad) return@ShortArray 0
            val t = (i - pad).toDouble() / n
            phase += 2 * PI * f(t) / sr
            val s = sin(phase) + 0.6 * sin(2 * phase) + 0.3 * sin(3 * phase)
            (s * 6000).toInt().toShort()
        }
    }

    private fun tone(f: (Double) -> Double) = Pitch.classify(Pitch.shape(Pitch.contour(voice(f))))

    @Test fun altezzaGiusta() {
        val c = Pitch.contour(voice({ 200.0 })).filter { !it.isNaN() }
        assertTrue(c.isNotEmpty())
        assertEquals(200f, c.sorted()[c.size / 2], 3f)
    }
    @Test fun primo() = assertEquals(1, tone { 220.0 })
    @Test fun secondo() = assertEquals(2, tone { 150 + 100 * it })
    @Test fun terzo() = assertEquals(3, tone { if (it < 0.5) 190 - 100 * it else 140 + 140 * (it - 0.5) })
    @Test fun quarto() = assertEquals(4, tone { 280 - 150 * it })
    @Test fun silenzio() = assertEquals(Pitch.NONE, Pitch.classify(Pitch.shape(Pitch.contour(ShortArray(16000)))))
}
