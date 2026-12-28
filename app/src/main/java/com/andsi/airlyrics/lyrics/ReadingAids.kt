package com.andsi.airlyrics.lyrics

import com.andsi.airlyrics.lyrics.display.isChinese
import com.andsi.airlyrics.lyrics.parser.LrcParser

/** Tells how well a version of a song can be followed by somebody who uses the app in the [language]. */
internal class ReadingAids(val language: String) {
    /** From 0 to [BEST]. Romaji and a translation into the language weigh the same; another translation, half. */
    fun score(result: LyricsProviderResult): Int {
        val lines = LrcParser.parseWithTranslation(result.lineLrc, result.translatedLrc).filter { !it.isMetadata && it.text.isNotBlank() }
        if (lines.isEmpty()) return 0
        if (LanguageGuess.isIn(lines.map { it.text }, language)) return BEST
        val translations = lines.mapNotNull { line -> line.translation?.takeIf { it.isNotBlank() } }
        return romajiScore(result, lines.map { it.text }) + translationScore(translations, lines.size)
    }

    private fun romajiScore(result: LyricsProviderResult, texts: List<String>): Int {
        if (texts.count(LanguageGuess::needsRomanization) * 4 < texts.size) return FULL
        val foreign = result.wordByWordLines.filter { !it.isBackground && LanguageGuess.needsRomanization(it.text) }
        return if (foreign.isNotEmpty() && foreign.count { it.romanizedText.isNotBlank() } * 2 >= foreign.size) FULL else 0
    }

    private fun translationScore(translations: List<String>, total: Int): Int {
        // Lines that are already understood, such as those in English inside a Japanese song, often go without one.
        if (translations.size * 2 < total) return 0
        val parts = translations.flatMap { it.split(" / ", "\n") }
        return when {
            LanguageGuess.isIn(parts, language) -> FULL
            // Chinese services add theirs to everything, so it says nothing good about the lyrics.
            parts.count { it.isChinese() } * 2 >= parts.size -> 0
            else -> HALF
        }
    }

    companion object {
        const val BEST = 4
        private const val FULL = 2
        private const val HALF = 1
    }
}
