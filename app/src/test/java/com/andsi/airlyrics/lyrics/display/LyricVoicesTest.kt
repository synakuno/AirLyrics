package com.andsi.airlyrics.lyrics.display

import com.andsi.airlyrics.lyrics.LyricVoice
import com.andsi.airlyrics.lyrics.WordByWordLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class LyricVoicesTest {
    private val len = LyricVoice("v1", "鏡音レン")
    private val other = LyricVoice("v2", "Someone")
    private val group = LyricVoice("v1000", "鏡音レン, Someone", isGroup = true)

    private fun line(startMs: Long, voice: LyricVoice?) = WordByWordLine(startMs, startMs + 500L, "la", voice = voice)

    @Test
    fun oneSingerKeepsTheUsualLook() {
        assertSame(VoiceLayout.NONE, VoiceLayout.of(listOf(line(0, len), line(1_000, len), line(2_000, null))))
    }

    @Test
    fun singersAlternateSidesAndTheGroupIsCentered() {
        val lines = listOf(line(0, group), line(1_000, other), line(2_000, len), line(3_000, len))
        val layout = VoiceLayout.of(lines)

        assertEquals(
            listOf(VoiceSide.CENTER, VoiceSide.END, VoiceSide.START, VoiceSide.START),
            lines.map { layout.styleOf(it)?.side },
        )
        assertEquals(listOf(true, true, true, false), lines.map(layout::opensVoice))
        assertEquals(true, layout.styleOf(lines[0])?.isEveryone)
        assertEquals(0xFFE65C, layout.styleOf(lines[2])?.rgb(0x78DCFF))
        assertNotEquals(0x78DCFF, layout.styleOf(lines[1])?.rgb(0x78DCFF))
    }

    @Test
    fun choirOfASingleSingerAnswersFromTheOtherSide() {
        val lines = listOf(line(0, other), line(1_000, LyricVoice("v1000", "Choir", isGroup = true)))
        val layout = VoiceLayout.of(lines)

        assertEquals(VoiceSide.START, layout.styleOf(lines[0])?.side)
        assertEquals(VoiceSide.END, layout.styleOf(lines[1])?.side)
        assertEquals(0x78DCFF, layout.styleOf(lines[0])?.rgb(0x78DCFF))
    }

    @Test
    fun romajiThatRepeatsTheLineIsLeftOut() {
        val line = WordByWordLine(0, 500, "Hello, world", romanizedText = "hello world")

        assertNull(line.romajiFor("Hello, world"))
        assertEquals("hello world", line.romajiFor("こんにちは"))
    }
}
