package com.andsi.airlyrics.lyrics.providers

import com.andsi.airlyrics.core.model.SongIdentity
import com.andsi.airlyrics.lyrics.LyricsLookupCancellationToken
import com.andsi.airlyrics.lyrics.LyricsLookupErrorType
import com.andsi.airlyrics.lyrics.LyricsLookupRequest
import com.andsi.airlyrics.lyrics.LyricsProvider
import com.andsi.airlyrics.lyrics.LyricsProviderResult
import org.json.JSONException
import org.json.JSONObject

/** lrc.red, a public catalogue of lyrics timed by word or by line, where each recording goes by its ISRC. */
internal class LrcRedProvider(
    private val web: LyricsWebClient = LyricsWebClient(ID, NAME),
) : LyricsProvider {
    override val id = ID
    override val name = NAME
    override val supportsWordTiming = true

    data class Match(val isrc: String, val song: SongIdentity, val score: Double)

    override fun fetch(request: LyricsLookupRequest): Result<LyricsProviderResult?> = runCatching {
        val song = SongIdentity(request.title, request.artist, request.album, request.durationMs)
        search(song, request.cancellationToken)
            .filter { SongMatch.sameDuration(song.durationMs, it.song.durationMs) }
            .take(MAX_TRIES)
            .firstNotNullOfOrNull { fetchRecording(it.isrc, it.song, request.cancellationToken) }
    }

    /** Best first, and only recordings of this song. */
    fun search(song: SongIdentity, token: LyricsLookupCancellationToken?): List<Match> {
        if (song.title.isBlank()) return emptyList()
        val words = "${SongMatch.withoutNotes(song.title).ifEmpty { song.title }} ${song.artist.split(artistSeparator).first()}"
        val body = web.get("$BASE_URL/search.json?${LyricsWebClient.query("q" to words)}", token) ?: return emptyList()
        return try {
            val hits = JSONObject(body).getJSONArray("hits")
            List(hits.length()) { hits.getJSONObject(it) }.mapNotNull { it.match(song) }
        } catch (error: JSONException) {
            throw web.failure(LyricsLookupErrorType.ParseError, "Invalid $NAME answer", error)
        }.distinctBy { it.isrc }.sortedByDescending { it.score }
    }

    fun fetchRecording(isrc: String, song: SongIdentity, token: LyricsLookupCancellationToken?): LyricsProviderResult? {
        require(isrcPattern.matches(isrc)) { "Unexpected recording code" }
        val text = web.get("$BASE_URL/s/$isrc.ttml", token) ?: return null
        return lyricsFromTtml(text, ID, NAME, song)
    }

    private fun JSONObject.match(song: SongIdentity): Match? {
        val isrc = optString("isrc").takeIf(isrcPattern::matches) ?: return null
        val found = SongIdentity(
            optString("title"), optString("artist"), optString("album"),
            (optDouble("duration", 0.0) * 1_000).toLong().coerceAtLeast(0L),
        )
        val score = SongMatch.score(song, listOf(found.title), listOf(found.artist), listOf(found.album))
            ?: SongMatch.scoreBySound(song, listOf(found.title), listOf(found.artist))
            ?: return null
        // Timing made by a model gives way to timing made by people.
        return Match(isrc, found, if (optBoolean("byModel")) score - MODEL_PENALTY else score)
    }

    companion object {
        const val ID = "lrcred"
        const val NAME = "lrc.red"
        private const val BASE_URL = "https://lrc.red"
        private const val MAX_TRIES = 2
        private const val MODEL_PENALTY = .12
        private val isrcPattern = Regex("[A-Z0-9]{12}")
        private val artistSeparator = Regex("""\s*[,;]\s*|\s+(?:feat|ft)\.?\s+""", RegexOption.IGNORE_CASE)
    }
}
