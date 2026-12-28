package com.andsi.airlyrics.lyrics.providers

internal object RomajiNative {
    init {
        LyricsNativeLibrary.ensureLoaded()
    }

    external fun romanize(text: String): String

    /** From 0 to 1, how much two names written in different scripts sound like the same. */
    external fun likeness(left: String, right: String): Double
}
