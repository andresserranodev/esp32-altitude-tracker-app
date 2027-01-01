package com.puzzlebench.ai.altitudtracker.ui.settings

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import com.puzzlebench.ai.altitudtracker.data.LinkProtocol
import com.puzzlebench.ai.altitudtracker.ui.components.HalfSheet
import com.puzzlebench.ai.altitudtracker.ui.components.SheetButtons
import org.jetbrains.compose.resources.stringResource

/** Changes the name of the board. The name is only sent while it is [connected]. */
@Composable
fun NameSheet(open: Boolean, current: String, connected: Boolean, onRename: (String) -> Unit, onClose: () -> Unit) {
    HalfSheet(
        visible = open,
        icon = Res.drawable.ic_edit,
        title = stringResource(Res.string.rename),
        text = stringResource(Res.string.rename_text),
        onClose = onClose,
    ) { NameForm(current, connected, onRename, onClose) }
}

@Composable
private fun NameForm(current: String, connected: Boolean, onRename: (String) -> Unit, onClose: () -> Unit) {
    // Selected, so that typing replaces the old name.
    var name by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(current, TextRange(0, current.length)))
    }
    var full by rememberSaveable { mutableStateOf(false) }
    val newName = name.text.trim()
    val ready = connected && newName.isNotEmpty()
    val save = {
        if (ready) {
            onClose()
            if (newName != current) onRename(newName)
        }
    }
    // Says why the name cannot be saved, or why it does not grow.
    val problem = when {
        !connected -> Res.string.reconnecting_title
        full -> Res.string.name_full
        newName.isEmpty() -> Res.string.name_empty
        else -> null
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() } // opens the keyboard with the sheet
    OutlinedTextField(
        value = name,
        onValueChange = {
            full = !LinkProtocol.nameFits(it.text)
            if (!full) name = it
        },
        modifier = Modifier.fillMaxWidth().focusRequester(focus),
        label = { Text(stringResource(Res.string.name_label)) },
        supportingText = problem?.let {
            { Text(stringResource(it), Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { save() }),
    )
    SheetButtons(stringResource(Res.string.save), save, enabled = ready, onClose)
}
