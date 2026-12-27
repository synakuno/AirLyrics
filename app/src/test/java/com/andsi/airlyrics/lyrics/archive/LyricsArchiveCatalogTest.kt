package com.andsi.airlyrics.lyrics.archive

import com.andsi.airlyrics.core.model.SongIdentity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LyricsArchiveCatalogTest {
    private fun file(path: String, title: String, artist: String, album: String, duration: String) = ArchiveSong.read(
        path,
        """<tt xmlns:ttm="t" xmlns:amll="a"><head><metadata><ttm:title>$title</ttm:title>""" +
            """<amll:meta key="artists" value="$artist"/><amll:meta key="album" value="$album"/></metadata></head>""" +
            """<body dur="$duration"><div><p begin="1.0" end="2.0">la</p></div></body></tt>""",
    )

    private val original = file("Aoi/01 - Aoi - Yoru no Machi.ttml", "\u591C\u306E\u8857", "\u8475", "Luces &amp; Sombras", "00:03:30.000")
    private val remix = file("Aoi/02 - Aoi - Yoru no Machi (Remix).ttml", "\u591C\u306E\u8857 (Remix)", "\u8475", "Remixes", "00:05:00.000")
    private val catalog = LyricsArchiveCatalog(listOf(original, remix))

    @Test
    fun readsTheHeaderAndTheFileName() {
        assertEquals(listOf("\u591C\u306E\u8857", "Yoru no Machi"), original.titles)
        assertEquals(listOf("\u8475", "Aoi"), original.artists)
        assertEquals("Luces & Sombras", original.album)
        assertEquals(210_000L, original.durationMs)
    }

    @Test
    fun findsASongByEitherOfItsTitles() {
        assertEquals(original, catalog.find(SongIdentity("\u591C\u306E\u8857", "\u8475", "", 210_400L)))
        assertEquals(original, catalog.find(SongIdentity("Yoru no Machi", "Aoi", "", 209_000L)))
        assertEquals(remix, catalog.find(SongIdentity("Yoru no Machi (Remix)", "Aoi", "", 300_000L)))
    }

    @Test
    fun aDifferentLengthTellsVersionsApart() {
        assertEquals(remix, catalog.find(SongIdentity("Yoru no Machi", "Aoi", "", 300_500L)))
        assertNull(catalog.find(SongIdentity("Yoru no Machi", "Aoi", "", 260_000L)))
    }

    @Test
    fun aSharedTitleIsNotEnough() {
        assertNull(catalog.find(SongIdentity("Yoru no Machi", "Otro", "Otro disco", 216_000L)))
        assertNull(catalog.find(SongIdentity("Yoru no Machi (Instrumental)", "Aoi", "", 210_000L)))
    }
}
