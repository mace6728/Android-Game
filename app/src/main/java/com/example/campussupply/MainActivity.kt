package com.example.campussupply

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.campussupply.game.Phase
import com.example.campussupply.ui.CampusTheme
import com.example.campussupply.ui.Cream
import com.example.campussupply.ui.GameLoop
import com.example.campussupply.ui.GameOverScreen
import com.example.campussupply.ui.LevelResultScreen
import com.example.campussupply.ui.LevelSelectScreen
import com.example.campussupply.ui.Localized
import com.example.campussupply.ui.SettingsScreen
import com.example.campussupply.ui.StartScreen
import com.example.campussupply.ui.play.PlayScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CampusTheme { CampusApp() }
        }
    }
}

@Composable
fun CampusApp(
    vm: GameViewModel = viewModel(
        factory = GameViewModel.factory(LocalContext.current.applicationContext as Application),
    ),
) {
    val screen by vm.screen.collectAsStateWithLifecycle()
    val state by vm.state.collectAsStateWithLifecycle()
    val topScores by vm.topScores.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val progress by vm.progress.collectAsStateWithLifecycle()
    val globalBoard by vm.globalBoard.collectAsStateWithLifecycle()

    // 離開 App(或鎖屏)時自動暫停,避免物品在背景掉光。
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        if (vm.screen.value == Screen.Play) vm.pauseFromBackground()
    }

    // 只有「正在遊玩」時才推進遊戲;暫停、結束或在其他畫面時迴圈完全停止。
    GameLoop(
        running = screen == Screen.Play && state.phase == Phase.Playing,
        onFrame = vm::tick,
    )

    Localized(settings.language) {
        // Android 16 起,平板與折疊機會忽略 Manifest 的「固定直向」;寬螢幕時把畫面限制在手機寬度並置中,
        // 不讓輸送帶和按鈕被拉成整個螢幕寬。
        Box(Modifier.fillMaxSize().background(Cream), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.widthIn(max = MAX_CONTENT_WIDTH).fillMaxWidth().fillMaxHeight()) {
                when (screen) {
                    Screen.Start -> StartScreen(
                        topScores = topScores,
                        difficulty = settings.difficulty,
                        progress = progress,
                        globalBoard = globalBoard,
                        onCampaign = vm::openLevelSelect,
                        onEndless = vm::startGame,
                        onSettings = vm::openSettings,
                        onRefreshGlobal = vm::refreshGlobalBoard,
                    )

                    Screen.LevelSelect -> {
                        BackHandler(onBack = vm::backToMenu)
                        LevelSelectScreen(
                            progress = progress,
                            onPick = { vm.startLevel(it) },
                            onBack = vm::backToMenu,
                        )
                    }

                    Screen.Settings -> {
                        BackHandler(onBack = vm::closeSettings)
                        SettingsScreen(
                            settings = settings,
                            onChange = vm::updateSettings,
                            onClearScores = vm::clearScores,
                            onBack = vm::closeSettings,
                        )
                    }

                    Screen.Play -> {
                        BackHandler {
                            when (state.phase) {
                                Phase.Paused -> vm.resume()
                                // 關卡開場畫面按返回 = 放棄這一關,回選關。
                                Phase.Ready -> vm.leaveLevel()
                                else -> vm.pause()
                            }
                        }
                        PlayScreen(
                            state = state,
                            events = vm.events,
                            settings = settings,
                            bestScore = topScores.firstOrNull() ?: 0,
                            onSort = vm::sort,
                            onSkill = vm::useSkill,
                            onPause = vm::pause,
                            onResume = vm::resume,
                            onMenu = vm::backToMenu,
                            onBegin = vm::beginLevel,
                            onLeaveLevel = vm::leaveLevel,
                        )
                    }

                    Screen.GameOver -> GameOverScreen(
                        state = state,
                        topScores = topScores,
                        difficulty = settings.difficulty,
                        onRetry = vm::startGame,
                        onMenu = vm::backToMenu,
                    )

                    Screen.LevelResult -> {
                        BackHandler(onBack = vm::leaveLevel)
                        LevelResultScreen(
                            state = state,
                            onNext = vm::nextLevel,
                            onRetry = vm::retryLevel,
                            onSelect = vm::leaveLevel,
                        )
                    }
                }
            }
        }
    }
}

private val MAX_CONTENT_WIDTH = 640.dp
