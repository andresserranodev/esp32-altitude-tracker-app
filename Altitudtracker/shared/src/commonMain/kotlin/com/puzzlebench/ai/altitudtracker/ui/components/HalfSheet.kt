package com.puzzlebench.ai.altitudtracker.ui.components

import altitudtracker.shared.generated.resources.*
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animate
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.puzzlebench.ai.altitudtracker.ui.theme.LARGE_TEXT
import com.puzzlebench.ai.altitudtracker.ui.theme.Spacing
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private val DragToClose = 96.dp

/** Below this height, as in landscape with the keyboard open, the whole sheet scrolls. */
private val ShortSheet = 360.dp

/**
 * Half sheet with a short form: its field and its [SheetButtons] go in [content]. The cross, Cancel, back
 * and dragging it down call [onClose]. It is part of the screen and not a dialog, because a text field
 * inside a dialog hangs the tests on the computer. Hide the screen below from screen readers with
 * [behindSheet]. Without [text], the [content] must scroll what does not fit.
 */
@Composable
fun HalfSheet(
    visible: Boolean,
    icon: DrawableResource,
    title: String,
    text: String?,
    onClose: () -> Unit,
    subtitle: String? = null,
    closesOnTapOutside: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    NavigationBackHandler(
        rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = visible,
        onBackCompleted = onClose,
    )
    AnimatedVisibility(visible, enter = fadeIn(), exit = fadeOut()) {
        Box(
            Modifier.fillMaxSize()
                .background(Color.Black.copy(alpha = 0.5f))
                // Always here, to keep the taps away from the screen below.
                .pointerInput(closesOnTapOutside, onClose) { detectTapGestures { if (closesOnTapOutside) onClose() } }
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            var dragged by remember { mutableFloatStateOf(0f) }
            val dragToClose = with(LocalDensity.current) { DragToClose.toPx() }
            Surface(
                Modifier.widthIn(max = MaxContentWidth).fillMaxWidth()
                    .semantics {
                        // screen readers announce the sheet and can close it with their own gesture
                        paneTitle = title
                        dismiss {
                            onClose()
                            true
                        }
                    }
                    .animateEnterExit(slideInVertically { it }, slideOutVertically { it })
                    .offset { IntOffset(0, dragged.roundToInt()) }
                    .pointerInput(Unit) { detectTapGestures {} } // a tap on the sheet is not outside
                    .draggable(
                        rememberDraggableState { dragged = (dragged + it).coerceAtLeast(0f) },
                        Orientation.Vertical,
                        onDragStopped = {
                            if (dragged > dragToClose) {
                                onClose()
                            } else {
                                animate(dragged, 0f) { value, _ -> dragged = value }
                            }
                        },
                    ),
                shape = MaterialTheme.shapes.large.copy(bottomStart = CornerSize(0.dp), bottomEnd = CornerSize(0.dp)),
                color = MaterialTheme.colorScheme.surface,
            ) {
                BoxWithConstraints(
                    Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)),
                ) {
                    SheetLayout(short = maxHeight < ShortSheet, icon, title, subtitle, text, onClose, content)
                }
            }
        }
    }
}

/** For the screen below a [HalfSheet]: while the sheet is open, screen readers must not leave it. */
fun Modifier.behindSheet(open: Boolean): Modifier = if (open) clearAndSetSemantics {} else this

@Composable
private fun SheetLayout(
    short: Boolean,
    icon: DrawableResource,
    title: String,
    subtitle: String?,
    text: String?,
    onClose: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val largeText = LocalDensity.current.fontScale >= LARGE_TEXT
    Column(
        (if (short) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(40.dp, 4.dp).background(MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small))
        // With large text and the keyboard open, only this part scrolls: the field and the button stay.
        Column(
            if (short ||
                text == null
            ) {
                Modifier
            } else {
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
            },
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!largeText) {
                    val scheme = MaterialTheme.colorScheme
                    IconTile(icon, scheme.secondaryContainer, scheme.onSecondaryContainer, 48.dp)
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        title,
                        Modifier.semantics { heading() },
                        style = with(MaterialTheme.typography) { if (largeText) titleMedium else headlineMedium },
                    )
                    if (subtitle != null) {
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                GlassIconButton(Res.drawable.ic_close, stringResource(Res.string.close), onClose)
            }
            if (text != null) BodyText(text)
        }
        content()
    }
}

/**
 * Buttons at the end of a sheet: Cancel, and the main one, which is filled and takes the rest of the
 * width. With large text only the main one stays, because both do not fit and the cross also closes.
 */
@Composable
fun SheetButtons(text: String, onClick: () -> Unit, enabled: Boolean, onCancel: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(IntrinsicSize.Min), // the same height, also if one has two lines
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        if (LocalDensity.current.fontScale < LARGE_TEXT) {
            CancelButton(onCancel, Modifier.fillMaxHeight())
        }
        PrimaryButton(text, icon = null, onClick, Modifier.weight(1f).fillMaxHeight(), enabled)
    }
}
