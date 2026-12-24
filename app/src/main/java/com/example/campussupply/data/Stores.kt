package com.example.campussupply.data

import android.content.Context
import android.content.SharedPreferences
import com.example.campussupply.game.CampaignProgress
import com.example.campussupply.game.Difficulty

/*
 * ViewModel 只依賴這幾個介面,不認識 SharedPreferences / SoundPool / MediaPlayer,
 * 所以單元測試可以換成記憶體版的假物件,不需要 Android 環境。
 */

/** 各難度的本機排行榜。 */
interface ScoreStore {
    /** 該難度由高到低的前幾名分數。 */
    fun topScores(difficulty: Difficulty): List<Int>

    /** 記錄一局的分數。回傳這局是否打破該難度的最高紀錄。 */
    fun submit(score: Int, difficulty: Difficulty): Boolean

    /** 清空所有難度的排行榜。 */
    fun clearAll()
}

/** 玩家設定的存取。 */
interface SettingsStore {
    fun load(): GameSettings
    fun save(settings: GameSettings)
}

/** 關卡模式每一關的最高星數。 */
interface CampaignStore {
    fun load(): CampaignProgress

    /** 記錄一次過關的星數(只會往上加),回傳更新後的進度。 */
    fun submit(level: Int, stars: Int): CampaignProgress

    fun clearAll()
}

/** 遊戲裡用到的每一種音效。音檔在 res/raw/sfx_*.ogg,由 docs/audio/gen_audio.py 合成。 */
enum class Sfx {
    TAP, CORRECT, COMBO, WRONG, MISS, BOMB, SKILL_EARNED, FREEZE, CLEAR,
    LEVEL_UP, SHUFFLE, LEVEL_CLEAR, NEW_RECORD, GAME_OVER, STAR,
}

/** 音效播放。[enabled] 對應設定頁的「音效」開關。 */
interface SoundEffects {
    var enabled: Boolean

    /** 播放 [sfx];[rate] 是播放速度(也就是音高),1 = 原本的音高。 */
    fun play(sfx: Sfx, rate: Float = 1f)
    fun release()
}

/**
 * 背景音樂。只有 [enabled](設定頁的「音樂」開關)而且 [foreground](App 在前景)時才會播放,
 * 切到背景會暫停,回來從原本的位置繼續。
 */
interface BackgroundMusic {
    var enabled: Boolean
    var foreground: Boolean
    fun release()
}

/** 不播音樂;單元測試與不需要音樂的地方用。 */
object NoMusic : BackgroundMusic {
    override var enabled: Boolean = false
    override var foreground: Boolean = false
    override fun release() = Unit
}

internal const val PREFS_NAME = "campus_supply"

/** 排行榜與設定共用的 SharedPreferences 檔案。 */
internal fun gamePreferences(context: Context): SharedPreferences =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
