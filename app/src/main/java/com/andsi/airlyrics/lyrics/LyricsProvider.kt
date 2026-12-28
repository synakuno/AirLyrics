package com.andsi.airlyrics.lyrics

interface LyricsProvider {
    val id: String
    val name: String
    @Suppress("SameReturnValue")
    val supportsWordTiming: Boolean get() = false

    /** The translation has to be asked for in one language at a time. */
    @Suppress("SameReturnValue")
    val translatesOnRequest: Boolean get() = false

    fun cached(request: LyricsLookupRequest): LyricsProviderResult? = null

    fun fetch(request: LyricsLookupRequest): Result<LyricsProviderResult?>
}
