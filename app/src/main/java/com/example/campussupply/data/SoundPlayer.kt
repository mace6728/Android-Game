package com.example.campussupply.data

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.annotation.RawRes
import com.example.campussupply.R

/**
 * 用 SoundPool 播放 res/raw 裡的短音效。音檔全部由 docs/audio/gen_audio.py 自己合成,
 * 沒有外部素材,來源與授權記在 docs/AUDIO_CREDITS.md。
 * SoundPool 在背景執行緒解碼;還沒載入完成就要播的音效會直接略過,不會卡住畫面。
 */
class SoundPlayer(context: Context) : SoundEffects {
    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(MAX_STREAMS)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    private val ids: Map<Sfx, Int> = Sfx.entries.associateWith { pool.load(context, it.res, 1) }

    override var enabled: Boolean = true

    override fun play(sfx: Sfx, rate: Float) {
        if (!enabled) return
        val id = ids[sfx] ?: return
        // 同時太多聲音時,先被擠掉的是按鈕聲。
        val priority = if (sfx == Sfx.TAP) 0 else 1
        pool.play(id, 1f, 1f, priority, 0, rate.coerceIn(0.5f, 2f))
    }

    override fun release() {
        pool.release()
    }

    private companion object {
        const val MAX_STREAMS = 6
    }
}

@get:RawRes
private val Sfx.res: Int
    get() = when (this) {
        Sfx.TAP -> R.raw.sfx_tap
        Sfx.CORRECT -> R.raw.sfx_correct
        Sfx.COMBO -> R.raw.sfx_combo
        Sfx.WRONG -> R.raw.sfx_wrong
        Sfx.MISS -> R.raw.sfx_miss
        Sfx.BOMB -> R.raw.sfx_bomb
        Sfx.SKILL_EARNED -> R.raw.sfx_skill_earned
        Sfx.FREEZE -> R.raw.sfx_freeze
        Sfx.CLEAR -> R.raw.sfx_clear
        Sfx.LEVEL_UP -> R.raw.sfx_level_up
        Sfx.SHUFFLE -> R.raw.sfx_shuffle
        Sfx.LEVEL_CLEAR -> R.raw.sfx_level_clear
        Sfx.NEW_RECORD -> R.raw.sfx_new_record
        Sfx.GAME_OVER -> R.raw.sfx_game_over
        Sfx.STAR -> R.raw.sfx_star
    }
