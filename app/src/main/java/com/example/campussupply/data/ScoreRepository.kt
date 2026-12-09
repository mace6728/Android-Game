package com.example.campussupply.data

import android.content.Context
import com.example.campussupply.game.Difficulty

/** 用 SharedPreferences 存本機前 5 名高分。每個難度各有一份排行榜。 */
class ScoreRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun topScores(difficulty: Difficulty): List<Int> =
        prefs.getString(keyFor(difficulty), "")
            .orEmpty()
            .split(',')
            .mapNotNull { it.toIntOrNull() }
            .sortedDescending()
            .take(MAX_ENTRIES)

    /** 記錄一局的分數。回傳這局是否打破該難度的最高紀錄(分數 > 0 且高於先前最佳)。 */
    fun submit(score: Int, difficulty: Difficulty): Boolean {
        if (score <= 0) return false
        val previousBest = topScores(difficulty).firstOrNull() ?: 0
        val updated = (topScores(difficulty) + score).sortedDescending().take(MAX_ENTRIES)
        prefs.edit().putString(keyFor(difficulty), updated.joinToString(",")).apply()
        return score > previousBest
    }

    /** 清空所有難度的排行榜。 */
    fun clearAll() {
        prefs.edit().apply { Difficulty.entries.forEach { remove(keyFor(it)) } }.apply()
    }

    companion object {
        const val MAX_ENTRIES = 5
        internal const val PREFS_NAME = "campus_supply"

        // 普通難度沿用舊版的 key,升級後原本的紀錄不會消失。
        private fun keyFor(difficulty: Difficulty) = when (difficulty) {
            Difficulty.NORMAL -> "top_scores"
            Difficulty.EASY -> "top_scores_easy"
            Difficulty.HARD -> "top_scores_hard"
        }
    }
}
