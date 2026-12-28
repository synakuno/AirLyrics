package com.andsi.airlyrics.lyrics.providers

internal object RomajiNative {
    init {
        LyricsNativeLibrary.ensureLoaded()
    }

    external fun romanize(text: String): String
}
