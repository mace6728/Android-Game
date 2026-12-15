package com.example.campussupply

import com.example.campussupply.game.CampaignProgress
import com.example.campussupply.game.Category
import com.example.campussupply.game.GameEngine
import com.example.campussupply.game.GameEvent
import com.example.campussupply.game.Goal
import com.example.campussupply.game.ItemType
import com.example.campussupply.game.ItemUnlocks
import com.example.campussupply.game.LevelDef
import com.example.campussupply.game.Levels
import com.example.campussupply.game.Phase
import com.example.campussupply.game.Skill
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 關卡模式(目標、星數、改道、換位置、進度解鎖)的規則測試。 */
class LevelEngineTest {

    private val L = Category.LIBRARY
    private val C = Category.CAFETERIA
    private val K = Category.CLUB
    private val D = Category.DORM

    /** 測試用關卡:命很多、速度很慢,避免測試被漏接干擾。 */
    private fun def(
        goal: Goal,
        bins: List<Category> = listOf(L, C),
        lives: Int = 100,
        redirects: Map<Category, Category> = emptyMap(),
        shuffleEvery: Int = 0,
    ) = LevelDef(99, bins, goal, beltSpeed = 0.05f, spawnInterval = 1f, lives = lives, redirects = redirects, shuffleEvery = shuffleEvery)

    private fun engine(def: LevelDef, ready: Boolean = false) =
        GameEngine(Random(7)).apply { startLevel(def, ready) }

    private fun GameEngine.waitForItem() {
        var guard = 0
        while (snapshot().items.isEmpty() && guard++ < 1000) update(0.05f)
        assertTrue("應該會生成物品", snapshot().items.isNotEmpty())
    }

    private fun GameEngine.correctSlot(): Int {
        val s = snapshot()
        val front = s.items.maxBy { it.y }
        return s.bins.indexOf(s.levelDef!!.binFor(front.type.category!!))
    }

    private fun GameEngine.wrongSlot(): Int {
        val s = snapshot()
        val right = correctSlot()
        return s.bins.indices.first { it != right }
    }

    private fun GameEngine.sortRight(): List<GameEvent> {
        waitForItem()
        return sort(correctSlot())
    }

    private fun GameEngine.sortWrong(): List<GameEvent> {
        waitForItem()
        return sort(wrongSlot())
    }

    @Test
    fun `a level waits in the ready phase until it is begun`() {
        val e = engine(def(Goal.Sort(3)), ready = true)
        assertEquals(Phase.Ready, e.snapshot().phase)
        assertTrue(e.update(5f).isEmpty())
        assertTrue(e.snapshot().items.isEmpty())
        assertTrue(e.sort(0).isEmpty())

        e.begin()
        assertEquals(Phase.Playing, e.snapshot().phase)
        e.waitForItem()
    }

    @Test
    fun `level starts with its own bins lives and number`() {
        val d = def(Goal.Sort(3), bins = listOf(C, K, D), lives = 2)
        val s = engine(d).snapshot()
        assertEquals(listOf(C, K, D), s.bins)
        assertEquals(2, s.lives)
        assertEquals(2, s.maxLives)
        assertEquals(99, s.level)
        assertEquals(d, s.levelDef)
    }

    @Test
    fun `sort goal is cleared after enough correct sorts with three stars`() {
        val e = engine(def(Goal.Sort(4)))
        repeat(3) { assertFalse(GameEvent.LevelCleared in e.sortRight()) }
        assertEquals(Phase.Playing, e.snapshot().phase)

        val events = e.sortRight()
        assertTrue(GameEvent.LevelCleared in events)
        assertEquals(Phase.Won, e.snapshot().phase)
        assertEquals(3, e.snapshot().stars)
    }

    @Test
    fun `a won level no longer reacts`() {
        val e = engine(def(Goal.Sort(1)))
        e.sortRight()
        assertEquals(Phase.Won, e.snapshot().phase)
        assertTrue(e.update(1f).isEmpty())
        assertTrue(e.sort(0).isEmpty())
    }

    @Test
    fun `stars drop with every life lost`() {
        fun starsAfterMistakes(mistakes: Int): Int {
            val e = engine(def(Goal.Sort(3), lives = 3))
            repeat(mistakes) { e.sortWrong() }
            repeat(3) { e.sortRight() }
            assertEquals(Phase.Won, e.snapshot().phase)
            return e.snapshot().stars
        }
        assertEquals(3, starsAfterMistakes(0))
        assertEquals(2, starsAfterMistakes(1))
        assertEquals(1, starsAfterMistakes(2))
    }

    @Test
    fun `stars are zero until the level is won`() {
        val e = engine(def(Goal.Sort(3)))
        assertEquals(0, e.snapshot().stars)
    }

    @Test
    fun `running out of lives fails the level`() {
        val e = engine(def(Goal.Sort(10), lives = 1))
        val events = e.sortWrong()
        assertTrue(GameEvent.GameOver in events)
        assertEquals(Phase.GameOver, e.snapshot().phase)
        assertEquals(0, e.snapshot().stars)
    }

    @Test
    fun `redirected category must go to its new bin`() {
        val d = def(Goal.Sort(1000), bins = listOf(C, K, D), redirects = mapOf(L to D))
        val e = engine(d)
        var sawLibraryItem = false
        repeat(60) {
            e.waitForItem()
            val front = e.snapshot().items.maxBy { it.y }
            if (front.type.category == L) {
                sawLibraryItem = true
                val dormSlot = e.snapshot().bins.indexOf(D)
                assertEquals(dormSlot, e.correctSlot())
                // 送去別的箱子是錯的,正確的箱子是改道後的宿舍。
                val wrong = e.snapshot().bins.indices.first { it != dormSlot }
                val before = e.snapshot().lives
                assertTrue(GameEvent.Wrong in e.sort(wrong))
                assertEquals(before - 1, e.snapshot().lives)
                assertEquals(dormSlot, e.snapshot().lastSort!!.correctSlot)
            } else {
                assertTrue(GameEvent.Correct in e.sort(e.correctSlot()))
            }
        }
        assertTrue("應該要出現過圖書館的物品", sawLibraryItem)
    }

    @Test
    fun `redirected level spawns items of the redirected category`() {
        val d = def(Goal.Sort(1000), bins = listOf(K, D), redirects = mapOf(C to K, L to D))
        assertEquals(4, d.itemCategories.size)
        val e = engine(d)
        val seen = mutableSetOf<Category>()
        repeat(80) {
            e.waitForItem()
            seen += e.snapshot().items.maxBy { it.y }.type.category!!
            e.sort(e.correctSlot())
        }
        assertEquals(setOf(L, C, K, D), seen)
    }

    @Test
    fun `bins swap places every few correct sorts`() {
        val e = engine(def(Goal.Sort(1000), bins = listOf(L, C, K, D), shuffleEvery = 3))
        val original = e.snapshot().bins
        e.sortRight()
        e.sortRight()
        assertEquals(original, e.snapshot().bins)

        val events = e.sortRight()
        val shuffled = e.snapshot().bins
        assertTrue(GameEvent.BinsShuffled in events)
        assertEquals(original.toSet(), shuffled.toSet())
        assertNotEquals(original, shuffled)
        assertTrue(e.snapshot().noticeLeft > 0f)

        // 換位置之後,「正確的箱子」要跟著新的順序走。
        assertTrue(GameEvent.Correct in e.sortRight())
    }

    @Test
    fun `survive goal is cleared once enough time has passed`() {
        val e = engine(def(Goal.Survive(5)))
        var cleared = false
        var guard = 0
        while (!cleared && guard++ < 1000) cleared = GameEvent.LevelCleared in e.update(0.05f)
        assertTrue(cleared)
        assertEquals(Phase.Won, e.snapshot().phase)
        assertTrue(e.snapshot().elapsed >= 5f)
    }

    @Test
    fun `frozen time does not count towards surviving`() {
        val e = engine(def(Goal.Survive(1000)))
        var guard = 0
        while (e.snapshot().freezeCharges == 0 && guard++ < 1000) e.sortRight()
        assertEquals(1, e.snapshot().freezeCharges)

        e.useSkill(Skill.FREEZE)
        val before = e.snapshot().elapsed
        e.update(1f)
        assertEquals(before, e.snapshot().elapsed, 0f)
    }

    @Test
    fun `combo goal needs an unbroken streak`() {
        val e = engine(def(Goal.Combo(3)))
        e.sortRight()
        e.sortRight()
        e.sortWrong() // 斷連擊
        assertEquals(Phase.Playing, e.snapshot().phase)
        e.sortRight()
        e.sortRight()
        assertEquals(Phase.Playing, e.snapshot().phase)
        assertTrue(GameEvent.LevelCleared in e.sortRight())
    }

    @Test
    fun `score goal is cleared when the score is reached`() {
        // 前 4 件各 10 分、第 5 件連擊 ×2 得 20 分,共 60 分。
        val e = engine(def(Goal.Score(50)))
        repeat(4) { e.sortRight() }
        assertEquals(40, e.snapshot().score)
        assertEquals(Phase.Playing, e.snapshot().phase)
        assertTrue(GameEvent.LevelCleared in e.sortRight())
        assertEquals(Phase.Won, e.snapshot().phase)
    }

    @Test
    fun `going back to endless mode forgets the level`() {
        val e = engine(def(Goal.Sort(3), bins = listOf(C, K, D)))
        e.reset()
        val s = e.snapshot()
        assertEquals(null, s.levelDef)
        assertEquals(listOf(L, C), s.bins)
        assertEquals(GameEngine.START_LIVES, s.maxLives)
    }

    @Test
    fun `every shipped level is well formed`() {
        assertEquals((1..Levels.count).toList(), Levels.all.map { it.number })
        Levels.all.forEach { d ->
            assertTrue("關卡 ${d.number} 沒有物品", d.itemPool.isNotEmpty())
            d.itemPool.forEach { item ->
                assertTrue("關卡 ${d.number} 的 ${item.name} 沒有對應的箱子", d.binFor(item.category!!) in d.bins)
            }
            d.bins.forEach { bin ->
                assertTrue("關卡 ${d.number} 的 $bin 箱子永遠不會用到", d.itemPool.any { d.binFor(it.category!!) == bin })
            }
        }
    }

    @Test
    fun `levels do not all play the same`() {
        // 關卡要有變化:不同的目標種類、改道、換位置、大霧、單命都至少出現過一次。
        assertTrue(Levels.all.map { it.goal::class }.toSet().size >= 4)
        assertTrue(Levels.all.any { it.redirects.isNotEmpty() })
        assertTrue(Levels.all.any { it.shuffleEvery > 0 })
        assertTrue(Levels.all.any { it.fog })
        assertTrue(Levels.all.any { it.lives == 1 })
        assertTrue(Levels.all.map { it.bins }.toSet().size >= 4)
    }

    @Test
    fun `every shipped level can be won with three stars by a perfect player`() {
        Levels.all.forEach { d ->
            val e = GameEngine(Random(3))
            e.startLevel(d, ready = false)
            var guard = 0
            while (e.snapshot().phase == Phase.Playing && guard++ < 100_000) {
                val s = e.snapshot()
                if (s.items.isNotEmpty()) {
                    val front = s.items.maxBy { it.y }
                    e.sort(s.bins.indexOf(d.binFor(front.type.category!!)))
                } else {
                    e.update(0.05f)
                }
            }
            assertEquals("關卡 ${d.number} 應該能過關", Phase.Won, e.snapshot().phase)
            assertEquals("關卡 ${d.number} 不犯錯應該是 3 星", 3, e.snapshot().stars)
        }
    }

    @Test
    fun `progress unlocks levels one by one and keeps the best stars`() {
        var p = CampaignProgress()
        assertTrue(p.isUnlocked(1))
        assertFalse(p.isUnlocked(2))

        p = p.withResult(1, 1)
        assertTrue(p.isUnlocked(2))
        assertFalse(p.isUnlocked(3))

        p = p.withResult(1, 3).withResult(1, 2)
        assertEquals(3, p.starsOf(1))
        assertEquals(3, p.totalStars)
        assertEquals(Levels.count * 3, p.maxStars)
    }

    // ── 物品漸進式解鎖 ──

    @Test
    fun `level 1 opens two items per destination and the last level opens all eight`() {
        val first = Levels.byNumber(1)!!
        first.itemCategories.forEach { c -> assertEquals("$c", 2, first.itemPool.count { it.category == c }) }
        val last = Levels.all.last()
        last.itemCategories.forEach { c -> assertEquals("$c", 8, last.itemPool.count { it.category == c }) }
    }

    @Test
    fun `items unlock gradually and never lock again`() {
        (2..Levels.count).forEach { n ->
            assertTrue("關卡 $n", ItemUnlocks.perCategory(n) >= ItemUnlocks.perCategory(n - 1))
        }
        ItemUnlocks.sortable.forEach { item ->
            val at = ItemUnlocks.unlockLevel(item)
            assertTrue("$item", at in 1..Levels.count)
            assertTrue("$item", (at..Levels.count).all { ItemUnlocks.isOpenAt(item, it) })
            if (at > 1) assertFalse("$item", ItemUnlocks.isOpenAt(item, at - 1))
        }
        val announced = (2..Levels.count).flatMap { ItemUnlocks.newAt(it) }
        assertEquals(ItemUnlocks.sortable.count { ItemUnlocks.unlockLevel(it) > 1 }, announced.size)
    }

    @Test
    fun `a new player has eight items and endless is locked`() {
        val p = CampaignProgress()
        assertEquals(8, p.unlockedItemCount)
        assertFalse(p.endlessUnlocked)
        assertFalse(p.isItemUnlocked(ItemType.LIBRARY_CARD))
        assertTrue(p.isItemUnlocked(ItemType.BOOK))
    }

    @Test
    fun `reaching the last level unlocks every item and endless`() {
        var p = CampaignProgress()
        (1 until Levels.count - 1).forEach { p = p.withResult(it, 1) }
        assertFalse(p.endlessUnlocked)
        p = p.withResult(Levels.count - 1, 1)
        assertEquals(Levels.count, p.highestUnlocked)
        assertEquals(ItemUnlocks.sortable.size, p.unlockedItemCount)
        assertTrue(p.endlessUnlocked)
    }
}
