package com.puzzlebench.ai.altitudtracker.data

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import com.puzzlebench.ai.altitudtracker.data.Board
import kotlin.uuid.Uuid

private const val KEY_BOARD_ID = "board_id"
private const val KEY_BOARD_NAME = "board_name"
private const val KEY_PHONE = "phone_key"

private class PreferencesBoardStore(context: Context) : BoardStore {
    // The application context: the view model keeps this store longer than the activity lives.
    private val preferences = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    override var board: Board?
        get() {
            val id = preferences.getString(KEY_BOARD_ID, null) ?: return null
            return Board(id, preferences.getString(KEY_BOARD_NAME, null) ?: Board.SHARED_NAME)
        }
        set(value) = preferences.edit {
            putString(KEY_BOARD_ID, value?.id)
            putString(KEY_BOARD_NAME, value?.name)
        }

    override val phoneKey: Uuid
        get() = preferences.getString(KEY_PHONE, null)?.let(Uuid::parse)
            ?: Uuid.random().also { preferences.edit { putString(KEY_PHONE, it.toString()) } }
}

@Composable
actual fun rememberBoardStore(): BoardStore {
    val context = LocalContext.current
    return remember(context) { PreferencesBoardStore(context) }
}
