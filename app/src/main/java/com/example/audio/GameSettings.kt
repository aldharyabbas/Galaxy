package com.example.audio

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class GameSettings(
    val musicEnabled: Boolean = true,
    val musicVolume: Float = 0.70f,
    val sfxEnabled: Boolean = true,
    val sfxVolume: Float = 0.85f,
    val screenShakeEnabled: Boolean = true,
    val controlSensitivity: Float = 1.05f
)

class GameSettingsRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "galaxy_guardian_audio_settings",
        Context.MODE_PRIVATE
    )

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<GameSettings> = _settings.asStateFlow()

    private fun load(): GameSettings = GameSettings(
        musicEnabled = prefs.getBoolean(KEY_MUSIC_ENABLED, true),
        musicVolume = prefs.getFloat(KEY_MUSIC_VOLUME, 0.70f).coerceIn(0f, 1f),
        sfxEnabled = prefs.getBoolean(KEY_SFX_ENABLED, true),
        sfxVolume = prefs.getFloat(KEY_SFX_VOLUME, 0.85f).coerceIn(0f, 1f),
        screenShakeEnabled = prefs.getBoolean(KEY_SCREEN_SHAKE, true),
        controlSensitivity = prefs.getFloat(KEY_SENSITIVITY, 1.05f).coerceIn(0.8f, 1.5f)
    )

    fun setMusicEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_MUSIC_ENABLED, enabled).apply()
        _settings.value = _settings.value.copy(musicEnabled = enabled)
    }

    fun setMusicVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        prefs.edit().putFloat(KEY_MUSIC_VOLUME, clamped).apply()
        _settings.value = _settings.value.copy(musicVolume = clamped)
    }

    fun setSfxEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SFX_ENABLED, enabled).apply()
        _settings.value = _settings.value.copy(sfxEnabled = enabled)
    }

    fun setSfxVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        prefs.edit().putFloat(KEY_SFX_VOLUME, clamped).apply()
        _settings.value = _settings.value.copy(sfxVolume = clamped)
    }

    fun setScreenShakeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SCREEN_SHAKE, enabled).apply()
        _settings.value = _settings.value.copy(screenShakeEnabled = enabled)
    }

    fun setControlSensitivity(sensitivity: Float) {
        val clamped = sensitivity.coerceIn(0.8f, 1.5f)
        prefs.edit().putFloat(KEY_SENSITIVITY, clamped).apply()
        _settings.value = _settings.value.copy(controlSensitivity = clamped)
    }

    private companion object {
        const val KEY_MUSIC_ENABLED = "music_enabled"
        const val KEY_MUSIC_VOLUME = "music_volume"
        const val KEY_SFX_ENABLED = "sfx_enabled"
        const val KEY_SFX_VOLUME = "sfx_volume"
        const val KEY_SCREEN_SHAKE = "screen_shake"
        const val KEY_SENSITIVITY = "control_sensitivity"
    }
}
