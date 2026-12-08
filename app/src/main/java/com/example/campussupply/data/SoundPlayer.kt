package com.example.campussupply.data

import android.media.AudioManager
import android.media.ToneGenerator
import com.example.campussupply.game.GameEvent

/**
 * 用系統內建的 ToneGenerator 產生簡單音效,不需要任何音檔,也就沒有版權問題。
 */
class SoundPlayer {
    private val generator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 70)
    } catch (_: RuntimeException) {
        null
    }

    var enabled: Boolean = true

    fun play(event: GameEvent) {
        if (!enabled) return
        val (tone, millis) = when (event) {
            GameEvent.Correct -> ToneGenerator.TONE_PROP_BEEP to 80
            GameEvent.Wrong -> ToneGenerator.TONE_PROP_NACK to 220
            GameEvent.Missed -> ToneGenerator.TONE_SUP_ERROR to 250
            GameEvent.SkillEarned -> ToneGenerator.TONE_PROP_PROMPT to 200
            GameEvent.SkillUsed -> ToneGenerator.TONE_PROP_ACK to 200
            GameEvent.LevelUp -> ToneGenerator.TONE_CDMA_CONFIRM to 300
            GameEvent.ShuffleWarning -> ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD to 250
            GameEvent.Shuffled -> ToneGenerator.TONE_CDMA_ALERT_NETWORK_LITE to 200
            GameEvent.GameOver -> ToneGenerator.TONE_CDMA_ABBR_ALERT to 600
        }
        try {
            generator?.startTone(tone, millis)
        } catch (_: RuntimeException) {
            // 音效失敗不該讓遊戲當掉。
        }
    }

    fun release() {
        generator?.release()
    }
}
