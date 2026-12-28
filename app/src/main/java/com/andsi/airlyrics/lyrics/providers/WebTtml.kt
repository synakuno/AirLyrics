package com.andsi.airlyrics.lyrics.providers

import com.andsi.airlyrics.core.model.SongIdentity
import com.andsi.airlyrics.lyrics.LyricsProviderResult
import com.andsi.airlyrics.lyrics.parser.TtmlParseResult
import com.andsi.airlyrics.lyrics.parser.TtmlParser
import com.andsi.airlyrics.lyrics.parser.toParsedWordByWordLyrics

private const val LATE_TOLERANCE_MS = 8_000L

/** Reads a TTML document that came from the network. Null if it has no lyrics with their time. */
internal fun lyricsFromTtml(text: String, providerId: String, providerName: String, song: SongIdentity): LyricsProviderResult? {
    val document = (TtmlParser.parse(text, lenient = true) as? TtmlParseResult.Success)?.document ?: return null
    val parsed = document.toParsedWordByWordLyrics(allowLineOnly = true)
    if (parsed.lineLrc.isBlank()) return null
    return LyricsProviderResult(
        providerId = providerId,
        providerName = providerName,
        lineLrc = parsed.lineLrc,
        wordByWordLines = parsed.wordByWordLines,
        matchedTitle = song.title,
        matchedArtist = song.artist,
        matchedAlbum = song.album,
        matchedDurationMs = song.durationMs,
    )
}

/** Some services do not say how long their recording is, so a longer or much shorter one only shows in its timing. */
internal fun LyricsProviderResult.timingFits(durationMs: Long): Boolean {
    if (durationMs <= 0L) return true
    val lastEndMs = wordByWordLines.maxOfOrNull { it.endMs } ?: return true
    return lastEndMs <= durationMs + LATE_TOLERANCE_MS && lastEndMs * 5 >= durationMs * 2
}
