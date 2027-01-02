package com.puzzlebench.ai.altitudtracker.ui.components

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.puzzlebench.ai.altitudtracker.ui.theme.Spacing
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun GlassIconButton(icon: DrawableResource, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    GlassSurface(
        modifier.size(Spacing.touch),
        shape = MaterialTheme.shapes.medium,
        onClick = onClick,
    ) {
        Box(Modifier.semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
            AppIcon(icon)
        }
    }
}

@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: DrawableResource? = null,
    enabled: Boolean = true,
) {
    val content = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.45f)
    GlassSurface(
        modifier,
        shape = MaterialTheme.shapes.medium,
        contentColor = content,
        onClick = onClick,
        enabled = enabled,
    ) {
        Row(
            Modifier.defaultMinSize(minHeight = Spacing.touch).padding(horizontal = Spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(Spacing.micro, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) AppIcon(icon, size = 16.dp)
            Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun PrimaryButton(
    text: String,
    icon: DrawableResource?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick,
        modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.touch),
        enabled,
        shape = MaterialTheme.shapes.medium,
    ) {
        if (icon != null) AppIcon(icon, Modifier.padding(end = Spacing.sm))
        Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

/** Cancel next to a main button, in sheets and alerts. It is only text, so that the main one stands out. */
@Composable
fun CancelButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    TextButton(onClick, modifier.defaultMinSize(minHeight = Spacing.touch), shape = MaterialTheme.shapes.medium) {
        Text(stringResource(Res.string.cancel), style = MaterialTheme.typography.labelLarge)
    }
}
