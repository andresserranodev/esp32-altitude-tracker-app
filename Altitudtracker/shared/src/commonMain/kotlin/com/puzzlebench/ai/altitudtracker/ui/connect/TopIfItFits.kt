package com.puzzlebench.ai.altitudtracker.ui.connect

import androidx.compose.runtime.Composable
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp

/** Shows [top] over [content] only if both fit in [viewport]. It can shrink, down to [minTopHeight]. */
@Composable
fun TopIfItFits(viewport: Dp, minTopHeight: Dp, top: @Composable () -> Unit, content: @Composable () -> Unit) {
    Layout(contents = listOf(top, content)) { (topParts, contentParts), constraints ->
        val body = contentParts.single().measure(constraints.copy(minHeight = 0))
        val room = viewport.roundToPx() - body.height
        val head = if (room < minTopHeight.roundToPx()) {
            null
        } else {
            topParts.single().measure(Constraints(maxWidth = constraints.maxWidth, maxHeight = room))
        }
        layout(body.width, body.height + (head?.height ?: 0)) {
            head?.place((body.width - head.width) / 2, 0)
            body.place(0, head?.height ?: 0)
        }
    }
}
