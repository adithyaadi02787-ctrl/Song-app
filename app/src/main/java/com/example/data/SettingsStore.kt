package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AccentPreset(val label: String, val hex: Long) {
    CYAN("Cyan", 0xFF00E5FF),
    AMBER("Amber", 0xFFFFB300),
    CORAL("Coral", 0xFFFF5C8A),
    VIOLET("Violet", 0xFF9D7CFF)
}

data class AppSettings(
    val darkTheme: Boolean = true,
    val accentPreset: AccentPreset = AccentPreset.CYAN,
    val animationSpeed: Float = 1.0f,
    val reduceMotion: Boolean = false,
    val autoPlayNext: Boolean = true
)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("soniq_settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun load(): AppSettings {
        val accentName = prefs.getString("accent", AccentPreset.CYAN.name)
        val preset = AccentPreset.entries.firstOrNull { it.name == accentName } ?: AccentPreset.CYAN
        return AppSettings(
            darkTheme = prefs.getBoolean("dark_theme", true),
            accentPreset = preset,
            animationSpeed = prefs.getFloat("anim_speed", 1.0f).coerceIn(0.4f, 2.0f),
            reduceMotion = prefs.getBoolean("reduce_motion", false),
            autoPlayNext = prefs.getBoolean("autoplay_next", true)
        )
    }

    fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs.edit()
            .putBoolean("dark_theme", next.darkTheme)
            .putString("accent", next.accentPreset.name)
            .putFloat("anim_speed", next.animationSpeed)
            .putBoolean("reduce_motion", next.reduceMotion)
            .putBoolean("autoplay_next", next.autoPlayNext)
            .apply()
    }
}
