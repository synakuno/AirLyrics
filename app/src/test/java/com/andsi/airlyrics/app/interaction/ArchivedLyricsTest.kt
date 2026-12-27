package com.andsi.airlyrics.app.interaction

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.andsi.airlyrics.lyrics.archive.LyricsArchive
import com.andsi.airlyrics.media.model.CurrentMediaInfo
import com.andsi.airlyrics.settings.store.LyricsSettingsStore
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ArchivedLyricsTest {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()

    @Before
    fun archiveWithOneSong() {
        forgetArchive()
        ZipOutputStream(File(context.filesDir, "lyrics_archive.zip").outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry("ttml-archive-es-main/Aoi/01 - Aoi - Luces.ttml"))
            zip.write(
                (
                    """<tt xmlns="http://www.w3.org/ns/ttml" xmlns:ttm="http://www.w3.org/ns/ttml#metadata"><head><metadata>""" +
                        """<ttm:title>Luces</ttm:title></metadata></head><body dur="00:03:30.000"><div>""" +
                        """<p begin="1.0" end="3.0"><span begin="1.0" end="2.0">luces</span> <span begin="2.0" end="3.0">bajas</span></p>""" +
                        """</div></body></tt>"""
                    ).toByteArray(),
            )
            zip.closeEntry()
        }
        File(context.filesDir, "lyrics_archive.json")
            .writeText("""{"etag":"a","checkedAt":${System.currentTimeMillis()},"files":{}}""")
    }

    @After
    fun forgetArchive() {
        for (name in listOf("state", "catalog")) {
            LyricsArchive::class.java.getDeclaredField(name).apply { isAccessible = true }.set(LyricsArchive, null)
        }
    }

    @Test
    fun aSongOfTheArchiveSaysSoWithoutALocalCopy() = runTest {
        val session = LyricsReadSession(context, this, StandardTestDispatcher(testScheduler))
        LyricsSettingsStore.setUsesArchive(context, true)
        val playing = session.load(LyricsReadKind.RECENT, media("Luces")).await().getOrThrow()
        assertNull(playing.info)
        assertEquals(ArchivedLyrics("Luces", hasWords = true), playing.archived)
        assertNull(session.load(LyricsReadKind.RECENT, media("Otra")).await().getOrThrow().archived)

        LyricsSettingsStore.setUsesArchive(context, false)
        assertNull(session.load(LyricsReadKind.RECENT, media("Luces")).await().getOrThrow().archived)
    }

    private fun media(title: String) = CurrentMediaInfo("player", title, "Aoi", "", 210_000L, isPlaying = false, 0L)
}
