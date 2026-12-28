package com.andsi.airlyrics.lyrics.display

import com.andsi.airlyrics.lyrics.WordByWordLine
import com.andsi.airlyrics.lyrics.WordByWordSegment
import com.andsi.airlyrics.lyrics.parser.TtmlParseResult
import com.andsi.airlyrics.lyrics.parser.TtmlParser
import com.andsi.airlyrics.lyrics.parser.toParsedWordByWordLyrics
import com.andsi.airlyrics.lyrics.storage.WordByWordLyricsJsonCodec
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RomajiPartsTest {
    private fun line(words: String, romaji: String): WordByWordLine {
        val parts = words.split('|')
        return WordByWordLine(
            0L, parts.size * 100L, parts.joinToString(""),
            parts.mapIndexed { index, part -> WordByWordSegment(part, index * 100L, index * 100L + 100L) }, romanizedText = romaji,
        )
    }

    private fun assertParts(expected: String, words: String, romaji: String) {
        val parts = line(words, romaji).romajiParts()
        assertEquals(expected, parts.joinToString("|"))
        assertEquals("Nothing is lost", romaji, parts.joinToString(""))
    }

    @Test
    fun eachSyllableTakesTheLettersThatSoundLikeIt() {
        assertParts("i|ma |fu|ta|ri|ni |God |bless", "\u3044|\u307E|\u3075|\u305F|\u308A|\u306B |God |bless", "ima futarini God bless")
        assertParts("watashi |tsu|i|te|i|ku |yo", "\u79C1|\u3064|\u3044|\u3066|\u3044|\u304F|\u3088", "watashi tsuiteiku yo")
        assertParts("is|sho |ni |gak|kou |e", "\u4E00|\u7DD2|\u306B|\u5B66|\u6821|\u3078", "issho ni gakkou e")
        assertParts("sei|shun |ko|n|pu|rek||ku|su", "\u9752|\u6625|\u30B3|\u30F3|\u30D7|\u30EC|\u30C3|\u30AF|\u30B9", "seishun konpurekkusu")
        assertParts("Hello |se|kai |ai|shi|te|ru", "Hello |\u4E16|\u754C |\u611B|\u3057|\u3066|\u308B", "Hello sekai aishiteru")
        assertParts("(ra|bu)", "(\u30E9|\u30D6)", "(rabu)")
        assertParts("neo|ui |i|reum|eul", "\uB108|\uC758 |\uC774|\uB984|\uC744", "neoui ireumeul")
        assertParts("wo |ai |ni", "\u6211|\u7231|\u4F60", "wo ai ni")
    }

    @Test
    fun aPieceLastsAsLongAsTheSyllablesThatShareIt() {
        val shared = line("\u304B|\u30FC|\u306E", "ka no")
        assertEquals(
            listOf(RomajiPiece("ka ", 0L, 200L, from = 0), RomajiPiece("no", 200L, 300L, from = 2)), shared.timedRomaji(),
        )
        assertEquals(emptyList<RomajiPiece>(), shared.copy(segments = emptyList()).timedRomaji())
    }

    @Test
    fun aSmallKanaIsReadWithTheOneBefore() {
        assertParts("Ay |ki|zu|kya ||mo|u", "Ay |\u6C17|\u3065|\u304D|\u3083|\u3082|\u3046", "Ay kizukya mou")
    }

    @Test
    fun wordsTimedTogetherGoOverTheirOwnCharacters() {
        val long = line("\u3042\u306A\u305F\u306F\u3044\u307E\u3069\u3053\u3067 |\u8AB0\u3068\u3044\u308B\u306E\u3067\u3057\u3087\u3046\uFF1F", "anata wa ima doko de dare to iru no deshou?")
        val pieces = long.timedRomaji()
        assertEquals("anata |wa |ima |doko |de |dare |to |iru |no |deshou?", pieces.joinToString("|") { it.text })
        assertEquals(listOf(0, 3, 4, 6, 8, 10, 11, 12, 14, 15), pieces.map { it.from })
        assertEquals(pieces.map { it.startMs }.sorted(), pieces.map { it.startMs })
        val (first, second) = pieces.last().let { it.splitAt(it.cuts.first()) }
        assertEquals("de" to "shou?", first.text to second.text)
        assertEquals(16, second.from)
        assertEquals(first.endMs, second.startMs)
    }

    @Test
    fun thePiecesOfTheFileGoFirst_andAreSaved() {
        val ttml = """<tt xmlns="http://www.w3.org/ns/ttml" xmlns:itunes="http://music.apple.com/lyric-ttml-internal" itunes:timing="Word">
            <head><metadata><iTunesMetadata><transliterations><transliteration xml:lang="ja-Latn"><text for="L1"><span begin="1.0" end="2.0">asu</span> <span begin="2.0" end="3.0">e</span></text></transliteration></transliterations></iTunesMetadata></metadata></head>
            <body><div><p begin="1.0" end="3.0" itunes:key="L1"><span begin="1.0" end="2.0">\u660E\u65E5</span><span begin="2.0" end="3.0">\u3078</span></p></div></body></tt>"""
            .replace("\\u660E\\u65E5", "\u660E\u65E5").replace("\\u3078", "\u3078")
        val document = (TtmlParser.parse(ttml, lenient = true) as TtmlParseResult.Success).document
        val read = document.toParsedWordByWordLyrics().wordByWordLines
        assertEquals("asu e", read.single().romanizedText)
        assertEquals(listOf("asu ", "e"), read.single().romanizedParts)
        assertEquals("Edited romaji is cut again", listOf("ashita ", "e"), read.single().copy(romanizedText = "ashita e").romajiParts())
        val saved = WordByWordLyricsJsonCodec.wordByWordLinesToJson(read)
        assertEquals(read, WordByWordLyricsJsonCodec.parseWordByWordDocumentJson(saved).wordByWordLines)
    }
}
