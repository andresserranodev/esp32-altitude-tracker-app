package com.puzzlebench.ai.altitudtracker.ui.history

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.puzzlebench.ai.altitudtracker.data.Night
import com.puzzlebench.ai.altitudtracker.ui.components.AppIcon
import com.puzzlebench.ai.altitudtracker.ui.components.CancelButton
import com.puzzlebench.ai.altitudtracker.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** Asks before deleting a night, because it cannot be recovered and it can change the alerts. */
@Composable
fun DeleteNightAlert(night: Night, canDelete: Boolean, onDelete: () -> Unit, onCancel: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onCancel,
        icon = { AppIcon(Res.drawable.ic_delete) },
        title = {
            Text(
                stringResource(Res.string.delete_title),
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
            )
        },
        text = {
            Text(
                stringResource(Res.string.delete_text, nightName(night), night.sleepAltitude),
                // With large system text it can be taller than the phone.
                Modifier.verticalScroll(rememberScrollState()),
                style = MaterialTheme.typography.bodyLarge,
            )
        },
        confirmButton = {
            Button(
                onDelete,
                Modifier.defaultMinSize(minHeight = Spacing.touch),
                enabled = canDelete,
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(scheme.error, scheme.onError),
            ) { Text(stringResource(Res.string.delete), style = MaterialTheme.typography.labelLarge) }
        },
        dismissButton = { CancelButton(onCancel) },
        containerColor = scheme.surface,
    )
}
