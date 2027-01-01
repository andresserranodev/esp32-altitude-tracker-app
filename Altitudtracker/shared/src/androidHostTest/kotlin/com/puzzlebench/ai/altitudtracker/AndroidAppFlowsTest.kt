package com.puzzlebench.ai.altitudtracker

import android.Manifest
import android.app.Application
import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.performScrollTo
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertTrue

/** Runs on the computer with Robolectric, without an emulator. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en-w390dp-h844dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE) // measures the text as a phone does
@OptIn(ExperimentalTestApi::class)
class AndroidAppFlowsTest : AppFlows() {
    @Before
    fun prepareThePhone() {
        val application: Application = RuntimeEnvironment.getApplication()
        shadowOf(application).grantPermissions(
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.BLUETOOTH_CONNECT,
        )
        // The empty activity where Compose shows the app during a test.
        shadowOf(application.packageManager)
            .addActivityIfNotPresent(ComponentName(application, ComponentActivity::class.java))
    }

    @Test
    fun usesTheEnglishTexts() = app { text("Connect your AT\u2011Buddy device").assertIsDisplayed() }

    @Test
    @Config(qualifiers = "es-w390dp-h844dp")
    fun usesTheSpanishTexts() = app { text("Conecta tu dispositivo AT\u2011Buddy").assertIsDisplayed() }

    @Test
    @Config(qualifiers = "es-w390dp-h844dp", fontScale = 2f)
    fun theLargestTextNeedsNoScrollToConnect() = app {
        val message = text("Enciende tu dispositivo").getUnclippedBoundsInRoot()
        val button = text("Conectar").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue(
            message.bottom <= button.top,
            "The message ends at ${message.bottom}, under the button at ${button.top}",
        )
    }

    @Test
    @Config(qualifiers = "es-w320dp-h568dp", fontScale = 1.8f)
    fun fitsASmallPhoneWithLargeText() = app {
        // tap() inside showReading() also proves that Conectar can be reached.
        showReading()
        text("2544").performScrollTo().assertIsDisplayed()
        text("Aviso:").assertIsDisplayed()
    }
}
