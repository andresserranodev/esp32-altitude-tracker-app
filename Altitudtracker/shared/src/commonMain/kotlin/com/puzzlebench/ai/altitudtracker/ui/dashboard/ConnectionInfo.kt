package com.puzzlebench.ai.altitudtracker.ui.dashboard

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.puzzlebench.ai.altitudtracker.data.AlertLevel
import com.puzzlebench.ai.altitudtracker.ui.components.AppIcon
import com.puzzlebench.ai.altitudtracker.ui.theme.Spacing
import com.puzzlebench.ai.altitudtracker.ui.theme.isDarkTheme
import com.puzzlebench.ai.altitudtracker.ui.theme.levelColors
import org.jetbrains.compose.resources.stringResource

/** Which board the readings come from and if they are live. It is not a button: disconnecting is in the settings. */
@Composable
fun ConnectionInfo(boardName: String?, connected: Boolean, modifier: Modifier) {
    val colors = levelColors(if (connected) AlertLevel.OK else AlertLevel.CAUTION)
    Row(
        modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(
            if (connected) Res.drawable.ic_bluetooth_connected else Res.drawable.ic_sync,
            tint = if (isDarkTheme) colors.onContainer else colors.strong,
        )
        Column {
            if (boardName != null) {
                Text(
                    boardName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                stringResource(if (connected) Res.string.status_connected else Res.string.status_reconnecting),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
