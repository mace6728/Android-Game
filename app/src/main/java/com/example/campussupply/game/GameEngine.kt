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
        const val RESULT_FLASH_SECONDS = 0.35f
        const val MAX_MULTIPLIER = 5
        const val BASE_POINTS = 10
        const val CLEAR_POINTS_PER_ITEM = 5
        const val GOLD_MULTIPLIER = 3
        const val THEME_BANNER_SECONDS = 2.8f

        /** 第 3 關起才有主題;之後每隔一關(奇數關)抽一次,偶數關是一般關。 */
        const val FIRST_THEME_LEVEL = 3

        /** 金色物品從第 2 關開始出現,炸彈在一般關從第 5 關開始偶爾出現。 */
        const val FIRST_GOLD_LEVEL = 2
        const val FIRST_BOMB_LEVEL = 5
        const val BOMB_CHANCE_LATE = 0.05f

        fun levelFor(sorted: Int) = 1 + sorted / SORTS_PER_LEVEL
        fun multiplierFor(combo: Int) = minOf(MAX_MULTIPLIER, 1 + combo / 5)
        fun beltSpeed(level: Int) = minOf(0.55f, 0.16f + 0.03f * (level - 1))
        fun spawnInterval(level: Int) = maxOf(0.6f, 1.7f - 0.12f * (level - 1))
    }

    /** 難度只影響輸送帶速度與出現頻率,規則與計分不變。從設定頁選擇,開始新遊戲前套用。 */
    var difficulty: Difficulty = Difficulty.NORMAL

    private var state = newState()
    private var nextId = 0
    private var spawnTimer = 0.4f
    private var nextSkillIsFreeze = true

    /** 上一次抽到的主題(避免連續兩次相同),以及「雙線快遞」這一關開放的兩個地點。 */
    private var lastTheme: LevelTheme? = null
    private var focusBins: List<Category> = emptyList()

    /** 分類動畫的流水號;reset 時刻意不歸零,讓 UI 永遠能分辨新舊。 */
    private var sortSeq = 0

    private fun newState() = GameState(bins = Category.entries.take(2))

    fun snapshot(): GameState = state

    fun reset() {
        state = newState()
        nextId = 0
        spawnTimer = 0.4f
        nextSkillIsFreeze = true
        lastTheme = null
        focusBins = emptyList()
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
            themeBanner = maxOf(0f, state.themeBanner - dt),
        )
        if (s.resultFlash == 0f) s = s.copy(lastResult = SortResult.None)

        if (s.freezeLeft > 0f) {
            // 凍結期間整個世界暫停,玩家可以從容分類。
            state = s.copy(freezeLeft = maxOf(0f, s.freezeLeft - dt))
            return events
        }

        // 移動物品
        val speed = beltSpeed(s.level) * difficulty.speedFactor * s.theme.speedFactor
        var items = s.items.map { it.copy(y = it.y + speed * dt) }
        s = s.copy(beltOffset = s.beltOffset + speed * dt)

        // 掉過分類線 = 漏接;炸彈掉過去則是安全的,悄悄消失。
        val fallen = items.count { it.y >= 1f && !it.isBomb }
        items = items.filter { it.y < 1f }
        if (fallen > 0) {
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
            spawnTimer += spawnInterval(s.level) * difficulty.spawnFactor * s.theme.spawnFactor
            items = items + spawnItem(s.level, s.theme, s.bins)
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
        // 炸彈沒有正確的箱子(correctSlot = -1),點任何箱子都算答錯。
        val category = front.type.category
        val correctSlot = if (category == null) -1 else s.bins.indexOf(category)
        val correct = category != null && category == s.bins[slot]
        val pointsBefore = s.score

        if (correct) {
            val combo = s.combo + 1
            val multiplier = multiplierFor(combo)
            val sorted = s.sorted + 1
            val goldBonus = if (front.golden) GOLD_MULTIPLIER else 1
            s = s.copy(
                score = s.score + BASE_POINTS * multiplier * goldBonus,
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
                val bins = withUnlockedBin(s.bins, newLevel)
                val theme = nextTheme(newLevel, bins)
                s = s.copy(
                    level = newLevel,
                    bins = bins,
                    theme = theme,
                    themeBanner = if (theme == LevelTheme.NORMAL) 0f else THEME_BANNER_SECONDS,
                )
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
                // 清場連炸彈一起清掉,但只有一般物品算分。
                val cleared = s.items.count { !it.isBomb }
                if (s.clearCharges <= 0 || s.items.isEmpty()) return emptyList()
                state = s.copy(
                    clearCharges = s.clearCharges - 1,
                    items = emptyList(),
                    score = s.score + CLEAR_POINTS_PER_ITEM * cleared,
                )
            }
        }
        return listOf(GameEvent.SkillUsed)
    }

    // ---- 內部輔助 ----

    private fun spawnItem(level: Int, theme: LevelTheme, bins: List<Category>): BeltItem {
        val x = 0.35f + random.nextFloat() * 0.3f
        val bombChance = when {
            theme.bombChance > 0f -> theme.bombChance
            theme == LevelTheme.NORMAL && level >= FIRST_BOMB_LEVEL -> BOMB_CHANCE_LATE
            else -> 0f
        }
        if (random.nextFloat() < bombChance) {
            return BeltItem(id = nextId++, type = ItemType.BOMB, y = 0f, x = x)
        }
        val open = if (theme == LevelTheme.FOCUS && focusBins.isNotEmpty()) focusBins else bins
        val pool = ItemType.entries.filter { it.category != null && it.category in open }
        val goldChance = if (level >= FIRST_GOLD_LEVEL) theme.goldChance else 0f
        return BeltItem(
            id = nextId++,
            type = pool[random.nextInt(pool.size)],
            y = 0f,
            x = x,
            golden = random.nextFloat() < goldChance,
        )
    }

    /**
     * 決定第 [level] 關的主題:前兩關與偶數關是一般關(教學與喘息),
     * 其餘奇數關從四種主題裡抽,不會連續兩次抽到同一種。
     */
    internal fun nextTheme(level: Int, bins: List<Category>): LevelTheme {
        if (level < FIRST_THEME_LEVEL || level % 2 == 0) return LevelTheme.NORMAL
        val options = LevelTheme.entries.filter { it != LevelTheme.NORMAL && it != lastTheme }
        val theme = options[random.nextInt(options.size)]
        lastTheme = theme
        if (theme == LevelTheme.FOCUS) focusBins = bins.shuffled(random).take(2)
        return theme
    }

    /** 測試用:直接在輸送帶中段放一件指定物品。 */
    internal fun spawnForTest(type: ItemType, golden: Boolean = false) {
        state = state.copy(items = state.items + BeltItem(nextId++, type, y = 0.5f, x = 0.5f, golden = golden))
    }

    /** 測試用:直接切換到某個主題(雙線快遞會從目前的箱子挑兩個地點)。 */
    internal fun setThemeForTest(theme: LevelTheme) {
        if (theme == LevelTheme.FOCUS) focusBins = state.bins.shuffled(random).take(2)
        state = state.copy(theme = theme)
    }

    private fun withUnlockedBin(bins: List<Category>, level: Int): List<Category> {
        val target = minOf(Category.entries.size, level + 1)
        var result = bins
        while (result.size < target) {
            result = result + Category.entries.first { it !in result }
        }
        return result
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
