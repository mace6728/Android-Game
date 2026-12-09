package com.example.campussupply

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class Screen { Start, Play, GameOver, Settings }

/**
 * 遊戲迴圈與畫面狀態。所有外部依賴(儲存、音效、時鐘)都從建構子注入,
 * 正式環境由 [factory] 組裝,單元測試則換成假物件。
 *
 * @param nanoTime 單調時鐘(奈秒)。測試時換成虛擬時間,迴圈才不會依賴真實時間。
 */
class GameViewModel(
    private val scores: ScoreStore,
    private val settingsStore: SettingsStore,
    private val sound: SoundEffects,
    private val engine: GameEngine = GameEngine(),
    private val nanoTime: () -> Long = System::nanoTime,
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

    private var loop: Job? = null

    fun startGame() {
        gameDifficulty = _settings.value.difficulty
        engine.difficulty = gameDifficulty
        engine.reset()
        publish(emptyList())
        _screen.value = Screen.Play
        startLoop()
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
        loop?.cancel()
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

    private fun startLoop() {
        loop?.cancel()
        loop = viewModelScope.launch {
            var last = nanoTime()
            while (true) {
                delay(FRAME_MILLIS)
                val now = nanoTime()
                // 限制單次 dt,避免切到背景再回來時物品瞬間飛過去。
                val dt = ((now - last) / 1_000_000_000f).coerceAtMost(MAX_DT)
                last = now
                publish(engine.update(dt))
                if (engine.snapshot().phase == Phase.GameOver) break
            }
        }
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

    /** 結束這一局:停掉迴圈、把分數記進該難度的排行榜、切到結束畫面。回傳帶有破紀錄旗標的快照。 */
    private fun finishGame(finalState: GameState): GameState {
        loop?.cancel()
        val record = scores.submit(finalState.score, gameDifficulty)
        _topScores.value = scores.topScores(gameDifficulty)
        _screen.value = Screen.GameOver
        return finalState.copy(newRecord = record)
    }

    override fun onCleared() {
        sound.release()
    }

    companion object {
        const val FRAME_MILLIS = 16L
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
