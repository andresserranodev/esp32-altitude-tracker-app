package com.puzzlebench.ai.altitudtracker.ui.history

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.puzzlebench.ai.altitudtracker.data.AlertLevel
import com.puzzlebench.ai.altitudtracker.ui.alert.levelLabel
import com.puzzlebench.ai.altitudtracker.ui.alert.levelTexts
import com.puzzlebench.ai.altitudtracker.ui.components.HalfSheet
import com.puzzlebench.ai.altitudtracker.ui.components.PrimaryButton
import org.jetbrains.compose.resources.stringResource

/** Explains the alert level of a day. */
@Composable
fun LevelSheet(open: Boolean, level: AlertLevel?, onClose: () -> Unit) {
    val texts = levelTexts(level)
    HalfSheet(
        visible = open,
        icon = texts.icon,
        title = levelLabel(level),
        text = stringResource(texts.message),
        onClose = onClose,
    ) { PrimaryButton(stringResource(Res.string.understood), icon = null, onClose, Modifier.fillMaxWidth()) }
}
