package com.andsi.airlyrics.lyrics

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.andsi.airlyrics.core.model.LyricsAttribution
import com.andsi.airlyrics.i18n.lyrics.localizedLyricsProviderName
import com.andsi.airlyrics.lyrics.display.LyricsCardTimeline
import com.andsi.airlyrics.lyrics.parser.LrcParser
import com.andsi.airlyrics.lyrics.providers.AppleLyricsProvider
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LyricsCombinerTest {
    private val song = listOf("\u541b\u306e\u540d\u524d\u3092\u547c\u3076", "\u5922\u3092\u898b\u3066\u3044\u305f", "\u591c\u304c\u660e\u3051\u308b", "\u541b\u306e\u540d\u524d\u3092\u547c\u3076")
    private val romaji = listOf("kimi no namae wo yobu", "yume wo mite ita", "yoru ga akeru", "kimi no namae wo yobu")
    private val spanish = listOf("digo tu nombre", "y te vi en un sue\u00f1o", "la noche se va", "digo tu nombre")
    private val chinese = listOf("\u547c\u5524\u4f60\u7684\u540d\u5b57", "\u6211\u505a\u4e86\u4e00\u4e2a\u68a6", "\u5929\u4eae\u4e86", "\u547c\u5524\u4f60\u7684\u540d\u5b57")
    private val aids = ReadingAids("es")
    private val combiner = LyricsCombiner(aids)

    private fun lyrics(
        id: String,
        texts: List<String> = song,
        romaji: List<String>? = null,
        translations: List<String>? = null,
        words: Boolean = true,
        shiftMs: Long = 0L,
    ): LyricsProviderResult {
        fun start(index: Int) = 10_000L + index * 4_000L + shiftMs
        return LyricsProviderResult(
            providerId = id,
            providerName = id,
            lineLrc = texts.mapIndexed { index, text ->
                "[00:%02d.%02d]%s".format(start(index) / 1_000, start(index) % 1_000 / 10, text) +
                    translations?.let { " / ${it[index]}" }.orEmpty()
            }.joinToString("\n"),
            wordByWordLines = if (!words) emptyList() else texts.mapIndexed { index, text ->
                WordByWordLine(
                    start(index), start(index) + 3_000, text, listOf(WordByWordSegment(text, start(index), start(index) + 3_000)),
                    romanizedText = romaji?.get(index).orEmpty(),
                )
            },
        )
    }

    private fun LyricsProviderResult.translations() = LrcParser.parse(lineLrc).map { it.translation }

    @Test
    fun wordsRomajiAndTranslationComeFromThreeSources() {
        val timed = lyrics("apple")
        val found = listOf(timed, lyrics("amll", romaji = romaji, shiftMs = 700L), lyrics("musixmatch", translations = spanish, words = false))
        val best = requireNotNull(combiner.best(found, onlyWords = true))
        assertEquals(ReadingAids.BEST, aids.score(best))
        assertEquals("apple+romaji:amll+translation:musixmatch", best.providerId)
        assertEquals("The timing is not touched", timed.wordByWordLines.map { it.segments }, best.wordByWordLines.map { it.segments })
        assertEquals(romaji, best.wordByWordLines.map { it.romanizedText })
        assertEquals(spanish, best.translations())

        val card = LyricsCardTimeline.of(LrcParser.parse(best.lineLrc), best.wordByWordLines)
        val line = requireNotNull(card.at(14_500L).main)
        assertEquals(romaji[1] to spanish[1], line.romaji to line.translation)
    }

    @Test
    fun aSourceWithEverythingIsLeftAsItIs() {
        val whole = lyrics("apple", romaji = romaji, translations = spanish)
        assertSame(whole, combiner.best(listOf(whole, lyrics("amll")), onlyWords = true))
    }

    @Test
    fun anotherSongOrVersionIsNotMixedIn() {
        val base = lyrics("apple")
        val other = lyrics("musixmatch", texts = listOf(song[0], "\u5225\u306e\u6b4c", "\u9055\u3046\u8a5e", "\u7d42\u308f\u308a"), translations = spanish)
        assertSame(base, combiner.complete(base, listOf(other)))
    }

    @Test
    fun otherCutsAndSmallDifferencesStillPair() {
        val cut = listOf(song[0].take(3), song[0].drop(3), song[1], song[2])
        val parts = listOf("digo", "tu nombre", spanish[1], spanish[2])
        val pieces = lyrics("netease", texts = cut, translations = parts, words = false)
        assertEquals(spanish.take(3), combiner.complete(lyrics("apple", texts = song.take(3)), listOf(pieces)).translations())

        val rewritten = song.toMutableList().also { it[1] = song[1].dropLast(1) + "\u3060" }
        val lender = lyrics("netease", texts = rewritten, translations = spanish, words = false, shiftMs = 5_000L)
        assertEquals(spanish, combiner.complete(lyrics("apple"), listOf(lender)).translations())
    }

    @Test
    fun aMissingLineStaysWithoutATranslationInsteadOfTakingTheNextOne() {
        val longer = song.take(3) + listOf("\u8d70\u308a\u51fa\u3059", "\u98a8\u304c\u5439\u304f")
        val known = longer - longer[2]
        val lender = lyrics("musixmatch", texts = known, translations = listOf(spanish[0], spanish[1], "y me voy", "el viento es para ti"))
        assertEquals(
            listOf(spanish[0], spanish[1], null, "y me voy", "el viento es para ti"),
            combiner.complete(lyrics("apple", texts = longer), listOf(lender)).translations(),
        )
    }

    @Test
    fun aTranslationIntoTheLanguageOfTheAppReplacesTheChineseOne() {
        val base = lyrics("netease", translations = chinese).let { result ->
            result.copy(wordByWordLines = result.wordByWordLines.mapIndexed { index, line -> line.copy(translatedText = chinese[index]) })
        }
        val combined = combiner.complete(base, listOf(lyrics("musixmatch", translations = spanish)))
        assertEquals(spanish, combined.translations())
        assertEquals(spanish, combined.wordByWordLines.map { it.translatedText })
        assertSame(combined, combiner.complete(combined, listOf(base)))
    }

    @Test
    fun lyricsWithConditionsOfTheirOwnAreNotLent() {
        val base = lyrics("apple")
        val lent = lyrics("spicy", translations = spanish)
            .copy(access = LyricsAccess(1, Long.MAX_VALUE, "key", LyricsAttribution("Spicy Lyrics", emptyList())))
        assertSame(base, combiner.complete(base, listOf(lent)))
        assertNull(combiner.best(listOf(lyrics("lrclib", words = false)), onlyWords = true))
        assertEquals("lrclib", combiner.best(listOf(lyrics("lrclib", words = false)), onlyWords = false)?.providerId)
    }

    private val realApple: LyricsProviderResult by lazy {
        val ttml = requireNotNull(javaClass.getResource("/apple/rainbow-tr-zh-Hans.ttml")).readText()
            .replace(Regex("<translations>.*</translations>"), "")
        val json = JSONObject().put("ok", true).put("ttml", ttml).put("title", "Song").toString()
        requireNotNull(AppleLyricsProvider.parse(json, "", "", "", 0L))
    }

    private val realTexts by lazy { realApple.wordByWordLines.filter { !it.isBackground }.map { it.text } }

    /** The same song as another service would write it, with its own times and a translation numbered by line. */
    private fun otherService(id: String, words: Boolean, translated: Boolean) = LyricsProviderResult(
        providerId = id,
        providerName = id,
        lineLrc = realTexts.mapIndexed { index, text ->
            "[%02d:%02d.00]%s%s".format((index * 5 + 9) / 60, (index * 5 + 9) % 60, text, if (translated) " / y te digo que no $index" else "")
        }.joinToString("\n"),
        wordByWordLines = if (!words) emptyList() else realTexts.mapIndexed { index, text ->
            val start = (index * 5 + 9) * 1_000L
            WordByWordLine(start, start + 4_000, text, listOf(WordByWordSegment(text, start, start + 4_000)))
        },
    )

    @Test
    fun aRealAppleDocumentTakesTheTranslationOfAnotherSource() {
        val combined = combiner.complete(realApple, listOf(otherService("musixmatch", words = false, translated = true)))
        assertEquals("apple+translation:musixmatch", combined.providerId)
        assertEquals(realApple.wordByWordLines.map { it.segments }, combined.wordByWordLines.map { it.segments })
        assertEquals(realApple.wordByWordLines.count { it.isBackground }, combined.wordByWordLines.count { it.isBackground })
        val main = combined.wordByWordLines.filter { !it.isBackground }
        main.forEach { line ->
            val number = line.translatedText.removePrefix("y te digo que no ").toInt()
            assertEquals("Each line keeps its own translation", line.text, realTexts[number])
        }
        assertEquals(realTexts.size, main.size)
        val card = LyricsCardTimeline.of(LrcParser.parse(combined.lineLrc), combined.wordByWordLines)
        assertTrue(card.lines.filter { !it.isBackground }.all { it.translation.isNotEmpty() })
    }

    @Test
    fun anotherSourceTakesTheTranslationOfARealAppleDocument() {
        val kugou = otherService("kugou", words = true, translated = false)
        val apple = combiner.complete(realApple, listOf(otherService("x", words = false, translated = true))).copy(providerId = "apple")
        val combined = combiner.complete(kugou, listOf(apple))
        assertEquals("kugou+translation:apple", combined.providerId)
        assertEquals(kugou.wordByWordLines.map { it.segments }, combined.wordByWordLines.map { it.segments })
        assertTrue(combined.wordByWordLines.all { it.translatedText.startsWith("y te digo que no ") })
    }

    @Test
    fun backingVoicesInParenthesesDoNotGetInTheWay() {
        val base = lyrics("apple", texts = listOf("I will wait (I will wait)", "for you tonight", "and nobody else"))
        val lender = lyrics(
            "musixmatch",
            texts = listOf("I will wait", "For you, tonight (oh)", "and nobody else"),
            translations = listOf("te voy a esperar", "a ti en la noche (oh)", "y a nadie m\u00e1s que a ti"),
        )
        assertEquals(
            listOf("te voy a esperar", "a ti en la noche", "y a nadie m\u00e1s que a ti"),
            combiner.complete(base, listOf(lender)).wordByWordLines.map { it.translatedText },
        )
    }

    @Test
    fun singersWhoStartTogetherKeepTheirOwnLines() {
        val base = lyrics("apple", texts = listOf("stay with me", "never let me go", "until the morning"))
        val duet = base.copy(
            lineLrc = "[00:10.00]stay with me\n[00:10.00]never let me go\n[00:18.00]until the morning",
            wordByWordLines = base.wordByWordLines.mapIndexed { index, line -> if (index == 1) line.copy(startMs = 10_000L) else line },
        )
        val spanishLines = listOf("qu\u00e9date con mi amor", "no me dejes", "hasta que est\u00e9 el sol")
        val lender = lyrics("musixmatch", texts = base.wordByWordLines.map { it.text }, translations = spanishLines)
        val combined = combiner.complete(duet, listOf(lender))
        assertEquals(spanishLines, combined.wordByWordLines.map { it.translatedText })
        assertEquals(spanishLines, combined.translations())
    }

    @Test
    fun savedSongsSayWhatComesFromEachSource() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(
            "Lyrics: Apple Music \u00b7 Romaji: AMLL TTML DB \u00b7 Translation: Musixmatch",
            context.localizedLyricsProviderName("apple+romaji:amll+translation:musixmatch"),
        )
        assertEquals("Lyrics: Musixmatch \u00b7 Translation: LiriQo \u00b7 PetitLyrics", context.localizedLyricsProviderName("musixmatch+translation:liriqo:PetitLyrics"))
        assertEquals("Apple Music", context.localizedLyricsProviderName("apple"))

        val own = combiner.complete(lyrics("amll", romaji = romaji), listOf(lyrics("musixmatch", translations = spanish)))
        assertEquals("What a source already had is also said", "amll+romaji:amll+translation:musixmatch", own.providerId)
        assertEquals(LyricsSources("amll", "amll", "musixmatch"), LyricsSources.decode(own.providerId))
    }

    @Test
    fun voicesGoFirstAndThenTakeWhatTheOthersHave() {
        val whole = lyrics("musixmatch", romaji = romaji, translations = spanish)
        val voices = lyrics("amll").let { result ->
            result.copy(wordByWordLines = result.wordByWordLines.mapIndexed { index, line -> line.copy(voice = LyricVoice("v${index % 2 + 1}")) })
        }
        val best = requireNotNull(combiner.best(listOf(whole, voices), onlyWords = true))
        assertEquals("amll+romaji:musixmatch+translation:musixmatch", best.providerId)
        assertEquals(listOf("v1", "v2", "v1", "v2"), best.wordByWordLines.map { it.voice?.id })
        assertEquals(spanish, best.translations())
        assertEquals(ReadingAids.TOP, aids.rank(best))

        val solo = lyrics("apple").let { it.copy(wordByWordLines = it.wordByWordLines.map { line -> line.copy(voice = LyricVoice("v1")) }) }
        assertEquals("One singer is not several voices", "musixmatch", combiner.best(listOf(solo, whole), onlyWords = true)?.providerId)
    }

    @Test
    fun aLineCutInTwoTakesTheTranslationOfTheWholeOne() {
        val whole = lyrics("musixmatch", texts = listOf(song[0] + song[1], song[2]), translations = listOf("digo tu nombre y te vi en un sue\u00f1o", spanish[2]))
        val combined = combiner.complete(lyrics("apple", texts = song.take(3)), listOf(whole))
        assertEquals(
            listOf("digo tu nombre y te vi en un sue\u00f1o", "digo tu nombre y te vi en un sue\u00f1o", spanish[2]),
            combined.translations(),
        )
    }
}
