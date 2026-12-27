package com.andsi.airlyrics.lyrics.search

import com.andsi.airlyrics.core.model.SongIdentity
import com.andsi.airlyrics.core.model.WordLyricsSource
import com.andsi.airlyrics.lyrics.LyricsLookupCancellationToken
import com.andsi.airlyrics.lyrics.LyricsLookupRequest
import com.andsi.airlyrics.lyrics.LyricsProviderResult
import com.andsi.airlyrics.lyrics.isLyricsNetworkFailure
import com.andsi.airlyrics.lyrics.providers.NeteaseLyricsResult
import com.andsi.airlyrics.lyrics.patientWordLookupBudget
import com.andsi.airlyrics.lyrics.wordLookupStartBudget
import java.util.concurrent.CancellationException
import kotlin.time.TimeMark

internal fun ManualLyricsSearch.automaticWords(
    request: LyricsLookupRequest,
    line: NeteaseLyricsResult?,
    started: TimeMark,
    lineFailure: Throwable?,
): LyricsProviderResult? {
    val target = SongIdentity(request.title, request.artist, request.album, request.durationMs)
    if (target.title.isBlank() || target.artist.isBlank()) return null
    val keywords = target.searchTerms()
    val token = request.cancellationToken ?: LyricsLookupCancellationToken(target.storageKey(), 0)
    val known = line?.let {
        ManualWordRecording(
            WordLyricsSource.NETEASE, it.songId, SongIdentity(it.title, it.artist, it.album, it.durationMs),
        )
    }?.takeIf { (it.id.toLongOrNull() ?: 0L) > 0L && target.accepts(it.song) }

    fun canStart(): Boolean {
        token.throwIfCancellationRequested()
        return line == null || started.elapsedNow() < (if (request.patient) patientWordLookupBudget else wordLookupStartBudget)
    }

    var failure = lineFailure
    for (source in request.wordSources.distinct()) {
        if (lineFailure != null && source == WordLyricsSource.NETEASE) continue
        if (!canStart()) break
        try {
            // The services write names in their own way, so a search that finds nothing is repeated with less.
            var recordings = listOfNotNull(known?.takeIf { it.source == source })
            for (keyword in keywords) {
                if (recordings.isNotEmpty() || !canStart()) break
                recordings = searchWordRecordings(source, target, page = 1, keyword = keyword, token = token).recordings
                    .filter { it.related && it.id.isNotBlank() && target.accepts(it.song, it.requiresConfirmation) }
                    .sortedByDescending { target.accepts(it.song) }
            }
            // The same song is often listed more than once, and not every entry has word timing.
            for (recording in recordings.take(MAX_RECORDINGS)) {
                if (!canStart()) break
                val details = loadWordRecordingDetails(recording, token)
                val words = if (source == WordLyricsSource.KUGOU) {
                    val option = details.options.firstOrNull {
                        it.id.isNotBlank() && it.accessKey.isNotBlank() && target.accepts(it.song, it.requiresConfirmation)
                    } ?: continue
                    if (!canStart()) break
                    loadWordOption(option, token).versions.firstOrNull { it.id == "${recording.id}:${option.id}" }
                } else {
                    details.versions.firstOrNull { it.isWordTimed }
                }
                if (words != null && words.isWordTimed && target.accepts(words.song, words.requiresConfirmation)) {
                    return words.lyrics
                }
            }
        } catch (error: Exception) {
            token.throwIfCancellationRequested()
            if (error is CancellationException) throw error
            if (failure?.isLyricsNetworkFailure() != true) failure = error
        }
    }
    if (line == null) failure?.let { throw it }
    return null
}

private const val MAX_RECORDINGS = 2

private fun SongIdentity.accepts(candidate: SongIdentity): Boolean =
    matchesTitleArtistAndDurationIfKnown(candidate) &&
        (album.isBlank() || candidate.album.isBlank() ||
            SongIdentity.normalizeText(album) == SongIdentity.normalizeText(candidate.album))

/** Identical details are trusted unless the service itself doubts them; otherwise it has to be recognizably the same recording. */
private fun SongIdentity.accepts(candidate: SongIdentity, doubtful: Boolean): Boolean =
    if (accepts(candidate)) !doubtful else resemblesRecording(candidate)
