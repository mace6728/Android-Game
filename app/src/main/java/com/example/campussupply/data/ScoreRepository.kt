package com.example.campussupply.data

import android.content.Context

/** 用 SharedPreferences 存本機前 5 名高分與音效開關。 */
class ScoreRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("campus_supply", Context.MODE_PRIVATE)

    fun topScores(): List<Int> =
        prefs.getString(KEY_SCORES, "")
            .orEmpty()
            .split(',')
            .mapNotNull { it.toIntOrNull() }
            .sortedDescending()
            .take(MAX_ENTRIES)

    val bestScore: Int get() = topScores().firstOrNull() ?: 0

    /** 記錄一局的分數。回傳這局是否打破最高紀錄(分數 > 0 且高於先前最佳)。 */
    fun submit(score: Int): Boolean {
        if (score <= 0) return false
        val previousBest = bestScore
        val updated = (topScores() + score).sortedDescending().take(MAX_ENTRIES)
        prefs.edit().putString(KEY_SCORES, updated.joinToString(",")).apply()
        return score > previousBest
    }

    var soundEnabled: Boolean
        get() = prefs.getBoolean(KEY_SOUND, true)
        set(value) {
            prefs.edit().putBoolean(KEY_SOUND, value).apply()
        }

    companion object {
        const val MAX_ENTRIES = 5
        private const val KEY_SCORES = "top_scores"
        private const val KEY_SOUND = "sound_enabled"
    }
}
