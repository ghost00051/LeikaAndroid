package ru.checktheplants.leika.core

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ThemeStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("leika_settings", Context.MODE_PRIVATE)
    private val _mode = MutableStateFlow(prefs.getString(KEY_THEME, MODE_SYSTEM) ?: MODE_SYSTEM)
    val mode: StateFlow<String> = _mode.asStateFlow()

    fun setMode(mode: String) {
        if (mode != MODE_SYSTEM && mode != MODE_LIGHT && mode != MODE_DARK) return
        if (_mode.value == mode) return
        prefs.edit { putString(KEY_THEME, mode) }
        _mode.value = mode
    }

    fun syncFromServer(mode: String?) {
        if (mode != null) setMode(mode)
    }

    companion object {
        const val MODE_SYSTEM = "system"
        const val MODE_LIGHT = "light"
        const val MODE_DARK = "dark"
        private const val KEY_THEME = "theme_mode"
    }
}
