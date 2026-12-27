package com.andsi.airlyrics.lyrics.providers

import android.content.Context
import com.andsi.airlyrics.core.model.SongIdentity
import com.andsi.airlyrics.lyrics.LyricsLookupCancellationToken
import com.andsi.airlyrics.lyrics.LyricsLookupErrorType
import com.andsi.airlyrics.lyrics.LyricsLookupException
import com.andsi.airlyrics.lyrics.LyricsLookupRequest
import com.andsi.airlyrics.lyrics.LyricsProvider
import com.andsi.airlyrics.lyrics.LyricsProviderResult
import com.andsi.airlyrics.lyrics.parser.TtmlParseResult
import com.andsi.airlyrics.lyrics.parser.TtmlParser
import com.andsi.airlyrics.lyrics.parser.toParsedWordByWordLyrics
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** AMLL TTML DB, a public collection of word-timed lyrics with duets and backing vocals, made by its community. */
internal object AmllTtmlProvider : LyricsProvider {
    override val id = "amll"
    override val name = "AMLL TTML DB"
    override val supportsWordTiming = true

    private const val BASE_URL = "https://raw.githubusercontent.com/amll-dev/amll-ttml-db/refs/heads/main"
    private const val INDEX_FILE = "amll-ttml-index.jsonl"
    private const val INDEX_AGE_MS = 24 * 60 * 60 * 1_000L
    private const val TIMEOUT_MS = 12_000
    private const val MAX_BYTES = 12 * 1024 * 1024
    private const val MAX_TRIES = 3
    private const val LATE_TOLERANCE_MS = 8_000L

    private val lock = Any()
    private var loaded: Pair<Long, AmllTtmlIndex>? = null

    override fun fetch(request: LyricsLookupRequest): Result<LyricsProviderResult?> = runCatching {
        val song = SongIdentity(request.title, request.artist, request.album, request.durationMs)
        index(request.context, request.cancellationToken).search(song).take(MAX_TRIES).firstNotNullOfOrNull { match ->
            request.cancellationToken?.throwIfCancellationRequested()
            download(match.entry, request.cancellationToken)?.takeIf { it.fits(request.durationMs) }
        }
    }

    fun search(context: Context, song: SongIdentity, token: LyricsLookupCancellationToken): List<AmllTtmlIndex.Match> =
        index(context, token).search(song)

    fun fetchFile(context: Context, file: String, song: SongIdentity, token: LyricsLookupCancellationToken): LyricsProviderResult? {
        val entry = index(context, token).search(song).firstOrNull { it.entry.file == file }?.entry
            ?: AmllTtmlIndex.Entry(file, listOf(song.title), listOf(song.artist), listOf(song.album))
        return download(entry, token)
    }

    /** The catalogue has no durations, so a longer or much shorter recording only shows in the timing itself. */
    private fun LyricsProviderResult.fits(durationMs: Long): Boolean {
        if (durationMs <= 0L) return true
        val lastEndMs = wordByWordLines.maxOfOrNull { it.endMs } ?: return true
        return lastEndMs <= durationMs + LATE_TOLERANCE_MS && lastEndMs * 5 >= durationMs * 2
    }

    private fun download(entry: AmllTtmlIndex.Entry, token: LyricsLookupCancellationToken?): LyricsProviderResult? {
        require(entry.file.endsWith(".ttml") && '/' !in entry.file) { "Unexpected file name" }
        val text = get("$BASE_URL/raw-lyrics/${entry.file}", token)
        val document = (TtmlParser.parse(text, lenient = true) as? TtmlParseResult.Success)?.document ?: return null
        val parsed = document.toParsedWordByWordLyrics(allowLineOnly = true)
        if (parsed.lineLrc.isBlank()) return null
        return LyricsProviderResult(
            providerId = id,
            providerName = name,
            lineLrc = parsed.lineLrc,
            wordByWordLines = parsed.wordByWordLines,
            matchedTitle = entry.titles.firstOrNull().orEmpty(),
            matchedArtist = entry.artists.joinToString(", "),
            matchedAlbum = entry.albums.firstOrNull().orEmpty(),
        )
    }

    private fun index(context: Context, token: LyricsLookupCancellationToken?): AmllTtmlIndex = synchronized(lock) {
        val file = File(context.cacheDir, INDEX_FILE)
        val isFresh = file.isFile && System.currentTimeMillis() - file.lastModified() < INDEX_AGE_MS
        if (!isFresh) {
            try {
                val text = get("$BASE_URL/metadata/raw-lyrics-index.jsonl", token)
                val fresh = File(context.cacheDir, "$INDEX_FILE.new")
                fresh.writeText(text)
                if (!fresh.renameTo(file)) fresh.copyTo(file, overwrite = true)
            } catch (error: LyricsLookupException) {
                // Yesterday's catalogue is still useful without a connection.
                if (!file.isFile) throw error
            }
        }
        loaded?.takeIf { it.first == file.lastModified() }?.second
            ?: file.useLines { AmllTtmlIndex.parse(it) }.also { loaded = file.lastModified() to it }
    }

    private fun get(address: String, token: LyricsLookupCancellationToken?): String {
        token?.throwIfCancellationRequested()
        val connection = URL(address).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            val status = connection.responseCode
            if (status != HttpURLConnection.HTTP_OK) {
                throw LyricsLookupException(id, name, LyricsLookupErrorType.HttpError, "AMLL TTML DB answered $status")
            }
            val bytes = connection.inputStream.use { it.readUpTo(MAX_BYTES) }
            token?.throwIfCancellationRequested()
            return bytes.toString(Charsets.UTF_8)
        } catch (error: IOException) {
            throw LyricsLookupException(id, name, LyricsLookupErrorType.NetworkError, "AMLL TTML DB is unreachable", error)
        } finally {
            connection.disconnect()
        }
    }

    private fun java.io.InputStream.readUpTo(limit: Int): ByteArray {
        val output = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        while (true) {
            val count = read(buffer)
            if (count < 0) return output.toByteArray()
            if (output.size() + count > limit) throw IOException("Response is too large")
            output.write(buffer, 0, count)
        }
    }
}
