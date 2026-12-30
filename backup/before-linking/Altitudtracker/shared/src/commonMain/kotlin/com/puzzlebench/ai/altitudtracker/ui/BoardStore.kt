package com.puzzlebench.ai.altitudtracker.ui

import androidx.compose.runtime.Composable
import com.puzzlebench.ai.altitudtracker.data.Board

/** Remembers, between starts of the app, the ESP32 chosen on this phone. */
interface BoardStore {
    /** Null until the first reading of a chosen board. */
    var board: Board?
}

@Composable
expect fun rememberBoardStore(): BoardStore
