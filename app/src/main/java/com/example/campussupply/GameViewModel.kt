package com.example.campussupply

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.campussupply.data.GameSettings
import com.example.campussupply.data.ScoreRepository
import com.example.campussupply.data.ScoreStore
import com.example.campussupply.data.SettingsRepository
import com.example.campussupply.data.SettingsStore
import com.example.campussupply.data.SoundEffects
import com.example.campussupply.data.SoundPlayer
import com.example.campussupply.data.gamePreferences
import com.example.campussupply.game.GameEngine
import com.example.campussupply.game.GameEvent
import com.example.campussupply.game.GameState
import com.example.campussupply.game.Phase
import com.example.campussupply.game.Skill
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

enum class Screen { Start, Play, GameOver, Settings }

/**
 * 畫面狀態與遊戲進度。這裡沒有自己的計時器:時間由 UI 層用 frame clock 呼叫 [tick] 推進,
 * 所以測試只要直接呼叫 `tick(dt)`,不需要虛擬時間或協程。
 * 外部依賴(儲存、音效)都從建構子注入,正式環境由 [factory] 組裝,單元測試則換成假物件。
 */
class GameViewModel(
    private val scores: ScoreStore,
    private val settingsStore: SettingsStore,
    private val sound: SoundEffects,
    private val engine: GameEngine = GameEngine(),
) : ViewModel() {

    private val _settings = MutableStateFlow(settingsStore.load())
    val settings: StateFlow<GameSettings> = _settings.asStateFlow()

    init {
        sound.enabled = _settings.value.soundOn
    }

    /** 這一局開始時的難度。設定頁只能在主選單開啟,但還是記下來,確保分數記到正確的排行榜。 */
    private var gameDifficulty = _settings.value.difficulty

    private val _screen = MutableStateFlow(Screen.Start)
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    private val _state = MutableStateFlow(engine.snapshot())
    val state: StateFlow<GameState> = _state.asStateFlow()

    private val _topScores = MutableStateFlow(scores.topScores(_settings.value.difficulty))
    val topScores: StateFlow<List<Int>> = _topScores.asStateFlow()

    /** 給 UI 做觸覺回饋等一次性效果。 */
    private val _events = MutableSharedFlow<GameEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<GameEvent> = _events.asSharedFlow()

    fun startGame() {
        gameDifficulty = _settings.value.difficulty
        engine.difficulty = gameDifficulty
        engine.reset()
        publish(emptyList())
        _screen.value = Screen.Play
    }

    fun sort(slot: Int) = publish(engine.sort(slot))

    fun useSkill(skill: Skill) = publish(engine.useSkill(skill))

    fun pause() {
        engine.pause()
        publish(emptyList())
    }

    fun resume() {
        engine.resume()
        publish(emptyList())
    }

    fun backToMenu() {
        engine.reset()
        publish(emptyList())
        _topScores.value = scores.topScores(_settings.value.difficulty)
        _screen.value = Screen.Start
    }

    fun openSettings() {
        _screen.value = Screen.Settings
    }

    fun closeSettings() {
        _screen.value = Screen.Start
    }

    /** 套用並儲存新的設定。難度改變時,主選單的排行榜也跟著換成該難度的。 */
    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        val updated = transform(_settings.value)
        _settings.value = updated
        settingsStore.save(updated)
        sound.enabled = updated.soundOn
        _topScores.value = scores.topScores(updated.difficulty)
    }

    fun clearScores() {
        scores.clearAll()
        _topScores.value = scores.topScores(_settings.value.difficulty)
    }

    /**
     * 推進遊戲 [dtSeconds] 秒。由 UI 層的 frame clock 每個畫面更新呼叫一次(見 `ui/GameLoop.kt`),
     * 所以畫面在背景、暫停或不在遊玩畫面時不會有任何空轉。
     */
    fun tick(dtSeconds: Float) {
        if (_screen.value != Screen.Play) return
        // 限制單次 dt,避免切到背景再回來、或卡頓之後物品瞬間飛過去。
        publish(engine.update(dtSeconds.coerceIn(0f, MAX_DT)))
    }

    private fun publish(events: List<GameEvent>) {
        events.forEach {
            sound.play(it)
            _events.tryEmit(it)
        }
        var snapshot = engine.snapshot()
        if (snapshot.phase == Phase.GameOver && _screen.value == Screen.Play) {
            snapshot = finishGame(snapshot)
        }
        _state.value = snapshot
    }

    /** 結束這一局:把分數記進該難度的排行榜、切到結束畫面。回傳帶有破紀錄旗標的快照。 */
    private fun finishGame(finalState: GameState): GameState {
        val record = scores.submit(finalState.score, gameDifficulty)
        _topScores.value = scores.topScores(gameDifficulty)
        _screen.value = Screen.GameOver
        return finalState.copy(newRecord = record)
    }

    override fun onCleared() {
        sound.release()
    }

    companion object {
        /** 單次 [tick] 最多推進的秒數。 */
        const val MAX_DT = 0.05f

        /** 正式環境的組裝方式:用 SharedPreferences 與 ToneGenerator 的實作。 */
        fun factory(application: Application): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val prefs = gamePreferences(application)
                GameViewModel(
                    scores = ScoreRepository(prefs),
                    settingsStore = SettingsRepository(prefs),
                    sound = SoundPlayer(),
                )
            }
        }
    }
}
