package com.example.campussupply.data

import com.example.campussupply.FakeSharedPreferences
import com.example.campussupply.game.Difficulty
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsRepositoryTest {

    private val prefs = FakeSharedPreferences()
    private val repo = SettingsRepository(prefs)

    @Test
    fun `nothing saved yet loads the defaults`() {
        assertEquals(GameSettings(), repo.load())
    }

    @Test
    fun `saved settings are loaded back unchanged`() {
        val custom = GameSettings(
            soundOn = false,
            musicOn = false,
            vibrationOn = false,
            screenShakeOn = false,
            wrongHintOn = false,
            difficulty = Difficulty.HARD,
            language = Language.EN,
        )
        repo.save(custom)
        assertEquals(custom, SettingsRepository(prefs).load())
    }

    @Test
    fun `settings are independent of each other`() {
        repo.save(GameSettings(difficulty = Difficulty.EASY))
        val loaded = repo.load()
        assertEquals(Difficulty.EASY, loaded.difficulty)
        assertEquals(GameSettings().soundOn, loaded.soundOn)
    }

    @Test
    fun `unknown difficulty and language fall back to the defaults`() {
        prefs.putRaw("difficulty", "NIGHTMARE")
        prefs.putRaw("language", "KLINGON")
        val loaded = repo.load()
        assertEquals(GameSettings().difficulty, loaded.difficulty)
        assertEquals(GameSettings().language, loaded.language)
    }

    @Test
    fun `the sound preference saved by the old version is still honoured`() {
        prefs.putRaw("sound_enabled", false)
        assertFalse(repo.load().soundOn)
    }

    @Test
    fun `music defaults to on and is saved separately from sound effects`() {
        assertTrue(repo.load().musicOn)
        repo.save(GameSettings(soundOn = true, musicOn = false))
        val loaded = SettingsRepository(prefs).load()
        assertFalse(loaded.musicOn)
        assertTrue(loaded.soundOn)
    }
}
