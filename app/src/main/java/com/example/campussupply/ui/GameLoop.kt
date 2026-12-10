package com.example.campussupply.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos

/**
 * 遊戲迴圈:[running] 為 true 時,每個畫面更新(vsync)呼叫一次 [onFrame],參數是距離上一個 frame 的秒數。
 *
 * 用 Compose 的 frame clock 而不是 `delay(16)`,所以:
 * - 和螢幕更新同步(60 / 90 / 120Hz 都一樣順,速度由 dt 決定,不受更新率影響);
 * - App 在背景時 frame clock 會停,不會空轉;
 * - [running] 變成 false(暫停、結束、離開遊玩畫面)時整個協程被取消,不耗任何資源,
 *   再變回 true 時從新的 frame 重新計時,不會把暫停的時間算進 dt。
 */
@Composable
fun GameLoop(running: Boolean, onFrame: (dtSeconds: Float) -> Unit) {
    val currentOnFrame by rememberUpdatedState(onFrame)
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                currentOnFrame((now - last) / NANOS_PER_SECOND)
                last = now
            }
        }
    }
}

private const val NANOS_PER_SECOND = 1_000_000_000f
