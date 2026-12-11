package com.example.campussupply.data

import com.example.campussupply.game.Difficulty
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await

data class GlobalEntry(val name: String, val score: Int, val isMe: Boolean)

/** 主選單上全球排行榜卡片的狀態。 */
sealed interface GlobalBoard {
    /** 沒有設定 Firebase,UI 不顯示全球排行榜。 */
    data object Unavailable : GlobalBoard
    data object Loading : GlobalBoard
    data object Error : GlobalBoard
    data class Ready(val entries: List<GlobalEntry>) : GlobalBoard
}

/**
 * 無盡模式的全球排行榜。ViewModel 只認這個介面,單元測試換成假物件,不需要 Firebase。
 * 呼叫端要自己處理例外(離線、權限不足…)。
 */
interface GlobalScores {
    /** false 時代表沒有雲端服務,UI 不顯示全球排行榜,其他方法也不會被呼叫。 */
    val enabled: Boolean

    /** 若 [score] 高於雲端上這位玩家在該難度的紀錄就更新;否則什麼都不做。 */
    suspend fun submit(score: Int, difficulty: Difficulty)

    /** 該難度的前幾名。 */
    suspend fun top(difficulty: Difficulty): List<GlobalEntry>
}

/** 沒有 Firebase 時使用:全球排行榜整個停用。 */
object NoGlobalScores : GlobalScores {
    override val enabled = false
    override suspend fun submit(score: Int, difficulty: Difficulty) = Unit
    override suspend fun top(difficulty: Difficulty): List<GlobalEntry> = emptyList()
}

fun createGlobalScores(cloud: CloudServices): GlobalScores =
    if (cloud.enabled) FirestoreLeaderboard(cloud) else NoGlobalScores

/**
 * Firestore 上的全球排行榜。每個難度一個 collection(`leaderboard_easy` …),
 * 文件 ID 就是玩家的匿名 uid,所以每位玩家每個難度只有一筆最高分。
 * 這樣查詢只需要單一欄位排序,不必建立複合索引。規則見專案根目錄的 firestore.rules。
 */
class FirestoreLeaderboard(private val cloud: CloudServices) : GlobalScores {
    private val db get() = FirebaseFirestore.getInstance()

    override val enabled: Boolean get() = cloud.enabled

    override suspend fun submit(score: Int, difficulty: Difficulty) {
        if (score <= 0) return
        val uid = cloud.userId() ?: return
        val ref = db.collection(collectionFor(difficulty)).document(uid)
        db.runTransaction { tx ->
            val best = tx.get(ref).getLong(FIELD_SCORE) ?: 0L
            if (score > best) {
                tx.set(
                    ref,
                    mapOf(
                        FIELD_SCORE to score,
                        FIELD_NAME to displayName(uid),
                        FIELD_UPDATED to FieldValue.serverTimestamp(),
                    ),
                )
            }
            null
        }.await()
    }

    override suspend fun top(difficulty: Difficulty): List<GlobalEntry> {
        // 先確保登入,才認得出哪一筆是自己的。
        val me = cloud.userId()
        return db.collection(collectionFor(difficulty))
            .orderBy(FIELD_SCORE, Query.Direction.DESCENDING)
            .limit(LIMIT)
            .get()
            .await()
            .documents
            .mapNotNull { doc ->
                val score = doc.getLong(FIELD_SCORE)?.toInt() ?: return@mapNotNull null
                GlobalEntry(
                    name = doc.getString(FIELD_NAME) ?: DEFAULT_NAME,
                    score = score,
                    isMe = doc.id == me,
                )
            }
    }

    companion object {
        const val LIMIT = 10L
        private const val FIELD_SCORE = "score"
        private const val FIELD_NAME = "name"
        private const val FIELD_UPDATED = "updatedAt"
        private const val DEFAULT_NAME = "Player"

        /** 必須和 firestore.rules 允許的 collection 名稱一致。 */
        internal fun collectionFor(difficulty: Difficulty) = when (difficulty) {
            Difficulty.EASY -> "leaderboard_easy"
            Difficulty.NORMAL -> "leaderboard_normal"
            Difficulty.HARD -> "leaderboard_hard"
        }

        /** 還沒有暱稱功能,用 uid 前四碼組一個固定的匿名名稱,例如 "Player 3FA9"。 */
        internal fun displayName(uid: String) = "$DEFAULT_NAME ${uid.take(4).uppercase()}"
    }
}
