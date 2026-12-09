package com.example.campussupply

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import com.example.campussupply.data.GameSettings
import com.example.campussupply.game.Difficulty
import com.example.campussupply.game.GameEngine
import com.example.campussupply.game.GameEvent
import com.example.campussupply.game.Phase
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * ViewModel 的測試:用假的儲存 / 音效,並以虛擬時間推進遊戲迴圈,
 * 不需要 Android 環境,也不會真的等待。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModelTest {

    private val scheduler = TestCoroutineScheduler()

    /** 模擬「系統時鐘比虛擬時間多走了一段」,例如 App 在背景被凍結。 */
    private var clockSkewNanos = 0L

    private var scores = FakeScoreStore()
    private var settingsStore = FakeSettingsStore()
    private val sound = FakeSound()

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher(scheduler))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = GameViewModel(
        scores = scores,
        settingsStore = settingsStore,
        sound = sound,
        engine = GameEngine(Random(42)),
        nanoTime = { scheduler.currentTime * 1_000_000L + clockSkewNanos },
    )

    // ---- 測試輔助 ----

    private fun TestScope.advanceMillis(ms: Long) {
        advanceTimeBy(ms)
        runCurrent()
    }

    /** 推進時間直到輸送帶上出現物品。 */
    private fun TestScope.awaitItem(vm: GameViewModel) {
        var guard = 0
        while (vm.state.value.items.isEmpty() && guard++ < 500) advanceMillis(50)
        assertTrue("應該會生成物品", vm.state.value.items.isNotEmpty())
    }

    private fun GameViewModel.slotForFrontItem(correct: Boolean): Int {
        val s = state.value
        val front = s.items.maxBy { it.y }
        val right = s.bins.indexOf(front.type.category)
        return if (correct) right else s.bins.indices.first { it != right }
    }

    private fun TestScope.sortNext(vm: GameViewModel, correct: Boolean) {
        awaitItem(vm)
        vm.sort(vm.slotForFrontItem(correct))
        runCurrent()
    }

    /** 什麼都不做,讓物品掉過分類線直到沒命。 */
    private fun TestScope.letEverythingFall(vm: GameViewModel) {
        advanceMillis(60_000)
        assertEquals(Phase.GameOver, vm.state.value.phase)
    }

    // ---- 初始狀態 ----

    @Test
    fun `starts on the menu with the saved settings and the matching leaderboard`() = runTest(scheduler) {
        settingsStore = FakeSettingsStore(GameSettings(soundOn = false, difficulty = Difficulty.EASY))
        scores = FakeScoreStore(mapOf(Difficulty.EASY to listOf(5), Difficulty.NORMAL to listOf(99)))
        val vm = viewModel()

        assertEquals(Screen.Start, vm.screen.value)
        assertEquals(Difficulty.EASY, vm.settings.value.difficulty)
        assertFalse(sound.enabled)
        assertEquals(listOf(5), vm.topScores.value)
    }

    @Test
    fun `settings screen opens and closes`() = runTest(scheduler) {
        val vm = viewModel()
        vm.openSettings()
        assertEquals(Screen.Settings, vm.screen.value)
        vm.closeSettings()
        assertEquals(Screen.Start, vm.screen.value)
    }

    // ---- 遊戲迴圈 ----

    @Test
    fun `starting a game switches to play and the loop moves the belt`() = runTest(scheduler) {
        val vm = viewModel()
        vm.startGame()
        runCurrent()
        assertEquals(Screen.Play, vm.screen.value)
        assertEquals(0f, vm.state.value.beltOffset, 0f)

        advanceMillis(1_000)
        assertTrue(vm.state.value.beltOffset > 0f)
        assertEquals(Phase.Playing, vm.state.value.phase)
    }

    @Test
    fun `pausing freezes the game and resuming continues it`() = runTest(scheduler) {
        val vm = viewModel()
        vm.startGame()
        advanceMillis(1_000)

        vm.pause()
        val frozenAt = vm.state.value.beltOffset
        assertEquals(Phase.Paused, vm.state.value.phase)
        advanceMillis(1_000)
        assertEquals(frozenAt, vm.state.value.beltOffset, 0f)

        vm.resume()
        advanceMillis(500)
        assertEquals(Phase.Playing, vm.state.value.phase)
        assertTrue(vm.state.value.beltOffset > frozenAt)
    }

    @Test
    fun `a long gap between frames is capped so items do not teleport`() = runTest(scheduler) {
        val vm = viewModel()
        vm.startGame()
        advanceMillis(100)
        val before = vm.state.value.beltOffset

        clockSkewNanos += 10_000_000_000L // 這一格 frame 之前,系統時鐘多走了 10 秒
        advanceMillis(16)

        val moved = vm.state.value.beltOffset - before
        val cap = GameEngine.beltSpeed(1) * GameViewModel.MAX_DT
        assertEquals(cap, moved, 1e-4f)
    }

    @Test
    fun `going back to the menu stops the loop and resets the game`() = runTest(scheduler) {
        val vm = viewModel()
        vm.startGame()
        advanceMillis(1_000)

        vm.backToMenu()
        assertEquals(Screen.Start, vm.screen.value)
        assertEquals(0f, vm.state.value.beltOffset, 0f)
        assertTrue(vm.state.value.items.isEmpty())

        advanceMillis(2_000)
        assertEquals(0f, vm.state.value.beltOffset, 0f)
    }

    // ---- 遊戲結束與排行榜 ----

    @Test
    fun `finishing a game submits the score once and flags a new record`() = runTest(scheduler) {
        val vm = viewModel()
        vm.startGame()
        sortNext(vm, correct = true)
        sortNext(vm, correct = true)
        assertEquals(20, vm.state.value.score)

        letEverythingFall(vm)

        assertEquals(Screen.GameOver, vm.screen.value)
        assertEquals(listOf(20 to Difficulty.NORMAL), scores.submissions)
        assertTrue(vm.state.value.newRecord)
        assertEquals(listOf(20), vm.topScores.value)
        assertTrue(GameEvent.GameOver in sound.played)

        // 迴圈已經停了,不會重複送出分數。
        advanceMillis(5_000)
        assertEquals(1, scores.submissions.size)
    }

    @Test
    fun `a score below the existing best is not flagged as a record`() = runTest(scheduler) {
        scores = FakeScoreStore(mapOf(Difficulty.NORMAL to listOf(500)))
        val vm = viewModel()
        vm.startGame()
        sortNext(vm, correct = true)

        letEverythingFall(vm)

        assertFalse(vm.state.value.newRecord)
        assertEquals(listOf(500, 10), vm.topScores.value)
    }

    @Test
    fun `three wrong sorts end the game and play the matching sounds and events`() = runTest(scheduler) {
        val vm = viewModel()
        val events = mutableListOf<GameEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(scheduler)) { vm.events.collect { events += it } }

        vm.startGame()
        repeat(GameEngine.START_LIVES) { sortNext(vm, correct = false) }

        val expected = List(GameEngine.START_LIVES) { GameEvent.Wrong } + GameEvent.GameOver
        assertEquals(expected, events)
        assertEquals(expected, sound.played)
        assertEquals(Screen.GameOver, vm.screen.value)
        assertEquals(0, vm.state.value.lives)
    }

    @Test
    fun `the score goes to the difficulty the game started on`() = runTest(scheduler) {
        val vm = viewModel()
        vm.updateSettings { it.copy(difficulty = Difficulty.HARD) }
        vm.startGame()
        // 即使中途(例如程式其他地方)改了設定,這局還是算在困難榜。
        vm.updateSettings { it.copy(difficulty = Difficulty.EASY) }

        letEverythingFall(vm)

        assertEquals(Difficulty.HARD, scores.submissions.single().second)
    }

    @Test
    fun `playing again after game over starts from a clean state`() = runTest(scheduler) {
        val vm = viewModel()
        vm.startGame()
        sortNext(vm, correct = true)
        letEverythingFall(vm)
        assertEquals(Screen.GameOver, vm.screen.value)

        vm.startGame()
        runCurrent()

        assertEquals(Screen.Play, vm.screen.value)
        assertEquals(0, vm.state.value.score)
        assertEquals(GameEngine.START_LIVES, vm.state.value.lives)
        assertFalse(vm.state.value.newRecord)
        advanceMillis(500)
        assertEquals(Phase.Playing, vm.state.value.phase)
    }

    // ---- 設定與清除排行榜 ----

    @Test
    fun `updating settings saves them and applies sound and leaderboard immediately`() = runTest(scheduler) {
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
    fun `clearing scores empties the leaderboard`() = runTest(scheduler) {
        scores = FakeScoreStore(mapOf(Difficulty.NORMAL to listOf(10)))
        val vm = viewModel()
        assertEquals(listOf(10), vm.topScores.value)

        vm.clearScores()

        assertEquals(1, scores.clearCount)
        assertEquals(emptyList<Int>(), vm.topScores.value)
    }

    // ---- 生命週期 ----

    @Test
    fun `clearing the view model releases the sound player`() = runTest(scheduler) {
        val store = ViewModelStore()
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = viewModel() as T
        }
        ViewModelProvider(store, factory)[GameViewModel::class.java]
        assertFalse(sound.released)

        store.clear()

        assertTrue(sound.released)
    }
}
