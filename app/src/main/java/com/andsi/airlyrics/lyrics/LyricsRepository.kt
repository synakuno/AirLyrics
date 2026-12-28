package com.andsi.airlyrics.lyrics

import com.andsi.airlyrics.core.model.LyricsSearchMode
import com.andsi.airlyrics.lyrics.providers.SongAliasNative
import android.content.Context
import android.util.Log
import com.andsi.airlyrics.BuildConfig
import com.andsi.airlyrics.lyrics.archive.LyricsArchive
import com.andsi.airlyrics.lyrics.providers.SpicyLyricsProvider
import com.andsi.airlyrics.lyrics.providers.AmllTtmlProvider
import com.andsi.airlyrics.lyrics.providers.AppleLyricsProvider
import com.andsi.airlyrics.lyrics.providers.BetterLyricsProvider
import com.andsi.airlyrics.lyrics.providers.LiriQoProvider
import com.andsi.airlyrics.lyrics.providers.LocalLyricsProvider
import com.andsi.airlyrics.lyrics.providers.LrcRedProvider
import com.andsi.airlyrics.lyrics.providers.LrclibLyricsProvider
import com.andsi.airlyrics.lyrics.providers.MusixmatchLyricsProvider
import com.andsi.airlyrics.lyrics.providers.NeteaseLyricsProvider
import com.andsi.airlyrics.lyrics.providers.UnisonLyricsClient
import com.andsi.airlyrics.lyrics.storage.LyricsStorage
import com.andsi.airlyrics.lyrics.storage.SongAliasStore
import com.andsi.airlyrics.core.model.SongIdentity
import com.andsi.airlyrics.core.prefs.AppLanguage
import com.andsi.airlyrics.core.model.LyricsSearchSource
import com.andsi.airlyrics.core.model.LyricsSettings
import java.util.concurrent.Callable
import java.util.concurrent.CancellationException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

object LyricsRepository {
    private val onlineLyricsProviders = mapOf(
        LyricsSearchSource.NETEASE to NeteaseLyricsProvider,
        LyricsSearchSource.MUSIXMATCH to MusixmatchLyricsProvider,
        LyricsSearchSource.LRCLIB to LrclibLyricsProvider,
        LyricsSearchSource.SPICY to SpicyLyricsProvider,
        LyricsSearchSource.APPLE to AppleLyricsProvider,
        LyricsSearchSource.UNISON to UnisonLyricsClient(),
        LyricsSearchSource.AMLL to AmllTtmlProvider,
        LyricsSearchSource.LRC_RED to LrcRedProvider(),
        LyricsSearchSource.BETTER_LYRICS to BetterLyricsProvider(),
        LyricsSearchSource.LIRIQO to LiriQoProvider(),
    )

    fun lookupLyricsForPlayback(
        context: Context,
        settings: LyricsSettings,
        title: String,
        artist: String,
        album: String = "",
        durationMs: Long,
        cancellationToken: LyricsLookupCancellationToken? = null,
        spotifyTrackId: String? = null,
        onOnlineLookup: (() -> Unit)? = null,
    ): Result<LyricsProviderResult?> {
        if (settings.usesArchive) {
            val request = LyricsLookupRequest(context.applicationContext, title, artist, album, durationMs, cancellationToken)
            val archived = runCatching { LyricsArchive.lookup(request, online = settings.autoSearchOnline) }
            archived.exceptionOrNull()?.let { if (it is CancellationException) return Result.failure(it) }
            archived.getOrNull()?.let { lyrics ->
                return Result.success(if (settings.wordByWordLyricsEnabled) lyrics else lyrics.copy(wordByWordLines = emptyList()))
            }
        }
        return lookupLyricsWithProviders(
            context, onlineLyricsProviders, settings, title, artist, album, durationMs,
            cancellationToken, spotifyTrackId, onOnlineLookup,
        ).onSuccess { found ->
            if (found != null) {
                WordTimingUpgrade.consider(
                    context.applicationContext, onlineLyricsProviders, settings,
                    SongIdentity(title, artist, album, durationMs), spotifyTrackId, found,
                )
            }
        }
    }

    internal fun lookupLyricsWithProviders(
        context: Context,
        onlineLyricsProviders: Map<LyricsSearchSource, LyricsProvider>,
        settings: LyricsSettings,
        title: String,
        artist: String,
        album: String = "",
        durationMs: Long,
        cancellationToken: LyricsLookupCancellationToken? = null,
        spotifyTrackId: String? = null,
        onOnlineLookup: (() -> Unit)? = null,
    ): Result<LyricsProviderResult?> {
        val song = SongIdentity(title, artist, album, durationMs)
        registerConfirmedAliases(context.applicationContext, song)
        val token = cancellationToken ?: LyricsLookupCancellationToken(song.storageKey(), 0L)
        return runCatching {
            LyricsSearchCoordinator.begin(song, token, LyricsSearchOrigin.Automatic, LyricsSearchMode.Original).use { lease ->
                val committer = LyricsResultCommitter(context)
                LyricsRepositoryEngine(
                    localLyricsProvider = LocalLyricsProvider,
                    onlineLyricsProviders = onlineLyricsProviders,
                    settingsReader = { settings },
                    wordByWordLyricsReader = AndroidWordByWordLyricsReader,
                    commitOnlineResult = { request, result ->
                        committer.commitLookup(
                            lease = lease,
                            target = song,
                            request = request,
                            result = result,
                            saveLyricsText = settings.autoSaveLocal,
                            wordByWordEnabled = settings.wordByWordLyricsEnabled,
                        )
                    },
                    lookupLogger = AndroidLyricsLookupLogger,
                ).lookupLyricsForPlayback(
                    context = context,
                    title = title,
                    artist = artist,
                    album = album,
                    durationMs = durationMs,
                    cancellationToken = token,
                    spotifyTrackId = spotifyTrackId,
                    onOnlineLookup = onOnlineLookup,
                ).getOrThrow().let { result ->
                    token.throwIfCancellationRequested()
                    if (!settings.wordByWordLyricsEnabled) result?.copy(wordByWordLines = emptyList()) else result
                }
            }
        }
    }

    private fun registerConfirmedAliases(context: Context, song: SongIdentity) {
        val alias = runCatching { SongAliasStore.read(context, song) }.getOrNull() ?: return
        runCatching {
            SongAliasNative.registerJson(SongAliasStore.toNativeJson(listOf(alias)))
        }
    }
}

private const val SOURCES_AT_ONCE = 3
private const val SAME_RECORDING_MS = 3_000L
private const val MAX_OTHER_NAMES = 3
private typealias Question = (LyricsLookupCancellationToken?) -> Result<LyricsProviderResult?>

internal val wordLookupStartBudget = 4.seconds
internal val patientWordLookupBudget = 40.seconds

internal class LyricsRepositoryEngine(
    private val localLyricsProvider: LyricsProvider,
    private val onlineLyricsProviders: Map<LyricsSearchSource, LyricsProvider>,
    private val settingsReader: (Context) -> LyricsSettings,
    private val wordByWordLyricsReader: WordByWordLyricsReader,
    private val commitOnlineResult: (LyricsLookupRequest, LyricsProviderResult) -> LyricsProviderResult,
    private val cachedOnlineLyricsReader: (LyricsProvider, LyricsLookupRequest) -> LyricsProviderResult? = { provider, request -> provider.cached(request) },
    private val lookupLogger: LyricsLookupLogger = LyricsLookupLogger { _, _, _, _, _, _, _ -> },
    private val timeSource: TimeSource = TimeSource.Monotonic,
    private val patient: Boolean = false,
    private val together: Int = SOURCES_AT_ONCE,
    private val onUnanswered: () -> Unit = {},
    private val onReport: (LyricsSearchReport) -> Unit = {},
    private val automaticRomaji: AutomaticRomaji = AutomaticRomaji(),
) {
    fun lookupLyricsForPlayback(
        context: Context,
        title: String,
        artist: String,
        album: String = "",
        durationMs: Long,
        cancellationToken: LyricsLookupCancellationToken? = null,
        spotifyTrackId: String? = null,
        onOnlineLookup: (() -> Unit)? = null,
    ): Result<LyricsProviderResult?> {
        val appContext = context.applicationContext
        return runCatching {
            cancellationToken?.throwIfCancellationRequested()
            val settings = settingsReader(context)
            val options = settings.effectiveSearchOptions
            val request = LyricsLookupRequest(
                context = appContext,
                title = title,
                artist = artist,
                album = album,
                durationMs = durationMs,
                cancellationToken = cancellationToken,
                spotifyTrackId = spotifyTrackId.takeIf { options.useSpotifyId },
                wordSources = options.wordSources,
                translationLanguageCode = options.translation.languageCode,
                patient = patient,
            )
            fun commit(result: LyricsProviderResult): LyricsProviderResult {
                cancellationToken?.throwIfCancellationRequested()
                return commitOnlineResult(request, result)
            }

            localLyricsProvider.fetch(request).getOrThrow()?.let { local ->
                return@runCatching attachLocalWordByWordLyricsIfAvailable(
                    appContext, local, title, artist, durationMs, settings.wordByWordLyricsEnabled,
                )
            }

            val sources = settings.lyricsSearchSources.distinct()
            if (sources.isEmpty()) return@runCatching null
            val wordSources = sources.asSequence().withIndex().filter { (_, source) ->
                source in options.words && onlineLyricsProviders[source]?.supportsWordTiming == true
            }
            val wordRequest = request.copy(wantWords = true)
            // Comparing takes longer than keeping the first one, so it is left for later if the result can be replaced.
            val aids = if (options.preferReadingAids && (patient || !settings.autoSaveLocal)) {
                ReadingAids(AppLanguage.code(context), options.acceptEnglishTranslation)
            } else null

            if (aids != null && patient && settings.autoSearchOnline) {
                val readable = mostReadable(sources, request, options.words, aids)
                return@runCatching readable?.let(::commit)
            }

            val cached = bestWordLyrics(wordSources, aids) { (_, source) ->
                cancellationToken?.throwIfCancellationRequested()
                cachedOnlineLyricsReader(onlineLyricsProviders.getValue(source), wordRequest)
                    .also { cancellationToken?.throwIfCancellationRequested() }
            }
            if (!settings.autoSearchOnline) return@runCatching cached
            cached?.takeIf { aids == null || aids.score(it) == ReadingAids.BEST }?.let { result ->
                if (!settings.autoSaveLocal || (result.access != null)) return@runCatching result
                return@runCatching commit(result)
            }

            cancellationToken?.throwIfCancellationRequested()
            onOnlineLookup?.invoke()
            val prefetched = mutableMapOf<LyricsSearchSource, Result<LyricsProviderResult?>>()
            val words = bestWordLyrics(wordSources, aids, limitUpgradeTime = true) { (index, source) ->
                val attempt = fetchProvider(source, index, sources.size, wordRequest)
                prefetched[source] = attempt
                attempt.getOrNull()
            }
            // English only comes in once every source has been asked for the language of the app.
            val askedAll = wordSources.all { (_, source) -> source in prefetched }
            words?.let { return@runCatching commit(if (askedAll) withEnglish(it, aids, sources, wordRequest) else it) }

            val selected = lookupFallback(sources, request, prefetched, aids)?.let { withEnglish(it, aids, sources, request) }
            cancellationToken?.throwIfCancellationRequested()
            selected?.let {
                attachLocalWordByWordLyricsIfAvailable(
                    appContext, commit(it), title, artist, durationMs, settings.wordByWordLyricsEnabled,
                )
            }
        }
    }

    /**
     * Asks every source, a few at a time, so that a slow one does not leave the last ones without their turn. It ends
     * early only when there is nothing left to improve. Those that failed get a second chance, and those that did not
     * know the song are asked again if another one calls it by a different name.
     */
    private fun mostReadable(
        sources: List<LyricsSearchSource>,
        request: LyricsLookupRequest,
        wordSources: Set<LyricsSearchSource>,
        aids: ReadingAids,
    ): LyricsProviderResult? {
        val combiner = LyricsCombiner(aids)
        val answers = linkedMapOf<LyricsSearchSource, Result<LyricsProviderResult?>>()
        fun ask(asked: List<LyricsSearchSource>, request: LyricsLookupRequest) {
            for (group in asked.chunked(together)) {
                if (best(combiner, answers)?.let(aids::rank) == ReadingAids.TOP) return
                val found = askTogether(
                    group.map { source ->
                        question { token ->
                            fetchProvider(
                                source, sources.indexOf(source), sources.size,
                                request.copy(wantWords = source in wordSources, cancellationToken = token),
                            )
                        }
                    },
                    request.cancellationToken,
                )
                // A second answer only counts if it says more than the first.
                group.zip(found).forEach { (source, answer) ->
                    if (answer.getOrNull() != null || source !in answers) answers[source] = answer
                }
            }
        }
        ask(sources, request)
        ask(sources.filter { answers[it]?.mayImproveSoon() == true }, request)
        // The name that each source knows the song by, if it is not the one of the player.
        val renamed = mutableMapOf<LyricsSearchSource, LyricsLookupRequest>()
        val otherTitles = mutableListOf<String>()
        for ((title, artist) in otherNames(request, answers.values.mapNotNull { it.getOrNull() })) {
            val unaware = sources.filter { source -> answers[source]?.let { it.isSuccess && it.getOrNull() == null } == true }
            if (unaware.isEmpty()) break
            otherTitles += title
            val other = request.copy(title = title, artist = artist)
            ask(unaware, other)
            unaware.filter { answers[it]?.getOrNull() != null }.forEach { renamed[it] = other }
        }
        if (answers.values.any { it.mayImproveSoon() }) onUnanswered()

        val best = best(combiner, answers)
        val english = mutableListOf<LyricsSearchReport.Answer>()
        val readable = best?.let {
            withEnglish(it, aids, sources, request.copy(wantWords = true), renamed) { source, answer ->
                english += LyricsSearchReport.answer(source, answer, aids.language)
            }
        }
        val chosen = readable?.let { if (aids.lacksRomaji(it)) automaticRomaji.addTo(it, aids.language) else it }
        onReport(
            LyricsSearchReport(
                SongIdentity(request.title, request.artist, request.album, request.durationMs),
                answers.map { (source, answer) -> LyricsSearchReport.answer(source, answer, aids.language) }, chosen?.providerId,
                english = english, otherTitles = otherTitles,
            ),
        )
        return chosen
    }

    private fun best(
        combiner: LyricsCombiner,
        answers: Map<LyricsSearchSource, Result<LyricsProviderResult?>>,
    ): LyricsProviderResult? {
        val found = answers.values.mapNotNull { it.getOrNull() }.filter { !it.isUntimed }
        return combiner.best(found, onlyWords = true) ?: combiner.best(found, onlyWords = false)
    }

    /** The titles and artists of the same recording in another script, as in "Seishun Complex" and "青春コンプレックス". */
    private fun otherNames(request: LyricsLookupRequest, found: List<LyricsProviderResult>): List<Pair<String, String>> {
        if (request.durationMs <= 0L) return emptyList()
        fun String.isForeign() = LanguageGuess.needsRomanization(this)
        val matched = found.filter { lyrics ->
            abs(lyrics.matchedDurationMs - request.durationMs) <= SAME_RECORDING_MS && lyrics.matchedArtist.isNotBlank() &&
                lyrics.matchedTitle.isNotBlank() &&
                (lyrics.matchedTitle.isForeign() != request.title.isForeign() || lyrics.matchedArtist.isForeign() != request.artist.isForeign())
        }.map { it.matchedTitle to it.matchedArtist }
        return (found.flatMap { it.otherNames } + matched)
            .distinctBy { (title, artist) -> title.lowercase() to artist.lowercase() }
            .filterNot { (title, artist) -> title.equals(request.title, ignoreCase = true) && artist.equals(request.artist, ignoreCase = true) }
            .take(MAX_OTHER_NAMES)
    }

    /** What each one answers, in the same order. */
    private fun askTogether(questions: List<Question>, token: LyricsLookupCancellationToken?): List<Result<LyricsProviderResult?>> {
        val answers = if (questions.size <= 1) {
            questions.map { it(token) }
        } else {
            // Each one is cancelled on its own, since a source that ends would clear the cancellation of the others.
            val children = questions.map { LyricsLookupCancellationToken(token?.requestKey.orEmpty(), token?.generation ?: 0L) }
            val registration = token?.invokeOnCancellation { children.forEach { it.cancel() } }
            try {
                questions.zip(children)
                    .map { (ask, child) -> askers.submit(Callable { runCatching { ask(child).getOrThrow() } }) }
                    .map { it.get() }
            } finally {
                registration?.dispose()
            }
        }
        token?.throwIfCancellationRequested()
        return answers
    }

    /** It failed for a reason that passes, or left its translation for later. */
    private fun Result<LyricsProviderResult?>.mayImproveSoon(): Boolean {
        val error = exceptionOrNull() ?: return getOrNull()?.translationPending == true
        return error.isLyricsNetworkFailure() || (
            error is LyricsLookupException && when (error.errorType) {
                LyricsLookupErrorType.HttpError, LyricsLookupErrorType.RateLimited -> true
                // Musixmatch hands out its own keys and renews them.
                LyricsLookupErrorType.NeedCredential -> error.providerId == LyricsSearchSource.MUSIXMATCH.key
                else -> false
            }
        )
    }

    /** Asks the sources that translate into one language at a time for the English one, if it is welcome and still missing. */
    private fun withEnglish(
        found: LyricsProviderResult,
        aids: ReadingAids?,
        sources: List<LyricsSearchSource>,
        request: LyricsLookupRequest,
        renamed: Map<LyricsSearchSource, LyricsLookupRequest> = emptyMap(),
        onAnswer: (LyricsSearchSource, Result<LyricsProviderResult?>) -> Unit = { _, _ -> },
    ): LyricsProviderResult {
        if (aids == null || !aids.wantsEnglish(found)) return found
        val translators = sources.withIndex().filter { (_, source) -> onlineLyricsProviders[source]?.translatesOnRequest == true }
        if (translators.isEmpty()) return found
        val questions = translators.map { (index, source) ->
            val name = renamed[source] ?: request
            question { token ->
                fetchProvider(
                    source, index, sources.size,
                    request.copy(title = name.title, artist = name.artist, englishTranslation = true, cancellationToken = token),
                )
            }
        }
        val answers = askTogether(questions, request.cancellationToken)
        translators.zip(answers).forEach { (translator, answer) -> onAnswer(translator.value, answer) }
        return LyricsCombiner(aids).complete(found, answers.mapNotNull { it.getOrNull() })
    }

    private companion object {
        fun question(ask: Question): Question = ask

        val askers: ExecutorService = Executors.newCachedThreadPool { task ->
            Thread(task, "AirLyrics-Source").apply { isDaemon = true }
        }
    }

    private fun lookupFallback(
        sources: List<LyricsSearchSource>,
        request: LyricsLookupRequest,
        prefetched: Map<LyricsSearchSource, Result<LyricsProviderResult?>>,
        aids: ReadingAids?,
    ): LyricsProviderResult? {
        val found = mutableListOf<LyricsProviderResult>()
        var lookupError: Throwable? = null
        var textFallback: LyricsProviderResult? = null
        for ((index, source) in sources.withIndex()) {
            request.cancellationToken?.throwIfCancellationRequested()
            val attempt = prefetched[source] ?: fetchProvider(source, index, sources.size, request)
            attempt.exceptionOrNull()?.let { error ->
                if (lookupError?.isLyricsNetworkFailure() != true) lookupError = error
            }
            val result = attempt.getOrNull() ?: continue
            if (!result.isUntimed) {
                if (aids == null || aids.score(result) == ReadingAids.BEST) return result
                found += result
                continue
            }
            if (textFallback == null) textFallback = result
        }
        (aids?.let { LyricsCombiner(it).best(found, onlyWords = false) } ?: textFallback)?.let { return it }
        lookupError?.let { throw it }
        return null
    }

    private inline fun bestWordLyrics(
        sources: Sequence<IndexedValue<LyricsSearchSource>>,
        aids: ReadingAids?,
        limitUpgradeTime: Boolean = false,
        lookup: (IndexedValue<LyricsSearchSource>) -> LyricsProviderResult?,
    ): LyricsProviderResult? {
        val wordBudget = if (patient) patientWordLookupBudget else wordLookupStartBudget
        val start = if (limitUpgradeTime) timeSource.markNow() else null
        var hasTimedLyrics = false
        val found = mutableListOf<LyricsProviderResult>()
        var mixed: LyricsProviderResult? = null
        for (source in sources) {
            if (hasTimedLyrics && start != null && start.elapsedNow() >= wordBudget) break
            val result = lookup(source) ?: continue
            if (result.isUntimed || !result.hasUsableLyrics()) continue
            hasTimedLyrics = true
            if (aids != null) {
                // Lyrics that only time whole lines can still lend their translation.
                found += result
                val choice = LyricsCombiner(aids).best(found, onlyWords = true)
                if (choice != null && aids.score(choice) == ReadingAids.BEST) return choice
                continue
            }
            if (result.precision != LyricsPrecision.WORD) continue
            if (result.wordByWordLines.none { it.isLineOnly && !it.isBackground }) return result
            if (mixed == null) mixed = result
        }
        return if (aids == null) mixed else LyricsCombiner(aids).best(found, onlyWords = true)
    }

    private fun fetchProvider(
        source: LyricsSearchSource,
        index: Int,
        total: Int,
        request: LyricsLookupRequest,
    ): Result<LyricsProviderResult?> {
        request.cancellationToken?.throwIfCancellationRequested()
        val provider = checkNotNull(onlineLyricsProviders[source]) {
            "No online lyrics provider registered for source: ${source.key}"
        }
        fun progress(stage: LyricsLookupProviderStage) {
            lookupLogger.logProviderProgress(provider, index + 1, total, stage, BuildConfig.DEBUG)
        }

        progress(LyricsLookupProviderStage.ATTEMPT)
        val started = timeSource.markNow()
        val result = try {
            provider.fetch(request).getOrThrow()
        } catch (error: Exception) {
            request.cancellationToken?.throwIfCancellationRequested()
            if (error is CancellationException) throw error
            lookupLogger.logProviderFailure(
                provider, request.title, request.artist, request.durationMs, error,
                started.elapsedNow().inWholeMilliseconds, BuildConfig.DEBUG,
            )
            return Result.failure(error)
        }
        request.cancellationToken?.throwIfCancellationRequested()
        val usable = result?.takeIf { it.hasUsableLyrics() }
        progress(if (usable == null) LyricsLookupProviderStage.MISS else LyricsLookupProviderStage.MATCH)
        return Result.success(usable)
    }

    private fun attachLocalWordByWordLyricsIfAvailable(
        context: Context,
        result: LyricsProviderResult,
        title: String,
        artist: String,
        durationMs: Long,
        enabled: Boolean,
    ): LyricsProviderResult {
        if (result.isUntimed) return result
        if (!enabled) return if (result.wordByWordLines.isEmpty()) result else result.copy(wordByWordLines = emptyList())
        if (result.access != null || result.selectedManually) return result

        val cachedWordByWordLines = wordByWordLyricsReader.read(
            context = context,
            title = title,
            artist = artist,
            durationMs = durationMs,
            unisonOrigin = result.unisonOrigin,
        )
        if (cachedWordByWordLines.isEmpty()) return result

        return result.copy(wordByWordLines = cachedWordByWordLines)
    }
}

internal fun interface WordByWordLyricsReader {
    fun read(
        context: Context,
        title: String,
        artist: String,
        durationMs: Long,
        unisonOrigin: UnisonLyricsOrigin?,
    ): List<WordByWordLine>
}

internal fun interface LyricsLookupLogger {
    fun logProviderFailure(
        provider: LyricsProvider,
        title: String,
        artist: String,
        durationMs: Long,
        error: Throwable,
        elapsedMs: Long,
        debug: Boolean,
    )

    fun logProviderProgress(
        provider: LyricsProvider,
        priority: Int,
        total: Int,
        stage: LyricsLookupProviderStage,
        debug: Boolean,
    ) = Unit
}

internal enum class LyricsLookupProviderStage(val logValue: String) {
    ATTEMPT("provider_attempt"),
    MISS("provider_miss"),
    MATCH("provider_match")
}

private object AndroidWordByWordLyricsReader : WordByWordLyricsReader {
    override fun read(
        context: Context,
        title: String,
        artist: String,
        durationMs: Long,
        unisonOrigin: UnisonLyricsOrigin?,
    ): List<WordByWordLine> = LyricsStorage.readPlaybackWords(context, title, artist, durationMs, unisonOrigin)
}

internal object AndroidLyricsLookupLogger : LyricsLookupLogger {
    override fun logProviderFailure(
        provider: LyricsProvider,
        title: String,
        artist: String,
        durationMs: Long,
        error: Throwable,
        elapsedMs: Long,
        debug: Boolean,
    ) {
        val type = (error as? LyricsLookupException)?.errorType ?: LyricsLookupErrorType.Unknown
        val message = "source=${provider.id} lookup failed type=$type elapsedMs=$elapsedMs"
        if (debug) {
            Log.w("AirLyricsLyrics", "$message title=$title artist=$artist durationMs=$durationMs", error)
        } else {
            Log.w("AirLyricsLyrics", message)
        }
    }

    override fun logProviderProgress(
        provider: LyricsProvider,
        priority: Int,
        total: Int,
        stage: LyricsLookupProviderStage,
        debug: Boolean,
    ) {
        if (!debug) return
        Log.d(
            "AirLyricsLyrics",
            "stage=${stage.logValue} source=${provider.id} priority=$priority/$total",
        )
    }
}
