package com.andsi.airlyrics.lyrics.archive

import android.content.Context
import androidx.core.content.edit
import com.andsi.airlyrics.core.model.SongIdentity
import com.andsi.airlyrics.lyrics.BroadcastLyricsChangedPublisher
import com.andsi.airlyrics.lyrics.LyricsLookupErrorType
import com.andsi.airlyrics.lyrics.LyricsLookupException
import com.andsi.airlyrics.lyrics.LyricsLookupRequest
import com.andsi.airlyrics.lyrics.LyricsProviderResult
import com.andsi.airlyrics.lyrics.parser.TtmlParseResult
import com.andsi.airlyrics.lyrics.parser.TtmlParser
import com.andsi.airlyrics.lyrics.parser.toParsedWordByWordLyrics
import com.andsi.airlyrics.lyrics.storage.LyricsStorage
import com.andsi.airlyrics.lyrics.storage.ManualLyricsSelectionStore
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import java.util.zip.ZipFile
import org.json.JSONException
import org.json.JSONObject

/**
 * The curated TTML files of a GitHub repository. The whole repository is kept as one small ZIP, so it also works
 * offline, and GitHub answers for free when nothing has changed since the last time.
 */
internal object LyricsArchive {
    const val REPOSITORY = "synakuno/ttml-archive-es"
    const val PROVIDER_ID = "github-archive"

    private const val ADDRESS = "https://codeload.github.com/$REPOSITORY/zip/refs/heads/main"
    private const val CHECK_EVERY_MS = 5 * 60 * 1_000L
    private const val SEARCH_CHECK_EVERY_MS = 20_000L
    private const val TIMEOUT_MS = 6_000
    private const val MAX_ZIP_BYTES = 40L * 1024 * 1024
    private const val MAX_FILE_BYTES = 4L * 1024 * 1024

    data class Status(val songs: Int, val checkedAtMs: Long)

    sealed interface Refresh {
        data class Updated(val changed: Int) : Refresh
        object Current : Refresh
        object Failed : Refresh
    }

    /** When each file took its present content, to tell whether a version imported by hand is newer. */
    private class State(
        val etag: String,
        val checkedAtMs: Long,
        val files: Map<String, Known>,
    )

    private data class Known(val crc: Long, val sinceMs: Long)

    private val lock = Any()

    /** Held while talking to GitHub, apart from [lock] so that nobody waits for the network to read the copy. */
    private val network = Any()
    private val background = Executors.newSingleThreadExecutor { Thread(it, "AirLyrics-Archive") }
    private var state: State? = null
    private var catalog: LyricsArchiveCatalog? = null
    @Volatile private var failedAtMs = 0L
    @Volatile private var lastSong: SongIdentity? = null

    /** Changes with the archive and with what is chosen from it. */
    @Volatile var revision = 0
        private set

    fun status(context: Context): Status = synchronized(lock) {
        val current = load(context)
        Status(catalog?.songs?.size ?: 0, current?.checkedAtMs ?: 0L)
    }

    /** The archive's version of the song, unless the user has chosen or imported another one since. */
    fun lookup(request: LyricsLookupRequest, online: Boolean): LyricsProviderResult? {
        val context = request.context
        val song = SongIdentity(request.title, request.artist, request.album, request.durationMs)
        lastSong = song
        return lookup(context, song, online) { request.cancellationToken?.throwIfCancellationRequested() }
    }

    /** What [lookup] gives for the song with the copy at hand, to say where its lyrics come from. */
    fun peek(context: Context, song: SongIdentity): LyricsProviderResult? = lookup(context, song, online = false) {}

    private fun lookup(context: Context, song: SongIdentity, online: Boolean, checkCancelled: () -> Unit): LyricsProviderResult? {
        val selection = ManualLyricsSelectionStore.read(context, song)
        if (selection != null) {
            // Another source chosen by hand stays; a file of the archive chosen by hand keeps up with its corrections.
            if (selection.info.providerId != PROVIDER_ID) return null
            if (online && isStale(context)) background.execute { refresh(context, force = false) }
            return choices(context).getString(song.storageKey(), null)?.let { fetch(context, it) }
        }
        val stored = read(context, song)
        if (stored != null) {
            // The copy answers at once; a correction published since then replaces it on its own.
            if (online && isStale(context)) background.execute { refresh(context, force = false) }
            return stored.takeUnless { hasNewerChoice(context, song, it.sinceMs) }?.lyrics
        }
        if (!online || refresh(context, force = false, announce = false) !is Refresh.Updated) return null
        checkCancelled()
        return read(context, song)?.takeUnless { hasNewerChoice(context, song, it.sinceMs) }?.lyrics
    }

    /** Has the song on screen looked up again, such as when the archive changes. */
    fun announce(context: Context) {
        lastSong?.let { BroadcastLyricsChangedPublisher(context).publish(it) }
    }

    private class Stored(val lyrics: LyricsProviderResult, val sinceMs: Long)

    private fun read(context: Context, song: SongIdentity): Stored? = synchronized(lock) {
        val current = load(context) ?: return null
        val found = catalog?.find(song) ?: return null
        val lyrics = parse(context, found) ?: return null
        Stored(lyrics, current.files[found.path]?.sinceMs ?: 0L)
    }

    private fun parse(context: Context, found: ArchiveSong): LyricsProviderResult? {
        val text = readFile(context, found.path) ?: return null
        val document = (TtmlParser.parse(text, lenient = true) as? TtmlParseResult.Success)?.document ?: return null
        val parsed = document.toParsedWordByWordLyrics(allowLineOnly = true)
        if (parsed.lineLrc.isBlank()) return null
        return LyricsProviderResult(
            providerId = PROVIDER_ID,
            providerName = REPOSITORY,
            lineLrc = parsed.lineLrc,
            wordByWordLines = parsed.wordByWordLines,
            matchedTitle = found.titles.firstOrNull().orEmpty(),
            matchedArtist = found.artists.firstOrNull().orEmpty(),
            matchedAlbum = found.album,
            matchedDurationMs = found.durationMs,
        )
    }

    /** Every file that looks like [query], with how sure it is from 0 to 1. Songs just uploaded are included. */
    fun search(context: Context, query: SongIdentity): List<Pair<ArchiveSong, Double>> {
        val checkedAt = synchronized(lock) { load(context) }?.checkedAtMs ?: 0L
        val isRecent = System.currentTimeMillis() - checkedAt in 0 until SEARCH_CHECK_EVERY_MS
        val refreshed = if (isRecent) Refresh.Current else refresh(context, force = true)
        val songs = synchronized(lock) {
            load(context)
            catalog
        }
        if (songs == null && refreshed is Refresh.Failed) {
            throw LyricsLookupException(PROVIDER_ID, REPOSITORY, LyricsLookupErrorType.NetworkError, "The archive is not downloaded")
        }
        return songs?.search(query).orEmpty()
    }

    fun fetch(context: Context, path: String): LyricsProviderResult? = synchronized(lock) {
        load(context) ?: return null
        catalog?.songs?.firstOrNull { it.path == path }?.let { parse(context, it) }
    }

    /** Notes which file the user picked for [song], so that later corrections of that file reach it. */
    fun rememberChoice(context: Context, song: SongIdentity, lyrics: LyricsProviderResult) {
        val picked = SongIdentity(lyrics.matchedTitle, lyrics.matchedArtist, lyrics.matchedAlbum, lyrics.matchedDurationMs)
        val path = synchronized(lock) {
            load(context)
            catalog?.songs?.firstOrNull { it.identity() == picked }?.path
        }
        choices(context).edit { if (path == null) remove(song.storageKey()) else putString(song.storageKey(), path) }
        revision++
    }

    private fun choices(context: Context) = context.getSharedPreferences("lyrics_archive_choices", Context.MODE_PRIVATE)

    private fun isStale(context: Context): Boolean {
        val now = System.currentTimeMillis()
        val checkedAt = synchronized(lock) { load(context) }?.checkedAtMs ?: 0L
        return now - maxOf(checkedAt, failedAtMs) !in 0 until CHECK_EVERY_MS
    }

    private fun hasNewerChoice(context: Context, song: SongIdentity, sinceMs: Long): Boolean = LyricsStorage.withStorageLock {
        val local = LyricsStorage.readLyricsTextInfo(context, song.title, song.artist, song.durationMs)
            ?: return@withStorageLock false
        val byHand = local.provenance == LyricsStorage.PROVENANCE_MANUAL_IMPORT ||
            local.provenance == LyricsStorage.PROVENANCE_MANUAL_EDIT
        byHand && local.updatedAt > sinceMs
    }

    /**
     * Asks GitHub for news. Unless [force]d, it does so at most every few minutes. With [announce], the song on
     * screen is looked up again when something changed.
     */
    fun refresh(context: Context, force: Boolean, announce: Boolean = true): Refresh {
        val result = synchronized(network) {
            if (!force && !isStale(context)) return Refresh.Current
            try {
                download(context, System.currentTimeMillis()).also { failedAtMs = 0L }
            } catch (_: IOException) {
                // Without a connection the copy at hand is used, and the next songs do not wait for another attempt.
                failedAtMs = System.currentTimeMillis()
                Refresh.Failed
            }
        }
        if (announce && result is Refresh.Updated) announce(context)
        return result
    }

    private fun download(context: Context, now: Long): Refresh {
        val before = synchronized(lock) { load(context) }
        val connection = URL(ADDRESS).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            if (before != null) connection.setRequestProperty("If-None-Match", before.etag)
            val code = connection.responseCode
            if (before != null && code == HttpURLConnection.HTTP_NOT_MODIFIED) {
                synchronized(lock) { save(context, State(before.etag, now, before.files)) }
                return Refresh.Current
            }
            if (code != HttpURLConnection.HTTP_OK) throw IOException("GitHub answered $code")
            val fresh = File(context.filesDir, "$ZIP_NAME.new")
            connection.inputStream.use { input -> fresh.outputStream().use { copyLimited(input, it) } }
            return synchronized(lock) { adopt(context, fresh, before, connection.getHeaderField("ETag").orEmpty(), now) }
        } finally {
            connection.disconnect()
        }
    }

    private fun copyLimited(input: InputStream, output: OutputStream) {
        val buffer = ByteArray(32 * 1024)
        var total = 0L
        while (true) {
            val count = input.read(buffer)
            if (count < 0) return
            total += count
            if (total > MAX_ZIP_BYTES) throw IOException("The archive is too large")
            output.write(buffer, 0, count)
        }
    }

    private fun adopt(context: Context, fresh: File, before: State?, etag: String, now: Long): Refresh {
        val songs = mutableListOf<ArchiveSong>()
        val files = mutableMapOf<String, Known>()
        ZipFile(fresh).use { zip ->
            zip.entries().asSequence().filter { !it.isDirectory && it.name.endsWith(".ttml") && it.size <= MAX_FILE_BYTES }
                .forEach { entry ->
                    // GitHub wraps everything in one folder named after the branch.
                    val path = entry.name.substringAfter('/')
                    songs += ArchiveSong.read(path, zip.getInputStream(entry).use { it.readBytes() }.toString(Charsets.UTF_8))
                    val known = before?.files?.get(path)
                    files[path] = if (known?.crc == entry.crc) known else Known(entry.crc, now)
                }
        }
        val target = File(context.filesDir, ZIP_NAME)
        if (!fresh.renameTo(target)) fresh.copyTo(target, overwrite = true)
        catalog = LyricsArchiveCatalog(songs)
        val changed = files.count { (path, known) -> before?.files?.get(path)?.crc != known.crc } +
            before?.files.orEmpty().keys.count { it !in files }
        save(context, State(etag, now, files))
        revision++
        return if (changed == 0) Refresh.Current else Refresh.Updated(changed)
    }

    private fun load(context: Context): State? {
        state?.let { return it }
        val zip = File(context.filesDir, ZIP_NAME)
        val saved = File(context.filesDir, STATE_NAME)
        if (!zip.isFile || !saved.isFile) return null
        return try {
            val json = JSONObject(saved.readText())
            val files = json.getJSONObject("files")
            catalog = ZipFile(zip).use { archive ->
                LyricsArchiveCatalog(
                    archive.entries().asSequence()
                        .filter { !it.isDirectory && it.name.endsWith(".ttml") && it.size <= MAX_FILE_BYTES }
                        .map { entry ->
                            val text = archive.getInputStream(entry).use { it.readBytes() }.toString(Charsets.UTF_8)
                            ArchiveSong.read(entry.name.substringAfter('/'), text)
                        }.toList(),
                )
            }
            State(
                json.getString("etag"), json.getLong("checkedAt"),
                files.keys().asSequence().associateWith { path ->
                    files.getJSONObject(path).let { Known(it.getLong("crc"), it.getLong("since")) }
                },
            ).also { state = it }
        } catch (_: IOException) {
            null
        } catch (_: JSONException) {
            null
        }
    }

    private fun save(context: Context, next: State) {
        state = next
        val files = JSONObject()
        next.files.forEach { (path, known) -> files.put(path, JSONObject().put("crc", known.crc).put("since", known.sinceMs)) }
        File(context.filesDir, STATE_NAME).writeText(
            JSONObject().put("etag", next.etag).put("checkedAt", next.checkedAtMs).put("files", files).toString(),
        )
    }

    private fun readFile(context: Context, path: String): String? = try {
        ZipFile(File(context.filesDir, ZIP_NAME)).use { zip ->
            zip.entries().asSequence().firstOrNull { it.name.substringAfter('/') == path }
                ?.let { entry -> zip.getInputStream(entry).use { it.readBytes() }.toString(Charsets.UTF_8) }
        }
    } catch (_: IOException) {
        null
    }

    private const val ZIP_NAME = "lyrics_archive.zip"
    private const val STATE_NAME = "lyrics_archive.json"
}
