package com.example.campussupply

import android.app.Application
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.campussupply.data.Analytics
import com.example.campussupply.data.AnalyticsEvent
import com.example.campussupply.data.CampaignStore
import com.example.campussupply.data.CampaignRepository
import com.example.campussupply.data.CloudServices
import com.example.campussupply.data.GlobalBoard
import com.example.campussupply.data.GlobalScores
import com.example.campussupply.data.NoGlobalScores
import com.example.campussupply.data.createGlobalScores
import com.example.campussupply.data.GameSettings
import com.example.campussupply.data.ScoreRepository
import com.example.campussupply.data.ScoreStore
import com.example.campussupply.data.SettingsRepository
import com.example.campussupply.data.SettingsStore
import com.example.campussupply.data.BackgroundMusic
import com.example.campussupply.data.MusicPlayer
import com.example.campussupply.data.NoMusic
import com.example.campussupply.data.Sfx
import com.example.campussupply.data.SoundEffects
import com.example.campussupply.data.SoundPlayer
import com.example.campussupply.data.gamePreferences
import com.example.campussupply.data.createAnalytics
import com.example.campussupply.game.CampaignProgress
import com.example.campussupply.game.GameEngine
import com.example.campussupply.game.GameEvent
import com.example.campussupply.game.GameState
import com.example.campussupply.game.ItemType
import com.example.campussupply.game.LevelDef
import com.example.campussupply.game.Levels
import com.example.campussupply.game.Phase
import com.example.campussupply.game.Skill
import com.example.campussupply.game.SortResult
import com.example.campussupply.game.Difficulty
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

enum class Screen { Start, LevelSelect, Play, GameOver, LevelResult, Settings, ItemGuide }

/**
 * 畫面狀態與遊戲進度。這裡沒有自己的計時器:時間由 UI 層用 frame clock 呼叫 [tick] 推進,
 * 所以測試只要直接呼叫 `tick(dt)`,不需要虛擬時間或協程。
 * 外部依賴(儲存、音效、行為分析)都從建構子注入,正式環境由 [factory] 組裝,單元測試則換成假物件。
 */
class GameViewModel(
    private val scores: ScoreStore,
    private val campaign: CampaignStore,
    private val settingsStore: SettingsStore,
    private val sound: SoundEffects,
    private val analytics: Analytics,
    private val engine: GameEngine = GameEngine(),
    private val globalScores: GlobalScores = NoGlobalScores,
    /** 雲端操作失敗時的紀錄方式;單元測試沒有 android.util.Log,所以可以換掉。 */
    private val logCloudError: (String, Throwable) -> Unit = { message, e -> Log.w(TAG, message, e) },
    private val music: BackgroundMusic = NoMusic,
) : ViewModel() {

    private val _settings = MutableStateFlow(settingsStore.load())
    val settings: StateFlow<GameSettings> = _settings.asStateFlow()

    init {
        sound.enabled = _settings.value.soundOn
        music.enabled = _settings.value.musicOn
    }

    /** 這一局開始時的難度。設定頁只能在主選單開啟,但還是記下來,確保分數記到正確的排行榜。 */
    private var gameDifficulty = _settings.value.difficulty

    /** 正在玩的關卡;無盡模式為 null。 */
    private var currentLevel: LevelDef? = null

    /**
     * 這一局結束後要去的結果畫面;還在玩時是 null。
     * 分數、星數在結束那一刻就存好,但畫面先停在遊玩畫面播結束動畫,UI 播完再呼叫 [showResult] 才切過去。
     */
    private var resultScreen: Screen? = null

    private val _progress = MutableStateFlow(campaign.load())
    val progress: StateFlow<CampaignProgress> = _progress.asStateFlow()

    private val _screen = MutableStateFlow(Screen.Start)
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    private val _state = MutableStateFlow(engine.snapshot())
    val state: StateFlow<GameState> = _state.asStateFlow()

    private val _topScores = MutableStateFlow(scores.topScores(_settings.value.difficulty))
    val topScores: StateFlow<List<Int>> = _topScores.asStateFlow()

    /** 無盡模式的全球排行榜(Firebase);沒有設定 Firebase 時一直是 [GlobalBoard.Unavailable]。 */
    private val _globalBoard = MutableStateFlow<GlobalBoard>(
        if (globalScores.enabled) GlobalBoard.Loading else GlobalBoard.Unavailable,
    )
    val globalBoard: StateFlow<GlobalBoard> = _globalBoard.asStateFlow()
    private var globalJob: Job? = null

    /** 給 UI 做觸覺回饋等一次性效果。 */
    private val _events = MutableSharedFlow<GameEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<GameEvent> = _events.asSharedFlow()

    // ---- 玩家行為分析:只記錄匿名的遊玩數據,不含任何個資 ----
    /** 這一局實際「在玩」的秒數(暫停不算),用來算每關花多久、撐了多久。 */
    private var playSeconds = 0f
    private var pauseCount = 0
    private val skillsUsed = mutableMapOf<Skill, Int>()

    /** 分錯時被點的物品統計,結束時回報「最常搞錯的物品」,看哪個物品讓玩家困惑。 */
    private val wrongByItem = mutableMapOf<ItemType, Int>()

    init {
        analytics.setUserProperty("difficulty", _settings.value.difficulty.name.lowercase())
        analytics.setUserProperty("language", _settings.value.language.tag)
        refreshGlobalBoard()
    }

    /** 開始無盡模式。 */
    fun startGame() {
        currentLevel = null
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
        resultScreen = null
        publish(emptyList())
        _screen.value = Screen.Play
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
        playSeconds = 0f
        resultScreen = null
        publish(emptyList())
        _screen.value = Screen.Play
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
        engine.reset()
        currentLevel = null
        publish(emptyList())
        _screen.value = Screen.LevelSelect
    }

    fun sort(slot: Int) = publish(engine.sort(slot))

    /** 結算頁的星星一顆顆出現時,每顆配一個音效;第 [index] 顆(從 0 起算)音高一顆比一顆高。 */
    fun playStarSound(index: Int = 0) = sound.play(Sfx.STAR, 1f + STAR_PITCH_STEP * index)

    /** 按鈕、開關等介面點擊聲(跟著「音效」設定)。 */
    fun playTap() = sound.play(Sfx.TAP)

    /** App 回到前景:繼續播背景音樂。 */
    fun onAppForeground() {
        music.foreground = true
    }

    /** App 進入背景(切走、鎖屏):暫停背景音樂。 */
    fun onAppBackground() {
        music.foreground = false
    }

    /** 遊玩畫面的結束動畫播完(或玩家按返回略過)後,切到這一局的結果畫面。 */
    fun showResult() {
        val target = resultScreen ?: return
        if (_screen.value == Screen.Play) _screen.value = target
    }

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
        publish(events, skill)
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
        if (_screen.value == Screen.Play && currentLevel == null) {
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

    fun openItemGuide() {
        _screen.value = Screen.ItemGuide
    }

    fun closeItemGuide() {
        _screen.value = Screen.Start
    }

    /** 套用並儲存新的設定。難度改變時,主選單的排行榜也跟著換成該難度的。 */
    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        val old = _settings.value
        val updated = transform(old)
        _settings.value = updated
        settingsStore.save(updated)
        sound.enabled = updated.soundOn
        music.enabled = updated.musicOn
        _topScores.value = scores.topScores(updated.difficulty)
        trackSettingChanges(old, updated)
        if (old.difficulty != updated.difficulty) refreshGlobalBoard()
    }

    /** 重新載入目前難度的全球排行榜。 */
    fun refreshGlobalBoard() {
        if (!globalScores.enabled) return
        launchGlobal { }
    }

    /** 上傳無盡模式的分數(只在比雲端紀錄高時才會寫入),完成後重新整理排行榜。 */
    private fun submitGlobalScore(score: Int, difficulty: Difficulty) {
        if (!globalScores.enabled || score <= 0) return
        launchGlobal {
            try {
                globalScores.submit(score, difficulty)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // 離線等情況:本機紀錄已經存好,只是這次沒上傳到雲端。
                logCloudError("Submitting global score failed", e)
            }
        }
    }

    /** 取消上一個雲端工作,先做 [before],再載入目前難度的排行榜。 */
    private fun launchGlobal(before: suspend () -> Unit) {
        globalJob?.cancel()
        _globalBoard.value = GlobalBoard.Loading
        globalJob = viewModelScope.launch {
            before()
            _globalBoard.value = try {
                GlobalBoard.Ready(globalScores.top(_settings.value.difficulty))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logCloudError("Loading global leaderboard failed", e)
                GlobalBoard.Error
            }
        }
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
        changed("music", old.musicOn, new.musicOn)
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

    /** 清除所有難度的排行榜,以及關卡模式的星數進度。 */
    fun clearScores() {
        analytics.log(AnalyticsEvent.SCORES_CLEARED)
        scores.clearAll()
        campaign.clearAll()
        _progress.value = campaign.load()
        _topScores.value = scores.topScores(_settings.value.difficulty)
    }

    /**
     * 推進遊戲 [dtSeconds] 秒。由 UI 層的 frame clock 每個畫面更新呼叫一次(見 `ui/GameLoop.kt`),
     * 所以畫面在背景、暫停或不在遊玩畫面時不會有任何空轉。
     */
    fun tick(dtSeconds: Float) {
        if (_screen.value != Screen.Play) return
        // 限制單次 dt,避免切到背景再回來、或卡頓之後物品瞬間飛過去。
        val dt = dtSeconds.coerceIn(0f, MAX_DT)
        if (engine.snapshot().phase == Phase.Playing) playSeconds += dt
        publish(engine.update(dt))
    }

    /** [skill]:這批事件是哪個技能觸發的(凍結與清場的音效不同)。 */
    private fun publish(events: List<GameEvent>, skill: Skill? = null) {
        // 已經結算、正在播結束動畫:保留結算時的快照(含破紀錄旗標),不再被之後的 tick 蓋掉。
        if (resultScreen != null && engine.snapshot().phase.isFinished) return
        events.forEach { _events.tryEmit(it) }
        var snapshot = engine.snapshot()
        trackProgress(events, snapshot)
        if (snapshot.phase.isFinished && _screen.value == Screen.Play && resultScreen == null) {
            snapshot = finishGame(snapshot)
        }
        soundsFor(events, snapshot, skill).forEach { sound.play(it) }
        _state.value = snapshot
    }

    /**
     * 結束這一局。關卡模式:過關才記星數,失敗不會進無盡模式的排行榜,結果畫面是關卡結果。
     * 無盡模式:把分數記進該難度的排行榜,結果畫面是結束畫面。回傳帶有破紀錄旗標的快照。
     * 這裡只決定要去哪個畫面,真正切換等 UI 的結束動畫播完呼叫 [showResult]。
     */
    private fun finishGame(finalState: GameState): GameState {
        val def = currentLevel
        if (def != null) {
            if (finalState.phase == Phase.Won) _progress.value = campaign.submit(def.number, finalState.stars)
            resultScreen = Screen.LevelResult
            return finalState
        }
        val record = scores.submit(finalState.score, gameDifficulty)
        _topScores.value = scores.topScores(gameDifficulty)
        val finished = finalState.copy(newRecord = record)
        trackGameOver(finished)
        submitGlobalScore(finished.score, gameDifficulty)
        resultScreen = Screen.GameOver
        return finished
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

    private val Phase.isFinished get() = this == Phase.GameOver || this == Phase.Won

    override fun onCleared() {
        sound.release()
        music.release()
    }

    companion object {
        private const val TAG = "GameViewModel"

        /** 單次 [tick] 最多推進的秒數。 */
        const val MAX_DT = 0.05f

        /** 結算頁每多一顆星,音高往上調的比例(約一個全音)。 */
        const val STAR_PITCH_STEP = 0.12f

        /** 正式環境的組裝方式:SharedPreferences、SoundPool、MediaPlayer,有 Firebase 設定檔時再加上雲端服務。 */
        fun factory(application: Application): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val prefs = gamePreferences(application)
                val cloud = CloudServices(application)
                GameViewModel(
                    scores = ScoreRepository(prefs),
                    campaign = CampaignRepository(prefs),
                    settingsStore = SettingsRepository(prefs),
                    sound = SoundPlayer(application),
                    analytics = createAnalytics(application, cloud),
                    globalScores = createGlobalScores(cloud),
                    music = MusicPlayer(application),
                )
            }
        }
    }
}

/**
 * 一批遊戲事件要播哪些音效。[after] 是事件發生後的快照(結束時已帶有破紀錄旗標)。
 * - 分對時連擊倍率剛好升級,改播連擊音效;
 * - 分錯的是炸彈,播爆炸聲;
 * - 技能依種類播不同的音效;
 * - 遊戲結束且破紀錄,改播破紀錄的音樂。
 */
internal fun soundsFor(events: List<GameEvent>, after: GameState, skill: Skill?): List<Sfx> = events.map { e ->
    when (e) {
        GameEvent.Correct -> {
            val combo = after.combo
            if (combo > 0 && GameEngine.multiplierFor(combo) > GameEngine.multiplierFor(combo - 1)) Sfx.COMBO else Sfx.CORRECT
        }
        GameEvent.Wrong -> if (after.lastSort?.item?.isBomb == true) Sfx.BOMB else Sfx.WRONG
        GameEvent.Missed -> Sfx.MISS
        GameEvent.SkillEarned -> Sfx.SKILL_EARNED
        GameEvent.SkillUsed -> if (skill == Skill.FREEZE) Sfx.FREEZE else Sfx.CLEAR
        GameEvent.LevelUp -> Sfx.LEVEL_UP
        GameEvent.LevelCleared -> Sfx.LEVEL_CLEAR
        GameEvent.BinsShuffled -> Sfx.SHUFFLE
        GameEvent.GameOver -> if (after.newRecord) Sfx.NEW_RECORD else Sfx.GAME_OVER
    }
}
