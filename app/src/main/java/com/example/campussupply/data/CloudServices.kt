package com.example.campussupply.data

import android.content.Context
import android.os.Bundle
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.crashlytics.FirebaseCrashlytics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * Firebase 的統一入口:Analytics、Crashlytics、匿名登入。
 *
 * 專案根目錄沒有 `app/google-services.json` 時 Firebase 不會初始化([enabled] 為 false),
 * 這裡所有方法都會安靜地什麼都不做,遊戲照常離線可玩。
 */
class CloudServices(context: Context) {
    private val app = context.applicationContext

    val enabled: Boolean = FirebaseApp.getApps(app).isNotEmpty()

    fun logEvent(name: String, params: Bundle.() -> Unit = {}) {
        if (!enabled) return
        FirebaseAnalytics.getInstance(app).logEvent(name, Bundle().apply(params))
    }

    /** 在崩潰報告上附一筆麵包屑,方便重現。 */
    fun breadcrumb(message: String) {
        if (!enabled) return
        FirebaseCrashlytics.getInstance().log(message)
    }

    /** 回傳目前玩家的匿名 uid(必要時先登入)。Firebase 未啟用或登入失敗時回傳 null。 */
    suspend fun userId(): String? {
        if (!enabled) return null
        val auth = FirebaseAuth.getInstance()
        auth.currentUser?.let { return it.uid }
        return try {
            auth.signInAnonymously().await().user?.uid
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Anonymous sign-in failed", e)
            null
        }
    }

    /** 已登入玩家的 uid,不會觸發登入。 */
    fun currentUserId(): String? = if (enabled) FirebaseAuth.getInstance().currentUser?.uid else null

    private companion object {
        const val TAG = "CloudServices"
    }
}
