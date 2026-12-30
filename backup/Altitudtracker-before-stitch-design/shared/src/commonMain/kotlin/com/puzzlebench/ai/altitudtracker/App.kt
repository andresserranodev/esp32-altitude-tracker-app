package com.puzzlebench.ai.altitudtracker

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.puzzlebench.ai.altitudtracker.ui.AppTheme
import com.puzzlebench.ai.altitudtracker.ui.MonitorScreen
import com.puzzlebench.ai.altitudtracker.ui.MonitorViewModel
import com.puzzlebench.ai.altitudtracker.ui.rememberBluetoothPermissionRequest

@Composable
fun App() {
    val viewModel = viewModel { MonitorViewModel() }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val debugEnabled by viewModel.debugEnabled.collectAsStateWithLifecycle()
    val connect = rememberBluetoothPermissionRequest { granted ->
        if (granted) viewModel.connect() else viewModel.onPermissionDenied()
    }

    AppTheme {
        MonitorScreen(
            state = state,
            debugEnabled = debugEnabled,
            onConnect = connect,
            onDisconnect = viewModel::disconnect,
            onSimulate = viewModel::simulate,
            onVersionTap = viewModel::onVersionTap,
        )
    }
}
