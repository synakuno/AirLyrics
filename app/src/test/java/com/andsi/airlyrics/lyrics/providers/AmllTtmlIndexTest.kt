package com.andsi.airlyrics.lyrics.providers

import com.andsi.airlyrics.core.model.SongIdentity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AmllTtmlIndexTest {
    private val index = AmllTtmlIndex.parse(
        sequenceOf(
            """{"metadata":[["album",["Idol"]],["artists",["YOASOBI"]],["musicName",["Idol","IDOL"]]],"rawLyricFile":"1-a.ttml"}""",
            """{"metadata":[["album",["Idol"]],["artists",["YOASOBI"]],["musicName",["Idol"]]],"rawLyricFile":"2-a.ttml"}""",
            """{"metadata":[["album",["Other"]],["artists",["Someone"]],["musicName",["Idol"]]],"rawLyricFile":"3-a.ttml"}""",
            "broken",
        ),
    )

    private fun files(title: String, artist: String, album: String = "") =
        index.search(SongIdentity(title, artist, album, 0L)).map { it.entry.file }

    @Test
    fun matchesTitleAndArtist_newestFirst() {
        assertEquals(listOf("2-a.ttml", "1-a.ttml"), files("Idol", "YOASOBI"))
    }

    @Test
    fun ignoresNotesInTheTitle() {
        assertEquals(listOf("2-a.ttml", "1-a.ttml"), files("Idol (TV Size)", "YOASOBI & Friends"))
    }

    @Test
    fun titleAloneIsNotEnough() {
        assertTrue(files("Idol", "Nobody").isEmpty())
        assertEquals(listOf("3-a.ttml"), files("Idol", "Romanized Name", "Other"))
    }
}
