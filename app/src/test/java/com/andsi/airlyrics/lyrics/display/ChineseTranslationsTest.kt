package com.andsi.airlyrics.lyrics.display

import com.andsi.airlyrics.lyrics.parser.LrcParser
import org.junit.Assert.assertEquals
import org.junit.Test

class ChineseTranslationsTest {
    private fun translations(lrc: String, translated: String? = null) =
        LrcParser.parseWithTranslation(lrc, translated).withoutChineseTranslations().map { it.text to it.translation }

    @Test
    fun chineseTranslation_goes_andOthersStay() {
        assertEquals(
            listOf("\u307E\u3060\u5F85\u3063\u3066\u3044\u308B" to null, "\u5915\u713C\u3051" to "Atardecer"),
            translations(
                "[00:01.00]\u307E\u3060\u5F85\u3063\u3066\u3044\u308B\n[00:05.00]\u5915\u713C\u3051 / Atardecer",
                "[00:01.00]\u6211\u8FD8\u5728\u7B49",
            ),
        )
    }

    @Test
    fun chineseRowSungAtTheSameTime_isATranslationToo() {
        assertEquals(
            listOf("I wait for you" to null),
            translations("[00:01.00]I wait for you\n[00:01.00]\u6211\u5728\u7B49\u4F60"),
        )
    }

    @Test
    fun chineseSong_keepsItsLyrics() {
        val song = "[00:01.00]\u6211\u8FD8\u5728\u7B49 / I still wait\n[00:04.00]\u4E0D\u8981\u56DE\u5934"
        assertEquals(listOf("\u6211\u8FD8\u5728\u7B49" to "I still wait", "\u4E0D\u8981\u56DE\u5934" to null), translations(song))
    }
}
