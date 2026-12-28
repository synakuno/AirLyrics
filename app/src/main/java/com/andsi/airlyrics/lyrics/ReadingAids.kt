package com.andsi.airlyrics.lyrics

import com.andsi.airlyrics.lyrics.parser.LrcLine
import com.andsi.airlyrics.lyrics.parser.LrcParser

/** Tells how well a version of a song can be followed by somebody who uses the app in the [language]. */
internal class ReadingAids(val language: String, val acceptsEnglish: Boolean = false) {
    /** What the results depend on, to know when it is worth looking again. */
    val key = if (acceptsEnglish) "$language,$ENGLISH" else language

    /** From 0 to [BEST]. Romaji and a translation into the language weigh the same; one into English, half, if it is welcome. */
    fun score(result: LyricsProviderResult): Int {
        val lines = result.lyricLines()
        if (lines.isEmpty()) return 0
        if (LanguageGuess.isIn(lines.map { it.text }, language)) return BEST
        return romajiScore(result, lines.map { it.text }) + translationScore(lines)
    }

    /**
     * Which of several versions to prefer. Among those timed word by word, first the ones that tell the voices apart,
     * since nobody else can lend them; then those that are easier to follow; and then those without gaps.
     */
    fun rank(result: LyricsProviderResult): Int {
        val isWord = result.precision == LyricsPrecision.WORD
        val voices = if (isWord && result.wordByWordLines.haveVoices) VOICES else 0
        val complete = if (!isWord || result.wordByWordLines.none { it.isLineOnly && !it.isBackground }) 1 else 0
        return voices + score(result) * 2 + complete
    }

    fun lacksRomaji(result: LyricsProviderResult): Boolean {
        val texts = result.lyricLines().map { it.text }
        return texts.isNotEmpty() && !LanguageGuess.isIn(texts, language) && romajiScore(result, texts) == 0
    }

    /** True if asking for the English translation can still add something. */
    fun wantsEnglish(result: LyricsProviderResult): Boolean {
        val lines = result.lyricLines()
        val texts = lines.map { it.text }
        return acceptsEnglish && texts.isNotEmpty() && translationScore(lines) == 0 &&
            !LanguageGuess.isIn(texts, language) && !LanguageGuess.isIn(texts, ENGLISH)
    }

    private fun romajiScore(result: LyricsProviderResult, texts: List<String>): Int {
        if (texts.count(LanguageGuess::needsRomanization) * 4 < texts.size) return FULL
        val foreign = result.wordByWordLines.filter { !it.isBackground && LanguageGuess.needsRomanization(it.text) }
        if (foreign.isEmpty() || foreign.count { it.romanizedText.isNotBlank() } * 2 < foreign.size) return 0
        // One written by people is still worth looking for.
        return if (LyricsSources.decode(result.providerId).romaji == AutomaticRomaji.ID) HALF else FULL
    }

    private fun translationScore(lines: List<LrcLine>): Int {
        val translations = lines.mapNotNull { line -> line.translation?.takeIf { it.isNotBlank() } }
        // Lines that are already understood, such as those in English inside a Japanese song, often go without one.
        val isPartial = translations.size * 2 < lines.size
        if (translations.size * 5 < lines.size) return 0
        val parts = translations.flatMap { it.split(" / ", "\n") }
        return when {
            LanguageGuess.isIn(parts, language) -> if (isPartial) HALF else FULL
            acceptsEnglish && !isPartial && LanguageGuess.isIn(parts, ENGLISH) -> HALF
            else -> 0
        }
    }

    companion object {
        const val BEST = 4

        /** The [rank] of lyrics that cannot be improved. */
        const val TOP = 109
        private const val VOICES = 100
        const val ENGLISH = "en"
        private const val FULL = 2
        private const val HALF = 1
    }
}

/** The sung lines with their translation, without credits. */
internal fun LyricsProviderResult.lyricLines(): List<LrcLine> =
    LrcParser.parseWithTranslation(lineLrc, translatedLrc).filter { !it.isMetadata && it.text.isNotBlank() }

/** Chinese services translate everything into Chinese, which counts only for those who use the app in that language. */
internal fun LyricsProviderResult.isTranslatedFor(language: String): Boolean {
    val translations = lyricLines().mapNotNull { line -> line.translation?.takeIf { it.isNotBlank() } }
    return translations.isNotEmpty() && (language == "zh" || !LanguageGuess.isIn(translations, "zh"))
}
