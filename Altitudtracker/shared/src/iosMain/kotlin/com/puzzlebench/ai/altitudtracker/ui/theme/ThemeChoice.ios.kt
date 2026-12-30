package com.puzzlebench.ai.altitudtracker.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import platform.Foundation.NSUserDefaults
import platform.UIKit.UIApplication
import platform.UIKit.UIScreen
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIWindow

private const val KEY_DARK_THEME = "dark_theme"

private object UserDefaultsThemeStore : ThemeStore {
    private val defaults = NSUserDefaults.standardUserDefaults

    override var darkTheme: Boolean?
        get() = if (defaults.objectForKey(KEY_DARK_THEME) != null) defaults.boolForKey(KEY_DARK_THEME) else null
        set(value) {
            if (value == null) defaults.removeObjectForKey(KEY_DARK_THEME) else defaults.setBool(value, KEY_DARK_THEME)
        }

    // The screen, unlike the window, does not change with the theme chosen in the app.
    override fun isPhoneDark(): Boolean =
        UIScreen.mainScreen.traitCollection.userInterfaceStyle == UIUserInterfaceStyle.UIUserInterfaceStyleDark
}

@Composable
actual fun rememberThemeStore(): ThemeStore = remember { UserDefaultsThemeStore }

@Composable
actual fun SystemBarsTheme(choice: Boolean?, darkTheme: Boolean) {
    LaunchedEffect(choice) {
        withFrameNanos {} // the window exists from the first frame
        val style = when (choice) {
            null -> UIUserInterfaceStyle.UIUserInterfaceStyleUnspecified
            true -> UIUserInterfaceStyle.UIUserInterfaceStyleDark
            false -> UIUserInterfaceStyle.UIUserInterfaceStyleLight
        }
        UIApplication.sharedApplication.windows.forEach { (it as? UIWindow)?.overrideUserInterfaceStyle = style }
    }
}
