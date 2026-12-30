package com.puzzlebench.ai.altitudtracker.data

/** One ESP32. [id] is how this phone identifies it, and [name] is what its display shows when it turns on. */
data class Board(val id: String, val name: String) {
    /** iPhones can change the id over time, so the name also counts when it belongs to a single board. */
    fun isSameAs(other: Board): Boolean = id == other.id || (name == other.name && name != SHARED_NAME)

    companion object {
        /** Boards with an old program all use this name. The current one adds a code: "AltitudTracker-3F2A". */
        const val SHARED_NAME = "AltitudTracker"
    }
}
