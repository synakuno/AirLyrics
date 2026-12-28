package com.andsi.airlyrics.lyrics

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.andsi.airlyrics.i18n.lyrics.localizedLyricsProviderName
import com.andsi.airlyrics.lyrics.WordTimingUpgrade.improves
import com.andsi.airlyrics.lyrics.display.LyricsCardTimeline
import com.andsi.airlyrics.lyrics.parser.LrcParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AutomaticRomajiTest {
    private val romaji = AutomaticRomaji { lines -> lines.map { if (LanguageGuess.hasKana(it)) "yoru no uta" else "" } }
    private val aids = ReadingAids("es")
    private val japanese = "\u591c\u306e\u6b4c"

    private fun lyrics(text: String, translation: String = "", words: Boolean = true) = LyricsProviderResult(
        providerId = "apple",
        providerName = "Apple Music",
        lineLrc = "[00:01.00]$text" + if (translation.isEmpty()) "" else " / $translation",
        wordByWordLines = if (words) listOf(WordByWordLine(1_000, 2_000, text, listOf(WordByWordSegment(text, 1_000, 2_000)))) else emptyList(),
    )

    @Test
    fun writesRomajiAndSaysSo() {
        val plain = lyrics(japanese)
        assertTrue(aids.lacksRomaji(plain))
        val written = romaji.addTo(plain)
        assertEquals("apple+romaji:auto", written.providerId)
        assertEquals("yoru no uta", written.wordByWordLines.single().romanizedText)
        assertEquals(plain.wordByWordLines.single().segments, written.wordByWordLines.single().segments)
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Lyrics: Apple Music \u00b7 Romaji: Automatic", context.localizedLyricsProviderName(written.providerId))
    }

    @Test
    fun romajiWrittenByPeopleStillReplacesIt() {
        val written = romaji.addTo(lyrics(japanese))
        val people = lyrics(japanese).let { it.copy(wordByWordLines = it.wordByWordLines.map { line -> line.copy(romanizedText = "yoru no uta") }) }
        assertTrue(written.improves(lyrics(japanese), aids))
        assertTrue(people.improves(written, aids))
        assertFalse(written.improves(people, aids))
        assertFalse(written.improves(written, aids))
    }

    @Test
    fun linesWithoutWordTimingAlsoShowIt() {
        val written = romaji.addTo(lyrics(japanese, "la canci\u00f3n de la noche", words = false))
        assertEquals(LyricsPrecision.LINE, written.precision)
        assertEquals("apple+lines+romaji:auto+translation:apple", written.providerId)
        val line = LyricsCardTimeline.of(LrcParser.parse(written.lineLrc), written.wordByWordLines).at(1_500L).main
        assertEquals(japanese, line?.text)
        assertEquals("yoru no uta", line?.romaji)
        assertEquals("la canci\u00f3n de la noche", line?.translation)
        assertTrue("Word timing is still better", lyrics(japanese, "la canci\u00f3n de la noche").let(romaji::addTo).improves(written, aids))
    }

    @Test
    fun onlyJapaneseSongsGetIt() {
        for (text in listOf("only words", "\u591c\u665a\u7684\u6b4c", "\ub108\uc758 \uc774\ub984")) {
            val song = lyrics(text)
            assertSame(song, romaji.addTo(song))
        }
        assertFalse("Whoever reads Japanese does not need it", ReadingAids("ja").lacksRomaji(lyrics(japanese)))
    }
}
