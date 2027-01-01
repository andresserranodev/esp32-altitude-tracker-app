package com.puzzlebench.ai.altitudtracker.ui.connect

import altitudtracker.shared.generated.resources.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.puzzlebench.ai.altitudtracker.data.LinkProtocol
import com.puzzlebench.ai.altitudtracker.ui.components.HalfSheet
import com.puzzlebench.ai.altitudtracker.ui.components.SheetButtons
import com.puzzlebench.ai.altitudtracker.ui.viewmodel.CodeStep
import org.jetbrains.compose.resources.stringResource

/**
 * Asks for the code that the display of a new board shows, while [step] is not null. A tap outside does
 * nothing: closing it by accident would drop the connection and change the code.
 */
@Composable
fun CodeSheet(step: CodeStep?, boardName: String?, onSendCode: (Int) -> Unit, onCancel: () -> Unit) {
    var lastStep by remember { mutableStateOf(CodeStep.NEEDED) } // shown while the sheet leaves
    if (step != null) lastStep = step
    HalfSheet(
        visible = step != null,
        icon = Res.drawable.ic_lock,
        title = stringResource(Res.string.code_title),
        text = stringResource(Res.string.code_text),
        onClose = onCancel,
        subtitle = boardName,
        closesOnTapOutside = false,
    ) { CodeForm(lastStep, onSendCode, onCancel) }
}

@Composable
private fun CodeForm(step: CodeStep, onSendCode: (Int) -> Unit, onCancel: () -> Unit) {
    var code by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(step) { if (step == CodeStep.WRONG) code = "" }
    val checking = step == CodeStep.CHECKING
    val ready = code.length == LinkProtocol.CODE_LENGTH && !checking
    val send = { if (ready) onSendCode(code.toInt()) }
    val wrong = step == CodeStep.WRONG && code.isEmpty()
    CodeField(code, wrong, { if (!checking) code = it }, send)
    if (wrong) {
        Text(
            stringResource(Res.string.code_wrong),
            Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
        )
    }
    SheetButtons(
        stringResource(if (checking) Res.string.code_checking else Res.string.code_send),
        send,
        enabled = ready,
        onCancel,
    )
}
