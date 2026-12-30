package com.puzzlebench.ai.altitudtracker.ui.theme

import androidx.compose.runtime.Composable

/** Remembers, between starts of the app, the theme chosen with the switch of the settings. */
interface ThemeStore {
    /** Null while the app follows the theme of the phone. */
    var darkTheme: Boolean?

    fun isPhoneDark(): Boolean
}

@Composable
expect fun rememberThemeStore(): ThemeStore

/** Makes the system bars readable over the theme of the app. [choice] is null when it follows the phone. */
@Composable
expect fun SystemBarsTheme(choice: Boolean?, darkTheme: Boolean)

/** Choosing the theme that the phone already has goes back to following the phone. */
fun nextThemeChoice(darkTheme: Boolean, phoneDark: Boolean): Boolean? = (!darkTheme).takeIf { it != phoneDark }
