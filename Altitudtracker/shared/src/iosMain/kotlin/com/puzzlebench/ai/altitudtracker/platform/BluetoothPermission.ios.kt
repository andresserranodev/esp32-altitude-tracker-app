package com.puzzlebench.ai.altitudtracker.platform

import androidx.compose.runtime.Composable
import platform.CoreBluetooth.CBManager
import platform.CoreBluetooth.CBManagerAuthorizationDenied
import platform.CoreBluetooth.CBManagerAuthorizationRestricted

/** iOS asks for the permission by itself the first time Bluetooth is used. */
@Composable
actual fun rememberBluetoothPermissionRequest(onResult: (granted: Boolean) -> Unit): () -> Unit = {
    val authorization = CBManager.authorization
    onResult(
        authorization != CBManagerAuthorizationDenied &&
            authorization != CBManagerAuthorizationRestricted,
    )
}
