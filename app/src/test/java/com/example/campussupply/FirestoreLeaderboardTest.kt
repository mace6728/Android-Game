package com.example.campussupply

import com.example.campussupply.data.FirestoreLeaderboard
import com.example.campussupply.game.Difficulty
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FirestoreLeaderboardTest {

    /** 這些名稱必須和 firestore.rules 允許的 collection 一致,改名會讓寫入被拒絕。 */
    @Test
    fun collectionNames_matchFirestoreRules() {
        val rules = java.io.File("../firestore.rules").let { if (it.exists()) it else java.io.File("firestore.rules") }.readText()
        Difficulty.entries.forEach { d ->
            val name = FirestoreLeaderboard.collectionFor(d)
            assertTrue("firestore.rules 應該允許 $name", rules.contains("'$name'"))
        }
        assertEquals("leaderboard_normal", FirestoreLeaderboard.collectionFor(Difficulty.NORMAL))
    }

    @Test
    fun displayName_usesUppercaseUidPrefix_andFitsRuleLimit() {
        val name = FirestoreLeaderboard.displayName("3fa9xYz0123456789")
        assertEquals("Player 3FA9", name)
        // firestore.rules 限制 name.size() <= 24
        assertTrue(name.length <= 24)
    }
}
