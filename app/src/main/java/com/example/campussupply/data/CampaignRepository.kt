package com.example.campussupply.data

import android.content.Context
import com.example.campussupply.game.CampaignProgress
import com.example.campussupply.game.Levels

/** 用 SharedPreferences 存關卡模式每一關的最高星數。 */
class CampaignRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(ScoreRepository.PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): CampaignProgress = CampaignProgress(
        (1..Levels.count)
            .associateWith { prefs.getInt(key(it), 0).coerceIn(0, 3) }
            .filterValues { it > 0 },
    )

    /** 記錄一次過關的星數(只會往上加),回傳更新後的進度。 */
    fun submit(level: Int, stars: Int): CampaignProgress {
        val updated = load().withResult(level, stars)
        prefs.edit().putInt(key(level), updated.starsOf(level)).apply()
        return updated
    }

    fun clearAll() {
        prefs.edit().apply { (1..Levels.count).forEach { remove(key(it)) } }.apply()
    }

    private fun key(level: Int) = "campaign_stars_$level"
}
