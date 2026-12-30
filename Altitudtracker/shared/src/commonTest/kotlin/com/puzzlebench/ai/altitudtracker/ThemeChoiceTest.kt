package com.puzzlebench.ai.altitudtracker

import com.puzzlebench.ai.altitudtracker.ui.theme.nextThemeChoice
import kotlin.test.Test
import kotlin.test.assertEquals

class ThemeChoiceTest {
    @Test
    fun choosesTheOtherThemeAndThenFollowsThePhoneAgain() {
        assertEquals(true, nextThemeChoice(darkTheme = false, phoneDark = false))
        assertEquals(null, nextThemeChoice(darkTheme = true, phoneDark = false))
        assertEquals(false, nextThemeChoice(darkTheme = true, phoneDark = true))
        assertEquals(null, nextThemeChoice(darkTheme = false, phoneDark = true))
    }
}
