package com.example.campussupply

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import com.example.campussupply.data.AnalyticsEvent
import com.example.campussupply.data.GameSettings
import com.example.campussupply.data.Sfx
import com.example.campussupply.game.CampaignProgress
import com.example.campussupply.game.Difficulty
import com.example.campussupply.game.GameEngine
import com.example.campussupply.game.GameEvent
import com.example.campussupply.game.BeltItem
import com.example.campussupply.game.GameState
import com.example.campussupply.game.ItemType
import com.example.campussupply.game.Phase
import com.example.campussupply.game.Skill
import com.example.campussupply.game.SortEffect
import kotlin.random.Random
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * ViewModel 的測試:用假的儲存 / 音效,時間由測試直接呼叫 [GameViewModel.tick] 推進,
 * 不需要 Android 環境,也不需要協程或虛擬時間。
 */
class GameViewModelTest {

    private var scores = FakeScoreStore()
    private var campaign = FakeCampaignStore()
    private var settingsStore = FakeSettingsStore()
    private val sound = FakeSound()
    private val music = FakeMusic()
    private val analytics = FakeAnalytics()

    private fun viewModel() = GameViewModel(
        scores = scores,
        campaign = campaign,
        settingsStore = settingsStore,
        sound = sound,
        analytics = analytics,
        engine = GameEngine(Random(42)),
        music = music,
    )

    // ---- 測試輔助 ----

    private val frame = 0.016f

    /** 以 60 FPS 的步長推進 [seconds] 秒。 */
    private fun GameViewModel.run(seconds: Float) {
        repeat((seconds / frame).toInt()) { tick(frame) }
    }

    /** 推進時間直到輸送帶上出現物品。 */
    private fun GameViewModel.awaitItem() {
        var guard = 0
        while (state.value.items.isEmpty() && guard++ < 1_000) tick(frame)
        assertTrue("應該會生成物品", state.value.items.isNotEmpty())
    }

    private fun GameViewModel.slotForFrontItem(correct: Boolean): Int {
        val s = state.value
        val front = s.items.maxBy { it.y }
        val right = s.bins.indexOf(front.type.category)
        return if (correct) right else s.bins.indices.first { it != right }
    }

    private fun GameViewModel.sortNext(correct: Boolean) {
        awaitItem()
        sort(slotForFrontItem(correct))
    }

    /**
     * 一局結束後畫面先留在遊玩畫面(UI 在這段時間播結束動畫),
     * 動畫播完呼叫 showResult 才切到 [target]。
     */
    private fun GameViewModel.assertEndsOn(target: Screen) {
        assertEquals("結束動畫播完前要留在遊玩畫面", Screen.Play, screen.value)
        showResult()
        assertEquals(target, screen.value)
    }

    /** 什麼都不做,讓物品掉過分類線直到沒命。 */
    private fun GameViewModel.letEverythingFall() {
        run(60f)
        assertEquals(Phase.GameOver, state.value.phase)
    }

    // ---- 初始狀態 ----

    @Test
    fun `starts on the menu with the saved settings and the matching leaderboard`() {
        settingsStore = FakeSettingsStore(GameSettings(soundOn = false, difficulty = Difficulty.EASY))
        scores = FakeScoreStore(mapOf(Difficulty.EASY to listOf(5), Difficulty.NORMAL to listOf(99)))
        val vm = viewModel()

        assertEquals(Screen.Start, vm.screen.value)
        assertEquals(Difficulty.EASY, vm.settings.value.difficulty)
        assertFalse(sound.enabled)
        assertEquals(listOf(5), vm.topScores.value)
    }

    @Test
    fun `settings screen opens and closes`() {
        val vm = viewModel()
        vm.openSettings()
        assertEquals(Screen.Settings, vm.screen.value)
        vm.closeSettings()
        assertEquals(Screen.Start, vm.screen.value)
    }

    // ---- tick:遊戲推進 ----

    @Test
    fun `starting a game switches to play and ticks move the belt`() {
        val vm = viewModel()
        vm.startGame()
        assertEquals(Screen.Play, vm.screen.value)
        assertEquals(0f, vm.state.value.beltOffset, 0f)

        vm.run(1f)
        assertTrue(vm.state.value.beltOffset > 0f)
        assertEquals(Phase.Playing, vm.state.value.phase)
    }

    @Test
    fun `a tick moves the belt in proportion to dt`() {
        val vm = viewModel()
        vm.startGame()
        vm.tick(0.02f)
        assertEquals(GameEngine.beltSpeed(1) * 0.02f, vm.state.value.beltOffset, 1e-6f)
    }

    @Test
    fun `a long gap between frames is capped so items do not teleport`() {
        val vm = viewModel()
        vm.startGame()
        vm.tick(10f) // 例如切到背景很久再回來

        val cap = GameEngine.beltSpeed(1) * GameViewModel.MAX_DT
        assertEquals(cap, vm.state.value.beltOffset, 1e-6f)
    }

    @Test
    fun `a negative dt never moves the game backwards`() {
        val vm = viewModel()
        vm.startGame()
        vm.run(0.5f)
        val before = vm.state.value.beltOffset

        vm.tick(-1f)

        assertEquals(before, vm.state.value.beltOffset, 0f)
    }

    @Test
    fun `ticks do nothing while paused and the game continues after resuming`() {
        val vm = viewModel()
        vm.startGame()
        vm.run(1f)

        vm.pause()
        val frozenAt = vm.state.value.beltOffset
        assertEquals(Phase.Paused, vm.state.value.phase)
        vm.run(1f)
        assertEquals(frozenAt, vm.state.value.beltOffset, 0f)

        vm.resume()
        vm.run(0.5f)
        assertEquals(Phase.Playing, vm.state.value.phase)
        assertTrue(vm.state.value.beltOffset > frozenAt)
    }

    @Test
    fun `ticks are ignored outside the play screen`() {
        val vm = viewModel()
        vm.run(2f) // 還在主選單
        assertEquals(0f, vm.state.value.beltOffset, 0f)

        vm.startGame()
        vm.run(1f)
        vm.backToMenu()
        vm.run(2f)

        assertEquals(Screen.Start, vm.screen.value)
        assertEquals(0f, vm.state.value.beltOffset, 0f)
        assertTrue(vm.state.value.items.isEmpty())
    }

    @Test
    fun `going back to the menu resets the game`() {
        val vm = viewModel()
        vm.startGame()
        vm.sortNext(correct = true)

        vm.backToMenu()

        assertEquals(Screen.Start, vm.screen.value)
        assertEquals(0, vm.state.value.score)
        assertTrue(vm.state.value.items.isEmpty())
    }

    // ---- 遊戲結束與排行榜 ----

    @Test
    fun `finishing a game submits the score once and flags a new record`() {
        val vm = viewModel()
        vm.startGame()
        vm.sortNext(correct = true)
        vm.sortNext(correct = true)
        assertEquals(20, vm.state.value.score)

        vm.letEverythingFall()

        vm.assertEndsOn(Screen.GameOver)
        assertEquals(listOf(20 to Difficulty.NORMAL), scores.submissions)
        assertTrue(vm.state.value.newRecord)
        assertEquals(listOf(20), vm.topScores.value)
        // 破紀錄的那一局,結束音效換成破紀錄的音樂。
        assertTrue(Sfx.NEW_RECORD in sound.played)
        assertFalse(Sfx.GAME_OVER in sound.played)

        // 結束後再收到 tick(例如 UI 還沒來得及停下迴圈)也不會重複送出分數。
        vm.run(5f)
        assertEquals(1, scores.submissions.size)
    }

    @Test
    fun `the score is saved as soon as the game ends, before the result screen shows`() {
        val vm = viewModel()
        vm.startGame()
        vm.sortNext(correct = true)
        vm.letEverythingFall()

        // 結束動畫期間:還在遊玩畫面,但分數已經存好(這時關掉 App 也不會丟紀錄)。
        assertEquals(Screen.Play, vm.screen.value)
        assertEquals(1, scores.submissions.size)

        // 動畫期間再收到 tick 或點擊,不會重複結算。
        vm.run(2f)
        vm.sort(0)
        assertEquals(1, scores.submissions.size)
        assertEquals(1, analytics.events.count { it.event == AnalyticsEvent.GAME_OVER })
    }

    @Test
    fun `showResult does nothing while the game is still running`() {
        val vm = viewModel()
        vm.startGame()
        vm.sortNext(correct = true)
        vm.showResult()
        assertEquals(Screen.Play, vm.screen.value)
    }

    @Test
    fun `a new game after a finished one waits for its own ending`() {
        val vm = viewModel()
        vm.startGame()
        vm.letEverythingFall()
        vm.assertEndsOn(Screen.GameOver)

        vm.startGame()
        vm.showResult() // 上一局的結果不能把新的一局切走
        assertEquals(Screen.Play, vm.screen.value)
        vm.letEverythingFall()
        vm.assertEndsOn(Screen.GameOver)
        assertEquals(2, scores.submissions.size)
    }

    @Test
    fun `a score below the existing best is not flagged as a record`() {
        scores = FakeScoreStore(mapOf(Difficulty.NORMAL to listOf(500)))
        val vm = viewModel()
        vm.startGame()
        vm.sortNext(correct = true)

        vm.letEverythingFall()

        assertFalse(vm.state.value.newRecord)
        assertEquals(listOf(500, 10), vm.topScores.value)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `three wrong sorts end the game and play the matching sounds and events`() = runTest {
        val vm = viewModel()
        val events = mutableListOf<GameEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.events.collect { events += it } }

        vm.startGame()
        repeat(GameEngine.START_LIVES) { vm.sortNext(correct = false) }

        val expected = List(GameEngine.START_LIVES) { GameEvent.Wrong } + GameEvent.GameOver
        assertEquals(expected, events)
        assertEquals(List(GameEngine.START_LIVES) { Sfx.WRONG } + Sfx.GAME_OVER, sound.played)
        vm.assertEndsOn(Screen.GameOver)
        assertEquals(0, vm.state.value.lives)
    }

    @Test
    fun `the score goes to the difficulty the game started on`() {
        val vm = viewModel()
        vm.updateSettings { it.copy(difficulty = Difficulty.HARD) }
        vm.startGame()
        // 即使中途(例如程式其他地方)改了設定,這局還是算在困難榜。
        vm.updateSettings { it.copy(difficulty = Difficulty.EASY) }

        vm.letEverythingFall()

        assertEquals(Difficulty.HARD, scores.submissions.single().second)
    }

    @Test
    fun `playing again after game over starts from a clean state`() {
        val vm = viewModel()
        vm.startGame()
        vm.sortNext(correct = true)
        vm.letEverythingFall()
        vm.assertEndsOn(Screen.GameOver)

        vm.startGame()

        assertEquals(Screen.Play, vm.screen.value)
        assertEquals(0, vm.state.value.score)
        assertEquals(GameEngine.START_LIVES, vm.state.value.lives)
        assertFalse(vm.state.value.newRecord)
        vm.run(0.5f)
        assertEquals(Phase.Playing, vm.state.value.phase)
        assertTrue(vm.state.value.beltOffset > 0f)
    }

    // ---- 設定與清除排行榜 ----

    @Test
    fun `updating settings saves them and applies sound and leaderboard immediately`() {
        scores = FakeScoreStore(mapOf(Difficulty.HARD to listOf(200)))
        val vm = viewModel()
        assertEquals(emptyList<Int>(), vm.topScores.value)

        vm.updateSettings { it.copy(soundOn = false, difficulty = Difficulty.HARD) }

        val expected = GameSettings(soundOn = false, difficulty = Difficulty.HARD, language = vm.settings.value.language)
        assertEquals(expected, vm.settings.value)
        assertEquals(expected, settingsStore.stored)
        assertFalse(sound.enabled)
        assertEquals(listOf(200), vm.topScores.value)
    }

    @Test
    fun `clearing scores empties the leaderboard`() {
        scores = FakeScoreStore(mapOf(Difficulty.NORMAL to listOf(10)))
        val vm = viewModel()
        assertEquals(listOf(10), vm.topScores.value)

        vm.clearScores()

        assertEquals(1, scores.clearCount)
        assertEquals(emptyList<Int>(), vm.topScores.value)
    }

    // ---- 關卡模式 ----

    @Test
    fun `a level opens on its intro and only starts falling after begin`() {
        val vm = viewModel()
        vm.openLevelSelect()
        assertEquals(Screen.LevelSelect, vm.screen.value)

        vm.startLevel(1)
        assertEquals(Screen.Play, vm.screen.value)
        assertEquals(Phase.Ready, vm.state.value.phase)
        vm.run(2f)
        assertTrue("開場畫面時不該掉東西", vm.state.value.items.isEmpty())

        vm.beginLevel()
        assertEquals(Phase.Playing, vm.state.value.phase)
        vm.awaitItem()
    }

    @Test
    fun `locked levels cannot be started`() {
        val vm = viewModel()
        vm.startLevel(2)

        assertEquals(Screen.Start, vm.screen.value)
    }

    @Test
    fun `clearing a level records its stars, unlocks the next one and skips the endless leaderboard`() {
        val vm = viewModel()
        vm.startLevel(1, skipIntro = true)

        var guard = 0
        while (vm.state.value.phase == Phase.Playing && guard++ < 5_000) {
            if (vm.state.value.items.isEmpty()) vm.tick(frame) else vm.sort(vm.slotForFrontItem(correct = true))
        }

        vm.assertEndsOn(Screen.LevelResult)
        assertEquals(Phase.Won, vm.state.value.phase)
        assertEquals(listOf(1 to 3), campaign.submissions)
        assertEquals(3, vm.progress.value.starsOf(1))
        assertTrue(vm.progress.value.isUnlocked(2))
        assertTrue("關卡成績不該進無盡模式的排行榜", scores.submissions.isEmpty())
    }

    @Test
    fun `failing a level records nothing and a retry starts again without the intro`() {
        val vm = viewModel()
        vm.startLevel(1, skipIntro = true)
        var guard = 0
        while (vm.state.value.phase == Phase.Playing && guard++ < 5_000) {
            vm.awaitItem()
            vm.sort(vm.slotForFrontItem(correct = false))
        }

        vm.assertEndsOn(Screen.LevelResult)
        assertEquals(Phase.GameOver, vm.state.value.phase)
        assertTrue(campaign.submissions.isEmpty())
        assertTrue(scores.submissions.isEmpty())

        vm.retryLevel()
        assertEquals(Screen.Play, vm.screen.value)
        assertEquals(Phase.Playing, vm.state.value.phase)

        vm.leaveLevel()
        assertEquals(Screen.LevelSelect, vm.screen.value)
    }

    @Test
    fun `clearing scores also clears the campaign progress`() {
        campaign = FakeCampaignStore(CampaignProgress(mapOf(1 to 2)))
        val vm = viewModel()
        assertEquals(2, vm.progress.value.starsOf(1))

        vm.clearScores()

        assertEquals(1, campaign.clearCount)
        assertEquals(0, vm.progress.value.starsOf(1))
    }

    // ---- 玩家行為分析 ----

    @Test
    fun `the menu sets user properties from the saved settings`() {
        settingsStore = FakeSettingsStore(GameSettings(difficulty = Difficulty.HARD))
        viewModel()

        assertEquals("hard", analytics.userProperties["difficulty"])
    }

    @Test
    fun `starting and abandoning a game are logged but leaving from game over is not an abandon`() {
        val vm = viewModel()
        vm.startGame()
        vm.run(1f)
        vm.backToMenu()

        assertEquals(1, analytics.named(AnalyticsEvent.GAME_START).size)
        val abandon = analytics.named(AnalyticsEvent.GAME_ABANDON).single()
        assertTrue((abandon.params["play_seconds"] as Int) >= 0)

        vm.startGame()
        repeat(3) {
            vm.awaitItem()
            vm.sort(vm.slotForFrontItem(correct = false))
        }
        vm.assertEndsOn(Screen.GameOver)
        vm.backToMenu()

        assertEquals(1, analytics.named(AnalyticsEvent.GAME_ABANDON).size)
    }

    @Test
    fun `pausing is logged with its reason and only while actually playing`() {
        val vm = viewModel()
        vm.startGame()
        vm.pause()
        vm.pauseFromBackground() // 已經暫停,不該再記一次

        val pauses = analytics.named(AnalyticsEvent.PAUSE)
        assertEquals(1, pauses.size)
        assertEquals("user", pauses.single().params["reason"])

        vm.resume()
        vm.pauseFromBackground()
        assertEquals("background", analytics.named(AnalyticsEvent.PAUSE).last().params["reason"])
    }

    @Test
    fun `game over logs how the player died and the most confusing item`() {
        val vm = viewModel()
        vm.startGame()
        repeat(3) {
            vm.awaitItem()
            vm.sort(vm.slotForFrontItem(correct = false))
        }

        val over = analytics.named(AnalyticsEvent.GAME_OVER).single()
        assertEquals("wrong", over.params["death_cause"])
        assertEquals(3, over.params["wrong"])
        assertTrue(over.params.containsKey("top_wrong_item"))
        assertEquals("normal", over.params["difficulty"])
    }

    @Test
    fun `settings changes are logged only for the values that changed`() {
        val vm = viewModel()
        vm.updateSettings { it.copy(soundOn = false) }

        val change = analytics.named(AnalyticsEvent.SETTING_CHANGED).single()
        assertEquals("sound", change.params["setting"])
        assertEquals("false", change.params["value"])

        vm.updateSettings { it } // 沒有任何改變
        assertEquals(1, analytics.named(AnalyticsEvent.SETTING_CHANGED).size)
    }

    // ---- 音效與音樂 ----

    @Test
    fun `music plays only while it is switched on and the app is in the foreground`() {
        val vm = viewModel()
        assertTrue(music.enabled)
        assertFalse("App 還沒進前景前不播", music.playing)

        vm.onAppForeground()
        assertTrue(music.playing)

        vm.onAppBackground()
        assertFalse(music.playing)

        vm.onAppForeground()
        vm.updateSettings { it.copy(musicOn = false) }
        assertFalse(music.playing)
        assertFalse(settingsStore.stored.musicOn)
        assertEquals("music", analytics.named(AnalyticsEvent.SETTING_CHANGED).single().params["setting"])
    }

    @Test
    fun `music stays off when it was switched off last time`() {
        settingsStore = FakeSettingsStore(GameSettings(musicOn = false))
        val vm = viewModel()
        vm.onAppForeground()
        assertFalse(music.playing)
        assertTrue("音效和音樂分開開關", sound.enabled)
    }

    @Test
    fun `sorting plays the correct sound, then a combo sound when the multiplier goes up`() {
        val vm = viewModel()
        vm.startGame()
        repeat(5) { vm.sortNext(correct = true) }
        assertEquals(List(4) { Sfx.CORRECT } + Sfx.COMBO, sound.played.filter { it == Sfx.CORRECT || it == Sfx.COMBO })
    }

    @Test
    fun `each skill has its own sound`() {
        val used = listOf(GameEvent.SkillUsed)
        assertEquals(listOf(Sfx.FREEZE), soundsFor(used, GameState(), Skill.FREEZE))
        assertEquals(listOf(Sfx.CLEAR), soundsFor(used, GameState(), Skill.CLEAR))
    }

    @Test
    fun `sorting a bomb plays the explosion instead of the wrong buzz`() {
        val bomb = BeltItem(id = 1, type = ItemType.BOMB, y = 0.8f, x = 0.5f)
        val after = GameState(lastSort = SortEffect(1, bomb, slot = 0, correct = false, correctSlot = -1, points = 0))
        assertEquals(listOf(Sfx.BOMB), soundsFor(listOf(GameEvent.Wrong), after, null))
    }

    @Test
    fun `stars on the result screen rise in pitch and buttons tap`() {
        val vm = viewModel()
        vm.playStarSound(0)
        vm.playStarSound(2)
        vm.playTap()
        assertEquals(listOf(Sfx.STAR, Sfx.STAR, Sfx.TAP), sound.played)
        assertTrue(sound.rates[1] > sound.rates[0])
    }

    // ---- 生命週期 ----

    @Test
    fun `clearing the view model releases the sound player`() {
        val store = ViewModelStore()
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = viewModel() as T
        }
        ViewModelProvider(store, factory)[GameViewModel::class.java]
        assertFalse(sound.released)

        store.clear()

        assertTrue(sound.released)
        assertTrue(music.released)
    }
}
