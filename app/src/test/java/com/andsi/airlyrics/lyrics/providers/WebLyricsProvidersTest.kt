package com.andsi.airlyrics.lyrics.providers

import com.andsi.airlyrics.core.model.SongIdentity
import com.andsi.airlyrics.lyrics.LyricsLookupErrorType
import com.andsi.airlyrics.lyrics.LyricsLookupException
import com.andsi.airlyrics.lyrics.LyricsPrecision
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WebLyricsProvidersTest {
    private val asked = mutableListOf<Asked>()
    private var now = 1_000L

    private class Asked(url: URL, private val status: Int, private val body: String) : HttpURLConnection(url) {
        override fun connect() = Unit
        override fun disconnect() = Unit
        override fun usingProxy() = false
        override fun getResponseCode() = status
        override fun getInputStream(): InputStream = ByteArrayInputStream(body.toByteArray())
        override fun getHeaderField(name: String?) = if (name == "Retry-After") "30" else null
    }

    private fun web(vararg answers: Pair<Int, String>): LyricsWebClient {
        val left = ArrayDeque(answers.toList())
        return LyricsWebClient("test", "Test", mapOf("X-Client-ID" to "app"), { now }) { url ->
            val (status, body) = left.removeFirst()
            Asked(url, status, body).also(asked::add)
        }
    }

    private val song = SongIdentity("Song & Co (Live)", "Singer, Friend", "Album", 60_000L)

    private fun ttml(endS: Int = 50) = """<tt xmlns="http://www.w3.org/ns/ttml"><body><div>""" +
        """<p begin="1.000" end="3.000"><span begin="1.000" end="2.000">hel</span><span begin="2.000" end="3.000">lo</span></p>""" +
        """<p begin="40.000" end="$endS.000"><span begin="40.000" end="$endS.000">bye</span></p></div></body></tt>"""

    private fun hit(isrc: String, title: String = "Song & Co", seconds: Int = 60, byModel: Boolean = false) =
        """{"isrc":"$isrc","title":"$title","artist":"Singer","album":"Album","duration":$seconds,"byModel":$byModel}"""

    @Test
    fun lrcRed_prefersPeopleOverModels_andSkipsOtherSongsAndCodes() {
        val hits = listOf(
            hit("AAAAA0000001", byModel = true), hit("AAAAA0000002"), hit("AAAAA0000003", title = "Another"), hit("../../secret"),
        )
        val provider = LrcRedProvider(web(200 to """{"hits":$hits}""", 200 to ttml()))
        val found = provider.search(song, null)
        assertEquals(listOf("AAAAA0000002", "AAAAA0000001"), found.map { it.isrc })
        assertEquals("q=Song+%26+Co+Singer", asked.single().url.query)

        val lyrics = requireNotNull(provider.fetchRecording(found.first().isrc, found.first().song, null))
        assertEquals("https://lrc.red/s/AAAAA0000002.ttml", asked.last().url.toString())
        assertEquals(LyricsPrecision.WORD, lyrics.precision)
        assertEquals(LrcRedProvider.ID, lyrics.providerId)
    }

    @Test
    fun betterLyrics_readsItsTtml_andLeavesOutOtherLengths() {
        val answer = JSONObject().put("ttml", ttml()).toString()
        val tooLong = JSONObject().put("ttml", ttml(endS = 59)).toString()
        val provider = BetterLyricsProvider(web(200 to answer, 200 to tooLong, 404 to "", 401 to ""))
        assertEquals("hello", provider.lookup(song, null)?.wordByWordLines?.first()?.text)
        assertEquals("s=Song+%26+Co+%28Live%29&a=Singer%2C+Friend&al=Album&d=60", asked.single().url.query)
        assertNull(provider.lookup(song.copy(durationMs = 45_000L), null))
        assertNull(provider.lookup(song, null))
        assertNull(provider.lookup(song, null))
    }

    @Test
    fun liriQo_readsEveryShape_andSaysWhereItComesFrom() {
        val timed = """[{"id":"a","text":"hi <you>","start":1000,"end":3000,"words":[{"text":"hi ","start":1000,"end":2000},""" +
            """{"text":"<you>","start":2000,"end":3000}]},{"id":"b","text":"last","start":40000,"end":50000}]"""
        val mismatched = """[{"id":"a","text":"hello","start":1000,"end":50000,"words":[{"text":"other","start":1000,"end":2000}]}]"""
        val answer = """{"metadata":{"title":"Song & Co","artist":"Singer","duration":60},"primary":null,"tracks":[""" +
            """{"provider":"x","upstreamProvider":"LRCLIB","lrc":"[00:01.00]plain line"},""" +
            """{"provider":"x","upstreamProvider":"PetitLyrics","timed":$timed},""" +
            """{"provider":"x","upstreamProvider":"Broken","timed":$mismatched},{"provider":"x","plain":"no time"}]}"""
        val found = LiriQoProvider(web(200 to answer)).search(song, null)
        assertEquals(listOf("liriqo:LRCLIB", "liriqo:PetitLyrics", "liriqo:Broken"), found.map { it.providerId })
        assertEquals(listOf(LyricsPrecision.LINE, LyricsPrecision.WORD, LyricsPrecision.LINE), found.map { it.precision })
        assertEquals("hi <you>", found[1].wordByWordLines.first().text)
        assertTrue(found[2].lineLrc.contains("hello"))
    }

    @Test
    fun liriQo_rejectsAnotherSong_butAcceptsAnotherScript() {
        fun answer(title: String, artist: String, seconds: Int) =
            """{"metadata":{"title":"$title","artist":"$artist","duration":$seconds},"tracks":[{"provider":"x","lrc":"[00:01.00]line"}]}"""
        val provider = LiriQoProvider(
            web(200 to answer("\u6b4c", "Singer", 60), 200 to answer("\u6b4c", "Singer", 70), 200 to answer("Song & Co", "Nobody", 60)),
        )
        assertEquals(1, provider.search(song, null).size)
        assertTrue(provider.search(song, null).isEmpty())
        assertTrue(provider.search(song, null).isEmpty())
    }

    @Test
    fun webClient_saysItsName_andWaitsWhenAsked() {
        val client = web(429 to "", 200 to "ok")
        fun tryIt() = assertThrows(LyricsLookupException::class.java) { client.get("https://example.com/a", null) }
        assertEquals(LyricsLookupErrorType.RateLimited, tryIt().errorType)
        assertTrue(asked.single().getRequestProperty("User-Agent").startsWith("AirLyrics-Plus/"))
        assertEquals("app", asked.single().getRequestProperty("X-Client-ID"))
        assertEquals(LyricsLookupErrorType.RateLimited, tryIt().errorType)
        assertEquals("The service is left alone meanwhile", 1, asked.size)
        now += 30_000L
        assertEquals("ok", client.get("https://example.com/a", null))
    }

    @Test
    fun namesThatSoundLikeTheSameAreTheSameSong() {
        val wanted = SongIdentity("seisyun complex", "kessoku band", "", 203_000L)
        val sounds = mapOf("seisyun complex" to "\u9752\u6625", "kessoku band" to "\u7d50\u675f")
        fun score(title: String, artist: String) =
            SongMatch.scoreBySound(wanted, listOf(title), listOf(artist)) { left, right -> sounds[left] == right }
        assertTrue(requireNotNull(score("\u9752\u6625 (TV size)", "\u7d50\u675f")) > 0)
        assertNull(score("\u9752\u6625", "\u5225"))
        assertNull(score("\u5225", "\u7d50\u675f"))
    }
}
