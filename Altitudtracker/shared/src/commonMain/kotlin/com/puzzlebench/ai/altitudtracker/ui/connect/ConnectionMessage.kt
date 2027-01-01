package com.puzzlebench.ai.altitudtracker.ui.connect

import altitudtracker.shared.generated.resources.*
import com.puzzlebench.ai.altitudtracker.data.AlertLevel
import com.puzzlebench.ai.altitudtracker.data.LinkError
import com.puzzlebench.ai.altitudtracker.ui.viewmodel.ConnectionStatus
import com.puzzlebench.ai.altitudtracker.ui.viewmodel.MonitorState
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

class ConnectionMessage(
    val icon: DrawableResource,
    val title: StringResource,
    val text: StringResource,
    /** Sets the color of the icon, or null for the neutral one. */
    val tone: AlertLevel?,
)

fun messageFor(state: MonitorState): ConnectionMessage = when (state.status) {
    ConnectionStatus.SEARCHING -> if (state.foundBoards.isNotEmpty()) {
        ConnectionMessage(
            Res.drawable.ic_bluetooth_searching,
            Res.string.choose_title,
            Res.string.choose_text,
            AlertLevel.INFO,
        )
    } else {
        ConnectionMessage(Res.drawable.ic_sync, Res.string.searching_title, Res.string.searching_text, AlertLevel.INFO)
    }

    ConnectionStatus.CONNECTING ->
        ConnectionMessage(
            Res.drawable.ic_sync,
            Res.string.connecting_title,
            Res.string.connecting_text,
            AlertLevel.INFO,
        )

    ConnectionStatus.CONNECTED -> if (state.codeStep != null) {
        ConnectionMessage(Res.drawable.ic_lock, Res.string.code_title, Res.string.code_text, AlertLevel.INFO)
    } else {
        ConnectionMessage(Res.drawable.ic_sync, Res.string.waiting_title, Res.string.waiting_text, AlertLevel.INFO)
    }

    ConnectionStatus.RECONNECTING ->
        ConnectionMessage(
            Res.drawable.ic_sync,
            Res.string.reconnecting_title,
            Res.string.reconnecting_text,
            AlertLevel.CAUTION,
        )

    ConnectionStatus.DISCONNECTED -> when (state.error) {
        null -> ConnectionMessage(Res.drawable.ic_bluetooth, Res.string.ready_title, Res.string.ready_text, null)

        LinkError.PERMISSION_DENIED ->
            ConnectionMessage(
                Res.drawable.ic_lock,
                Res.string.permission_title,
                Res.string.permission_text,
                AlertLevel.HIGH_RISK,
            )

        LinkError.BLUETOOTH_OFF -> ConnectionMessage(
            Res.drawable.ic_bluetooth_disabled,
            Res.string.bluetooth_off_title,
            Res.string.bluetooth_off_text,
            AlertLevel.HIGH_RISK,
        )

        LinkError.LOCATION_OFF -> ConnectionMessage(
            Res.drawable.ic_location_off,
            Res.string.location_off_title,
            Res.string.location_off_text,
            AlertLevel.HIGH_RISK,
        )

        LinkError.NOT_FOUND ->
            ConnectionMessage(
                Res.drawable.ic_sensors_off,
                Res.string.not_found_title,
                Res.string.not_found_text,
                AlertLevel.CAUTION,
            )

        LinkError.INCOMPATIBLE -> ConnectionMessage(
            Res.drawable.ic_system_update,
            Res.string.incompatible_title,
            Res.string.incompatible_text,
            AlertLevel.CAUTION,
        )

        LinkError.NOT_LINKED ->
            ConnectionMessage(
                Res.drawable.ic_lock,
                Res.string.not_linked_title,
                Res.string.not_linked_text,
                AlertLevel.CAUTION,
            )

        LinkError.FAILED ->
            ConnectionMessage(
                Res.drawable.ic_error,
                Res.string.failed_title,
                Res.string.failed_text,
                AlertLevel.CAUTION,
            )
    }
}
