package com.example.campussupply.data

import android.content.Context
import android.os.Bundle
import android.util.Log
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics

/**
 * 玩家行為分析的出口。遊戲只認這個介面,不直接依賴任何 SDK,
 * 有 Firebase 設定檔時用 [FirebaseAnalyticsAdapter],沒有時用 [LogcatAnalytics](見 docs/ANALYTICS.md)。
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

/**
 * Firebase Analytics 版本。事件同時記成 Crashlytics 的麵包屑,當機報告裡就看得到當機前玩家做了什麼。
 * 參數值只接受字串與數字(Firebase 的限制),其他型別轉成字串。
 */
class FirebaseAnalyticsAdapter(context: Context) : Analytics {
    private val firebase = FirebaseAnalytics.getInstance(context.applicationContext)
    private val crashlytics = FirebaseCrashlytics.getInstance()

    override fun log(event: String, params: Map<String, Any>) {
        firebase.logEvent(event, toBundle(params))
        crashlytics.log("$event $params")
    }

    override fun setUserProperty(name: String, value: String?) {
        firebase.setUserProperty(name, value)
        crashlytics.setCustomKey(name, value.orEmpty())
    }

    internal companion object {
        fun toBundle(params: Map<String, Any>) = Bundle().apply {
            params.forEach { (key, value) ->
                when (value) {
                    is Int -> putLong(key, value.toLong())
                    is Long -> putLong(key, value)
                    is Float -> putDouble(key, value.toDouble())
                    is Double -> putDouble(key, value)
                    is Boolean -> putLong(key, if (value) 1L else 0L)
                    else -> putString(key, value.toString())
                }
            }
        }
    }
}

/** 有 `app/google-services.json`(Firebase 已初始化)時送到 Firebase,否則只寫 Logcat。 */
fun createAnalytics(context: Context, cloud: CloudServices = CloudServices(context)): Analytics =
    if (cloud.enabled) FirebaseAnalyticsAdapter(context) else LogcatAnalytics()
