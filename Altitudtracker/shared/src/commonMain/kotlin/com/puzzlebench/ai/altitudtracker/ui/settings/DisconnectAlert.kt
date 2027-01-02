package com.puzzlebench.ai.altitudtracker.ui.settings

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.puzzlebench.ai.altitudtracker.ui.components.AppIcon
import com.puzzlebench.ai.altitudtracker.ui.components.CancelButton
import com.puzzlebench.ai.altitudtracker.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** Asks before disconnecting and explains what stops and what does not. */
@Composable
fun DisconnectAlert(onDisconnect: () -> Unit, onCancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        icon = { AppIcon(Res.drawable.ic_bluetooth_disabled) },
        title = {
            Text(
                stringResource(Res.string.disconnect_title),
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
            )
        },
        text = {
            Text(
                stringResource(Res.string.disconnect_text),
                // With large system text it can be taller than the phone.
                Modifier.verticalScroll(rememberScrollState()),
                style = MaterialTheme.typography.bodyLarge,
            )
        },
        confirmButton = {
            Button(
                onDisconnect,
                Modifier.defaultMinSize(minHeight = Spacing.touch),
                shape = MaterialTheme.shapes.medium,
            ) {
                Text(stringResource(Res.string.disconnect), style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = { CancelButton(onCancel) },
        containerColor = MaterialTheme.colorScheme.surface,
    )
}
