package com.andsi.airlyrics.lyrics

import com.andsi.airlyrics.lyrics.WordTimingUpgrade.improves
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ReadingAidsTest {
    private val japanese = listOf("\u541b\u306e\u540d\u524d\u3092\u547c\u3076", "\u5922\u3092\u898b\u3066\u3044\u305f")
    private val spanish = listOf("digo tu nombre en la noche", "y te vi en un sue\u00f1o que no se va")
    private val english = listOf("I call your name in the night", "and you were in my dream")
    private val chinese = listOf("\u547c\u5524\u4f60\u7684\u540d\u5b57", "\u6211\u505a\u4e86\u4e00\u4e2a\u68a6")
    private val aids = ReadingAids("es")

    private fun lyrics(
        texts: List<String>,
        translations: List<String>? = null,
        romaji: Boolean = false,
        words: Boolean = true,
    ) = LyricsProviderResult(
        providerId = "test",
        providerName = "test",
        lineLrc = texts.mapIndexed { index, text -> "[00:0${index + 1}.00]$text" }.joinToString("\n"),
        translatedLrc = translations?.mapIndexed { index, text -> "[00:0${index + 1}.00]$text" }?.joinToString("\n"),
        wordByWordLines = if (!words) emptyList() else texts.mapIndexed { index, text ->
            val start = (index + 1) * 1_000L
            WordByWordLine(
                start, start + 900, text, listOf(WordByWordSegment(text, start, start + 900)),
                romanizedText = if (romaji) "romaji" else "",
            )
        },
    )

    @Test
    fun scoresRomajiAndTheLanguageOfTheApp() {
        assertEquals(0, aids.score(lyrics(japanese)))
        assertEquals(2, aids.score(lyrics(japanese, romaji = true)))
        assertEquals("English counts only if it is welcome", 0, aids.score(lyrics(japanese, english)))
        val withEnglish = ReadingAids("es", acceptsEnglish = true)
        assertEquals(1, withEnglish.score(lyrics(japanese, english)))
        assertEquals(2, withEnglish.score(lyrics(japanese, spanish)))
        assertEquals(0, withEnglish.score(lyrics(japanese, chinese)))
        assertTrue(withEnglish.wantsEnglish(lyrics(japanese)))
        assertFalse(withEnglish.wantsEnglish(lyrics(japanese, english)))
        assertFalse(withEnglish.wantsEnglish(lyrics(english)))
        assertFalse(aids.wantsEnglish(lyrics(japanese)))
        assertEquals(2, aids.score(lyrics(japanese, spanish)))
        assertEquals(3, withEnglish.score(lyrics(japanese, english, romaji = true)))
        assertEquals(ReadingAids.BEST, aids.score(lyrics(japanese, spanish, romaji = true)))
        assertEquals("Chinese services add theirs to everything", 0, aids.score(lyrics(japanese, chinese)))
    }

    @Test
    fun songsThatAreAlreadyUnderstoodNeedNothing() {
        assertEquals(ReadingAids.BEST, aids.score(lyrics(spanish)))
        assertEquals(ReadingAids.BEST, ReadingAids("ja").score(lyrics(japanese)))
        assertEquals(ReadingAids.BEST, ReadingAids("zh").score(lyrics(chinese)))
        assertEquals("Romaji is only for songs that need it", 2, aids.score(lyrics(english)))
        assertEquals(ReadingAids.BEST, aids.score(lyrics(english, spanish)))
    }

    @Test
    fun recognizesTheLanguagesOfTheApp() {
        val samples = mapOf(
            "es" to spanish,
            "en" to english,
            "fr" to listOf("je suis dans la nuit avec toi", "et tu ne dis pas mon nom"),
            "de" to listOf("ich bin nicht allein in der Nacht", "und du bist mit mir"),
            "it" to listOf("non sono solo nella notte", "e tu sei con me per la vita che \u00e8 mia"),
            "ja" to japanese,
            "zh" to chinese,
            "ko" to listOf("\ub108\uc758 \uc774\ub984\uc744"),
            "ru" to listOf("\u044f \u0437\u043e\u0432\u0443 \u0442\u0435\u0431\u044f"),
        )
        for ((language, lines) in samples) {
            assertEquals(language, listOf(language), samples.keys.filter { LanguageGuess.isIn(lines, it) })
        }
    }

    @Test
    fun anUpgradeNeverLosesWordsNorWhatHelpsToRead() {
        val plain = lyrics(japanese)
        val translated = lyrics(japanese, spanish)
        assertTrue(translated.improves(plain, aids))
        assertFalse(plain.improves(translated, aids))
        assertFalse(translated.improves(translated, aids))
        assertFalse(lyrics(japanese, spanish, words = false).improves(plain, aids))
        assertFalse(plain.improves(lyrics(japanese, spanish, words = false), aids))
        assertTrue(plain.improves(lyrics(japanese, words = false), aids))
        assertTrue("Without the option only the timing counts", plain.improves(lyrics(japanese, spanish, words = false), null))
        assertFalse(translated.improves(plain, null))
    }

    @Test
    fun aTranslationIntoChineseCountsOnlyForThoseWhoReadIt() {
        val song = LyricsProviderResult(
            "kugou", "Kugou", "[00:01.00]\u541B\u306E\u540D\u524D / \u4F60\u7684\u540D\u5B57\n[00:03.00]\u591C\u306E\u6B4C / \u591C\u665A\u7684\u6B4C",
        )
        assertFalse(song.isTranslatedFor("es"))
        assertTrue(song.isTranslatedFor("zh"))
        val written = AutomaticRomaji { lines -> lines.map { "romaji" } }.addTo(song, "es")
        assertEquals("kugou+lines+romaji:auto", written.providerId)
    }
}
