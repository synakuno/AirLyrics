package com.andsi.airlyrics.app.host

import android.annotation.SuppressLint
import android.content.Context
import android.os.SystemClock
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.FrameLayout
import com.andsi.airlyrics.R
import com.andsi.airlyrics.floating.LyricsCardArtwork
import com.andsi.airlyrics.floating.LyricsCardHost
import com.andsi.airlyrics.floating.LyricsCardOptions
import com.andsi.airlyrics.floating.LyricsCardView
import com.andsi.airlyrics.floating.readLyricsCardOptions
import com.andsi.airlyrics.lyrics.LyricVoice
import com.andsi.airlyrics.lyrics.WordByWordLine
import com.andsi.airlyrics.lyrics.WordByWordSegment
import com.andsi.airlyrics.lyrics.display.LyricsCardTimeline
import com.andsi.airlyrics.media.CurrentMediaReader
import com.andsi.airlyrics.media.MediaSourceStore
import com.andsi.airlyrics.media.mediaArtwork
import kotlin.concurrent.thread

/** The real card singing a made-up duet over and over, so every setting can be seen at work. */
@SuppressLint("ViewConstructor")
internal class LyricsCardPreview(context: Context) : FrameLayout(context), LyricsCardHost {
    private val startedAt = SystemClock.uptimeMillis()
    private var cachedOptions: LyricsCardOptions = readLyricsCardOptions(context)
    private val card = LyricsCardView(context, this, onWindowHeight = ::resize)
    private val clock = object : Runnable {
        override fun run() {
            card.tick()
            postDelayed(this, TICK_MS)
        }
    }

    override val timeline = LyricsCardTimeline.of(emptyList(), demoLines(context))
    override val options get() = cachedOptions
    override val title = ""
    override val artist = ""
    override val durationMs = LOOP_MS
    override val isPlaying = true
    override val labels = LyricsCardHost.Labels("", "", "", "", "", "", "", "")

    init {
        val density = resources.displayMetrics.density
        minimumHeight = (MIN_HEIGHT_DP * density).toInt()
        setPadding(0, 0, 0, (GAP_DP * density).toInt())
        addView(card, LayoutParams(MATCH_PARENT, 1, Gravity.CENTER))
    }

    fun settingsChanged() {
        cachedOptions = readLyricsCardOptions(context)
        card.tick()
    }

    private fun resize(height: Int) {
        val params = card.layoutParams
        if (params.height == height) return
        params.height = height.coerceAtLeast(1)
        // The card asks for its size while it is being drawn, when a layout request would be lost.
        post { card.requestLayout() }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        post(clock)
        loadArtwork()
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(clock)
        super.onDetachedFromWindow()
    }

    private fun loadArtwork() {
        val artwork = CurrentMediaReader.selectedController(
            CurrentMediaReader.getActiveControllers(context),
            MediaSourceStore.getSelectedPackage(context),
        )?.metadata.mediaArtwork() ?: return
        thread(name = "AirLyrics-PreviewArtwork") {
            val loaded = LyricsCardArtwork.load(context, artwork)
            post { card.artwork = loaded }
        }
    }

    // Only a sample: its buttons would act on nothing.
    override fun onInterceptTouchEvent(event: MotionEvent?) = true

    override fun lyricsPositionMs() = (SystemClock.uptimeMillis() - startedAt) % LOOP_MS
    override fun playbackPositionMs() = lyricsPositionMs()
    override fun seekTo(positionMs: Long) = Unit
    override fun previous() = Unit
    override fun playPause() = Unit
    override fun next() = Unit
    override fun toggleRomaji() = Unit
    override fun toggleTranslation() = Unit
    override fun toggleMini() = Unit
    override fun openApp() = Unit
    override fun toggleAppearWhenSung() = Unit
    override fun setMovable(movable: Boolean) = Unit
    override fun resetPlace() = Unit

    private companion object {
        const val LOOP_MS = 11_000L
        const val TICK_MS = 120L
        const val MIN_HEIGHT_DP = 176
        const val GAP_DP = 14

        fun demoLines(context: Context): List<WordByWordLine> = listOf(
            demoLine(
                context.getString(R.string.ui_card_sample_first), "mada koko de matte iru yo",
                context.getString(R.string.ui_card_sample_first_translation),
                LyricVoice("v1", "Aoi"), listOf(200L, 900L, 1_700L, 2_600L, 4_400L),
            ),
            demoLine(
                context.getString(R.string.ui_card_sample_second), "mou furikaeranaide",
                context.getString(R.string.ui_card_sample_second_translation),
                LyricVoice("v2", "Ren"), listOf(2_200L, 2_800L, 3_900L, 5_200L),
            ),
            demoLine(
                "Good |night, |my |orange |sky", "", context.getString(R.string.ui_card_sample_third_translation),
                LyricVoice("v1", "Aoi"), listOf(6_000L, 6_500L, 7_100L, 7_400L, 8_200L, 10_200L),
            ),
        )

        private fun demoLine(words: String, romaji: String, translation: String, voice: LyricVoice, times: List<Long>): WordByWordLine {
            val parts = words.split('|')
            return WordByWordLine(
                startMs = times.first(),
                endMs = times.last(),
                text = parts.joinToString(""),
                segments = parts.mapIndexed { index, part -> WordByWordSegment(part, times[index], times[index + 1]) },
                translatedText = translation,
                romanizedText = romaji,
                voice = voice,
            )
        }
    }
}
