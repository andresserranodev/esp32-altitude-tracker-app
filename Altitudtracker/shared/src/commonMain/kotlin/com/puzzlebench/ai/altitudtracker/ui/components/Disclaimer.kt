package com.puzzlebench.ai.altitudtracker.ui.components

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.puzzlebench.ai.altitudtracker.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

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
                        // Not over the keyboard, which belongs to the sheets.
                        WindowInsets.systemBars.union(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                    )
                    .padding(horizontal = Spacing.lg, vertical = Spacing.xs)
                    .widthIn(max = MaxContentWidth),
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}
