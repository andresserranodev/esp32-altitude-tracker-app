package com.puzzlebench.ai.altitudtracker.ui.components

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.puzzlebench.ai.altitudtracker.platform.appVersion
import com.puzzlebench.ai.altitudtracker.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** With [onTap] it is the hidden switch of the debug mode, so it gives no sign that it can be pressed. */
@Composable
fun VersionLabel(onTap: (() -> Unit)? = null) {
    Text(
        stringResource(Res.string.version, appVersion()),
        Modifier.fillMaxWidth()
            .then(
                if (onTap == null) {
                    Modifier
                } else {
                    Modifier.clickable(interactionSource = null, indication = null, onClick = onTap)
                },
            )
            .padding(Spacing.md),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}
