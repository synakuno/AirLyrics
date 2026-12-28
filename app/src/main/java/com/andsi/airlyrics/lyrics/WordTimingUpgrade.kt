package com.andsi.airlyrics.lyrics

import android.content.Context
import androidx.core.content.edit
import com.andsi.airlyrics.core.model.LyricsSearchMode
import com.andsi.airlyrics.core.model.LyricsSearchSource
import com.andsi.airlyrics.core.model.LyricsSettings
import com.andsi.airlyrics.core.model.SongIdentity
import com.andsi.airlyrics.core.prefs.AppLanguage
import java.util.concurrent.Executors

/**
 * Downloaded lyrics are shown at once, and meanwhile the sources are asked again, without hurry, for a better version:
 * timed word by word and, if the user prefers so, with romaji and a translation into the language of the app.
 * Lyrics that the user chose, imported or edited stay as they are.
 */
internal object WordTimingUpgrade {
    private const val PREFERENCES = "word_timing_upgrades"
    private const val RETRY_AFTER_MS = 3 * 24 * 60 * 60 * 1_000L
    private const val MAX_REMEMBERED = 500
    private val worker = Executors.newSingleThreadExecutor { Thread(it, "AirLyrics-WordUpgrade") }

    fun consider(
        context: Context,
        providers: Map<LyricsSearchSource, LyricsProvider>,
        settings: LyricsSettings,
        song: SongIdentity,
        spotifyTrackId: String?,
        shown: LyricsProviderResult,
    ) {
        if (!settings.autoSearchOnline || !settings.autoSaveLocal || !shown.canBeUpgraded()) return
        val options = settings.effectiveSearchOptions
        val aids = if (options.preferReadingAids) ReadingAids(AppLanguage.code(context), options.acceptEnglishTranslation) else null
        val lacksWords = settings.wordByWordLyricsEnabled && shown.precision == LyricsPrecision.LINE
        if (!lacksWords && (aids == null || aids.score(shown) == ReadingAids.BEST)) return
        if (!remember(context, song, settings.lyricsSearchSources, aids)) return
        worker.execute { runCatching { upgrade(context, providers, settings, song, spotifyTrackId, shown, aids) } }
    }

    internal fun LyricsProviderResult.canBeUpgraded(): Boolean =
        !manualLocal && !selectedManually && access == null && precision != LyricsPrecision.TEXT

    /** Neither the timing nor what helps to read may get worse. */
    internal fun LyricsProviderResult.improves(shown: LyricsProviderResult, aids: ReadingAids?): Boolean {
        val gainsWords = precision == LyricsPrecision.WORD && shown.precision == LyricsPrecision.LINE
        if (aids == null) return gainsWords
        val gain = aids.score(this) - aids.score(shown)
        val losesWords = precision != LyricsPrecision.WORD && shown.precision == LyricsPrecision.WORD
        return !isUntimed && !losesWords && (gain > 0 || (gain == 0 && gainsWords))
    }

    /** True if the song has not been tried lately with these sources; from now on it has. */
    private fun remember(context: Context, song: SongIdentity, sources: List<LyricsSearchSource>, aids: ReadingAids?): Boolean {
        val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val key = song.storageKey() + sources.map { it.key }.sorted().joinToString(",", prefix = "|") +
            aids?.let { "|${it.key}+2" }.orEmpty()
        if (now - preferences.getLong(key, 0L) in 0 until RETRY_AFTER_MS) return false
        preferences.edit {
            if (preferences.all.size >= MAX_REMEMBERED) clear()
            putLong(key, now)
        }
        return true
    }

    private fun upgrade(
        context: Context,
        providers: Map<LyricsSearchSource, LyricsProvider>,
        settings: LyricsSettings,
        song: SongIdentity,
        spotifyTrackId: String?,
        shown: LyricsProviderResult,
        aids: ReadingAids?,
    ) {
        val token = LyricsLookupCancellationToken(song.storageKey(), 0L)
        LyricsSearchCoordinator.begin(song, token, LyricsSearchOrigin.Automatic, LyricsSearchMode.Original).use { lease ->
            val committer = LyricsResultCommitter(context)
            LyricsRepositoryEngine(
                localLyricsProvider = NothingSaved,
                onlineLyricsProviders = providers,
                settingsReader = { settings },
                wordByWordLyricsReader = { _, _, _, _, _ -> emptyList() },
                commitOnlineResult = { _, result ->
                    if (result.improves(shown, aids)) committer.commitUpgrade(lease, song, result)
                    result
                },
                lookupLogger = AndroidLyricsLookupLogger,
                patient = true,
            ).lookupLyricsForPlayback(
                context, song.title, song.artist, song.album, song.durationMs, token, spotifyTrackId,
            )
        }
    }

    private object NothingSaved : LyricsProvider {
        override val id = "none"
        override val name = "None"
        override fun fetch(request: LyricsLookupRequest): Result<LyricsProviderResult?> = Result.success(null)
    }
}
