package com.andsi.airlyrics.core.model

/** How the lyrics reach the lock screen. */
enum class LyricsNowBarMode(val key: String) {
    /** In the Now Bar, as a media player whose title grows with the voice. */
    PLAYER("player"),

    /** As the lyrics card itself, drawn over the lock screen. Needs the accessibility permission. */
    CARD("card"),
    OFF("off"),
    ;

    companion object {
        fun fromKey(key: String?): LyricsNowBarMode = entries.firstOrNull { it.key == key } ?: PLAYER
    }
}
