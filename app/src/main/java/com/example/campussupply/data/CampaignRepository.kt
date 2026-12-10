package com.example.campussupply.data

import android.content.SharedPreferences
import com.example.campussupply.game.CampaignProgress
import com.example.campussupply.game.Levels

/** 用 SharedPreferences 存關卡模式每一關的最高星數。 */
class CampaignRepository(private val prefs: SharedPreferences) : CampaignStore {

    override fun load(): CampaignProgress = CampaignProgress(
        (1..Levels.count)
            .associateWith { prefs.getInt(key(it), 0).coerceIn(0, 3) }
            .filterValues { it > 0 },
    )

    override fun submit(level: Int, stars: Int): CampaignProgress {
        val updated = load().withResult(level, stars)
        prefs.edit().putInt(key(level), updated.starsOf(level)).apply()
        return updated
    }

    override fun clearAll() {
        prefs.edit().apply { (1..Levels.count).forEach { remove(key(it)) } }.apply()
    }

    private fun key(level: Int) = "campaign_stars_$level"
}
