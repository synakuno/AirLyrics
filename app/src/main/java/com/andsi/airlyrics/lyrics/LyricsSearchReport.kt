package com.andsi.airlyrics.lyrics

import com.andsi.airlyrics.core.model.LyricsSearchSource
import com.andsi.airlyrics.core.model.SongIdentity
import java.util.concurrent.ConcurrentHashMap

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
    /** The other titles that the sources without lyrics were asked for. */
    val otherTitles: List<String> = emptyList(),
) {
    data class Answer(
        val source: LyricsSearchSource,
        val hasLyrics: Boolean = false,
        val hasWords: Boolean = false,
        val hasVoices: Boolean = false,
        val hasRomaji: Boolean = false,
        val hasTranslation: Boolean = false,
        val error: LyricsLookupException? = null,
        /** The songs that came up without seeming to be the same one. */
        val similar: String = "",
    )

    companion object {
        @Volatile var last: LyricsSearchReport? = null

        /** Notes left by the providers about the last song that they did not find. */
        val similar = ConcurrentHashMap<String, String>()

        fun answer(source: LyricsSearchSource, result: Result<LyricsProviderResult?>, language: String): Answer {
            val lyrics = result.getOrNull() ?: return Answer(
                source, error = result.exceptionOrNull() as? LyricsLookupException, similar = similar[source.key].orEmpty(),
            )
            return Answer(
                source,
                hasLyrics = true,
                hasWords = lyrics.precision == LyricsPrecision.WORD,
                hasVoices = lyrics.wordByWordLines.haveVoices,
                hasRomaji = lyrics.wordByWordLines.any { it.romanizedText.isNotBlank() },
                hasTranslation = lyrics.isTranslatedFor(language),
            )
        }
    }
}
