package com.example.campussupply

import com.example.campussupply.game.Category
import com.example.campussupply.game.Difficulty
import com.example.campussupply.game.GameEngine
import com.example.campussupply.game.GameEvent
import com.example.campussupply.game.ItemType
import com.example.campussupply.game.LevelTheme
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

    /** 玩一步:最前面是一般物品就分對,是炸彈就不理它(讓它掉過去),輸送帶空了就推進時間。 */
    private fun GameEngine.playStep() {
        val s = snapshot()
        val front = s.items.maxByOrNull { it.y }
        if (front != null && !front.isBomb) sort(correctSlot()) else update(0.05f)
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
            e.playStep()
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
            e.playStep()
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
            e.playStep()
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
            e.playStep()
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

    // ---- 特殊物品 ----

    @Test
    fun `tapping a bomb costs a life and has no correct bin`() {
        val e = engine()
        e.spawnForTest(ItemType.BOMB)
        val events = e.sort(0)
        val s = e.snapshot()
        assertTrue(GameEvent.Wrong in events)
        assertEquals(GameEngine.START_LIVES - 1, s.lives)
        assertEquals(0, s.combo)
        assertEquals(-1, s.lastSort!!.correctSlot)
        assertEquals(false, s.lastSort.correct)
        assertEquals(0, s.lastSort.points)
        assertTrue(s.items.isEmpty())
    }

    @Test
    fun `every destination has eight items`() {
        Category.entries.forEach { c ->
            assertEquals("$c", 8, ItemType.entries.count { it.category == c })
        }
    }

    @Test
    fun `missed item is reported for the drop animation`() {
        val e = engine()
        var missed = false
        repeat(2000) {
            if (!missed && GameEvent.Missed in e.update(0.05f)) missed = true
        }
        val miss = e.snapshot().lastMiss!!
        assertTrue(miss.seq >= 1)
        assertTrue(miss.items.isNotEmpty())
        assertTrue(miss.items.all { it.y == 1f })
    }

    @Test
    fun `a dropped bomb still gets a drop animation`() {
        val e = engine()
        e.spawnForTest(ItemType.BOMB)
        var bombDropped = false
        repeat(100) {
            e.update(0.05f)
            if (e.snapshot().lastMiss?.items?.any { it.isBomb } == true) bombDropped = true
        }
        assertTrue(bombDropped)
    }

    @Test
    fun `a bomb that falls past the line is harmless`() {
        val e = engine()
        e.spawnForTest(ItemType.BOMB)
        val events = mutableListOf<GameEvent>()
        repeat(100) { events += e.update(0.05f) }
        val s = e.snapshot()
        assertEquals(GameEngine.START_LIVES, s.lives)
        assertEquals(0, s.missed)
        assertTrue(GameEvent.Missed !in events)
        assertTrue(s.items.none { it.isBomb })
    }

    @Test
    fun `bomb does not break an existing combo when it is ignored`() {
        val e = engine()
        e.waitForItem()
        e.sort(e.correctSlot())
        e.waitForItem()
        e.sort(e.correctSlot())
        assertEquals(2, e.snapshot().combo)
        e.spawnForTest(ItemType.BOMB)
        repeat(100) { e.update(0.01f) }
        assertEquals(2, e.snapshot().combo)
    }

    @Test
    fun `golden item scores triple when sorted correctly`() {
        val e = engine()
        e.spawnForTest(ItemType.BOOK, golden = true)
        e.sort(e.snapshot().bins.indexOf(Category.LIBRARY))
        val s = e.snapshot()
        assertEquals(GameEngine.BASE_POINTS * GameEngine.GOLD_MULTIPLIER, s.score)
        assertEquals(GameEngine.BASE_POINTS * GameEngine.GOLD_MULTIPLIER, s.lastSort!!.points)
    }

    @Test
    fun `golden item sorted wrong is still just a mistake`() {
        val e = engine()
        e.spawnForTest(ItemType.BOOK, golden = true)
        e.sort(e.snapshot().bins.indexOf(Category.CAFETERIA))
        val s = e.snapshot()
        assertEquals(0, s.score)
        assertEquals(GameEngine.START_LIVES - 1, s.lives)
    }

    @Test
    fun `clear skill only pays for ordinary items, not bombs`() {
        val e = engine()
        var guard = 0
        while (e.snapshot().clearCharges == 0 && guard++ < 10_000) e.playStep()
        e.spawnForTest(ItemType.BOMB)
        e.spawnForTest(ItemType.BOOK)
        val before = e.snapshot().score
        val ordinary = e.snapshot().items.count { !it.isBomb }
        assertTrue(e.snapshot().items.any { it.isBomb })
        e.useSkill(Skill.CLEAR)
        assertTrue(e.snapshot().items.isEmpty())
        assertEquals(before + GameEngine.CLEAR_POINTS_PER_ITEM * ordinary, e.snapshot().score)
    }

    @Test
    fun `no bombs or gold appear on level 1`() {
        val e = engine()
        repeat(1000) {
            e.playStep()
            val s = e.snapshot()
            if (s.level == 1) assertTrue(s.items.none { it.isBomb || it.golden })
        }
    }

    // ---- 關卡主題 ----

    @Test
    fun `themes start at level 3 and every other level is a normal breather`() {
        val e = engine()
        val bins = Category.entries
        assertEquals(LevelTheme.NORMAL, e.nextTheme(1, bins))
        assertEquals(LevelTheme.NORMAL, e.nextTheme(2, bins))
        assertNotEquals(LevelTheme.NORMAL, e.nextTheme(3, bins))
        assertEquals(LevelTheme.NORMAL, e.nextTheme(4, bins))
        assertNotEquals(LevelTheme.NORMAL, e.nextTheme(5, bins))
    }

    @Test
    fun `themes vary and never repeat back to back`() {
        val e = engine()
        val seen = mutableListOf<LevelTheme>()
        for (level in 3..61 step 2) seen += e.nextTheme(level, Category.entries)
        assertEquals(LevelTheme.entries.filter { it != LevelTheme.NORMAL }.toSet(), seen.toSet())
        seen.zipWithNext().forEach { (a, b) -> assertNotEquals(a, b) }
    }

    @Test
    fun `reaching level 3 starts a themed level with a banner, level 4 goes back to normal`() {
        val e = engine()
        var guard = 0
        while (e.snapshot().level < 3 && guard++ < 10_000) e.playStep()
        var s = e.snapshot()
        assertEquals(3, s.level)
        assertNotEquals(LevelTheme.NORMAL, s.theme)
        assertTrue(s.themeBanner > 0f)

        e.update(GameEngine.THEME_BANNER_SECONDS + 0.5f)
        assertEquals(0f, e.snapshot().themeBanner, 0f)

        guard = 0
        while (e.snapshot().level < 4 && e.snapshot().phase == Phase.Playing && guard++ < 10_000) e.playStep()
        s = e.snapshot()
        if (s.level == 4) assertEquals(LevelTheme.NORMAL, s.theme)
    }

    @Test
    fun `bomb alert theme spawns bombs`() {
        val e = engine()
        e.setThemeForTest(LevelTheme.BOMBS)
        var bombs = 0
        repeat(600) {
            e.playStep()
            if (e.snapshot().items.any { it.isBomb }) bombs++
        }
        assertTrue("炸彈警報應該會出現炸彈", bombs > 0)
    }

    @Test
    fun `express run theme only spawns two categories`() {
        val e = engine()
        // 先升到有 4 個箱子再切換,才看得出「只剩兩個」。
        var guard = 0
        while (e.snapshot().bins.size < 4 && guard++ < 20_000) e.playStep()
        assertEquals(4, e.snapshot().bins.size)
        e.setThemeForTest(LevelTheme.FOCUS)
        // 切換前已經在輸送帶上的物品是舊規則生成的,不算。
        val old = e.snapshot().items.map { it.id }.toSet()
        val level = e.snapshot().level
        val seen = mutableSetOf<Category>()
        // 只看這一關:升關後會抽新的主題,規則就變了。
        var steps = 0
        while (e.snapshot().level == level && e.snapshot().phase == Phase.Playing && steps++ < 800) {
            e.playStep()
            e.snapshot().items.filter { it.id !in old }.forEach { item -> item.type.category?.let { seen += it } }
        }
        assertTrue("seen=$seen", seen.size <= 2)
        assertTrue(seen.isNotEmpty())
    }

    @Test
    fun `golden hour theme makes gold items common`() {
        val e = engine()
        e.setThemeForTest(LevelTheme.GOLD)
        // 第 1 關不會出現金色物品,所以先升到第 2 關。
        var guard = 0
        while (e.snapshot().level < 2 && guard++ < 10_000) e.playStep()
        e.setThemeForTest(LevelTheme.GOLD)
        var gold = 0
        var total = 0
        val counted = mutableSetOf<Int>()
        repeat(900) {
            e.playStep()
            e.snapshot().items.forEach { if (counted.add(it.id)) { total++; if (it.golden) gold++ } }
        }
        assertTrue("gold=$gold total=$total", total > 0 && gold * 100 / total >= 15)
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
