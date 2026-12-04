package com.cineasy.app

import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.sqrt

/**
 * Analisi del tono dalla voce: altezza (F0) frame per frame, poi forma della curva.
 * È un'approssimazione: va bene per sillabe singole dette con calma.
 */
object Pitch {
    const val NONE = 0

    /** F0 in Hz per frame da 10 ms; NaN se il frame è silenzio o rumore. */
    fun contour(x: ShortArray, sr: Int = 16000): FloatArray {
        val win = sr / 25           // 40 ms
        val hop = sr / 100          // 10 ms
        val minLag = sr / 450
        val maxLag = sr / 70
        if (x.size < win + maxLag) return FloatArray(0)
        val n = (x.size - win - maxLag) / hop
        val rms = FloatArray(n) { f ->
            var s = 0.0
            for (i in 0 until win) { val v = x[f * hop + i].toDouble(); s += v * v }
            sqrt(s / win).toFloat()
        }
        val gate = maxOf(300f, (rms.maxOrNull() ?: 0f) * 0.15f)
        return FloatArray(n) { f ->
            if (rms[f] < gate) return@FloatArray Float.NaN
            val o = f * hop
            // Funzione di differenza normalizzata (YIN semplificato)
            val d = DoubleArray(maxLag + 2)
            for (lag in 1..maxLag + 1) {
                var s = 0.0
                for (i in 0 until win) { val v = (x[o + i] - x[o + i + lag]).toDouble(); s += v * v }
                d[lag] = s
            }
            val cmnd = DoubleArray(maxLag + 2) { 1.0 }
            var run = 0.0
            for (lag in 1..maxLag + 1) { run += d[lag]; cmnd[lag] = if (run == 0.0) 1.0 else d[lag] * lag / run }
            var best = -1
            for (lag in minLag..maxLag) {
                if (cmnd[lag] < 0.2) {
                    var l = lag
                    while (l + 1 <= maxLag && cmnd[l + 1] < cmnd[l]) l++
                    best = l; break
                }
            }
            if (best < 0) {
                var m = minLag
                for (lag in minLag..maxLag) if (cmnd[lag] < cmnd[m]) m = lag
                if (cmnd[m] > 0.35) return@FloatArray Float.NaN
                best = m
            }
            val a = cmnd[best - 1]; val b = cmnd[best]; val c = cmnd[best + 1]
            val den = a - 2 * b + c
            val shift = if (abs(den) > 1e-9) 0.5 * (a - c) / den else 0.0
            (sr / (best + shift)).toFloat()
        }
    }

    /** Tratto sonoro più lungo, in semitoni rispetto alla sua mediana, ricampionato in [points] punti. */
    fun shape(hz: FloatArray, points: Int = 5): FloatArray? {
        var bestStart = -1; var bestLen = 0; var start = -1; var gap = 0
        for (i in hz.indices) {
            if (!hz[i].isNaN()) {
                if (start < 0) start = i
                gap = 0
                val len = i - start + 1
                if (len > bestLen) { bestLen = len; bestStart = start }
            } else if (start >= 0 && ++gap > 3) { start = -1; gap = 0 }
        }
        if (bestLen < 12) return null   // meno di 120 ms: troppo corto
        val seg = (bestStart until bestStart + bestLen).map { hz[it] }.filter { !it.isNaN() }
        // filtro mediano a 5 e correzione salti d'ottava
        val med = seg.indices.map { i -> seg.subList(maxOf(0, i - 2), minOf(seg.size, i + 3)).sorted().let { it[it.size / 2] } }
        val ref = med.sorted()[med.size / 2]
        val st = med.map { v ->
            var s = 12 * ln(v / ref) / ln(2f)
            while (s > 7) s -= 12f
            while (s < -7) s += 12f
            s
        }
        val trim = st.size / 10    // via attacco e coda
        val core = st.subList(trim, st.size - trim)
        return FloatArray(points) { p ->
            val a = p * core.size / points
            val b = maxOf(a + 1, (p + 1) * core.size / points)
            core.subList(a, b).average().toFloat()
        }
    }

    /** 1 piatto, 2 sale, 3 scende e risale (o resta basso e scende poco), 4 scende secco; 0 non capito. */
    fun classify(p: FloatArray?): Int {
        if (p == null || p.size < 3) return NONE
        val start = p.first(); val end = p.last()
        val min = p.minOrNull()!!; val max = p.maxOrNull()!!
        val minIdx = p.indexOfFirst { it == min }
        if (max - min < 1.5f) return 1
        if (minIdx in 1 until p.size - 1 && start - min >= 1.2f && end - min >= 1.2f) return 3
        val slope = end - start
        return when {
            slope >= 1.5f -> 2
            slope <= -3.5f -> 4
            slope < -1.0f -> 3     // discesa lieve e bassa: il "mezzo terzo tono"
            else -> 1
        }
    }
}
