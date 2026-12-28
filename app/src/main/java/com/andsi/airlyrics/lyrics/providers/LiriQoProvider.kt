package com.andsi.airlyrics.lyrics.providers

import com.andsi.airlyrics.core.model.SongIdentity
import com.andsi.airlyrics.lyrics.LyricsLookupCancellationToken
import com.andsi.airlyrics.lyrics.LyricsLookupErrorType
import com.andsi.airlyrics.lyrics.LyricsLookupRequest
import com.andsi.airlyrics.lyrics.LyricsPrecision
import com.andsi.airlyrics.lyrics.LyricsProvider
import com.andsi.airlyrics.lyrics.LyricsProviderResult
import com.andsi.airlyrics.lyrics.hasUsableLyrics
import com.andsi.airlyrics.lyrics.parser.LrcParser
import java.util.Locale
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** LiriQo asks several lyrics services at once, among them PetitLyrics from Japan, and says where each result comes from. */
internal class LiriQoProvider(
    // LiriQo asks for a fixed name for the app. It is the same for everybody, so it does not tell one phone from another.
    private val web: LyricsWebClient = LyricsWebClient(ID, NAME, mapOf("X-Client-ID" to "airlyrics-plus")),
) : LyricsProvider {
    override val id = ID
    override val name = NAME
    override val supportsWordTiming = true

    override fun fetch(request: LyricsLookupRequest): Result<LyricsProviderResult?> = runCatching {
        val song = SongIdentity(request.title, request.artist, request.album, request.durationMs)
        val found = search(song, request.cancellationToken)
        found.firstOrNull { it.precision == LyricsPrecision.WORD } ?: found.firstOrNull()
    }

    /** Every usable version of the song, in the order LiriQo prefers. */
    fun search(song: SongIdentity, token: LyricsLookupCancellationToken?): List<LyricsProviderResult> {
        if (song.title.isBlank() || song.artist.isBlank()) return emptyList()
        val query = LyricsWebClient.query(
            "title" to song.title,
            "artist" to song.artist,
            "album" to song.album,
            "duration" to if (song.durationMs > 0L) song.durationSeconds.toString() else "",
            "fast" to "1",
        )
        val body = web.get("$BASE_URL/lyrics?$query", token) ?: return emptyList()
        return try {
            read(JSONObject(body), song)
        } catch (error: JSONException) {
            throw web.failure(LyricsLookupErrorType.ParseError, "Invalid $NAME answer", error)
        }
    }

    private fun read(answer: JSONObject, song: SongIdentity): List<LyricsProviderResult> {
        val found = answer.optJSONObject("metadata")?.let { metadata ->
            SongIdentity(
                metadata.text("title").ifEmpty { song.title },
                metadata.text("artist").ifEmpty { song.artist },
                metadata.text("album"),
                (metadata.optDouble("duration", 0.0).takeUnless(Double::isNaN) ?: 0.0).times(1_000).toLong().coerceAtLeast(0L),
            )
        } ?: song
        if (!isSameSong(song, found)) return emptyList()
        val tracks = answer.optJSONArray("tracks") ?: JSONArray()
        val versions = listOfNotNull(answer.optJSONObject("primary")) + List(tracks.length()) { tracks.optJSONObject(it) }.filterNotNull()
        return versions.mapNotNull { it.lyrics(found) }
            .filter { it.hasUsableLyrics() && it.timingFits(song.durationMs) }
            .distinctBy { it.providerId to it.precision }
    }

    /** Titles are often written in another script, so the same artist and length are also enough. */
    private fun isSameSong(wanted: SongIdentity, found: SongIdentity): Boolean {
        val sameTitle = SongMatch.score(wanted, listOf(found.title), listOf(found.artist), listOf(found.album)) != null ||
            SongMatch.scoreBySound(wanted, listOf(found.title), listOf(found.artist)) != null
        if (sameTitle) return SongMatch.sameDuration(wanted.durationMs, found.durationMs)
        return wanted.durationMs > 0L && found.durationMs > 0L && SongMatch.sameArtist(wanted.artist, listOf(found.artist)) &&
            SongMatch.sameDuration(wanted.durationMs, found.durationMs, CLOSE_MS)
    }

    private fun JSONObject.lyrics(song: SongIdentity): LyricsProviderResult? {
        val upstream = listOf("upstreamProvider", "lyricsSource", "provider").map { text(it) }.firstOrNull { it.isNotEmpty() }.orEmpty()
        val providerId = if (upstream.isEmpty()) ID else "$ID:$upstream"
        val document = text("ttml").takeIf { it.isNotEmpty() }?.let { lyricsFromTtml(it, providerId, NAME, song) }
        if (document?.precision == LyricsPrecision.WORD) return document
        val timed = timedLines()?.let { lyricsFromTtml(it, providerId, NAME, song) }
        if (timed?.precision == LyricsPrecision.WORD) return timed
        (document ?: timed)?.let { return it }
        val lrc = text("lrc")
        if (LrcParser.parse(lrc).none { !it.isMetadata && it.text.isNotBlank() }) return null
        return LyricsProviderResult(
            providerId, NAME, lrc,
            matchedTitle = song.title, matchedArtist = song.artist, matchedAlbum = song.album, matchedDurationMs = song.durationMs,
        )
    }

    /** The lines that LiriQo has already read from other formats, written as TTML so that they take the usual way in. */
    private fun JSONObject.timedLines(): String? {
        val lines = optJSONArray("timed") ?: return null
        val wordsByLine = optJSONObject("words")
        val agents = linkedSetOf<String>()
        val paragraphs = StringBuilder()
        for (index in 0 until lines.length()) {
            val line = lines.optJSONObject(index) ?: continue
            val text = line.text("text")
            val start = line.optLong("start", -1L)
            val end = line.optLong("end", -1L)
            if (text.isEmpty() || start < 0L || end <= start || line.optBoolean("isInstrumental")) continue
            val agent = line.text("agent").filter { it.isLetterOrDigit() || it == '-' || it == '_' }
            if (agent.isNotEmpty()) agents += agent
            val words = line.optJSONArray("words") ?: wordsByLine?.optJSONArray(line.opt("id")?.toString().orEmpty())
            paragraphs.append("<p begin=\"${start.clock()}\" end=\"${end.clock()}\"")
            if (agent.isNotEmpty()) paragraphs.append(" ttm:agent=\"$agent\"")
            paragraphs.append('>').append(words?.spans(text) ?: text.xml()).append("</p>")
        }
        if (paragraphs.isEmpty()) return null
        val singers = agents.joinToString("") { "<ttm:agent type=\"${if (it == GROUP) "group" else "person"}\" xml:id=\"$it\"/>" }
        return "<tt xmlns=\"http://www.w3.org/ns/ttml\" xmlns:ttm=\"http://www.w3.org/ns/ttml#metadata\">" +
            "<head><metadata>$singers</metadata></head><body><div>$paragraphs</div></body></tt>"
    }

    /** Null unless the words add up to the line, since then their times cannot be trusted either. */
    private fun JSONArray.spans(line: String): String? {
        val joined = StringBuilder()
        val spans = StringBuilder()
        for (index in 0 until length()) {
            val word = optJSONObject(index) ?: return null
            val text = word.optString("text")
            val start = word.optLong("start", -1L)
            val end = word.optLong("end", -1L)
            if (text.isEmpty() || start < 0L || end <= start) return null
            joined.append(text)
            spans.append("<span begin=\"${start.clock()}\" end=\"${end.clock()}\">${text.xml()}</span>")
        }
        return spans.toString().takeIf { joined.isNotEmpty() && joined.trim().toString() == line }
    }

    private fun JSONObject.text(name: String): String = if (isNull(name)) "" else optString(name).trim()

    private fun String.xml() = replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    private fun Long.clock() = "%02d:%02d:%02d.%03d".format(Locale.ROOT, this / 3_600_000, this / 60_000 % 60, this / 1_000 % 60, this % 1_000)

    companion object {
        const val ID = "liriqo"
        const val NAME = "LiriQo"
        private const val BASE_URL = "https://api.liriqo-alfarrizi.my.id/v1"
        private const val GROUP = "v1000"
        private const val CLOSE_MS = 1_500L
    }
}
