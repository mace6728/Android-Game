package com.example.campussupply.game

import kotlin.random.Random

/**
 * 遊戲規則與狀態更新,完全不依賴 Android,方便做單元測試。
 *
 * 玩法:物品從輸送帶頂端落下,玩家點下方的分類箱,把「最靠近分類線」的那件物品送到正確地點。
 * 分錯或讓物品掉過分類線都會扣一條命。
 */
class GameEngine(private val random: Random = Random.Default) {

    companion object {
        const val START_LIVES = 3
        const val MAX_CHARGES = 3
        const val SORTS_PER_LEVEL = 10
        const val SORTS_PER_SKILL = 6
        const val FREEZE_SECONDS = 4f
        const val SHUFFLE_WARN_SECONDS = 2f
        const val RESULT_FLASH_SECONDS = 0.35f
        const val SHUFFLED_BANNER_SECONDS = 1.8f
        const val MAX_MULTIPLIER = 5
        const val BASE_POINTS = 10
        const val CLEAR_POINTS_PER_ITEM = 5

        fun levelFor(sorted: Int) = 1 + sorted / SORTS_PER_LEVEL
        fun multiplierFor(combo: Int) = minOf(MAX_MULTIPLIER, 1 + combo / 5)
        fun beltSpeed(level: Int) = minOf(0.55f, 0.16f + 0.03f * (level - 1))
        fun spawnInterval(level: Int) = maxOf(0.6f, 1.7f - 0.12f * (level - 1))
        fun shuffleInterval(level: Int) = maxOf(12f, 22f - 2f * (level - 2))
    }

    private var state = newState()
    private var nextId = 0
    private var spawnTimer = 0.4f
    private var shuffleTimer = shuffleInterval(2)
    private var nextSkillIsFreeze = true

    /** 分類動畫的流水號;reset 時刻意不歸零,讓 UI 永遠能分辨新舊。 */
    private var sortSeq = 0

    private fun newState() = GameState(bins = Category.entries.take(2))

    fun snapshot(): GameState = state

    fun reset() {
        state = newState()
        nextId = 0
        spawnTimer = 0.4f
        shuffleTimer = shuffleInterval(2)
        nextSkillIsFreeze = true
    }

    fun pause() {
        if (state.phase == Phase.Playing) state = state.copy(phase = Phase.Paused)
    }

    fun resume() {
        if (state.phase == Phase.Paused) state = state.copy(phase = Phase.Playing)
    }

    /** 推進 [dt] 秒。回傳這段時間發生的事件。 */
    fun update(dt: Float): List<GameEvent> {
        if (state.phase != Phase.Playing) return emptyList()
        val events = mutableListOf<GameEvent>()
        var s = state.copy(
            resultFlash = maxOf(0f, state.resultFlash - dt),
            shuffledBanner = maxOf(0f, state.shuffledBanner - dt),
        )
        if (s.resultFlash == 0f) s = s.copy(lastResult = SortResult.None)

        if (s.freezeLeft > 0f) {
            // 凍結期間整個世界暫停,玩家可以從容分類。
            state = s.copy(freezeLeft = maxOf(0f, s.freezeLeft - dt))
            return events
        }

        // 移動物品
        val speed = beltSpeed(s.level)
        var items = s.items.map { it.copy(y = it.y + speed * dt) }
        s = s.copy(beltOffset = s.beltOffset + speed * dt)

        // 掉過分類線 = 漏接
        val fallen = items.count { it.y >= 1f }
        if (fallen > 0) {
            items = items.filter { it.y < 1f }
            s = s.copy(
                lives = s.lives - fallen,
                missed = s.missed + fallen,
                combo = 0,
                multiplier = 1,
                lastResult = SortResult.Missed,
                resultFlash = RESULT_FLASH_SECONDS,
            )
            events += GameEvent.Missed
        }

        // 生成新物品
        spawnTimer -= dt
        if (spawnTimer <= 0f) {
            spawnTimer += spawnInterval(s.level)
            items = items + spawnItem(s.bins)
        }

        // 教室異動:第 2 關起,箱子的順序會突然洗牌
        if (s.level >= 2) {
            shuffleTimer -= dt
            if (shuffleTimer <= SHUFFLE_WARN_SECONDS && !s.shuffleWarning && shuffleTimer > 0f) {
                s = s.copy(shuffleWarning = true)
                events += GameEvent.ShuffleWarning
            }
            if (shuffleTimer <= 0f) {
                s = s.copy(
                    bins = shuffled(s.bins),
                    shuffleWarning = false,
                    shuffledBanner = SHUFFLED_BANNER_SECONDS,
                )
                shuffleTimer = shuffleInterval(s.level)
                events += GameEvent.Shuffled
            }
        }

        s = s.copy(items = items)
        if (s.lives <= 0) {
            s = s.copy(lives = 0, phase = Phase.GameOver)
            events += GameEvent.GameOver
        }
        state = s
        return events
    }

    /** 玩家點了第 [slot] 個分類箱(由左到右,從 0 開始)。 */
    fun sort(slot: Int): List<GameEvent> {
        if (state.phase != Phase.Playing || slot !in state.bins.indices) return emptyList()
        val front = state.items.maxByOrNull { it.y } ?: return emptyList()
        val events = mutableListOf<GameEvent>()
        var s = state.copy(items = state.items.filterNot { it.id == front.id })
        val correctSlot = s.bins.indexOf(front.type.category)
        val correct = front.type.category == s.bins[slot]
        val pointsBefore = s.score

        if (correct) {
            val combo = s.combo + 1
            val multiplier = multiplierFor(combo)
            val sorted = s.sorted + 1
            s = s.copy(
                score = s.score + BASE_POINTS * multiplier,
                combo = combo,
                maxCombo = maxOf(s.maxCombo, combo),
                multiplier = multiplier,
                sorted = sorted,
                lastResult = SortResult.Correct,
                resultFlash = RESULT_FLASH_SECONDS,
            )
            events += GameEvent.Correct

            val newLevel = levelFor(sorted)
            if (newLevel > s.level) {
                s = s.copy(level = newLevel, bins = withUnlockedBin(s.bins, newLevel))
                events += GameEvent.LevelUp
            }
            if (sorted % SORTS_PER_SKILL == 0) {
                val (updated, earned) = grantSkill(s)
                s = updated
                if (earned) events += GameEvent.SkillEarned
            }
        } else {
            s = s.copy(
                lives = s.lives - 1,
                wrong = s.wrong + 1,
                combo = 0,
                multiplier = 1,
                lastResult = SortResult.Wrong,
                resultFlash = RESULT_FLASH_SECONDS,
            )
            events += GameEvent.Wrong
            if (s.lives <= 0) {
                s = s.copy(lives = 0, phase = Phase.GameOver)
                events += GameEvent.GameOver
            }
        }
        s = s.copy(
            lastSort = SortEffect(
                seq = ++sortSeq,
                item = front,
                slot = slot,
                correct = correct,
                correctSlot = correctSlot,
                points = s.score - pointsBefore,
            ),
        )
        state = s
        return events
    }

    fun useSkill(skill: Skill): List<GameEvent> {
        if (state.phase != Phase.Playing) return emptyList()
        val s = state
        when (skill) {
            Skill.FREEZE -> {
                if (s.freezeCharges <= 0 || s.isFrozen) return emptyList()
                state = s.copy(freezeCharges = s.freezeCharges - 1, freezeLeft = FREEZE_SECONDS)
            }
            Skill.CLEAR -> {
                if (s.clearCharges <= 0 || s.items.isEmpty()) return emptyList()
                state = s.copy(
                    clearCharges = s.clearCharges - 1,
                    items = emptyList(),
                    score = s.score + CLEAR_POINTS_PER_ITEM * s.items.size,
                )
            }
        }
        return listOf(GameEvent.SkillUsed)
    }

    // ---- 內部輔助 ----

    private fun spawnItem(bins: List<Category>): BeltItem {
        val pool = ItemType.entries.filter { it.category in bins }
        return BeltItem(
            id = nextId++,
            type = pool[random.nextInt(pool.size)],
            y = 0f,
            x = 0.35f + random.nextFloat() * 0.3f,
        )
    }

    private fun withUnlockedBin(bins: List<Category>, level: Int): List<Category> {
        val target = minOf(Category.entries.size, level + 1)
        var result = bins
        while (result.size < target) {
            result = result + Category.entries.first { it !in result }
        }
        return result
    }

    private fun shuffled(bins: List<Category>): List<Category> {
        if (bins.size < 2) return bins
        var candidate = bins.shuffled(random)
        // 確保真的有變動,否則「異動」就沒意義了。
        var guard = 0
        while (candidate == bins && guard++ < 20) candidate = bins.shuffled(random)
        if (candidate == bins) candidate = bins.drop(1) + bins.first()
        return candidate
    }

    private fun grantSkill(s: GameState): Pair<GameState, Boolean> {
        val freeze = nextSkillIsFreeze
        nextSkillIsFreeze = !nextSkillIsFreeze
        return if (freeze) {
            if (s.freezeCharges >= MAX_CHARGES) s to false
            else s.copy(freezeCharges = s.freezeCharges + 1) to true
        } else {
            if (s.clearCharges >= MAX_CHARGES) s to false
            else s.copy(clearCharges = s.clearCharges + 1) to true
        }
    }
}
