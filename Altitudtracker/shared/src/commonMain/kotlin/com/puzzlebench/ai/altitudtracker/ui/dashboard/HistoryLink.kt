package com.puzzlebench.ai.altitudtracker.ui.dashboard

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.puzzlebench.ai.altitudtracker.ui.components.AppIcon
import com.puzzlebench.ai.altitudtracker.ui.components.GlassSurface
import com.puzzlebench.ai.altitudtracker.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** Opens the recorded nights. */
@Composable
fun HistoryLink(onClick: () -> Unit) {
    GlassSurface(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            Modifier.defaultMinSize(minHeight = Spacing.touch).padding(horizontal = Spacing.md, vertical = Spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(Res.drawable.ic_calendar, tint = MaterialTheme.colorScheme.primary)
            Text(
                stringResource(Res.string.open_history),
                Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge,
            )
            AppIcon(Res.drawable.ic_chevron_right)
        }
    }
}
