package com.puzzlebench.ai.altitudtracker.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.puzzlebench.ai.altitudtracker.ui.theme.LevelColors
import com.puzzlebench.ai.altitudtracker.ui.theme.Spacing
import org.jetbrains.compose.resources.DrawableResource

/** Card with a title and free content. */
@Composable
fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    icon: DrawableResource? = null,
    colors: LevelColors? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val body: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth().padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (icon != null) AppIcon(icon)
                Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            }
            content()
        }
    }
    if (colors == null) {
        GlassSurface(modifier.fillMaxWidth(), content = body)
    } else {
        GlassSurface(
            modifier.fillMaxWidth(),
            color = colors.container.copy(alpha = 0.85f),
            contentColor = colors.onContainer,
            borderColor = colors.strong.copy(alpha = 0.5f),
            content = body,
        )
    }
}

@Composable
fun BodyText(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(text, style = MaterialTheme.typography.bodyLarge, color = color)
}

@Composable
fun ErrorCard(text: String) {
    val scheme = MaterialTheme.colorScheme
    GlassSurface(
        Modifier.fillMaxWidth(),
        color = scheme.errorContainer.copy(alpha = 0.9f),
        contentColor = scheme.onErrorContainer,
        borderColor = scheme.error.copy(alpha = 0.35f),
    ) { Text(text, Modifier.padding(Spacing.md), style = MaterialTheme.typography.bodyLarge) }
}
