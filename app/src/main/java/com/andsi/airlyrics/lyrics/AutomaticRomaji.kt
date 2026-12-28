package com.andsi.airlyrics.lyrics

import com.andsi.airlyrics.lyrics.providers.RomajiNative

/** Romaji written by the phone for Japanese songs, when no source has it. Unusual readings can be wrong. */
internal class AutomaticRomaji(private val romanize: (List<String>) -> List<String> = ::onThePhone) {
    fun addTo(lyrics: LyricsProviderResult): LyricsProviderResult {
        if (lyrics.isUntimed || lyrics.access != null || lyrics.unisonOrigin != null) return lyrics
        val lines = lyrics.wordByWordLines.ifEmpty { lyrics.timedLines() }
        // Without kana, the characters are those of a Chinese song.
        val foreign = lines.count { LanguageGuess.needsRomanization(it.text) }
        if (foreign == 0 || lines.count { LanguageGuess.hasKana(it.text) } * 3 < foreign) return lyrics
        val written = romanize(lines.map { it.text.replace('\n', ' ') })
        if (written.size != lines.size || written.all { it.isBlank() }) return lyrics
        val sources = LyricsSources.decode(lyrics.providerId)
        val hasTranslation = lyrics.lyricLines().any { !it.translation.isNullOrBlank() }
        return lyrics.copy(
            providerId = sources.copy(
                romaji = ID, translation = sources.translation ?: sources.words.takeIf { hasTranslation },
                isByLine = lyrics.wordByWordLines.isEmpty(),
            ).encode(),
            wordByWordLines = lines.mapIndexed { index, line ->
                if (line.romanizedText.isBlank()) line.copy(romanizedText = written[index]) else line
            },
        )
    }

    /** Romaji belongs to the lines with words, so lyrics that only time whole lines get theirs without any word in them. */
    private fun LyricsProviderResult.timedLines(): List<WordByWordLine> {
        val lines = lyricLines()
        return lines.mapIndexed { index, line ->
            val next = lines.drop(index + 1).firstOrNull { it.timeMs > line.timeMs }?.timeMs ?: Long.MAX_VALUE
            WordByWordLine(
                line.timeMs, minOf(next, line.timeMs + LONGEST_LINE_MS), line.text,
                translatedText = line.translation.orEmpty(), isLineOnly = true,
            )
        }
    }

    companion object {
        const val ID = "auto"
        private const val LONGEST_LINE_MS = 8_000L

        private fun onThePhone(lines: List<String>): List<String> = try {
            RomajiNative.romanize(lines.joinToString("\n")).split('\n')
        } catch (_: LinkageError) {
            emptyList()
        }
    }
}
