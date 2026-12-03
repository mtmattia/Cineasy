package com.cineasy.app

/** Confronto tra ciò che ha capito il riconoscimento vocale e la frase attesa. */
object Match {
    // Omofoni che il riconoscimento non può distinguere dal suono.
    private val same = mapOf('她' to '他', '它' to '他', '嘛' to '吗', '麻' to '吗')

    fun normalize(s: String): String = s
        .filter { Character.UnicodeScript.of(it.code) == Character.UnicodeScript.HAN }
        .map { same[it] ?: it }
        .joinToString("")

    enum class Result { OK, QUASI, NO }

    fun check(heard: List<String>, target: String): Result {
        val t = normalize(target)
        if (t.isEmpty()) return Result.NO
        var best = 0.0
        for (h in heard) {
            val n = normalize(h)
            if (n == t) return Result.OK
            best = maxOf(best, lcs(n, t).toDouble() / t.length)
        }
        return if (best >= 0.6) Result.QUASI else Result.NO
    }

    private fun lcs(a: String, b: String): Int {
        val dp = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 1..a.length) for (j in 1..b.length)
            dp[i][j] = if (a[i - 1] == b[j - 1]) dp[i - 1][j - 1] + 1 else maxOf(dp[i - 1][j], dp[i][j - 1])
        return dp[a.length][b.length]
    }
}
