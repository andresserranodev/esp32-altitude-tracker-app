package com.puzzlebench.ai.altitudtracker.ui

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.stringResource

/** Keeps lines short on tablets and in landscape. */
val MaxContentWidth = 600.dp

@Composable
fun GlassIconButton(icon: DrawableResource, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    GlassSurface(
        modifier.size(Spacing.touch).semantics { contentDescription = description; role = Role.Button },
        shape = MaterialTheme.shapes.medium,
        onClick = onClick,
    ) {
        Box(contentAlignment = Alignment.Center) { AppIcon(icon) }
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
        modifier.semantics { role = Role.Button },
        shape = MaterialTheme.shapes.medium,
        contentColor = content,
        onClick = if (enabled) onClick else null,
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
fun PrimaryButton(text: String, icon: DrawableResource, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick,
        modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.touch),
        shape = MaterialTheme.shapes.medium,
    ) {
        AppIcon(icon)
        Text(text, Modifier.padding(start = Spacing.sm), style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun ThemeButton(onClick: () -> Unit) {
    val dark = isDarkTheme
    GlassIconButton(
        if (dark) Res.drawable.ic_light_mode else Res.drawable.ic_dark_mode,
        stringResource(if (dark) Res.string.theme_light else Res.string.theme_dark),
        onClick,
    )
}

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

/** Hidden switch of the debug mode, so it gives no sign that it can be pressed. */
@Composable
fun VersionLabel(onTap: () -> Unit, modifier: Modifier = Modifier) {
    Text(
        stringResource(Res.string.version, appVersion()),
        modifier.fillMaxWidth()
            .clickable(interactionSource = null, indication = null, onClick = onTap)
            .padding(Spacing.md),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

/** Legal notice. It stays at the bottom of every screen with alerts and never scrolls away. */
@Composable
fun Disclaimer() {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Text(
                stringResource(Res.string.disclaimer),
                Modifier.fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                    )
                    .padding(horizontal = Spacing.lg, vertical = Spacing.xs)
                    .widthIn(max = MaxContentWidth),
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}
