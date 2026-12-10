package com.example.campussupply.data

import android.content.Context
import android.content.SharedPreferences
import com.example.campussupply.game.CampaignProgress
import com.example.campussupply.game.Difficulty
import com.example.campussupply.game.GameEvent

/*
 * ViewModel 只依賴這幾個介面,不認識 SharedPreferences / ToneGenerator,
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

/** 遊戲事件對應的音效。 */
interface SoundEffects {
    var enabled: Boolean
    fun play(event: GameEvent)
    fun release()
}

internal const val PREFS_NAME = "campus_supply"

/** 排行榜與設定共用的 SharedPreferences 檔案。 */
internal fun gamePreferences(context: Context): SharedPreferences =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
