package com.puzzlebench.ai.altitudtracker.ui.theme

import android.content.Context
import android.content.res.Configuration
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.content.edit
import androidx.core.view.WindowCompat

private const val KEY_DARK_THEME = "dark_theme"

private class PreferencesThemeStore(private val context: Context) : ThemeStore {
    private val preferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    override var darkTheme: Boolean?
        get() = if (preferences.contains(KEY_DARK_THEME)) preferences.getBoolean(KEY_DARK_THEME, false) else null
        set(value) = preferences.edit {
            if (value == null) remove(KEY_DARK_THEME) else putBoolean(KEY_DARK_THEME, value)
        }

    override fun isPhoneDark(): Boolean =
        context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
}

@Composable
actual fun rememberThemeStore(): ThemeStore {
    val context = LocalContext.current
    return remember(context) { PreferencesThemeStore(context) }
}

@Composable
actual fun SystemBarsTheme(choice: Boolean?, darkTheme: Boolean) {
    val window = LocalActivity.current?.window ?: return
    val view = LocalView.current
    SideEffect {
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !darkTheme
            isAppearanceLightNavigationBars = !darkTheme
        }
    }
}
