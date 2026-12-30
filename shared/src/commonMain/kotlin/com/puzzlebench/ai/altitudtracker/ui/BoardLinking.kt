package com.puzzlebench.ai.altitudtracker.ui

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import com.puzzlebench.ai.altitudtracker.data.LinkProtocol
import org.jetbrains.compose.resources.stringResource

/** Asks for the code that the display of a new board shows. */
@Composable
fun CodeForm(step: CodeStep, onSendCode: (Int) -> Unit) {
    var code by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(step) { if (step == CodeStep.WRONG) code = "" }
    val ready = code.length == LinkProtocol.CODE_LENGTH && step != CodeStep.CHECKING
    val send = { if (ready) onSendCode(code.toInt()) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        OutlinedTextField(
            value = code,
            onValueChange = { text -> code = text.filter { it in '0'..'9' }.take(LinkProtocol.CODE_LENGTH) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(Res.string.code_label)) },
            supportingText = if (step == CodeStep.WRONG) {
                { Text(stringResource(Res.string.code_wrong)) }
            } else null,
            isError = step == CodeStep.WRONG,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { send() }),
        )
        GlassButton(stringResource(Res.string.code_send), send, Modifier.fillMaxWidth(), enabled = ready)
    }
}

/** Name of the board in use, with the button that changes it. */
@Composable
fun BoardName(name: String, connected: Boolean, onRename: (String) -> Unit) {
    var editing by rememberSaveable { mutableStateOf(false) }
    if (editing) {
        SectionCard(stringResource(Res.string.rename)) { NameForm(name, connected, onRename) { editing = false } }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            BodyText(stringResource(Res.string.your_board, name))
            GlassButton(stringResource(Res.string.rename), { editing = true }, Modifier.fillMaxWidth(), enabled = connected)
        }
    }
}

@Composable
private fun NameForm(current: String, connected: Boolean, onRename: (String) -> Unit, onClose: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(current) }
    val ready = connected && name.isNotBlank()
    val save = {
        if (ready) {
            onClose()
            if (name.trim() != current) onRename(name.trim())
        }
    }
    BodyText(stringResource(Res.string.rename_text))
    OutlinedTextField(
        value = name,
        onValueChange = { if (LinkProtocol.nameFits(it)) name = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(Res.string.name_label)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { save() }),
    )
    GlassButton(stringResource(Res.string.save), save, Modifier.fillMaxWidth(), enabled = ready)
    GlassButton(stringResource(Res.string.cancel), onClose, Modifier.fillMaxWidth())
}
