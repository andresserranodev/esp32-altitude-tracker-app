package com.puzzlebench.ai.altitudtracker.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import com.puzzlebench.ai.altitudtracker.ui.components.GlassSurface
import com.puzzlebench.ai.altitudtracker.ui.theme.Spacing

@Composable
fun SwitchCard(
    title: String,
    checked: Boolean,
    value: String? = null,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    GlassSurface(Modifier.fillMaxWidth()) {
        Option(title, value, Modifier.toggleable(checked, enabled, role = Role.Switch, onValueChange = onChange)) {
            Switch(checked, onCheckedChange = null, enabled = enabled)
        }
    }
}

/** The whole row is pressed, not only what it has at the [end]. */
@Composable
fun Option(title: String, value: String?, modifier: Modifier, end: @Composable () -> Unit) {
    Row(
        modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.touch).padding(Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (value != null) {
                Text(
                    value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        end()
    }
}
