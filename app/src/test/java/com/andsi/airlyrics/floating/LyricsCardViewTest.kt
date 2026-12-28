package com.andsi.airlyrics.floating

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.view.MotionEvent
import android.view.View
import androidx.test.core.app.ApplicationProvider
import com.andsi.airlyrics.lyrics.LyricVoice
import com.andsi.airlyrics.lyrics.WordByWordLine
import com.andsi.airlyrics.lyrics.WordByWordSegment
import com.andsi.airlyrics.lyrics.display.LyricsCardTimeline
import java.io.File
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Also leaves pictures of the card in build/card-shots. The song in them is made up. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class LyricsCardViewTest {
    private val aoi = LyricVoice("v1", "Aoi")
    private val ren = LyricVoice("v2", "Ren")
    private val both = LyricVoice("v1000", isGroup = true)
    private val host = FakeHost()
    private var now = 10_000L
    private var windowHeight = 0
    private var cardWidth = WIDTH
    private val moves = mutableListOf<Pair<Float, Boolean>>()
    private val card = LyricsCardView(
        ApplicationProvider.getApplicationContext(), host, { now },
        onWindowHeight = { windowHeight = it },
        onMove = { _, y, done -> moves += y to done },
        onTucked = { cardWidth = if (it) LyricsCardView.TAB_WIDTH_DP * 3 else WIDTH },
    ).apply {
        artwork = LyricsCardArtwork.of(sunset())
    }

    init {
        card.measure(exactly(WIDTH), exactly(1))
        card.layout(0, 0, WIDTH, 1)
    }

    private inner class FakeHost : LyricsCardHost {
        override val timeline = LyricsCardTimeline.of(
            emptyList(),
            listOf(
                line(20_000, "\u591C\u306E|\u8857|\u306B|\u706F\u308A|\u304C|\u3068\u3082\u308B", "yoru no machi ni akari ga tomoru", "Las luces se encienden en la ciudad de noche", aoi),
                line(30_000, "\u307E\u3060|\u3053\u3053\u3067|\u5F85\u3063\u3066|\u3044\u308B\u3088", "mada koko de matte iru yo", "Todav\u00EDa te espero aqu\u00ED", aoi),
                line(30_400, "\u3082\u3046|\u632F\u308A|\u8FD4\u3089|\u306A\u3044\u3067", "mou furikaeranaide", "No vuelvas a mirar atr\u00E1s", ren),
                WordByWordLine(
                    45_000, 49_000, "Hold on", listOf(WordByWordSegment("Hold ", 45_000, 45_600), WordByWordSegment("on", 45_600, 48_600)),
                    translatedText = "Aguanta", voice = aoi,
                ),
                line(36_000, "Every |time |the |orange |lights |go |out |I |keep |looking |for |your |shadow", "", "Cada vez que se apagan las luces naranjas sigo buscando tu sombra", both),
            ),
        )
        override var options = LyricsCardOptions(everyoneLabel = "Todos")
        override val title = "\u771F\u591C\u4E2D\u306E\u30AA\u30EC\u30F3\u30B8"
        override val artist = "Aoi & Ren"
        override val durationMs = 214_000L
        override var isPlaying = true
        override val labels = LyricsCardHost.Labels("Romaji", "Traducci\u00F3n", "Mini", "M\u00E1s", "Al cantar", "Mover", "Bloquear", "Restablecer")
        var position = 0L
        val actions = mutableListOf<String>()
        override fun lyricsPositionMs() = position
        override fun playbackPositionMs() = position
        override fun seekTo(positionMs: Long) { actions += "seek ${positionMs / 1_000}" }
        override fun previous() { actions += "previous" }
        override fun playPause() { actions += "playPause" }
        override fun next() { actions += "next" }
        override fun toggleRomaji() { actions += "romaji" }
        override fun toggleTranslation() { actions += "translation" }
        override fun toggleMini() {
            actions += "mini"
            options = options.copy(mini = !options.mini)
        }
        override fun openApp() { actions += "app" }
        override fun toggleAppearWhenSung() { actions += "appear" }
        override fun setMovable(movable: Boolean) {
            actions += "movable $movable"
            options = options.copy(movable = movable)
        }
        override fun resetPlace() { actions += "reset" }
    }

    @Test
    fun hidesInSilence_andTakesNoRoom() {
        play(from = 5_000, to = 6_000)
        assertEquals(0, windowHeight)
        play(from = 19_600, to = 21_500)
        assertTrue(windowHeight > 0)
        shot("1-una-voz")
        play(from = 24_000, to = 27_500)
        assertEquals(0, windowHeight)
    }

    @Test
    fun secondVoice_makesTheCardGrow() {
        play(from = 29_600, to = 30_300)
        val alone = windowHeight
        play(from = 30_300, to = 32_300)
        assertTrue(windowHeight > alone)
        shot("2-duo")
        play(from = 35_800, to = 37_700)
        shot("4-larga-todos")
    }

    @Test
    fun tap_opensTheControls_andTheyWork() {
        play(from = 19_600, to = 21_000)
        val closed = windowHeight
        tap(WIDTH / 2f, 60f)
        play(from = 21_000, to = 22_300)
        assertTrue(card.isExpanded)
        assertTrue(windowHeight > closed)
        shot("3-abierta")

        tap(WIDTH / 2f, 118 * DENSITY)
        tap(WIDTH / 2f + 110 * DENSITY, 118 * DENSITY)
        tap(WIDTH / 2f - 110 * DENSITY, 118 * DENSITY)
        tap(WIDTH / 2f, 63 * DENSITY)
        tap(40 * DENSITY, windowHeight - 72 * DENSITY)
        tap(40 * DENSITY, windowHeight - 32 * DENSITY)
        assertEquals(listOf("playPause", "next", "previous", "seek 107", "romaji", "appear"), host.actions)

        play(from = 22_300, to = 30_000)
        assertFalse(card.isExpanded)
    }

    @Test
    fun swipeUp_leavesOnlyATab_andSwipeDownBringsTheCardBack() {
        play(from = 19_600, to = 21_000)
        val full = windowHeight
        drag(by = -150f)
        play(from = 21_000, to = 22_000)
        assertTrue(card.isTucked)
        assertEquals(LyricsCardView.TAB_WIDTH_DP * 3, cardWidth)
        assertTrue(windowHeight in 1 until full)
        shot("10-recogida")
        drag(by = 100f)
        play(from = 22_000, to = 23_000)
        assertFalse(card.isTucked)
        assertEquals(WIDTH, cardWidth)
        assertEquals(full, windowHeight)
    }

    @Test
    fun moving_needsPermission_andNeverCountsAsATap() {
        play(from = 19_600, to = 21_000)
        drag(by = 200f)
        assertTrue(moves.isEmpty())
        host.options = host.options.copy(movable = true)
        drag(by = 200f)
        assertEquals(200f to true, moves.last())
        assertFalse(card.isExpanded)
        tap(WIDTH / 2f, 60f)
        play(from = 21_000, to = 22_300)
        shot("7-mover")
    }

    @Test
    fun heldNotes_glow() {
        play(from = 44_800, to = 47_800)
        shot("9-nota-larga")
    }

    @Test
    fun withoutAppearing_theWholeLineWaitsInGray() {
        host.options = host.options.copy(appearWhenSung = false)
        play(from = 19_600, to = 21_500)
        shot("8-en-gris")
    }

    @Test
    fun romajiGoesOverItsSyllables_withoutTouchingTheNextOne() {
        val narrow = 300 * 3
        for (line in host.timeline.lines.filter { it.romaji.isNotEmpty() }) {
            val block = LyricsCardBlock(line, narrow, DENSITY, Color.CYAN, host.options, singleLine = false)
            val places = block.romajiPlaces()
            assertTrue(places.size >= line.timedRomaji.size)
            assertTrue("${line.text} $places", places.all { it.left >= 0f && it.right <= narrow + 1f && abs(it.left - it.wordLeft) < 5 * DENSITY })
            places.zipWithNext().filter { (one, next) -> one.row == next.row }
                .forEach { (one, next) -> assertTrue("${line.text} $places", one.right <= next.left + 1f) }
        }
        // A single stretch of time that takes two rows: each of them has its own romaji.
        val words = "\u3042\u306A\u305F\u306F\u3044\u307E\u3069\u3053\u3067\u8AB0\u3068\u3044\u308B\u306E\u3067\u3057\u3087\u3046"
        val long = WordByWordLine(0, 5_000, words, listOf(WordByWordSegment(words, 0, 5_000)), romanizedText = "anata wa ima doko de dare to iru no deshou")
        val rows = LyricsCardBlock(LyricsCardTimeline.of(emptyList(), listOf(long)).lines.single(), narrow, DENSITY, Color.CYAN, host.options, singleLine = false)
            .romajiPlaces()
        assertTrue("$rows", rows.map { it.row }.distinct().size >= 2)
        assertTrue("$rows", rows.filter { it.row > 0 }.any { it.left < 5 * DENSITY })
        host.options = host.options.copy(karaoke = false)
        val still = LyricsCardBlock(host.timeline.lines.first(), narrow, DENSITY, Color.CYAN, host.options, singleLine = false)
        assertTrue(still.romajiPlaces().isEmpty())
    }

    @Test
    fun mini_keepsOneLine() {
        host.options = host.options.copy(mini = true)
        play(from = 29_600, to = 32_300)
        assertTrue(windowHeight < 60 * DENSITY)
        shot("5-mini")
        play(from = 35_800, to = 38_000)
        shot("6-mini-larga")
    }

    @Test
    fun pausedOrFullScreen_getsOutOfTheWay() {
        play(from = 19_600, to = 21_000)
        card.obstructed = true
        play(from = 21_000, to = 22_000)
        assertEquals(0, windowHeight)
        card.obstructed = false
        play(from = 22_000, to = 23_000)
        assertTrue(windowHeight > 0)
        host.isPlaying = false
        repeat(300) { frame() }
        assertEquals(0, windowHeight)
    }

    private fun play(from: Long, to: Long) {
        host.position = from
        while (host.position < to) {
            host.position += FRAME_MS
            frame()
        }
    }

    private fun frame(): Bitmap {
        now += FRAME_MS
        card.tick()
        val height = windowHeight.coerceAtLeast(1)
        card.measure(exactly(cardWidth), exactly(height))
        card.layout(0, 0, cardWidth, height)
        return Bitmap.createBitmap(cardWidth, height, Bitmap.Config.ARGB_8888).also { card.draw(Canvas(it)) }
    }

    private fun shot(name: String) {
        val picture = frame()
        File("build/card-shots").apply { mkdirs() }.resolve("$name.png").outputStream()
            .use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun tap(x: Float, y: Float) {
        for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
            val event = MotionEvent.obtain(now, now, action, x, y, 0)
            card.onTouchEvent(event)
            event.recycle()
        }
        frame()
    }

    private fun drag(by: Float) {
        for ((action, y) in listOf(MotionEvent.ACTION_DOWN to 0f, MotionEvent.ACTION_MOVE to by, MotionEvent.ACTION_UP to by)) {
            val event = MotionEvent.obtain(now, now, action, WIDTH / 2f, 60f + y, 0)
            card.onTouchEvent(event)
            event.recycle()
        }
        frame()
    }

    private fun exactly(size: Int) = View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY)

    private fun line(start: Long, words: String, romaji: String, translation: String, voice: LyricVoice): WordByWordLine {
        val parts = words.split('|')
        return WordByWordLine(
            startMs = start,
            endMs = start + parts.size * WORD_MS,
            text = parts.joinToString(""),
            segments = parts.mapIndexed { index, word ->
                WordByWordSegment(word, start + index * WORD_MS, start + (index + 1) * WORD_MS)
            },
            translatedText = translation,
            romanizedText = romaji,
            voice = voice,
        )
    }

    private fun sunset(): Bitmap = Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888).also { cover ->
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val canvas = Canvas(cover)
        paint.shader = LinearGradient(0f, 0f, 0f, 300f, Color.rgb(45, 20, 80), Color.rgb(190, 70, 50), Shader.TileMode.CLAMP)
        canvas.drawPaint(paint)
        paint.shader = null
        paint.color = Color.rgb(255, 150, 40)
        canvas.drawCircle(160f, 140f, 60f, paint)
    }

    private companion object {
        const val DENSITY = 3f
        const val WIDTH = 387 * 3
        const val FRAME_MS = 16L
        const val WORD_MS = 550L
    }
}
