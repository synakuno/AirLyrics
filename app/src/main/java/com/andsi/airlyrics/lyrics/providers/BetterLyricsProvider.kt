package com.andsi.airlyrics.lyrics.providers

import com.andsi.airlyrics.core.model.SongIdentity
import com.andsi.airlyrics.lyrics.LyricsLookupCancellationToken
import com.andsi.airlyrics.lyrics.LyricsLookupErrorType
import com.andsi.airlyrics.lyrics.LyricsLookupRequest
import com.andsi.airlyrics.lyrics.LyricsProvider
import com.andsi.airlyrics.lyrics.LyricsProviderResult
import org.json.JSONException
import org.json.JSONObject

/** The public service of the Better Lyrics browser extension. It looks for the song itself and only returns its TTML. */
internal class BetterLyricsProvider(
    private val web: LyricsWebClient = LyricsWebClient(ID, NAME),
) : LyricsProvider {
    override val id = ID
    override val name = NAME
    override val supportsWordTiming = true

    override fun fetch(request: LyricsLookupRequest): Result<LyricsProviderResult?> = runCatching {
        lookup(SongIdentity(request.title, request.artist, request.album, request.durationMs), request.cancellationToken)
    }

    fun lookup(song: SongIdentity, token: LyricsLookupCancellationToken?): LyricsProviderResult? {
        if (song.title.isBlank() || song.artist.isBlank()) return null
        val query = LyricsWebClient.query(
            "s" to song.title,
            "a" to song.artist,
            "al" to song.album,
            "d" to if (song.durationMs > 0L) song.durationSeconds.toString() else "",
        )
        val body = web.get("$BASE_URL/getLyrics?$query", token) ?: return null
        val text = try {
            JSONObject(body).optString("ttml")
        } catch (error: JSONException) {
            throw web.failure(LyricsLookupErrorType.ParseError, "Invalid $NAME answer", error)
        }
        return lyricsFromTtml(text, ID, NAME, song)?.takeIf { it.timingFits(song.durationMs) }
    }

    companion object {
        const val ID = "betterlyrics"
        const val NAME = "Better Lyrics"
        private const val BASE_URL = "https://api.betterlyrics.org"
    }
}
