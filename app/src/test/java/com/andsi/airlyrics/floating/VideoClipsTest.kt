package com.andsi.airlyrics.floating

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.test.core.app.ApplicationProvider
import com.andsi.airlyrics.R
import com.andsi.airlyrics.core.model.*
import com.andsi.airlyrics.lyrics.LyricVoice
import com.andsi.airlyrics.lyrics.WordByWordLine
import com.andsi.airlyrics.lyrics.WordByWordSegment
import com.andsi.airlyrics.lyrics.display.LyricsCardTimeline
import com.andsi.airlyrics.media.PlaybackClock
import com.andsi.airlyrics.settings.store.FloatingLyricsFontStore
import java.io.File
import java.nio.ByteBuffer
import java.util.concurrent.TimeUnit
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import org.robolectric.shadows.ShadowSystemClock

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class VideoClipsTest {
    private val out = File("build/video-shots").apply { mkdirs() }
    private val aoi = LyricVoice("v1", "Aoi")
    private val ren = LyricVoice("v2", "Ren")
    private val both = LyricVoice("v1000", isGroup = true)
    private var spanish = true

    private fun say(es: String, en: String) = if (spanish) es else en

    private fun line(at: Double, each: Double, words: String, romaji: String, translation: String, voice: LyricVoice, last: Double = each): WordByWordLine {
        val parts = words.split('|')
        var t = (at * 1000).toLong()
        val segments = parts.mapIndexed { index, word ->
            val end = t + ((if (index == parts.lastIndex) last else each) * 1000).toLong()
            WordByWordSegment(word, t, end).also { t = end }
        }
        return WordByWordLine(
            startMs = segments.first().startMs, endMs = t, text = parts.joinToString(""), segments = segments,
            translatedText = translation, romanizedText = romaji, voice = voice,
        )
    }

    private fun city(at: Double, each: Double = .5, last: Double = each) =
        line(at, each, "夜の|街|に|灯り|が|ともる", "yoru no machi ni akari ga tomoru", say("Las luces se encienden en la ciudad de noche", "Lights come on across the city at night"), aoi, last)
    private fun wait(at: Double, each: Double = .6) =
        line(at, each, "まだ|ここで|待って|いるよ", "mada koko de matte iru yo", say("Todavía te espero aquí", "I'm still waiting for you here"), aoi)
    private fun back(at: Double, each: Double = .5) =
        line(at, each, "もう|振り|返ら|ないで", "mou furikaeranaide", say("No vuelvas a mirar atrás", "Don't look back anymore"), ren)
    private fun lights(at: Double, each: Double = .45) =
        line(at, each, "Every |time |the |orange |lights |go |out", "", say("Cada vez que se apagan las luces naranjas", ""), both)
    private fun night(at: Double, each: Double = .55, last: Double = each) =
        line(at, each, "おやすみ|オレンジ|色の|空", "oyasumi orenji iro no sora", say("Buenas noches, cielo naranja", "Good night, orange sky"), aoi, last)
    private fun hold(at: Double, length: Double = 2.6) = line(at, .5, "Hold |on", "", say("Aguanta", ""), ren, length)

    private class Do(val at: Double, val what: Stage.() -> Unit)

    private inner class Stage(name: String, lines: List<WordByWordLine>, private val fps: Int, override val labels: LyricsCardHost.Labels, options: LyricsCardOptions) : LyricsCardHost {
        override val timeline = LyricsCardTimeline.of(emptyList(), lines)
        override var options = options
        override val title = "真夜中のオレンジ"
        override val artist = "Aoi & Ren"
        override val durationMs = 214_000L
        override var isPlaying = true
        var position = 0.0
        val shift = 22_000L
        var now = 100_000.0
        var time = 0.0
        var windowHeight = 0
        var cardWidth = WIDTH
        val touches = StringBuilder()
        val writer = Writer(name, FRAME_WIDTH, CARD_HEIGHT, fps)
        override fun lyricsPositionMs() = position.toLong()
        override fun playbackPositionMs() = position.toLong() + shift
        override fun seekTo(positionMs: Long) = Unit
        override fun previous() = Unit
        override fun playPause() { isPlaying = !isPlaying }
        override fun next() = Unit
        override fun toggleRomaji() { options = options.copy(showRomaji = !options.showRomaji) }
        override fun toggleTranslation() { options = options.copy(showTranslation = !options.showTranslation) }
        override fun toggleMini() { options = options.copy(mini = !options.mini) }
        override fun openApp() = Unit
        override fun toggleAppearWhenSung() = Unit
        override fun setMovable(movable: Boolean) = Unit
        override fun resetPlace() = Unit
        val card = LyricsCardView(
            ApplicationProvider.getApplicationContext(), this, { now.toLong() },
            onWindowHeight = { windowHeight = it },
            onTucked = { cardWidth = if (it) LyricsCardView.TAB_WIDTH_DP * 3 else WIDTH },
        ).apply { artwork = LyricsCardArtwork.of(sunset()) }

        init {
            card.measure(exactly(WIDTH), exactly(1))
            card.layout(0, 0, WIDTH, 1)
        }

        private val gestures = mutableListOf<Triple<Double, Int, Pair<Float, Float>>>()

        fun touch(action: Int, x: Float, y: Float) {
            val event = MotionEvent.obtain(now.toLong(), now.toLong(), action, x, y, 0)
            card.onTouchEvent(event)
            event.recycle()
            touches.append("%.3f %d %.0f %.0f\n".format(java.util.Locale.ROOT, time, action, x + (FRAME_WIDTH - cardWidth) / 2f, y + TOP))
        }

        fun tap(x: Float, y: Float) {
            touch(MotionEvent.ACTION_DOWN, x, y)
            gestures += Triple(time + .09, MotionEvent.ACTION_UP, x to y)
        }

        fun chip(index: Int) = tap((16 + (index % 4 + .5f) * 86f) * 3, windowHeight - (if (index < 4) 72 else 32) * 3f)

        fun swipe(by: Float) {
            val x = cardWidth / 2f
            val y = if (by < 0) 80f * 3 else 12f * 3
            touch(MotionEvent.ACTION_DOWN, x, y)
            for (step in 1..12) gestures += Triple(time + step * .017, MotionEvent.ACTION_MOVE, x to y + by * step / 12)
            gestures += Triple(time + 13 * .017, MotionEvent.ACTION_UP, x to y + by)
        }

        fun run(seconds: Double, script: List<Do>) {
            val waiting = script.sortedBy { it.at }.toMutableList()
            val steps = 60 / fps
            val picture = Bitmap.createBitmap(FRAME_WIDTH, CARD_HEIGHT, Bitmap.Config.ARGB_8888)
            for (frame in 0 until (seconds * 60).toInt()) {
                time = frame / 60.0
                now += 1000 / 60.0
                if (isPlaying) position += 1000 / 60.0
                while (waiting.isNotEmpty() && waiting.first().at <= time) waiting.removeAt(0).what(this)
                while (gestures.isNotEmpty() && gestures.first().first <= time) {
                    val (_, action, at) = gestures.removeAt(0)
                    touch(action, at.first, at.second)
                }
                card.tick()
                val height = windowHeight.coerceAtLeast(1)
                card.measure(exactly(cardWidth), exactly(height))
                card.layout(0, 0, cardWidth, height)
                picture.eraseColor(0)
                val canvas = Canvas(picture)
                canvas.translate((FRAME_WIDTH - cardWidth) / 2f, TOP)
                card.draw(canvas)
                if (frame % steps == 0) writer.write(picture)
            }
            writer.close()
            out.resolve("${writer.name}.touch").writeText(touches.toString().ifEmpty { "-" })
        }
    }

    private inner class Writer(val name: String, width: Int, height: Int, fps: Int) {
        private val buffer = ByteBuffer.allocate(width * height * 4)
        private val process = ProcessBuilder(
            "ffmpeg", "-v", "error", "-y", "-f", "rawvideo", "-pix_fmt", "bgra", "-s", "${width}x$height", "-r", "$fps", "-i", "-",
            "-filter_complex", "split[a][b];[a]format=rgb24[c];[b]alphaextract,format=rgb24[d];[c][d]vstack,format=yuv444p",
            "-c:v", "libx264", "-preset", "medium", "-crf", "12", File(out, "$name.mp4").absolutePath,
        ).redirectErrorStream(true).redirectOutput(File(out, "$name.log")).start()
        private val pipe = process.outputStream.buffered(1 shl 20)

        fun write(picture: Bitmap) {
            buffer.rewind()
            picture.copyPixelsToBuffer(buffer)
            pipe.write(buffer.array())
        }

        fun close() {
            pipe.close()
            process.waitFor()
        }
    }

    private fun stage(name: String, lines: List<WordByWordLine>, seconds: Double, fps: Int, options: LyricsCardOptions = LyricsCardOptions(), vararg script: Do) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val labels = LyricsCardHost.Labels(
            context.getString(R.string.ui_card_romaji), context.getString(R.string.ui_card_translation), context.getString(R.string.ui_card_mini),
            context.getString(R.string.ui_card_more), context.getString(R.string.ui_card_appear), context.getString(R.string.ui_card_move),
            context.getString(R.string.ui_card_lock), context.getString(R.string.ui_card_reset),
        )
        Stage(name, lines, fps, labels, options.copy(everyoneLabel = context.getString(R.string.ui_voice_everyone))).run(seconds, script.toList())
        println("SHOT $name")
    }

    private fun language(code: String) {
        spanish = code == "es"
        RuntimeEnvironment.setQualifiers("+$code")
    }

    @Test
    fun cardForReadme() {
        for (code in listOf("en", "es")) {
            language(code)
            stage(
                "gif-card-$code",
                listOf(city(.5), wait(4.1), back(5.1), lights(8.2, .5), night(12.8, .6, 1.0), hold(17.0)),
                22.5, 20, LyricsCardOptions(),
                Do(8.9) { tap(WIDTH / 2f, 150f) },
                Do(12.0) { tap(WIDTH / 2f, 30 * 3f) },
                Do(13.9) { swipe(-200f) },
                Do(15.4) { swipe(160f) },
            )
        }
    }

    @Test
    fun cardForVideo() {
        language("es")
        val plain = LyricsCardOptions(showRomaji = false, showTranslation = false)
        stage("song", listOf(city(.4), wait(4.0), back(5.0), lights(8.0), night(11.6, .55, 1.4), city(15.2), wait(18.8)), 22.0, 30)
        stage("karaoke", listOf(city(.4, .55), hold(4.6, 3.2)), 10.5, 30)
        stage(
            "duo", listOf(wait(.4), back(3.2), wait(6.4), back(7.6), city(11.0, .6, 1.2), night(16.0, .6, 1.4)), 20.0, 30, plain,
            Do(12.2) { toggleRomaji() }, Do(13.2) { toggleTranslation() },
        )
        stage(
            "control", listOf(city(.3), wait(4.6), night(7.4, .6, 1.2), lights(11.0), city(14.8, .4)), 24.0, 30, LyricsCardOptions(),
            Do(1.0) { tap(WIDTH / 2f, 150f) },
            Do(2.6) { tap(WIDTH / 2f, 118 * 3f) },
            Do(3.6) { tap(WIDTH / 2f, 118 * 3f) },
            Do(6.8) { chip(2) },
            Do(11.4) { options = options.copy(mini = false) },
            Do(13.0) { swipe(-200f) },
            Do(15.0) { swipe(160f) },
        )
    }

    @Test
    fun classic() {
        for (code in listOf("en", "es")) {
            language(code)
            clip("classic-a-$code", 11.0, listOf(city(.0, .55), wait(3.9), back(6.9, .6)), Look(Color.rgb(255, 160, 60), WordByWordAnimationMode.SPICY, bubble = true))
            clip("classic-b-$code", 10.0, listOf(night(.0, .55, 1.0), lights(3.4, .45), hold(7.0, 1.8)), Look(Color.rgb(255, 110, 160), WordByWordAnimationMode.SCALE_POP_IN, bubble = false))
        }
    }

    private class Look(val color: Int, val mode: WordByWordAnimationMode, val bubble: Boolean)

    private fun clip(name: String, seconds: Double, lines: List<WordByWordLine>, look: Look) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val everyone = context.getString(R.string.ui_voice_everyone)
        val view = FloatingLyricsTextView(context).apply {
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            textSize = 19f
            FloatingLyricsFontStore.applyTypeface(this, FloatingLyricsFontFamily.SYSTEM_DEFAULT, 700, null)
            gravity = Gravity.CENTER
            textAlignment = View.TEXT_ALIGNMENT_GRAVITY
            setTextColor(Color.WHITE)
            setShadowLayer(8f, 0f, 0f, Color.argb(190, 0, 0, 0))
            setPadding(18 * 3, 12 * 3, 18 * 3, 12 * 3)
            if (look.bubble) background = GradientDrawable().apply {
                cornerRadius = 22f * 3
                setColor(Color.argb(205, 38, 28, 74))
            }
        }
        val clock = PlaybackClock { android.os.SystemClock.uptimeMillis() }
        val glow = LyricsGlowStyle(true, 130, 110)
        val renderer = FloatingLyricsRenderer(
            textViewProvider = { view },
            playbackClock = clock,
            contentModeProvider = { LyricsContentDisplayMode.ORIGINAL_WITH_TRANSLATION },
            lineModeProvider = { if (look.bubble) LyricsLineDisplayMode.CURRENT_AND_NEXT else LyricsLineDisplayMode.CURRENT_ONLY },
            switchAnimationModeProvider = { LyricsSwitchAnimationMode.FADE },
            wordByWordLyricsEnabledProvider = { true },
            wordByWordHighlightColorProvider = { look.color },
            wordByWordAnimationModeProvider = { look.mode },
            glowStyleProvider = { glow },
            noTranslationTextProvider = { "" },
            everyoneLabelProvider = { everyone },
        )
        view.updateLyricsGlow(glow)
        fun stamp(ms: Long) = "[%02d:%02d.%03d]".format(java.util.Locale.ROOT, ms / 60000, ms / 1000 % 60, ms % 1000)
        clock.update(0L, true)
        renderer.parseAndShow(
            lineLrc = lines.joinToString("\n") { stamp(it.startMs) + it.text },
            translatedLrc = lines.filter { it.translatedText.isNotEmpty() }.joinToString("\n") { stamp(it.startMs) + it.translatedText }.ifEmpty { null },
            wordByWordLines = lines, emptyText = "",
        )
        renderer.updateSpicyPlayback()
        val writer = Writer(name, FRAME_WIDTH, CLASSIC_HEIGHT, 60)
        val picture = Bitmap.createBitmap(FRAME_WIDTH, CLASSIC_HEIGHT, Bitmap.Config.ARGB_8888)
        val start = android.os.SystemClock.uptimeMillis()
        for (frame in 0 until (seconds * 60).toInt()) {
            val due = start + frame * 1000L / 60
            ShadowLooper.idleMainLooper(due - android.os.SystemClock.uptimeMillis(), TimeUnit.MILLISECONDS)
            renderer.tick()
            renderer.updateSpicyPlayback()
            view.measure(View.MeasureSpec.makeMeasureSpec(WIDTH, View.MeasureSpec.AT_MOST), View.MeasureSpec.makeMeasureSpec(CLASSIC_HEIGHT, View.MeasureSpec.AT_MOST))
            view.layout(0, 0, view.measuredWidth, view.measuredHeight)
            picture.eraseColor(0)
            val canvas = Canvas(picture)
            canvas.translate((FRAME_WIDTH - view.width) / 2f, (CLASSIC_HEIGHT - view.height) / 2f)
            view.draw(canvas)
            writer.write(picture)
        }
        writer.close()
        println("SHOT $name")
    }

    private fun exactly(size: Int) = View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY)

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
        const val WIDTH = 387 * 3
        const val FRAME_WIDTH = 1200
        const val CARD_HEIGHT = 1040
        const val CLASSIC_HEIGHT = 700
        const val TOP = 20f
    }
}
