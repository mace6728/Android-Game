package com.example.campussupply

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.campussupply.data.AnalyticsEvent
import com.example.campussupply.data.GameSettings
import com.example.campussupply.data.ScoreRepository
import com.example.campussupply.data.SettingsRepository
import com.example.campussupply.data.SoundPlayer
import com.example.campussupply.data.createAnalytics
import com.example.campussupply.game.GameEngine
import com.example.campussupply.game.GameEvent
import com.example.campussupply.game.GameState
import com.example.campussupply.game.ItemType
import com.example.campussupply.game.Phase
import com.example.campussupply.game.Skill
import com.example.campussupply.game.SortResult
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

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val engine = GameEngine()
    private val scores = ScoreRepository(application)
    private val settingsRepo = SettingsRepository(application)

    private val _settings = MutableStateFlow(settingsRepo.load())
    val settings: StateFlow<GameSettings> = _settings.asStateFlow()

    private val sound = SoundPlayer().also { it.enabled = _settings.value.soundOn }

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

    // ---- 玩家行為分析:只記錄匿名的遊玩數據,不含任何個資 ----
    private val analytics = createAnalytics(application)

    /** 這一局實際「在玩」的秒數(暫停不算),用來算每關花多久、撐了多久。 */
    private var playSeconds = 0f
    private var pauseCount = 0
    private val skillsUsed = mutableMapOf<Skill, Int>()

    /** 分錯時被點的物品統計,結束時回報「最常搞錯的物品」,看哪個物品讓玩家困惑。 */
    private val wrongByItem = mutableMapOf<ItemType, Int>()

    init {
        analytics.setUserProperty("difficulty", _settings.value.difficulty.name.lowercase())
        analytics.setUserProperty("language", _settings.value.language.tag)
    }

    fun startGame() {
        gameDifficulty = _settings.value.difficulty
        engine.difficulty = gameDifficulty
        engine.reset()
        playSeconds = 0f
        pauseCount = 0
        skillsUsed.clear()
        wrongByItem.clear()
        analytics.log(
            AnalyticsEvent.GAME_START,
            mapOf("difficulty" to gameDifficulty.name.lowercase()),
        )
        publish(emptyList())
        _screen.value = Screen.Play
        startLoop()
    }

    fun sort(slot: Int) = publish(engine.sort(slot))

    fun useSkill(skill: Skill) {
        val events = engine.useSkill(skill)
        if (events.isNotEmpty()) {
            skillsUsed.merge(skill, 1, Int::plus)
            analytics.log(
                AnalyticsEvent.SKILL_USED,
                mapOf(
                    "skill" to skill.name.lowercase(),
                    "level" to engine.snapshot().level,
                    "lives" to engine.snapshot().lives,
                ),
            )
        }
        publish(events)
    }

    /** 玩家自己按暫停鈕或返回鍵。 */
    fun pause() = pauseGame("user")

    /** 離開 App 或鎖屏時自動暫停。和玩家主動暫停分開記,才看得出有多少人是被打斷的。 */
    fun pauseFromBackground() = pauseGame("background")

    private fun pauseGame(reason: String) {
        val snapshot = engine.snapshot()
        if (snapshot.phase == Phase.Playing) {
            pauseCount++
            analytics.log(
                AnalyticsEvent.PAUSE,
                mapOf(
                    "reason" to reason,
                    "level" to snapshot.level,
                    "play_seconds" to playSeconds.toInt(),
                ),
            )
        }
        engine.pause()
        publish(emptyList())
    }

    fun resume() {
        engine.resume()
        publish(emptyList())
    }

    fun backToMenu() {
        // 還在遊戲中就回主選單 = 中途放棄;從結算畫面回去不算。
        if (_screen.value == Screen.Play) {
            val snapshot = engine.snapshot()
            analytics.log(
                AnalyticsEvent.GAME_ABANDON,
                mapOf(
                    "level" to snapshot.level,
                    "score" to snapshot.score,
                    "play_seconds" to playSeconds.toInt(),
                    "difficulty" to gameDifficulty.name.lowercase(),
                ),
            )
        }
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
        val old = _settings.value
        val updated = transform(old)
        _settings.value = updated
        settingsRepo.save(updated)
        sound.enabled = updated.soundOn
        _topScores.value = scores.topScores(updated.difficulty)
        trackSettingChanges(old, updated)
    }

    private fun trackSettingChanges(old: GameSettings, new: GameSettings) {
        fun changed(setting: String, before: Any, after: Any) {
            if (before != after) {
                analytics.log(
                    AnalyticsEvent.SETTING_CHANGED,
                    mapOf("setting" to setting, "value" to after.toString().lowercase()),
                )
            }
        }
        changed("sound", old.soundOn, new.soundOn)
        changed("vibration", old.vibrationOn, new.vibrationOn)
        changed("screen_shake", old.screenShakeOn, new.screenShakeOn)
        changed("wrong_hint", old.wrongHintOn, new.wrongHintOn)
        changed("difficulty", old.difficulty, new.difficulty)
        changed("language", old.language.tag, new.language.tag)
        if (old.difficulty != new.difficulty) {
            analytics.setUserProperty("difficulty", new.difficulty.name.lowercase())
        }
        if (old.language != new.language) analytics.setUserProperty("language", new.language.tag)
    }

    fun clearScores() {
        analytics.log(AnalyticsEvent.SCORES_CLEARED)
        scores.clearAll()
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
                if (engine.snapshot().phase == Phase.Playing) playSeconds += dt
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
        trackProgress(events, snapshot)
        if (snapshot.phase == Phase.GameOver && _screen.value == Screen.Play) {
            loop?.cancel()
            val record = scores.submit(snapshot.score, gameDifficulty)
            _topScores.value = scores.topScores(gameDifficulty)
            snapshot = snapshot.copy(newRecord = record)
            trackGameOver(snapshot)
            _screen.value = Screen.GameOver
        }
        _state.value = snapshot
    }

    private fun trackProgress(events: List<GameEvent>, snapshot: GameState) {
        if (GameEvent.Wrong in events) {
            snapshot.lastSort?.let { wrongByItem.merge(it.item.type, 1, Int::plus) }
        }
        if (GameEvent.LevelUp in events) {
            // 每關的到達時間與當下狀態:拿來畫「關卡漏斗」,看玩家在哪一關開始流失或卡關。
            analytics.log(
                AnalyticsEvent.LEVEL_UP,
                mapOf(
                    "level" to snapshot.level,
                    "theme" to snapshot.theme.name.lowercase(),
                    "score" to snapshot.score,
                    "lives" to snapshot.lives,
                    "play_seconds" to playSeconds.toInt(),
                    "difficulty" to gameDifficulty.name.lowercase(),
                ),
            )
        }
    }

    private fun trackGameOver(snapshot: GameState) {
        // 怎麼死的:炸彈 / 分錯 / 漏接。三者的比例能直接告訴你該調哪個參數。
        val cause = when {
            snapshot.lastResult == SortResult.Missed -> "missed"
            snapshot.lastSort?.item?.isBomb == true -> "bomb"
            else -> "wrong"
        }
        val params = mutableMapOf<String, Any>(
            "score" to snapshot.score,
            "level" to snapshot.level,
            "theme" to snapshot.theme.name.lowercase(),
            "sorted" to snapshot.sorted,
            "wrong" to snapshot.wrong,
            "missed" to snapshot.missed,
            "max_combo" to snapshot.maxCombo,
            "accuracy" to snapshot.accuracy,
            "play_seconds" to playSeconds.toInt(),
            "pauses" to pauseCount,
            "freeze_used" to (skillsUsed[Skill.FREEZE] ?: 0),
            "clear_used" to (skillsUsed[Skill.CLEAR] ?: 0),
            "death_cause" to cause,
            "new_record" to if (snapshot.newRecord) 1 else 0,
            "difficulty" to gameDifficulty.name.lowercase(),
        )
        wrongByItem.maxByOrNull { it.value }?.let { params["top_wrong_item"] = it.key.name.lowercase() }
        analytics.log(AnalyticsEvent.GAME_OVER, params)
    }

    override fun onCleared() {
        sound.release()
    }

    private companion object {
        const val FRAME_MILLIS = 16L
        const val MAX_DT = 0.05f
    }
}
