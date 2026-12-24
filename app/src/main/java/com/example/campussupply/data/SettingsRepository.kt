package com.example.campussupply.data

import android.content.SharedPreferences
import com.example.campussupply.game.Difficulty
import java.util.Locale

/** 介面語言。[label] 永遠用該語言自己的寫法,讓人不管現在是哪種語言都找得到。 */
enum class Language(val label: String, val tag: String) {
    ZH("繁體中文", "zh-TW"),
    EN("English", "en");

    val locale: Locale get() = Locale.forLanguageTag(tag)

    companion object {
        /** 第一次啟動時跟隨系統語言:系統是中文就用中文,其他都用英文。 */
        fun fromSystem(): Language = if (Locale.getDefault().language == "zh") ZH else EN
    }
}

/** 玩家可以在設定頁調整的所有選項。 */
data class GameSettings(
    val soundOn: Boolean = true,
    /** 背景音樂,和音效分開開關。 */
    val musicOn: Boolean = true,
    val vibrationOn: Boolean = true,
    /** 答錯時整個畫面抖一下。 */
    val screenShakeOn: Boolean = true,
    /** 答錯時讓正確的箱子亮一下。 */
    val wrongHintOn: Boolean = true,
    val difficulty: Difficulty = Difficulty.NORMAL,
    val language: Language = Language.fromSystem(),
)

/** 把 [GameSettings] 存在 SharedPreferences。 */
class SettingsRepository(private val prefs: SharedPreferences) : SettingsStore {

    override fun load(): GameSettings {
        val defaults = GameSettings()
        return GameSettings(
            soundOn = prefs.getBoolean(KEY_SOUND, defaults.soundOn),
            musicOn = prefs.getBoolean(KEY_MUSIC, defaults.musicOn),
            vibrationOn = prefs.getBoolean(KEY_VIBRATION, defaults.vibrationOn),
            screenShakeOn = prefs.getBoolean(KEY_SHAKE, defaults.screenShakeOn),
            wrongHintOn = prefs.getBoolean(KEY_HINT, defaults.wrongHintOn),
            difficulty = prefs.getString(KEY_DIFFICULTY, null)
                ?.let { name -> Difficulty.entries.firstOrNull { it.name == name } }
                ?: defaults.difficulty,
            language = prefs.getString(KEY_LANGUAGE, null)
                ?.let { name -> Language.entries.firstOrNull { it.name == name } }
                ?: defaults.language,
        )
    }

    override fun save(settings: GameSettings) {
        prefs.edit()
            .putBoolean(KEY_SOUND, settings.soundOn)
            .putBoolean(KEY_MUSIC, settings.musicOn)
            .putBoolean(KEY_VIBRATION, settings.vibrationOn)
            .putBoolean(KEY_SHAKE, settings.screenShakeOn)
            .putBoolean(KEY_HINT, settings.wrongHintOn)
            .putString(KEY_DIFFICULTY, settings.difficulty.name)
            .putString(KEY_LANGUAGE, settings.language.name)
            .apply()
    }

    private companion object {
        // 音效沿用舊版的 key,升級後原本的選擇不會被重設。
        const val KEY_SOUND = "sound_enabled"
        const val KEY_MUSIC = "music_enabled"
        const val KEY_VIBRATION = "vibration_enabled"
        const val KEY_SHAKE = "screen_shake_enabled"
        const val KEY_HINT = "wrong_hint_enabled"
        const val KEY_DIFFICULTY = "difficulty"
        const val KEY_LANGUAGE = "language"
    }
}
