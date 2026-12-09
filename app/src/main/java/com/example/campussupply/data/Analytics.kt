package com.example.campussupply.data

import android.content.Context
import android.util.Log

/**
 * 玩家行為分析的出口。遊戲只認這個介面,不直接依賴任何 SDK,
 * 所以要接 Firebase / GameAnalytics 時只需要換掉 [createAnalytics] 的實作(見 docs/ANALYTICS.md)。
 *
 * 命名規則(同 Firebase):事件與參數名稱用英文小寫加底線、不超過 40 字;
 * 參數值只放字串或數字,不放任何個資。
 */
interface Analytics {
    fun log(event: String, params: Map<String, Any> = emptyMap())

    /** 玩家分群用的屬性,例如難度、語言。 */
    fun setUserProperty(name: String, value: String?)
}

/** 事件與參數名稱集中在這裡,避免拼字不一致而讓報表拆成兩個事件。 */
object AnalyticsEvent {
    const val GAME_START = "game_start"
    const val LEVEL_UP = "level_up"
    const val SKILL_USED = "skill_used"
    const val PAUSE = "game_pause"
    const val GAME_OVER = "game_over"
    const val GAME_ABANDON = "game_abandon"
    const val SETTING_CHANGED = "setting_changed"
    const val SCORES_CLEARED = "scores_cleared"
}

/** 預設實作:只寫到 Logcat,方便開發時確認事件有送出;沒有任何資料離開手機。 */
class LogcatAnalytics : Analytics {
    override fun log(event: String, params: Map<String, Any>) {
        Log.d(TAG, "$event $params")
    }

    override fun setUserProperty(name: String, value: String?) {
        Log.d(TAG, "user_property $name=$value")
    }

    private companion object {
        const val TAG = "Analytics"
    }
}

/** 換成 Firebase 等實作時改這一行。 */
@Suppress("UNUSED_PARAMETER")
fun createAnalytics(context: Context): Analytics = LogcatAnalytics()
