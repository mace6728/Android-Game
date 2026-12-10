package com.example.campussupply.data

import com.example.campussupply.FakeSharedPreferences
import com.example.campussupply.game.Difficulty
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScoreRepositoryTest {

    private val prefs = FakeSharedPreferences()
    private val repo = ScoreRepository(prefs)

    @Test
    fun `empty board has no scores`() {
        Difficulty.entries.forEach { assertEquals(emptyList<Int>(), repo.topScores(it)) }
    }

    @Test
    fun `first positive score is a record and is stored`() {
        assertTrue(repo.submit(50, Difficulty.NORMAL))
        assertEquals(listOf(50), repo.topScores(Difficulty.NORMAL))
    }

    @Test
    fun `zero and negative scores are ignored`() {
        assertFalse(repo.submit(0, Difficulty.NORMAL))
        assertFalse(repo.submit(-5, Difficulty.NORMAL))
        assertEquals(emptyList<Int>(), repo.topScores(Difficulty.NORMAL))
    }

    @Test
    fun `scores are listed from highest to lowest`() {
        listOf(20, 90, 50).forEach { repo.submit(it, Difficulty.NORMAL) }
        assertEquals(listOf(90, 50, 20), repo.topScores(Difficulty.NORMAL))
    }

    @Test
    fun `only the best five are kept`() {
        (1..8).forEach { repo.submit(it * 10, Difficulty.NORMAL) }
        assertEquals(listOf(80, 70, 60, 50, 40), repo.topScores(Difficulty.NORMAL))
    }

    @Test
    fun `a lower score is kept but is not a record`() {
        repo.submit(100, Difficulty.NORMAL)
        assertFalse(repo.submit(60, Difficulty.NORMAL))
        assertEquals(listOf(100, 60), repo.topScores(Difficulty.NORMAL))
    }

    @Test
    fun `matching the best score is not a new record`() {
        repo.submit(100, Difficulty.NORMAL)
        assertFalse(repo.submit(100, Difficulty.NORMAL))
        assertTrue(repo.submit(101, Difficulty.NORMAL))
    }

    @Test
    fun `each difficulty has its own board`() {
        repo.submit(300, Difficulty.HARD)
        repo.submit(40, Difficulty.EASY)
        assertEquals(listOf(300), repo.topScores(Difficulty.HARD))
        assertEquals(listOf(40), repo.topScores(Difficulty.EASY))
        assertEquals(emptyList<Int>(), repo.topScores(Difficulty.NORMAL))
        // 簡單模式的分數不會被拿去和困難模式比較。
        assertTrue(repo.submit(10, Difficulty.NORMAL))
    }

    @Test
    fun `clearAll empties every difficulty`() {
        Difficulty.entries.forEach { repo.submit(10, it) }
        repo.clearAll()
        Difficulty.entries.forEach { assertEquals(emptyList<Int>(), repo.topScores(it)) }
    }

    @Test
    fun `corrupted entries are skipped instead of crashing`() {
        prefs.putRaw("top_scores", "abc,10,,x,20, 30")
        assertEquals(listOf(20, 10), repo.topScores(Difficulty.NORMAL))
    }

    @Test
    fun `scores saved by the old single-board version still show up as normal`() {
        prefs.putRaw("top_scores", "30,10")
        assertEquals(listOf(30, 10), repo.topScores(Difficulty.NORMAL))
        assertEquals(emptyList<Int>(), repo.topScores(Difficulty.EASY))
    }
}
