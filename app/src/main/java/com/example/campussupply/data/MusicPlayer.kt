package com.example.campussupply.data

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import com.example.campussupply.R

/**
 * 主選單與遊玩時共用的循環背景音樂(res/raw/music_loop.ogg,由 docs/audio/gen_audio.py 合成)。
 * 第一次需要播放時才建立 MediaPlayer;關掉音樂或 App 進背景時暫停,不釋放,回來時從原位置接著播。
 */
class MusicPlayer(context: Context) : BackgroundMusic {
    private val appContext = context.applicationContext
    private var player: MediaPlayer? = null

    /** 建立失敗(例如裝置的解碼器出問題)就不再重試,遊戲照樣能玩,只是沒有音樂。 */
    private var broken = false

    override var enabled: Boolean = false
        set(value) {
            field = value
            sync()
        }

    override var foreground: Boolean = false
        set(value) {
            field = value
            sync()
        }

    private fun sync() {
        val shouldPlay = enabled && foreground
        try {
            if (shouldPlay) {
                val p = player ?: create() ?: return
                if (!p.isPlaying) p.start()
            } else {
                player?.takeIf { it.isPlaying }?.pause()
            }
        } catch (_: IllegalStateException) {
            // MediaPlayer 進入錯誤狀態:放掉它,下次需要時重建。
            player?.release()
            player = null
        }
    }

    private fun create(): MediaPlayer? {
        if (broken) return null
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        val created = MediaPlayer.create(appContext, R.raw.music_loop, attributes, 0)
        if (created == null) {
            broken = true
            return null
        }
        created.isLooping = true
        created.setVolume(VOLUME, VOLUME)
        player = created
        return created
    }

    override fun release() {
        player?.release()
        player = null
    }

    private companion object {
        /** 音樂比音效小聲,不會蓋過分類的回饋音。 */
        const val VOLUME = 0.45f
    }
}
