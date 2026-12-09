package com.example.campussupply

import com.example.campussupply.game.Category
import com.example.campussupply.game.Difficulty
import com.example.campussupply.game.GameEngine
import com.example.campussupply.game.GameEvent
import com.example.campussupply.game.Phase
import com.example.campussupply.game.Skill
import com.example.campussupply.game.SortResult
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

    private fun engine() = GameEngine(Random(42))

    /** 推進時間直到輸送帶上出現至少一件物品。 */
    private fun GameEngine.waitForItem() {
        var guard = 0
        while (snapshot().items.isEmpty() && guard++ < 1000) update(0.05f)
        assertTrue("應該會生成物品", snapshot().items.isNotEmpty())
    }

    /** 找出能正確分類最前面那件物品的箱子編號。 */
    private fun GameEngine.correctSlot(): Int {
        val s = snapshot()
        val front = s.items.maxBy { it.y }
        return s.bins.indexOf(front.type.category)
    }

    private fun GameEngine.wrongSlot(): Int {
        val s = snapshot()
        val front = s.items.maxBy { it.y }
        return s.bins.indices.first { s.bins[it] != front.type.category }
    }

    @Test
    fun `starts with two bins and full lives`() {
        val s = engine().snapshot()
        assertEquals(listOf(Category.LIBRARY, Category.CAFETERIA), s.bins)
        assertEquals(GameEngine.START_LIVES, s.lives)
        assertEquals(1, s.level)
        assertEquals(Phase.Playing, s.phase)
    }

    @Test
    fun `correct sort scores points and removes the item`() {
        val e = engine()
        e.waitForItem()
        val events = e.sort(e.correctSlot())
        val s = e.snapshot()
        assertTrue(GameEvent.Correct in events)
        assertEquals(GameEngine.BASE_POINTS, s.score)
        assertEquals(1, s.combo)
        assertEquals(1, s.sorted)
        assertTrue(s.items.isEmpty())
        assertEquals(SortResult.Correct, s.lastResult)
    }

    @Test
    fun `wrong sort costs a life and resets combo`() {
        val e = engine()
        e.waitForItem()
        e.sort(e.correctSlot())
        e.waitForItem()
        val events = e.sort(e.wrongSlot())
        val s = e.snapshot()
        assertTrue(GameEvent.Wrong in events)
        assertEquals(GameEngine.START_LIVES - 1, s.lives)
        assertEquals(0, s.combo)
        assertEquals(1, s.wrong)
    }

    @Test
    fun `each sort records an effect with a growing sequence number`() {
        val e = engine()
        assertEquals(null, e.snapshot().lastSort)

        e.waitForItem()
        val frontBefore = e.snapshot().items.maxBy { it.y }
        val right = e.correctSlot()
        e.sort(right)
        val first = e.snapshot().lastSort!!
        assertEquals(frontBefore.id, first.item.id)
        assertEquals(right, first.slot)
        assertEquals(right, first.correctSlot)
        assertTrue(first.correct)
        assertEquals(GameEngine.BASE_POINTS, first.points)

        e.waitForItem()
        val right2 = e.correctSlot()
        e.sort(e.wrongSlot())
        val second = e.snapshot().lastSort!!
        assertEquals(first.seq + 1, second.seq)
        assertEquals(false, second.correct)
        assertEquals(right2, second.correctSlot)
        assertNotEquals(second.slot, second.correctSlot)
        assertEquals(0, second.points)
    }

    @Test
    fun `sort effect sequence keeps counting after a reset`() {
        val e = engine()
        e.waitForItem()
        e.sort(e.correctSlot())
        val before = e.snapshot().lastSort!!.seq
        e.reset()
        assertEquals(null, e.snapshot().lastSort)
        e.waitForItem()
        e.sort(e.correctSlot())
        assertTrue(e.snapshot().lastSort!!.seq > before)
    }

    @Test
    fun `item reaching the line is missed`() {
        val e = engine()
        var missed = false
        repeat(2000) {
            if (!missed && GameEvent.Missed in e.update(0.05f)) missed = true
        }
        assertTrue(missed)
        assertTrue(e.snapshot().missed >= 1)
    }

    @Test
    fun `game ends when lives run out`() {
        val e = engine()
        var over = false
        var guard = 0
        while (!over && guard++ < 10_000) over = GameEvent.GameOver in e.update(0.05f)
        assertTrue(over)
        assertEquals(Phase.GameOver, e.snapshot().phase)
        assertEquals(0, e.snapshot().lives)
    }

    @Test
    fun `multiplier grows with combo and is capped`() {
        assertEquals(1, GameEngine.multiplierFor(0))
        assertEquals(1, GameEngine.multiplierFor(4))
        assertEquals(2, GameEngine.multiplierFor(5))
        assertEquals(GameEngine.MAX_MULTIPLIER, GameEngine.multiplierFor(500))
    }

    @Test
    fun `level up unlocks a new bin`() {
        val e = engine()
        var guard = 0
        while (e.snapshot().level < 2 && guard++ < 10_000) {
            if (e.snapshot().items.isNotEmpty()) e.sort(e.correctSlot()) else e.update(0.05f)
        }
        val s = e.snapshot()
        assertEquals(2, s.level)
        assertEquals(3, s.bins.size)
        assertEquals(s.bins.size, s.bins.toSet().size)
    }

    @Test
    fun `earning and using the freeze skill stops the belt`() {
        val e = engine()
        var guard = 0
        while (e.snapshot().freezeCharges == 0 && guard++ < 10_000) {
            if (e.snapshot().items.isNotEmpty()) e.sort(e.correctSlot()) else e.update(0.05f)
        }
        assertEquals(1, e.snapshot().freezeCharges)

        assertTrue(GameEvent.SkillUsed in e.useSkill(Skill.FREEZE))
        assertTrue(e.snapshot().isFrozen)
        e.waitForItemOrSkip()
        val before = e.snapshot().items.map { it.y }
        e.update(0.1f)
        assertEquals(before, e.snapshot().items.map { it.y })
    }

    /** 凍結期間不會生成物品,所以只推進一點時間,不等待。 */
    private fun GameEngine.waitForItemOrSkip() = update(0.01f)

    @Test
    fun `clear skill removes every item for points`() {
        val e = engine()
        // 賺到兩種技能:第一個是凍結,第二個是清場。
        var guard = 0
        while (e.snapshot().clearCharges == 0 && guard++ < 10_000) {
            if (e.snapshot().items.isNotEmpty()) e.sort(e.correctSlot()) else e.update(0.05f)
        }
        assertEquals(1, e.snapshot().clearCharges)
        // 讓輸送帶上累積至少兩件物品(第一件掉到底線前就會湊齊,不會漏接)
        guard = 0
        while (e.snapshot().items.size < 2 && guard++ < 1000) e.update(0.05f)
        val count = e.snapshot().items.size
        assertTrue(count >= 2)
        val scoreBefore = e.snapshot().score
        e.useSkill(Skill.CLEAR)
        val s = e.snapshot()
        assertTrue(s.items.isEmpty())
        assertEquals(0, s.clearCharges)
        assertEquals(scoreBefore + GameEngine.CLEAR_POINTS_PER_ITEM * count, s.score)
    }

    @Test
    fun `skill without charges does nothing`() {
        val e = engine()
        assertTrue(e.useSkill(Skill.FREEZE).isEmpty())
        assertTrue(e.useSkill(Skill.CLEAR).isEmpty())
    }

    @Test
    fun `bins never change order while playing, they are only added`() {
        val e = engine()
        var seen = e.snapshot().bins
        var guard = 0
        while (guard++ < 20_000 && e.snapshot().phase == Phase.Playing) {
            e.update(0.05f)
            if (e.snapshot().items.isNotEmpty()) e.sort(e.correctSlot())
            val now = e.snapshot().bins
            assertEquals(seen, now.take(seen.size))
            seen = now
        }
        assertEquals(Category.entries.size, seen.size)
    }

    @Test
    fun `harder difficulty moves the belt faster`() {
        fun frontYAfterHalfSecond(difficulty: Difficulty): Float {
            val e = engine()
            e.difficulty = difficulty
            e.waitForItem()
            e.update(0.5f)
            return e.snapshot().items.maxOf { it.y }
        }
        val easy = frontYAfterHalfSecond(Difficulty.EASY)
        val normal = frontYAfterHalfSecond(Difficulty.NORMAL)
        val hard = frontYAfterHalfSecond(Difficulty.HARD)
        assertTrue(easy < normal)
        assertTrue(normal < hard)
    }

    @Test
    fun `paused game does not advance`() {
        val e = engine()
        e.pause()
        assertTrue(e.update(5f).isEmpty())
        assertTrue(e.snapshot().items.isEmpty())
        e.resume()
        e.update(1f)
        assertEquals(Phase.Playing, e.snapshot().phase)
    }

    @Test
    fun `reset restores a fresh game`() {
        val e = engine()
        e.waitForItem()
        e.sort(e.correctSlot())
        e.reset()
        val s = e.snapshot()
        assertEquals(0, s.score)
        assertEquals(GameEngine.START_LIVES, s.lives)
        assertTrue(s.items.isEmpty())
    }
}
