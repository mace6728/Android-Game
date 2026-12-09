package com.example.campussupply.game

import kotlin.random.Random

/**
 * 遊戲規則與狀態更新,完全不依賴 Android,方便做單元測試。
 *
 * 玩法:物品從輸送帶頂端落下,玩家點下方的分類箱,把「最靠近分類線」的那件物品送到正確地點。
 * 分錯或讓物品掉過分類線都會扣一條命。
 *
 * 有兩種模式:
 * - 無盡模式(預設,[reset]):一路玩到命用完,關卡只代表速度越來越快、箱子越來越多。
 * - 關卡模式([startLevel]):每關有自己的目標與規則(見 Levels.kt),達成目標就過關([Phase.Won])。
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
        const val NOTICE_SECONDS = 1.6f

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

    /** 目前的關卡(關卡模式);無盡模式為 null。 */
    private var level: LevelDef? = null

    /** 分類動畫的流水號;reset 時刻意不歸零,讓 UI 永遠能分辨新舊。 */
    private var sortSeq = 0

    private fun newState() = GameState(bins = Category.entries.take(2))

    fun snapshot(): GameState = state

    /** 回到無盡模式的全新一局。 */
    fun reset() {
        level = null
        state = newState()
        nextId = 0
        spawnTimer = 0.4f
        nextSkillIsFreeze = true
    }

    /**
     * 開始關卡模式的 [def]。[ready] 為 true 時先停在 [Phase.Ready],讓畫面顯示目標與規則,
     * 玩家按下開始([begin])才會動;重玩同一關時可以直接開始。
     */
    fun startLevel(def: LevelDef, ready: Boolean = true) {
        level = def
        state = GameState(
            phase = if (ready) Phase.Ready else Phase.Playing,
            bins = def.bins,
            level = def.number,
            lives = def.lives,
            maxLives = def.lives,
            levelDef = def,
        )
        nextId = 0
        spawnTimer = 0.4f
        nextSkillIsFreeze = true
    }

    fun begin() {
        if (state.phase == Phase.Ready) state = state.copy(phase = Phase.Playing)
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
            noticeLeft = maxOf(0f, state.noticeLeft - dt),
        )
        if (s.resultFlash == 0f) s = s.copy(lastResult = SortResult.None)

        if (s.freezeLeft > 0f) {
            // 凍結期間整個世界暫停,玩家可以從容分類。
            state = s.copy(freezeLeft = maxOf(0f, s.freezeLeft - dt))
            return events
        }

        // 移動物品
        val speed = (level?.beltSpeed ?: beltSpeed(s.level)) * difficulty.speedFactor
        var items = s.items.map { it.copy(y = it.y + speed * dt) }
        s = s.copy(beltOffset = s.beltOffset + speed * dt, elapsed = s.elapsed + dt)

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
            spawnTimer += (level?.spawnInterval ?: spawnInterval(s.level)) * difficulty.spawnFactor
            items = items + spawnItem(s.bins)
        }

        s = s.copy(items = items)
        if (s.lives <= 0) {
            s = s.copy(lives = 0, phase = Phase.GameOver)
            events += GameEvent.GameOver
        } else {
            s = finishIfGoalMet(s, events)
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
        // 關卡模式可能把某個地點改道到別的箱子,所以「正確的箱子」要看本關的規則。
        val target = binFor(front.type.category)
        val correctSlot = s.bins.indexOf(target)
        val correct = target == s.bins[slot]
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

            val def = level
            if (def == null) {
                // 無盡模式:每分對 10 件升一關,並多開一個箱子。
                val newLevel = levelFor(sorted)
                if (newLevel > s.level) {
                    s = s.copy(level = newLevel, bins = withUnlockedBin(s.bins, newLevel))
                    events += GameEvent.LevelUp
                }
            } else if (def.shuffleEvery > 0 && sorted % def.shuffleEvery == 0) {
                s = s.copy(bins = shuffledBins(s.bins), noticeLeft = NOTICE_SECONDS)
                events += GameEvent.BinsShuffled
            }
            if (sorted % SORTS_PER_SKILL == 0) {
                val (updated, earned) = grantSkill(s)
                s = updated
                if (earned) events += GameEvent.SkillEarned
            }
            s = finishIfGoalMet(s, events)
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
        val events = mutableListOf(GameEvent.SkillUsed)
        when (skill) {
            Skill.FREEZE -> {
                if (s.freezeCharges <= 0 || s.isFrozen) return emptyList()
                state = s.copy(freezeCharges = s.freezeCharges - 1, freezeLeft = FREEZE_SECONDS)
            }
            Skill.CLEAR -> {
                if (s.clearCharges <= 0 || s.items.isEmpty()) return emptyList()
                // 清場得到的分數也可能剛好達成「拿到 N 分」的目標。
                state = finishIfGoalMet(
                    s.copy(
                        clearCharges = s.clearCharges - 1,
                        items = emptyList(),
                        score = s.score + CLEAR_POINTS_PER_ITEM * s.items.size,
                    ),
                    events,
                )
            }
        }
        return events
    }

    // ---- 內部輔助 ----

    /** [category] 的物品在目前這局要送進哪個箱子。 */
    private fun binFor(category: Category): Category = level?.binFor(category) ?: category

    /** 關卡模式下,目標達成就進入 [Phase.Won]。 */
    private fun finishIfGoalMet(s: GameState, events: MutableList<GameEvent>): GameState {
        val def = level ?: return s
        if (s.phase != Phase.Playing || !def.goal.isMet(s)) return s
        events += GameEvent.LevelCleared
        return s.copy(phase = Phase.Won)
    }

    /** 隨機換箱子順序,保證和原本不一樣,玩家才會注意到。 */
    private fun shuffledBins(bins: List<Category>): List<Category> {
        if (bins.size < 2) return bins
        val shuffled = bins.shuffled(random)
        return if (shuffled == bins) bins.drop(1) + bins.first() else shuffled
    }

    private fun spawnItem(bins: List<Category>): BeltItem {
        val pool = level?.itemPool ?: ItemType.entries.filter { it.category in bins }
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
