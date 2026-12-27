package com.andsi.airlyrics.lyrics.display

import com.andsi.airlyrics.lyrics.LyricVoice
import com.andsi.airlyrics.lyrics.WordByWordLine
import com.andsi.airlyrics.lyrics.WordByWordSegment
import com.andsi.airlyrics.lyrics.parser.LrcParser
import com.andsi.airlyrics.lyrics.parser.TtmlParseResult
import com.andsi.airlyrics.lyrics.parser.TtmlParser
import com.andsi.airlyrics.lyrics.parser.toParsedWordByWordLyrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsCardTimelineTest {
    private val ana = LyricVoice("v1", "Ana")
    private val luis = LyricVoice("v2", "Luis")

    private fun line(start: Long, end: Long, text: String, voice: LyricVoice? = null) =
        WordByWordLine(start, end, text, listOf(WordByWordSegment(text, start, end)), voice = voice)

    private fun timeline(vararg lines: WordByWordLine) = LyricsCardTimeline.of(emptyList(), lines.toList())

    private fun LyricsCardTimeline.textAt(positionMs: Long) = at(positionMs).let { it.main?.text to it.behind?.text }

    @Test
    fun silence_hidesTheCardAndComesBackJustBeforeTheVoice() {
        val timeline = timeline(line(10_000, 12_000, "first"), line(20_000, 22_000, "second"))
        assertNull(timeline.at(5_000).main)
        assertEquals("first", timeline.at(9_700).main?.text)
        assertEquals("first", timeline.at(13_000).main?.text)
        assertNull(timeline.at(15_000).main)
        assertEquals("second", timeline.at(19_600).main?.text)
    }

    @Test
    fun parenthesesOverAnotherLine_areTheSecondVoice() {
        val timeline = timeline(line(1_000, 5_000, "walking alone"), line(3_000, 5_000, "(all alone)"))
        assertEquals("walking alone" to null, timeline.textAt(2_000))
        assertEquals("walking alone" to "(all alone)", timeline.textAt(4_000))
    }

    @Test
    fun parenthesesOnTheirOwn_areAnOrdinaryLine() {
        val timeline = timeline(line(1_000, 3_000, "(ooh)"), line(3_000, 5_000, "hello"))
        assertEquals("(ooh)" to null, timeline.textAt(2_000))
    }

    @Test
    fun duet_leadsWithWhoeverComesInFirst_andKeepsBothTranslations() {
        val lrc = "[00:01.00]te espero / I wait\n[00:01.00]no vuelvas / Do not return"
        val timeline = LyricsCardTimeline.of(
            LrcParser.parseWithTranslation(lrc, null),
            listOf(line(1_000, 4_000, "te espero", ana), line(1_000, 4_000, "no vuelvas", luis)),
        )
        val moment = timeline.at(2_000)
        assertEquals("te espero", moment.main?.text)
        assertEquals("I wait", moment.main?.translation)
        assertEquals("no vuelvas", moment.behind?.text)
        assertEquals("Do not return", moment.behind?.translation)
        assertEquals(VoiceSide.END, moment.behind?.voice?.side)
    }

    @Test
    fun takingTurns_isNotADuet() {
        val timeline = timeline(line(1_000, 5_000, "my turn", ana), line(4_500, 8_000, "your turn", luis))
        assertFalse(timeline.lines.any { it.isSecondary })
    }

    @Test
    fun ttmlBackingVocals_surviveWithTheirRomajiAndTranslation() {
        val ttml = """
            <tt xmlns="http://www.w3.org/ns/ttml" xmlns:ttm="http://www.w3.org/ns/ttml#metadata"><body><div>
            <p begin="1.0" end="5.0" ttm:agent="v1"><span begin="1.0" end="3.5">alone</span><span ttm:role="x-bg" begin="3.0" end="6.0"><span begin="3.0" end="4.0">(all</span> <span begin="4.0" end="6.0">alone)</span><span ttm:role="x-translation">(solo)</span><span ttm:role="x-roman">roma</span></span><span ttm:role="x-translation">a solas</span></p>
            </div></body></tt>
        """.trimIndent()
        val parsed = (TtmlParser.parse(ttml) as TtmlParseResult.Success).document.toParsedWordByWordLyrics()
        assertEquals("[00:01.00]alone / a solas", parsed.lineLrc)
        val timeline = LyricsCardTimeline.of(LrcParser.parseWithTranslation(parsed.lineLrc, null), parsed.wordByWordLines)
        val moment = timeline.at(4_500)
        assertEquals("alone", moment.main?.text)
        assertEquals("a solas", moment.main?.translation)
        assertEquals("(all alone)", moment.behind?.text)
        assertEquals("(solo)", moment.behind?.translation)
        assertEquals("roma", moment.behind?.romaji)
        assertEquals(6_000L, moment.behind?.endMs)
    }

    @Test
    fun translationWithAColon_isNotTakenForACredit() {
        val lines = LrcParser.parseWithTranslation("[00:01.00]the wind / El viento susurró:", null)
        assertEquals("the wind", lines.single().text)
        assertEquals("El viento susurró:", lines.single().translation)
        assertTrue(LrcParser.parseWithTranslation("[00:01.00]Lyrics / Lyrics: someone", null).single().translation.isNullOrEmpty())
    }
}
