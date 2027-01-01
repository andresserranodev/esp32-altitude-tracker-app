package com.puzzlebench.ai.altitudtracker.ui.connect

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.puzzlebench.ai.altitudtracker.data.LinkProtocol
import com.puzzlebench.ai.altitudtracker.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** One field drawn as a box for each digit, so that pasting, deleting and screen readers work as usual. */
@Composable
fun CodeField(code: String, wrong: Boolean, onChange: (String) -> Unit, onDone: () -> Unit) {
    val label = stringResource(Res.string.code_label)
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() } // opens the keyboard with the sheet
    BasicTextField(
        value = code,
        onValueChange = { text -> onChange(text.filter { it in '0'..'9' }.take(LinkProtocol.CODE_LENGTH)) },
        modifier = Modifier.fillMaxWidth().focusRequester(focus).semantics { contentDescription = label },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        singleLine = true,
        decorationBox = { field ->
            Box {
                Box(Modifier.matchParentSize().alpha(0f)) { field() }
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    repeat(LinkProtocol.CODE_LENGTH) { index ->
                        DigitBox(code.getOrNull(index), next = index == code.length, wrong, Modifier.weight(1f))
                    }
                }
            }
        },
    )
}

@Composable
private fun DigitBox(digit: Char?, next: Boolean, wrong: Boolean, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier.defaultMinSize(minHeight = 64.dp),
        shape = MaterialTheme.shapes.medium,
        color = scheme.surfaceContainerLow,
        contentColor = scheme.onSurface,
        border = BorderStroke(
            if (next || wrong) 2.dp else 1.dp,
            if (wrong) {
                scheme.error
            } else if (next) {
                scheme.primary
            } else {
                scheme.outline
            },
        ),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(digit?.toString().orEmpty(), style = MaterialTheme.typography.headlineMedium)
        }
    }
}
