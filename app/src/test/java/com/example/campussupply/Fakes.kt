package com.example.campussupply

import android.content.SharedPreferences
import com.example.campussupply.data.GlobalEntry
import com.example.campussupply.data.GlobalScores
import com.example.campussupply.data.Analytics
import com.example.campussupply.data.CampaignStore
import com.example.campussupply.data.GameSettings
import com.example.campussupply.data.ScoreStore
import com.example.campussupply.data.SettingsStore
import com.example.campussupply.data.SoundEffects
import com.example.campussupply.data.Sfx
import com.example.campussupply.data.BackgroundMusic
import com.example.campussupply.game.CampaignProgress
import com.example.campussupply.game.Difficulty

/** 記憶體版 SharedPreferences,讓 repository 的測試不需要 Android 環境。 */
class FakeSharedPreferences : SharedPreferences {
    private val values = mutableMapOf<String, Any?>()

    override fun getAll(): MutableMap<String, *> = values.toMutableMap()
    override fun getString(key: String?, defValue: String?): String? = values[key] as? String ?: defValue
    override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? {
        @Suppress("UNCHECKED_CAST")
        return values[key] as? MutableSet<String> ?: defValues
    }

    override fun getInt(key: String?, defValue: Int): Int = values[key] as? Int ?: defValue
    override fun getLong(key: String?, defValue: Long): Long = values[key] as? Long ?: defValue
    override fun getFloat(key: String?, defValue: Float): Float = values[key] as? Float ?: defValue
    override fun getBoolean(key: String?, defValue: Boolean): Boolean = values[key] as? Boolean ?: defValue
    override fun contains(key: String?): Boolean = values.containsKey(key)
    override fun edit(): SharedPreferences.Editor = FakeEditor()
    override fun registerOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
    override fun unregisterOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit

    /** 測試直接寫入原始值,模擬舊版或損壞的資料。 */
    fun putRaw(key: String, value: Any?) {
        values[key] = value
    }

    fun raw(key: String): Any? = values[key]

    /** 和真的 Editor 一樣:先累積變更,commit / apply 時才一次寫入。 */
    private inner class FakeEditor : SharedPreferences.Editor {
        private val pending = mutableMapOf<String, Any?>()
        private val removed = mutableSetOf<String>()
        private var clearAll = false

        override fun putString(key: String, value: String?) = apply { pending[key] = value }
        override fun putStringSet(key: String, values: MutableSet<String>?) = apply { pending[key] = values }
        override fun putInt(key: String, value: Int) = apply { pending[key] = value }
        override fun putLong(key: String, value: Long) = apply { pending[key] = value }
        override fun putFloat(key: String, value: Float) = apply { pending[key] = value }
        override fun putBoolean(key: String, value: Boolean) = apply { pending[key] = value }
        override fun remove(key: String) = apply { removed += key }
        override fun clear() = apply { clearAll = true }

        override fun commit(): Boolean {
            if (clearAll) values.clear()
            removed.forEach { values.remove(it) }
            values.putAll(pending)
            return true
        }

        override fun apply() {
            commit()
        }
    }
}

/** 記錄被呼叫的內容,並用簡單的記憶體排行榜實作 [ScoreStore]。 */
class FakeScoreStore(
    initial: Map<Difficulty, List<Int>> = emptyMap(),
) : ScoreStore {
    private val boards = initial.mapValues { it.value.toMutableList() }.toMutableMap()

    /** 每次 submit 的 (分數, 難度)。 */
    val submissions = mutableListOf<Pair<Int, Difficulty>>()
    var clearCount = 0
        private set

    override fun topScores(difficulty: Difficulty): List<Int> =
        boards[difficulty].orEmpty().sortedDescending().take(5)

    override fun submit(score: Int, difficulty: Difficulty): Boolean {
        submissions += score to difficulty
        if (score <= 0) return false
        val previousBest = topScores(difficulty).firstOrNull() ?: 0
        boards.getOrPut(difficulty) { mutableListOf() } += score
        return score > previousBest
    }

    override fun clearAll() {
        clearCount++
        boards.clear()
    }
}

class FakeSettingsStore(initial: GameSettings = GameSettings()) : SettingsStore {
    var stored: GameSettings = initial
        private set
    val saves = mutableListOf<GameSettings>()

    override fun load(): GameSettings = stored

    override fun save(settings: GameSettings) {
        stored = settings
        saves += settings
    }
}

class FakeSound : SoundEffects {
    override var enabled: Boolean = true
    val played = mutableListOf<Sfx>()
    val rates = mutableListOf<Float>()
    var released = false
        private set

    override fun play(sfx: Sfx, rate: Float) {
        played += sfx
        rates += rate
    }

    override fun release() {
        released = true
    }
}

class FakeMusic : BackgroundMusic {
    override var enabled: Boolean = false
    override var foreground: Boolean = false
    var released = false
        private set

    /** 真的 MusicPlayer 只有兩者都成立時才會發出聲音。 */
    val playing get() = enabled && foreground && !released

    override fun release() {
        released = true
    }
}

/** 記下所有送出的分析事件,讓測試確認「該記的有記、不該記的沒記」。 */
class FakeAnalytics : Analytics {
    data class Logged(val event: String, val params: Map<String, Any>)

    val events = mutableListOf<Logged>()
    val userProperties = mutableMapOf<String, String?>()

    override fun log(event: String, params: Map<String, Any>) {
        events += Logged(event, params)
    }

    override fun setUserProperty(name: String, value: String?) {
        userProperties[name] = value
    }

    fun named(event: String) = events.filter { it.event == event }
}

class FakeCampaignStore(initial: CampaignProgress = CampaignProgress()) : CampaignStore {
    private var progress = initial
    val submissions = mutableListOf<Pair<Int, Int>>()
    var clearCount = 0
        private set

    override fun load(): CampaignProgress = progress

    override fun submit(level: Int, stars: Int): CampaignProgress {
        submissions += level to stars
        progress = progress.withResult(level, stars)
        return progress
    }

    override fun clearAll() {
        clearCount++
        progress = CampaignProgress()
    }
}

/** 記憶體版的全球排行榜。[failing] 為 true 時每個操作都丟例外,模擬離線。 */
class FakeGlobalScores(override val enabled: Boolean = true) : GlobalScores {
    var failing = false
    val submitted = mutableListOf<Pair<Int, Difficulty>>()
    val board = mutableMapOf<Difficulty, List<GlobalEntry>>()

    override suspend fun submit(score: Int, difficulty: Difficulty) {
        if (failing) error("offline")
        submitted += score to difficulty
        val mine = board[difficulty].orEmpty().filterNot { it.isMe }
        val best = board[difficulty].orEmpty().firstOrNull { it.isMe }?.score ?: 0
        board[difficulty] = (mine + GlobalEntry("Player TEST", maxOf(best, score), isMe = true))
            .sortedByDescending { it.score }
    }

    override suspend fun top(difficulty: Difficulty): List<GlobalEntry> {
        if (failing) error("offline")
        return board[difficulty].orEmpty()
    }
}
