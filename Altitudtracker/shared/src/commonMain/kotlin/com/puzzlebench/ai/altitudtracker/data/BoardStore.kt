package com.puzzlebench.ai.altitudtracker.data

import androidx.compose.runtime.Composable
import com.puzzlebench.ai.altitudtracker.data.Board
import kotlin.uuid.Uuid

/** Remembers, between starts of the app, the ESP32 chosen on this phone and the key of the phone. */
interface BoardStore {
    /** Null until a chosen board accepts this phone. */
    var board: Board?

    /** Random, created the first time. The boards recognize this phone by it. */
    val phoneKey: Uuid
}

@Composable
expect fun rememberBoardStore(): BoardStore
