package com.andsi.airlyrics.lyrics.providers

internal object RomajiNative {
    init {
        LyricsNativeLibrary.ensureLoaded()
    }

    external fun romanize(text: String): String

    /** From 0 to 1, how much two names written in different scripts sound like the same. */
    external fun likeness(left: String, right: String): Double

    fun soundsLike(left: String, right: String): Boolean = try {
        likeness(left, right) >= MIN_LIKENESS
    } catch (_: LinkageError) {
        false
    }

    private const val MIN_LIKENESS = .9
}
