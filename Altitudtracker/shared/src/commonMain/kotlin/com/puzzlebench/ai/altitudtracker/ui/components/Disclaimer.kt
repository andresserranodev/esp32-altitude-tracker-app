package com.puzzlebench.ai.altitudtracker.ui.components

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.puzzlebench.ai.altitudtracker.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** Legal notice at the bottom of the screens with alerts. It does not scroll away, but its cross closes it. */
@Composable
fun Disclaimer(onClose: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Row(
                Modifier
                    .windowInsetsPadding(
                        // Not over the keyboard, which belongs to the sheets.
                        WindowInsets.systemBars.union(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                    )
                    .padding(start = Spacing.lg, end = Spacing.xs)
                    .widthIn(max = MaxContentWidth),
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    stringResource(Res.string.disclaimer),
                    Modifier.weight(1f).padding(vertical = Spacing.xs),
                    style = MaterialTheme.typography.labelMedium,
                )
                val close = stringResource(Res.string.notice_close)
                IconButton(onClose, Modifier.size(Spacing.touch).semantics { contentDescription = close }) {
                    AppIcon(Res.drawable.ic_close, size = 20.dp)
                }
            }
        }
    }
}
