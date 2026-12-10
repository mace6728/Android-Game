package com.example.campussupply.data

import android.media.AudioManager
import android.media.ToneGenerator
import com.example.campussupply.game.GameEvent

/**
 * 用系統內建的 ToneGenerator 產生簡單音效,不需要任何音檔,也就沒有版權問題。
 */
class SoundPlayer : SoundEffects {
    private val generator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 70)
    } catch (_: RuntimeException) {
        null
    }

    override var enabled: Boolean = true

    override fun play(event: GameEvent) {
        if (!enabled) return
        val (tone, millis) = when (event) {
            GameEvent.Correct -> ToneGenerator.TONE_PROP_BEEP to 80
            GameEvent.Wrong -> ToneGenerator.TONE_PROP_NACK to 220
            GameEvent.Missed -> ToneGenerator.TONE_SUP_ERROR to 250
            GameEvent.SkillEarned -> ToneGenerator.TONE_PROP_PROMPT to 200
            GameEvent.SkillUsed -> ToneGenerator.TONE_PROP_ACK to 200
            GameEvent.LevelUp -> ToneGenerator.TONE_CDMA_CONFIRM to 300
            GameEvent.LevelCleared -> ToneGenerator.TONE_CDMA_CONFIRM to 500
            GameEvent.BinsShuffled -> ToneGenerator.TONE_PROP_PROMPT to 150
            GameEvent.GameOver -> ToneGenerator.TONE_CDMA_ABBR_ALERT to 600
        }
        try {
            generator?.startTone(tone, millis)
        } catch (_: RuntimeException) {
            // 音效失敗不該讓遊戲當掉。
        }
    }

    override fun release() {
        generator?.release()
    }
}
