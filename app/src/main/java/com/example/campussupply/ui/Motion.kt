package com.example.campussupply.ui

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * 系統的「移除動畫」(開發者選項的動畫時長 = 關閉,或無障礙的「移除動畫」)是否開啟。
 * 開啟時結束動畫、結算頁的逐項出現都直接跳到最後的樣子,避免讓容易暈的玩家不舒服。
 */
@Composable
internal fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}
