package com.example.campussupply

import com.example.campussupply.data.GlobalBoard
import com.example.campussupply.data.GlobalEntry
import com.example.campussupply.data.NoGlobalScores
import com.example.campussupply.game.Difficulty
import com.example.campussupply.game.Phase
import com.example.campussupply.game.GameEngine
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** 全球排行榜(Firebase)和 ViewModel 的串接。雲端用假物件,viewModelScope 用立即執行的測試 dispatcher。 */
@OptIn(ExperimentalCoroutinesApi::class)
class GlobalLeaderboardViewModelTest {

    private val cloud = FakeGlobalScores()
    private val cloudErrors = mutableListOf<String>()
    private val settingsStore = FakeSettingsStore()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(global: com.example.campussupply.data.GlobalScores = cloud) = GameViewModel(
        scores = FakeScoreStore(),
        campaign = FakeCampaignStore(),
        settingsStore = settingsStore,
        sound = FakeSound(),
        analytics = FakeAnalytics(),
        engine = GameEngine(Random(42)),
        globalScores = global,
        logCloudError = { message, _ -> cloudErrors += message },
    )

    /** 玩一局無盡模式,一直分錯直到結束。 */
    private fun GameViewModel.playEndlessUntilOver() {
        startGame()
        var guard = 0
        while (state.value.phase == Phase.Playing && guard++ < 10_000) {
            val s = state.value
            val front = s.items.maxByOrNull { it.y }
            if (front == null) {
                tick(0.016f)
                continue
            }
            // 先答對兩件拿點分數,之後一直分錯。
            val right = s.bins.indexOf(front.type.category)
            sort(if (s.sorted < 2) right else s.bins.indices.first { it != right })
        }
        showResult() // UI 的結束動畫播完
        assertEquals(Screen.GameOver, screen.value)
    }

    @Test
    fun withoutFirebase_boardIsUnavailable() {
        val vm = viewModel(NoGlobalScores)
        assertEquals(GlobalBoard.Unavailable, vm.globalBoard.value)
        vm.refreshGlobalBoard()
        assertEquals(GlobalBoard.Unavailable, vm.globalBoard.value)
    }

    @Test
    fun loadsBoardOnStart() {
        cloud.board[Difficulty.NORMAL] = listOf(GlobalEntry("Player AAAA", 500, isMe = false))
        val vm = viewModel()
        assertEquals(GlobalBoard.Ready(cloud.board.getValue(Difficulty.NORMAL)), vm.globalBoard.value)
    }

    @Test
    fun endlessGameOver_submitsScoreForThatDifficulty_andRefreshes() {
        val vm = viewModel()
        vm.playEndlessUntilOver()
        val score = vm.state.value.score
        assertTrue("應該有得分", score > 0)
        assertEquals(listOf(score to Difficulty.NORMAL), cloud.submitted)
        val board = vm.globalBoard.value as GlobalBoard.Ready
        assertTrue(board.entries.single().isMe)
    }

    @Test
    fun changingDifficulty_reloadsThatDifficultysBoard() {
        cloud.board[Difficulty.HARD] = listOf(GlobalEntry("Player HARD", 900, isMe = false))
        val vm = viewModel()
        vm.updateSettings { it.copy(difficulty = Difficulty.HARD) }
        assertEquals(GlobalBoard.Ready(cloud.board.getValue(Difficulty.HARD)), vm.globalBoard.value)
    }

    @Test
    fun offline_showsError_andKeepsLocalScore() {
        cloud.failing = true
        val vm = viewModel()
        assertEquals(GlobalBoard.Error, vm.globalBoard.value)

        vm.playEndlessUntilOver()
        assertEquals(GlobalBoard.Error, vm.globalBoard.value)
        assertTrue(cloudErrors.isNotEmpty())

        // 恢復連線後重試就能載入。
        cloud.failing = false
        vm.refreshGlobalBoard()
        assertTrue(vm.globalBoard.value is GlobalBoard.Ready)
    }

    @Test
    fun campaignLevels_doNotSubmitToGlobalBoard() {
        val vm = viewModel()
        vm.startLevel(1)
        vm.beginLevel()
        var guard = 0
        while (vm.state.value.phase == Phase.Playing && guard++ < 100_000) vm.tick(0.016f)
        vm.showResult()
        assertEquals(Screen.LevelResult, vm.screen.value)
        assertTrue(cloud.submitted.isEmpty())
    }
}
