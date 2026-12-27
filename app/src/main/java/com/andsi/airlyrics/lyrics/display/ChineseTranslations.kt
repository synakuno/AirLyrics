package com.andsi.airlyrics.lyrics.display

import com.andsi.airlyrics.lyrics.WordByWordLine
import com.andsi.airlyrics.lyrics.parser.LrcLine

/** Chinese services add their own translation to foreign songs; these take it out and leave the lyrics alone. */
internal fun List<LrcLine>.withoutChineseTranslations(): List<LrcLine> {
    // In a Chinese song the Chinese lines are the lyrics themselves.
    if (count { it.text.isChinese() } * 2 > count { it.text.isNotBlank() }) return this
    val foreignTimes = filter { it.text.isNotBlank() && !it.text.isChinese() }.mapTo(mutableSetOf()) { it.timeMs }
    return filterNot { it.text.isChinese() && it.timeMs in foreignTimes }
        .map { line ->
            val translation = line.translation ?: return@map line
            val kept = translation.withoutChineseParts()
            if (kept == translation) line else line.copy(translation = kept.ifEmpty { null })
        }
        .filterNot { it.text.isBlank() && it.translation == null && !it.isMetadata && it.timeMs in foreignTimes }
}

@JvmName("wordLinesWithoutChineseTranslations")
internal fun List<WordByWordLine>.withoutChineseTranslations(): List<WordByWordLine> = map { line ->
    val kept = line.translatedText.withoutChineseParts()
    if (kept == line.translatedText) line else line.copy(translatedText = kept, translatedSegments = emptyList())
}

/** A line can carry several translations, one per row or split by a slash. */
private fun String.withoutChineseParts(): String {
    if (isBlank()) return this
    val rows = lines().map { row -> row.split(" / ").filterNot { it.isChinese() }.joinToString(" / ") }
    return rows.filter { it.isNotBlank() }.joinToString("\n")
}

/** Mostly Han characters, with none of the kana or hangul that would make it Japanese or Korean. */
internal fun String.isChinese(): Boolean {
    var han = 0
    var letters = 0
    for (character in this) {
        when (Character.UnicodeScript.of(character.code)) {
            Character.UnicodeScript.HIRAGANA, Character.UnicodeScript.KATAKANA, Character.UnicodeScript.HANGUL -> return false
            Character.UnicodeScript.HAN -> {
                han++
                letters++
            }
            else -> if (character.isLetter()) letters++
        }
    }
    return han > 0 && han * 2 >= letters
}
