package com.puzzlebench.ai.altitudtracker.ui.connect

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.puzzlebench.ai.altitudtracker.ui.components.GlassButton
import com.puzzlebench.ai.altitudtracker.ui.components.PrimaryButton
import com.puzzlebench.ai.altitudtracker.ui.viewmodel.ConnectionStatus
import com.puzzlebench.ai.altitudtracker.ui.viewmodel.MonitorState
import org.jetbrains.compose.resources.stringResource

@Composable
fun MainButton(state: MonitorState, onConnect: () -> Unit, onCancel: () -> Unit, modifier: Modifier) {
    if (state.status != ConnectionStatus.DISCONNECTED) {
        GlassButton(stringResource(Res.string.cancel), onCancel, modifier.fillMaxWidth())
    } else {
        PrimaryButton(
            stringResource(if (state.error == null) Res.string.connect else Res.string.retry),
            if (state.error == null) Res.drawable.ic_bluetooth_searching else Res.drawable.ic_refresh,
            onConnect,
            modifier,
        )
    }
}
