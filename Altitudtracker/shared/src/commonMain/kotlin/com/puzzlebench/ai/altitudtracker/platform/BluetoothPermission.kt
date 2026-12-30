package com.puzzlebench.ai.altitudtracker.platform

import androidx.compose.runtime.Composable

/** Returns a function that asks for the Bluetooth permission, if the system needs it. */
@Composable
expect fun rememberBluetoothPermissionRequest(onResult: (granted: Boolean) -> Unit): () -> Unit
