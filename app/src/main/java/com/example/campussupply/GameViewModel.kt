package com.example.campussupply

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.campussupply.data.CampaignRepository
import com.example.campussupply.data.GameSettings
import com.example.campussupply.data.ScoreRepository
import com.example.campussupply.data.SettingsRepository
import com.example.campussupply.data.SoundPlayer
import com.example.campussupply.game.CampaignProgress
import com.example.campussupply.game.GameEngine
import com.example.campussupply.game.GameEvent
import com.example.campussupply.game.GameState
import com.example.campussupply.game.LevelDef
import com.example.campussupply.game.Levels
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

enum class Screen { Start, LevelSelect, Play, GameOver, LevelResult, Settings }

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val engine = GameEngine()
    private val scores = ScoreRepository(application)
    private val campaign = CampaignRepository(application)
    private val settingsRepo = SettingsRepository(application)

    private val _settings = MutableStateFlow(settingsRepo.load())
    val settings: StateFlow<GameSettings> = _settings.asStateFlow()

    private val sound = SoundPlayer().also { it.enabled = _settings.value.soundOn }

    /** 這一局開始時的難度。設定頁只能在主選單開啟,但還是記下來,確保分數記到正確的排行榜。 */
    private var gameDifficulty = _settings.value.difficulty

    /** 正在玩的關卡;無盡模式為 null。 */
    private var currentLevel: LevelDef? = null

    private val _progress = MutableStateFlow(campaign.load())
    val progress: StateFlow<CampaignProgress> = _progress.asStateFlow()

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

    /** 開始無盡模式。 */
    fun startGame() {
        currentLevel = null
        gameDifficulty = _settings.value.difficulty
        engine.difficulty = gameDifficulty
        engine.reset()
        publish(emptyList())
        _screen.value = Screen.Play
        startLoop()
    }

    fun openLevelSelect() {
        _screen.value = Screen.LevelSelect
    }

    /** 開始關卡模式的第 [number] 關(要先解鎖)。[skipIntro] 用在「再玩一次」,不用再看一次目標說明。 */
    fun startLevel(number: Int, skipIntro: Boolean = false) {
        val def = Levels.byNumber(number) ?: return
        if (!_progress.value.isUnlocked(number)) return
        currentLevel = def
        gameDifficulty = _settings.value.difficulty
        engine.difficulty = gameDifficulty
        engine.startLevel(def, ready = !skipIntro)
        publish(emptyList())
        _screen.value = Screen.Play
        startLoop()
    }

    /** 關卡開場畫面按下「開始」。 */
    fun beginLevel() {
        engine.begin()
        publish(emptyList())
    }

    fun retryLevel() {
        currentLevel?.let { startLevel(it.number, skipIntro = true) }
    }

    fun nextLevel() {
        currentLevel?.let { startLevel(it.number + 1) }
    }

    /** 離開關卡回到選關畫面(開場畫面與結果畫面都用這個)。 */
    fun leaveLevel() {
        loop?.cancel()
        engine.reset()
        currentLevel = null
        publish(emptyList())
        _screen.value = Screen.LevelSelect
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
        currentLevel = null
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
        settingsRepo.save(updated)
        sound.enabled = updated.soundOn
        _topScores.value = scores.topScores(updated.difficulty)
    }

    /** 清除所有難度的排行榜,以及關卡模式的星數進度。 */
    fun clearScores() {
        scores.clearAll()
        campaign.clearAll()
        _progress.value = campaign.load()
        _topScores.value = scores.topScores(_settings.value.difficulty)
    }

    private fun startLoop() {
        loop?.cancel()
        loop = viewModelScope.launch {
            var last = System.nanoTime()
            while (true) {
                delay(FRAME_MILLIS)
                val now = System.nanoTime()
                // 限制單次 dt,避免切到背景再回來時物品瞬間飛過去。
                val dt = ((now - last) / 1_000_000_000f).coerceAtMost(MAX_DT)
                last = now
                publish(engine.update(dt))
                if (engine.snapshot().phase.isFinished) break
            }
        }
    }

    private fun publish(events: List<GameEvent>) {
        events.forEach {
            sound.play(it)
            _events.tryEmit(it)
        }
        var snapshot = engine.snapshot()
        if (snapshot.phase.isFinished && _screen.value == Screen.Play) {
            loop?.cancel()
            val def = currentLevel
            if (def != null) {
                // 關卡模式:過關才記星數;失敗不會進無盡模式的排行榜。
                if (snapshot.phase == Phase.Won) _progress.value = campaign.submit(def.number, snapshot.stars)
                _screen.value = Screen.LevelResult
            } else {
                val record = scores.submit(snapshot.score, gameDifficulty)
                _topScores.value = scores.topScores(gameDifficulty)
                snapshot = snapshot.copy(newRecord = record)
                _screen.value = Screen.GameOver
            }
        }
        _state.value = snapshot
    }

    override fun onCleared() {
        sound.release()
    }

    private val Phase.isFinished get() = this == Phase.GameOver || this == Phase.Won

    private companion object {
        const val FRAME_MILLIS = 16L
        const val MAX_DT = 0.05f
    }
}
