package com.example.campussupply.data

import android.content.SharedPreferences
import com.example.campussupply.game.Difficulty

/** 用 SharedPreferences 存本機前 5 名高分。每個難度各有一份排行榜。 */
class ScoreRepository(private val prefs: SharedPreferences) : ScoreStore {

    override fun topScores(difficulty: Difficulty): List<Int> =
        prefs.getString(keyFor(difficulty), "")
            .orEmpty()
            .split(',')
            .mapNotNull { it.toIntOrNull() }
            .sortedDescending()
            .take(MAX_ENTRIES)

    /** 記錄一局的分數。回傳這局是否打破該難度的最高紀錄(分數 > 0 且高於先前最佳)。 */
    override fun submit(score: Int, difficulty: Difficulty): Boolean {
        if (score <= 0) return false
        val previous = topScores(difficulty)
        val updated = (previous + score).sortedDescending().take(MAX_ENTRIES)
        prefs.edit().putString(keyFor(difficulty), updated.joinToString(",")).apply()
        return score > (previous.firstOrNull() ?: 0)
    }

    override fun clearAll() {
        prefs.edit().apply { Difficulty.entries.forEach { remove(keyFor(it)) } }.apply()
    }

    companion object {
        const val MAX_ENTRIES = 5

        // 普通難度沿用舊版的 key,升級後原本的紀錄不會消失。
        private fun keyFor(difficulty: Difficulty) = when (difficulty) {
            Difficulty.NORMAL -> "top_scores"
            Difficulty.EASY -> "top_scores_easy"
            Difficulty.HARD -> "top_scores_hard"
        }
    }
}
