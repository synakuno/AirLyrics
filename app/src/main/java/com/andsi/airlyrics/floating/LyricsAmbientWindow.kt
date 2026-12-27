package com.andsi.airlyrics.floating

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.withSave
import com.andsi.airlyrics.lyrics.display.CardLine
import kotlin.math.roundToInt

/**
 * The lyrics on the Always On Display. The processor and the panel normally rest there, so both are asked to stay
 * for as long as the lyrics are shown, a few seconds at a time.
 */
internal class LyricsAmbientWindow(private val host: LyricsCardHost, power: PowerManager) {
    @SuppressLint("WrongConstant")
    private val locks = listOf(DRAW_WAKE_LOCK, PowerManager.PARTIAL_WAKE_LOCK).mapNotNull { level ->
        // Phones without the first one simply draw less often.
        runCatching { power.newWakeLock(level, "AirLyrics:AlwaysOn").apply { setReferenceCounted(false) } }.getOrNull()
    }
    private var renewAtMs = 0L
    private var owner: LyricsLockScreenService? = null
    private var view: LyricsAmbientView? = null
    val isShown: Boolean get() = view != null
    var accent: Int? = null

    /** Shows the lyrics through [service], or takes them away without one. */
    fun update(service: LyricsLockScreenService?) {
        if (service !== owner) hide()
        if (service == null) return
        val shown = view ?: show(service) ?: return
        val now = SystemClock.uptimeMillis()
        if (now >= renewAtMs) {
            renewAtMs = now + LOCK_MS / 2
            locks.forEach { lock -> runCatching { lock.acquire(LOCK_MS) } }
        }
        shown.accent = accent ?: LyricsAmbientView.DEFAULT_ACCENT
        shown.tick()
    }

    private fun show(service: LyricsLockScreenService): LyricsAmbientView? {
        val density = service.resources.displayMetrics.density
        val screen = service.resources.displayMetrics.widthPixels
        val params = WindowManager.LayoutParams(
            minOf(screen, (MAX_WIDTH_DP * density).roundToInt()),
            (HEIGHT_DP * density).roundToInt(),
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT,
        ).apply {
            // Between the clock and the fingerprint reader.
            gravity = Gravity.CENTER
            y = (OFFSET_DP * density).roundToInt()
            title = "AirLyrics always on"
        }
        val created = LyricsAmbientView(service, host)
        val manager = service.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        return runCatching {
            manager.addView(created, params)
            view = created
            owner = service
            created
        }.onFailure { Log.w(TAG, "Unable to show the lyrics on the Always On Display", it) }.getOrNull()
    }

    private fun hide() {
        val shown = view ?: return
        val service = owner
        view = null
        owner = null
        renewAtMs = 0L
        locks.forEach { lock -> runCatching { if (lock.isHeld) lock.release() } }
        runCatching { (service?.getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeViewImmediate(shown) }
    }

    private companion object {
        const val TAG = "LyricsAmbientWindow"

        /** PowerManager.DRAW_WAKE_LOCK: lets an app keep drawing while the display dozes. */
        const val DRAW_WAKE_LOCK = 0x80
        const val LOCK_MS = 6_000L
        const val MAX_WIDTH_DP = 440
        const val HEIGHT_DP = 250
        const val OFFSET_DP = 70
    }
}

/** Only the lyrics, dimmed and without a card. They wander a little so that no pixel stays lit in the same place. */
@SuppressLint("ViewConstructor")
internal class LyricsAmbientView(
    context: Context,
    private val host: LyricsCardHost,
    private val uptimeMillis: () -> Long = SystemClock::uptimeMillis,
) : View(context) {
    private val unit = resources.displayMetrics.density
    private val shade = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(150, 0, 0, 0) }
    private var drawnAtMs = 0L
    private var options: LyricsCardOptions? = null
    private var main: LyricsCardBlock? = null
    private var behind: LyricsCardBlock? = null

    var accent = DEFAULT_ACCENT
        set(value) {
            if (field == value) return
            field = value
            options = null
        }

    fun tick() {
        val now = uptimeMillis()
        if (now - drawnAtMs in 0 until STEP_MS - 20) return
        drawnAtMs = now
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        if (width == 0) return
        val position = host.lyricsPositionMs()
        showLines(position)
        val first = main ?: return
        val second = behind
        val gap = 14f * unit
        val height = first.height + (second?.let { it.height + gap } ?: 0f)
        val scale = minOf(1f, (this.height - 2 * MARGIN * unit) / height)
        val step = (uptimeMillis() / WANDER_MS % WANDER.size).toInt()
        val left = (width - contentWidth()) / 2f
        canvas.withSave {
            translate(WANDER[step].first * unit, WANDER[step].second * unit)
            scale(scale, scale, width / 2f, this@LyricsAmbientView.height / 2f)
            translate(left, (this@LyricsAmbientView.height - height) / 2f)
            val pad = 12f * unit
            // Invisible on a black display; over a wallpaper it keeps the words readable.
            drawRoundRect(-pad, -pad, contentWidth() + pad, height + pad, 20f * unit, 20f * unit, shade)
            first.draw(this, position, BRIGHTNESS)
            translate(0f, first.height + gap)
            second?.draw(this, position, BRIGHTNESS)
        }
    }

    private fun contentWidth() = width - 2 * MARGIN * unit

    private fun showLines(position: Long) {
        // Letters that climb or shine need more frames than a dozing display gives.
        val wanted = host.options.copy(lift = false, glow = false, mini = false)
        val moment = host.timeline.at(position)
        val fresh = options != wanted
        options = wanted
        main = blockFor(moment.main, main.takeUnless { fresh }, wanted)
        behind = blockFor(moment.behind, behind.takeUnless { fresh }, wanted)
    }

    private fun blockFor(line: CardLine?, current: LyricsCardBlock?, options: LyricsCardOptions): LyricsCardBlock? {
        if (line == null) return null
        if (current?.line === line) return current
        val soft = ColorUtils.blendARGB(accent, Color.WHITE, .25f)
        return LyricsCardBlock(line, contentWidth().toInt().coerceAtLeast(1), unit, soft, options, singleLine = false)
    }

    companion object {
        /** Five drawings a second follow the voice without waking the panel for every frame. */
        const val STEP_MS = 200L
        const val DEFAULT_ACCENT = 0xFFFF8A2A.toInt()
        private const val MARGIN = 28f
        private const val BRIGHTNESS = .8f
        private const val WANDER_MS = 45_000L
        private val WANDER = listOf(0f to 0f, 5f to -4f, -5f to 4f, 4f to 6f, -4f to -6f, 6f to 1f, -6f to -1f)
    }
}
