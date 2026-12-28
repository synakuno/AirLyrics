package com.andsi.airlyrics.lyrics

import android.content.Context
import androidx.core.content.edit
import com.andsi.airlyrics.core.model.LyricsSearchMode
import com.andsi.airlyrics.core.model.LyricsSearchSource
import com.andsi.airlyrics.core.model.LyricsSettings
import com.andsi.airlyrics.core.model.SongIdentity
import com.andsi.airlyrics.core.prefs.AppLanguage
import com.andsi.airlyrics.lyrics.storage.LyricsStorage
import java.util.concurrent.CancellationException
import java.util.concurrent.LinkedBlockingDeque
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

/**
 * Downloaded lyrics are shown at once, and meanwhile the sources are asked again, without hurry, for a better version:
 * timed word by word and, if the user prefers so, with romaji and a translation into the language of the app.
 * Lyrics that the user chose, imported or edited stay as they are.
 */
internal object WordTimingUpgrade {
    private const val PREFERENCES = "word_timing_upgrades"
    private const val RETRY_AFTER_MS = 3 * 24 * 60 * 60 * 1_000L
    private const val MAX_REMEMBERED = 500
    private const val RETRY_UNANSWERED_MS = 10 * 60 * 1_000L

    /** The newest song goes first, since it is the one that is playing. */
    private val worker = ThreadPoolExecutor(2, 2, 30L, TimeUnit.SECONDS, NewestFirst()) { Thread(it, "AirLyrics-WordUpgrade") }

    private class NewestFirst : LinkedBlockingDeque<Runnable>() {
        override fun offer(task: Runnable): Boolean = offerFirst(task)
    }

    fun consider(
        context: Context,
        providers: Map<LyricsSearchSource, LyricsProvider>,
        settings: LyricsSettings,
        song: SongIdentity,
        spotifyTrackId: String?,
        found: LyricsProviderResult,
    ) {
        if (!settings.autoSearchOnline || !settings.autoSaveLocal) return
        if (found.manualLocal || found.selectedManually) {
            LyricsSearchReport.last = LyricsSearchReport(song, isProtected = true)
        }
        if (!found.canBeUpgraded()) return
        val options = settings.effectiveSearchOptions
        val aids = if (options.preferReadingAids) ReadingAids(AppLanguage.code(context), options.acceptEnglishTranslation) else null
        val shown = if (aids == null) found else found.withStoredSource(context, song)
        val lacksWords = settings.wordByWordLyricsEnabled && shown.precision == LyricsPrecision.LINE
        if (!lacksWords && (aids == null || aids.rank(shown) == ReadingAids.TOP)) return
        val key = attemptKey(song, settings.lyricsSearchSources, aids)
        if (!isDue(context, key)) return
        worker.execute {
            val isAnswered = runCatching { upgrade(context, providers, settings, song, spotifyTrackId, shown, aids) }
            when {
                // The user opened the search for this song meanwhile, so it was not really tried.
                isAnswered.exceptionOrNull() is CancellationException -> remember(context, key, 0L)
                isAnswered.getOrDefault(false) -> remember(context, key, RETRY_AFTER_MS)
            }
        }
    }

    /** Saved lyrics come from the phone, and what the phone wrote in them can still be improved. */
    private fun LyricsProviderResult.withStoredSource(context: Context, song: SongIdentity): LyricsProviderResult {
        val stored = LyricsStorage.readLyricsTextInfo(context, song.title, song.artist, song.durationMs)?.providerId
        return if (stored.isNullOrBlank()) this else copy(providerId = stored)
    }

    internal fun LyricsProviderResult.canBeUpgraded(): Boolean =
        !manualLocal && !selectedManually && access == null && precision != LyricsPrecision.TEXT

    /** Neither the timing nor what helps to read may get worse. */
    internal fun LyricsProviderResult.improves(shown: LyricsProviderResult, aids: ReadingAids?): Boolean {
        val gainsWords = precision == LyricsPrecision.WORD && shown.precision == LyricsPrecision.LINE
        if (aids == null) return gainsWords
        val losesWords = precision != LyricsPrecision.WORD && shown.precision == LyricsPrecision.WORD
        if (isUntimed || losesWords) return false
        val gain = aids.rank(this) - aids.rank(shown)
        return if (gainsWords) wordByWordLines.haveVoices || aids.score(this) >= aids.score(shown) else gain > 0
    }

    private fun attemptKey(song: SongIdentity, sources: List<LyricsSearchSource>, aids: ReadingAids?): String =
        song.storageKey() + sources.map { it.key }.sorted().joinToString(",", prefix = "|") + aids?.let { "|${it.key}+6" }.orEmpty()

    /** True if the song has not been tried lately. Until all the sources answer, it counts as tried only for a while. */
    private fun isDue(context: Context, key: String): Boolean {
        val dueAt = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).getLong(key, 0L)
        val now = System.currentTimeMillis()
        if (now < dueAt && dueAt - now <= RETRY_AFTER_MS) return false
        remember(context, key, RETRY_UNANSWERED_MS)
        return true
    }

    private fun remember(context: Context, key: String, waitMs: Long) {
        val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        preferences.edit {
            if (preferences.all.size >= MAX_REMEMBERED) clear()
            putLong(key, System.currentTimeMillis() + waitMs)
        }
    }

    /** True if every source has had its say. */
    private fun upgrade(
        context: Context,
        providers: Map<LyricsSearchSource, LyricsProvider>,
        settings: LyricsSettings,
        song: SongIdentity,
        spotifyTrackId: String?,
        shown: LyricsProviderResult,
        aids: ReadingAids?,
    ): Boolean {
        var isAnswered = true
        val token = LyricsLookupCancellationToken(song.storageKey(), 0L)
        LyricsSearchCoordinator.begin(song, token, LyricsSearchOrigin.Automatic, LyricsSearchMode.Original).use { lease ->
            val committer = LyricsResultCommitter(context)
            LyricsRepositoryEngine(
                localLyricsProvider = NothingSaved,
                onlineLyricsProviders = providers,
                settingsReader = { settings },
                wordByWordLyricsReader = { _, _, _, _, _ -> emptyList() },
                commitOnlineResult = { _, result ->
                    if (result.improves(shown, aids)) {
                        committer.commitUpgrade(lease, song, result)
                        LyricsSearchReport.last = LyricsSearchReport.last?.takeIf { it.song == song }?.copy(isSaved = true)
                    }
                    result
                },
                lookupLogger = AndroidLyricsLookupLogger,
                patient = true,
                onUnanswered = { isAnswered = false },
                onReport = { LyricsSearchReport.last = it },
            ).lookupLyricsForPlayback(
                context, song.title, song.artist, song.album, song.durationMs, token, spotifyTrackId,
            ).onFailure {
                if (it is CancellationException) throw it
                isAnswered = isAnswered && !it.isLyricsNetworkFailure()
            }
        }
        return isAnswered
    }

    private object NothingSaved : LyricsProvider {
        override val id = "none"
        override val name = "None"
        override fun fetch(request: LyricsLookupRequest): Result<LyricsProviderResult?> = Result.success(null)
    }
}
