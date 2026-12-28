package com.andsi.airlyrics.lyrics

import com.andsi.airlyrics.core.model.LyricsSearchSource
import com.andsi.airlyrics.core.model.SongIdentity

/** What each source answered the last time that better lyrics were looked for, so that nobody has to guess. */
internal data class LyricsSearchReport(
    val song: SongIdentity,
    val answers: List<Answer> = emptyList(),
    /** Where the chosen lyrics come from, or null if there were none. */
    val chosen: String? = null,
    val isSaved: Boolean = false,
    /** The lyrics were chosen, imported or edited by the user, so nothing was looked for. */
    val isProtected: Boolean = false,
    /** What was answered when the English translation was asked for, after nobody had the one of the app. */
    val english: List<Answer> = emptyList(),
) {
    data class Answer(
        val source: LyricsSearchSource,
        val hasLyrics: Boolean = false,
        val hasWords: Boolean = false,
        val hasVoices: Boolean = false,
        val hasRomaji: Boolean = false,
        val hasTranslation: Boolean = false,
        val error: LyricsLookupException? = null,
    )

    companion object {
        @Volatile var last: LyricsSearchReport? = null

        fun answer(source: LyricsSearchSource, result: Result<LyricsProviderResult?>): Answer {
            val lyrics = result.getOrNull() ?: return Answer(source, error = result.exceptionOrNull() as? LyricsLookupException)
            return Answer(
                source,
                hasLyrics = true,
                hasWords = lyrics.precision == LyricsPrecision.WORD,
                hasVoices = lyrics.wordByWordLines.haveVoices,
                hasRomaji = lyrics.wordByWordLines.any { it.romanizedText.isNotBlank() },
                hasTranslation = lyrics.lyricLines().any { !it.translation.isNullOrBlank() },
            )
        }
    }
}
