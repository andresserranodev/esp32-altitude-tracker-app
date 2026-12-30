package com.puzzlebench.ai.altitudtracker.data

/**
 * One ESP32. [id] is how this phone identifies it. Its display shows the [name] when it turns on, and
 * any linked phone can change it.
 */
data class Board(val id: String, val name: String) {
    /** iPhones can change the id over time, so the name also counts when it belongs to a single board. */
    fun isSameAs(other: Board): Boolean =
        id == other.id || (name == other.name && name != SHARED_NAME && name != OLD_SHARED_NAME)

    companion object {
        /** Name while the real one has not arrived. Several boards can have it at once. */
        const val SHARED_NAME = "AT-Buddy"

        /** Name that every board used with the first programs. */
        private const val OLD_SHARED_NAME = "AltitudTracker"
    }
}
