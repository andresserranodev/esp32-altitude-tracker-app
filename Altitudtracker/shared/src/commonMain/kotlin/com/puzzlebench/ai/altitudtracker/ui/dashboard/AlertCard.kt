package com.puzzlebench.ai.altitudtracker.ui.dashboard

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import com.puzzlebench.ai.altitudtracker.data.AlertLevel
import com.puzzlebench.ai.altitudtracker.ui.alert.levelLabel
import com.puzzlebench.ai.altitudtracker.ui.alert.levelTexts
import com.puzzlebench.ai.altitudtracker.ui.components.AppIcon
import com.puzzlebench.ai.altitudtracker.ui.components.GlassSurface
import com.puzzlebench.ai.altitudtracker.ui.components.IconTile
import com.puzzlebench.ai.altitudtracker.ui.theme.Spacing
import com.puzzlebench.ai.altitudtracker.ui.theme.levelColors
import org.jetbrains.compose.resources.stringResource

@Composable
fun AlertCard(level: AlertLevel?, onClick: () -> Unit) {
    val colors = levelColors(level)
    val texts = levelTexts(level)
    GlassSurface(
        Modifier.fillMaxWidth(),
        color = colors.container.copy(alpha = 0.9f),
        contentColor = colors.onContainer,
        borderColor = colors.strong.copy(alpha = 0.5f),
        raised = true,
        onClick = onClick,
    ) {
        Row(
            Modifier.padding(Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTile(texts.icon, colors.strong, colors.onStrong, 48.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.micro)) {
                Text(levelLabel(level).uppercase(), style = MaterialTheme.typography.labelMedium)
                Text(stringResource(texts.message), style = MaterialTheme.typography.bodyLarge)
            }
            AppIcon(Res.drawable.ic_chevron_right)
        }
    }
}
