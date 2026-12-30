package com.puzzlebench.ai.altitudtracker.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.puzzlebench.ai.altitudtracker.data.Board
import platform.Foundation.NSUserDefaults

private const val KEY_BOARD_ID = "board_id"
private const val KEY_BOARD_NAME = "board_name"

private object UserDefaultsBoardStore : BoardStore {
    private val defaults = NSUserDefaults.standardUserDefaults

    override var board: Board?
        get() {
            val id = defaults.stringForKey(KEY_BOARD_ID) ?: return null
            return Board(id, defaults.stringForKey(KEY_BOARD_NAME) ?: Board.SHARED_NAME)
        }
        set(value) {
            if (value == null) {
                defaults.removeObjectForKey(KEY_BOARD_ID)
                defaults.removeObjectForKey(KEY_BOARD_NAME)
            } else {
                defaults.setObject(value.id, KEY_BOARD_ID)
                defaults.setObject(value.name, KEY_BOARD_NAME)
            }
        }
}

@Composable
actual fun rememberBoardStore(): BoardStore = remember { UserDefaultsBoardStore }
