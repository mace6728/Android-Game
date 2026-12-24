package com.example.campussupply

import android.app.Application
import android.media.AudioManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import com.example.campussupply.ui.ItemGuideScreen
import com.example.campussupply.ui.LevelResultScreen
import com.example.campussupply.ui.LevelSelectScreen
import com.example.campussupply.ui.LocalTapSound
import com.example.campussupply.ui.Localized
import com.example.campussupply.ui.SettingsScreen
import com.example.campussupply.ui.StartScreen
import com.example.campussupply.ui.rememberReduceMotion
import com.example.campussupply.ui.play.PlayScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // 音量鍵調整的是遊戲的媒體音量,而不是鈴聲音量。
        volumeControlStream = AudioManager.STREAM_MUSIC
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
    val reduceMotion = rememberReduceMotion()

    // 離開 App(或鎖屏)時自動暫停,避免物品在背景掉光。
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        if (vm.screen.value == Screen.Play) vm.pauseFromBackground()
    }

    // 背景音樂只在 App 看得到時播放:切到其他 App 或鎖屏就暫停,回來再繼續。
    LifecycleEventEffect(Lifecycle.Event.ON_START) { vm.onAppForeground() }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { vm.onAppBackground() }

    // 只有「正在遊玩」時才推進遊戲;暫停、結束或在其他畫面時迴圈完全停止。
    GameLoop(
        running = screen == Screen.Play && state.phase == Phase.Playing,
        onFrame = vm::tick,
    )

    Localized(settings.language) {
        CompositionLocalProvider(LocalTapSound provides vm::playTap) {
            // Android 16 起,平板與折疊機會忽略 Manifest 的「固定直向」;寬螢幕時把畫面限制在手機寬度並置中,
            // 不讓輸送帶和按鈕被拉成整個螢幕寬。
            Box(Modifier.fillMaxSize().background(Cream), contentAlignment = Alignment.TopCenter) {
                Box(Modifier.widthIn(max = MAX_CONTENT_WIDTH).fillMaxWidth().fillMaxHeight()) {
                    AnimatedContent(
                        targetState = screen,
                        transitionSpec = { screenTransition(initialState, targetState, reduceMotion) },
                        label = "screen",
                    ) { shown ->
                    when (shown) {
                        Screen.Start -> StartScreen(
                            topScores = topScores,
                            difficulty = settings.difficulty,
                            progress = progress,
                            globalBoard = globalBoard,
                            onCampaign = vm::openLevelSelect,
                            onEndless = vm::startGame,
                            onSettings = vm::openSettings,
                            onItemGuide = vm::openItemGuide,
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

                        Screen.ItemGuide -> {
                            BackHandler(onBack = vm::closeItemGuide)
                            ItemGuideScreen(progress = progress, onBack = vm::closeItemGuide)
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
                                    // 結束動畫播到一半按返回:直接看結算頁。
                                    Phase.GameOver, Phase.Won -> vm.showResult()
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
                                onFinished = vm::showResult,
                            )
                        }

                        Screen.GameOver -> GameOverScreen(
                            state = state,
                            reduceMotion = reduceMotion,
                            topScores = topScores,
                            difficulty = settings.difficulty,
                            onRetry = vm::startGame,
                            onMenu = vm::backToMenu,
                        )

                        Screen.LevelResult -> {
                            BackHandler(onBack = vm::leaveLevel)
                            LevelResultScreen(
                                state = state,
                                reduceMotion = reduceMotion,
                                onStar = vm::playStarSound,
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
    }
}

private val MAX_CONTENT_WIDTH = 640.dp

/**
 * 換頁動畫:一般換頁淡入淡出;一局結束後的結算頁從下方滑上來,接在遊玩畫面的結束動畫後面。
 * 系統關閉動畫時直接切換。
 */
private fun screenTransition(from: Screen, to: Screen, reduceMotion: Boolean): ContentTransform {
    if (reduceMotion) return EnterTransition.None togetherWith ExitTransition.None
    val toResult = from == Screen.Play && (to == Screen.GameOver || to == Screen.LevelResult)
    return if (toResult) {
        (fadeIn(tween(RESULT_IN_MS, delayMillis = 60)) + slideInVertically(tween(RESULT_IN_MS)) { it / 6 }) togetherWith
            fadeOut(tween(FADE_MS))
    } else {
        fadeIn(tween(FADE_MS)) togetherWith fadeOut(tween(FADE_MS))
    }
}

private const val FADE_MS = 200
private const val RESULT_IN_MS = 380
