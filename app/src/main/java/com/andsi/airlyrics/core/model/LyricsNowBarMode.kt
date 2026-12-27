package com.andsi.airlyrics.core.model

/** How the lyrics reach the system's own surfaces: status bar chip, Now Bar and lock screen. */
enum class LyricsNowBarMode(val key: String) {
    /** As a media player whose title is the current line. */
    PLAYER("player"),

    /** As a promoted ongoing notification (Android 16 Live Update). */
    LIVE("live"),
    OFF("off"),
    ;

    companion object {
        fun fromKey(key: String?): LyricsNowBarMode = entries.firstOrNull { it.key == key } ?: PLAYER
    }
}
