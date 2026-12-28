package com.andsi.airlyrics.floating

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.SystemClock
import android.text.TextPaint
import android.text.TextUtils
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.withClip
import androidx.core.graphics.withSave
import androidx.core.graphics.withScale
import androidx.core.graphics.withTranslation
import com.andsi.airlyrics.core.model.LyricsCardBackground
import com.andsi.airlyrics.lyrics.display.CardLine
import com.andsi.airlyrics.lyrics.display.CardMoment
import com.andsi.airlyrics.lyrics.display.LyricsCardTimeline
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.sin

/** Where the card gets its data and sends its touches. */
internal interface LyricsCardHost {
    val timeline: LyricsCardTimeline
    val options: LyricsCardOptions
    val title: String
    val artist: String
    val durationMs: Long
    val isPlaying: Boolean
    val labels: Labels

    /** Position in the lyrics, with the user's offset applied. */
    fun lyricsPositionMs(): Long
    fun playbackPositionMs(): Long
    fun seekTo(positionMs: Long)
    fun previous()
    fun playPause()
    fun next()
    fun toggleRomaji()
    fun toggleTranslation()
    fun toggleMini()
    fun openApp()
    fun toggleAppearWhenSung()
    fun setMovable(movable: Boolean)
    fun resetPlace()

    data class Labels(
        val romaji: String,
        val translation: String,
        val mini: String,
        val more: String,
        val appear: String,
        val move: String,
        val lock: String,
        val reset: String,
    )

    companion object {
        /** Players stop for a moment between songs. A longer pause means that the music has stopped. */
        const val PAUSE_GRACE_MS = 1_500L
    }
}

/**
 * Lyrics card below the status bar. It hides itself while nobody sings and opens its player controls on tap.
 * The window only has to follow [onWindowHeight]: zero means there is nothing to show or touch.
 */
@SuppressLint("ViewConstructor")
internal class LyricsCardView(
    context: Context,
    private val host: LyricsCardHost,
    private val uptimeMillis: () -> Long = SystemClock::uptimeMillis,
    private val onWindowHeight: (Int) -> Unit = {},
    /** Distance dragged since the finger went down, and whether it has been lifted. */
    private val onMove: (Float, Float, Boolean) -> Unit = { _, _, _ -> },
    /** Tucked away, the window shrinks to a small tab so that whatever is under the card can be used. */
    private val onTucked: (Boolean) -> Unit = {},
    /** On the lock screen the card grows upwards from its lower edge. */
    private val anchorBottom: Boolean = false,
) : View(context) {
    private val unit = resources.displayMetrics.density
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    var artwork: LyricsCardArtwork? = null
        set(value) {
            field = value
            backdropShader = value?.let { BitmapShader(it.backdrop, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP) }
            forgetBlocks()
            invalidate()
        }
    private val accent get() = artwork?.accent ?: DEFAULT_ACCENT
    private var backdropShader: BitmapShader? = null
    private val backdropMatrix = Matrix()

    /** True while another app is full screen, such as a game or a video. */
    var obstructed = false
        set(value) {
            if (field == value) return
            field = value
            if (value) collapse()
            tick()
        }

    var isExpanded = false
        private set
    private var expandedLyricsHeight = 0f

    /** Swiped up out of the way until it is swiped down again. */
    var isTucked = false
        private set

    /** The window is still as narrow as the tab, so nothing else fits in it. */
    private var isNarrow = false
    private var showsTab = false
    private var collapseAtMs = 0L
    private var pausedSinceMs = 0L

    private val appear = Glide(tauMs = 70f)
    private val expansion = Glide(tauMs = 75f)
    private val cardHeight = Glide(tauMs = 65f)
    private val behindTop = Glide(tauMs = 65f)
    private val pull = Glide(tauMs = 60f)
    private var lastFrameMs = 0L
    private var windowHeight = 0

    private val main = Slot()
    private val behind = Slot()
    private var blockOptions: LyricsCardOptions? = null
    private var blockWidth = 0

    private var scrubFraction: Float? = null
    private var downX = 0f
    private var downY = 0f
    private var downRawX = 0f
    private var downRawY = 0f
    private var dragging = false

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val shade = Paint(Paint.ANTI_ALIAS_FLAG)
    private val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = unit
        color = BORDER_COLOR
    }
    private val label = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.DEFAULT_BOLD }
    private val card = RectF()
    private val path = Path()

    private val padding get() = 20f * unit
    private val innerWidth get() = (width - 2 * padding).toInt().coerceAtLeast(1)
    private val isMini get() = host.options.mini && !isExpanded

    /** One place for a line, crossfading when the line changes. */
    private class Slot {
        var current: LyricsCardBlock? = null
        var leaving: LyricsCardBlock? = null
        var mix = 1f

        fun show(line: CardLine?, build: (CardLine) -> LyricsCardBlock) {
            if (current?.line === line) return
            leaving = current ?: leaving?.takeIf { mix < 1f }
            current = line?.let(build)
            mix = 0f
        }

        fun rebuild(build: (CardLine) -> LyricsCardBlock) {
            current = current?.line?.let(build)
            leaving = null
            mix = 1f
        }

        fun advance(elapsedMs: Float) {
            mix = (mix + elapsedMs / CROSSFADE_MS).coerceAtMost(1f)
            if (mix >= 1f) leaving = null
        }
    }

    /** Follows its target smoothly and lands on it. */
    private class Glide(private val tauMs: Float) {
        var value = 0f
        var target = 0f
        val settled get() = value == target

        fun advance(elapsedMs: Float, snap: Boolean) {
            value += (target - value) * (1f - exp(-elapsedMs / tauMs))
            if (snap || abs(target - value) < SETTLE_DISTANCE * maxOf(1f, abs(target))) value = target
        }
    }

    /** Checks what should be on screen now. Cheap enough to call from the lyrics clock while the card is hidden. */
    fun tick() {
        updateTargets()
        if (appear.target > 0f || appear.value > 0f || windowHeight != wantedWindowHeight()) {
            requestWindowHeight()
            invalidate()
        }
    }

    fun collapse() {
        if (!isExpanded) return
        isExpanded = false
        scrubFraction = null
        forgetBlocks()
        tick()
    }

    private fun expand() {
        isExpanded = true
        expandedLyricsHeight = 0f
        keepOpen()
        forgetBlocks()
        tick()
    }

    private fun keepOpen() {
        collapseAtMs = uptimeMillis() + EXPANDED_MS
    }

    private fun forgetBlocks() {
        blockOptions = null
    }

    private fun updateTargets() {
        val now = uptimeMillis()
        if (isExpanded && scrubFraction == null && now >= collapseAtMs) {
            isExpanded = false
            forgetBlocks()
        }
        if (host.isPlaying) pausedSinceMs = 0L else if (pausedSinceMs == 0L) pausedSinceMs = now
        val moment = if (obstructed) CardMoment.SILENCE else host.timeline.at(host.lyricsPositionMs())
        val pausedLong = pausedSinceMs != 0L && now - pausedSinceMs >= PAUSED_HIDE_MS
        val hasLyrics = host.timeline.lines.isNotEmpty()
        showsTab = isTucked && !obstructed && hasLyrics && !pausedLong
        val visible = !isTucked && !isNarrow && !obstructed && hasLyrics &&
            (isExpanded || (!pausedLong && (moment.main != null || (!host.options.hideInSilence && main.current != null))))
        val wasHidden = appear.target == 0f && appear.value == 0f

        appear.target = if (visible) 1f else 0f
        expansion.target = if (isExpanded) 1f else 0f
        // Keep the last line in place while the card slides away.
        // Without hiding in silence, the last line waits for the next one.
        if (visible && (moment.main != null || host.options.hideInSilence)) showLines(moment)
        cardHeight.target = targetHeight()
        if (wasHidden && visible) {
            cardHeight.value = cardHeight.target
            expansion.value = expansion.target
            lastFrameMs = now
        }
    }

    private fun showLines(moment: CardMoment) {
        if (width <= 0) return
        val options = host.options
        val build = { line: CardLine -> LyricsCardBlock(line, innerWidth, unit, accent, options, isMini) }
        if (blockOptions != options || blockWidth != innerWidth) {
            blockOptions = options
            blockWidth = innerWidth
            main.rebuild(build)
            behind.rebuild(build)
        }
        val hadBehind = behind.current != null
        main.show(moment.main, build)
        behind.show(moment.behind.takeUnless { isMini }, build)
        behindTop.target = (main.current?.height ?: 0f) + BEHIND_GAP * unit
        if (!hadBehind) behindTop.value = behindTop.target
    }

    private fun lyricsHeight(): Float {
        val second = behind.current?.let { it.height + BEHIND_GAP * unit } ?: 0f
        val height = (main.current?.height ?: 0f) + second
        if (!isExpanded) return height
        // The buttons must not move under the finger when the next line is shorter.
        expandedLyricsHeight = maxOf(expandedLyricsHeight, height)
        return expandedLyricsHeight
    }

    private fun targetHeight(): Float = when {
        isExpanded -> (PADDING_TOP + CONTROLS_HEIGHT + CHIPS_HEIGHT + PADDING_BOTTOM) * unit + lyricsHeight()
        isMini -> MINI_PADDING * 2 * unit + lyricsHeight()
        else -> (PADDING_TOP + PADDING_BOTTOM) * unit + lyricsHeight()
    }

    /** The window jumps to the largest size the animation needs; only the drawing inside is animated. */
    private fun wantedWindowHeight(): Int = when {
        appear.target > 0f || appear.value > 0f -> ceil(maxOf(cardHeight.value, cardHeight.target)).toInt() + 1
        showsTab -> (TAB_HEIGHT * unit).toInt()
        else -> 0
    }

    private fun requestWindowHeight() {
        val needed = wantedWindowHeight()
        if (needed == windowHeight) return
        if (isTucked && appear.value == 0f && !isNarrow) {
            isNarrow = true
            onTucked(true)
        }
        windowHeight = needed
        onWindowHeight(needed)
    }

    private fun advanceFrame() {
        val now = uptimeMillis()
        val elapsed = (now - lastFrameMs).coerceIn(0L, MAX_FRAME_MS).toFloat()
        lastFrameMs = now
        updateTargets()
        val snap = !ValueAnimator.areAnimatorsEnabled()
        listOf(appear, expansion, cardHeight, behindTop, pull).forEach { it.advance(elapsed, snap) }
        main.advance(if (snap) CROSSFADE_MS else elapsed)
        behind.advance(if (snap) CROSSFADE_MS else elapsed)
    }

    override fun onDraw(canvas: Canvas) {
        advanceFrame()
        requestWindowHeight()
        if (appear.value > 0f) {
            drawCard(canvas)
            val animating = !(pull.settled && appear.settled && expansion.settled && cardHeight.settled && behindTop.settled) ||
                main.mix < 1f || behind.mix < 1f
            if (animating || host.isPlaying) postInvalidateOnAnimation()
            // Paused and still: only the timers that close or hide the card are left.
            else postInvalidateDelayed(IDLE_CHECK_MS)
        } else if (showsTab) drawTab(canvas)
    }

    private fun drawTab(canvas: Canvas) {
        val middle = width / 2f
        shade.color = Color.argb(150, 12, 12, 18)
        canvas.drawRoundRect(middle - 32 * unit, 2 * unit, middle + 32 * unit, 18 * unit, 8 * unit, 8 * unit, shade)
        shade.color = accent
        canvas.drawRoundRect(middle - 15 * unit, 8 * unit, middle + 15 * unit, 12 * unit, 2 * unit, 2 * unit, shade)
    }

    private fun tuck() {
        isTucked = true
        pull.target = pull.value - 40 * unit
        tick()
    }

    private fun untuck() {
        isTucked = false
        pull.value = 0f
        pull.target = 0f
        onTucked(false)
        tick()
    }

    private fun drawCard(canvas: Canvas) {
        val shown = appear.value
        val height = cardHeight.value
        card.set(unit / 2, unit / 2, width - unit / 2, height - unit / 2)
        val radius = minOf(CORNER * unit, height / 2)
        val layer = if (shown < 1f) canvas.saveLayerAlpha(0f, 0f, width.toFloat(), this.height.toFloat(), (shown * 255).toInt()) else -1
        val scale = .94f + .06f * shown
        val shift = if (anchorBottom) (this.height - height).coerceAtLeast(0f) else 0f
        canvas.withScale(scale, scale, width / 2f, 0f) {
            withTranslation(0f, shift + pull.value - (1f - shown) * 18f * unit) {
                drawBackdrop(this, radius)
                path.rewind()
                path.addRoundRect(card, radius, radius, Path.Direction.CW)
                withClip(path) {
                    drawControls(this)
                    drawLyrics(this)
                    drawChips(this)
                }
                border.color = if (host.options.movable) accent else BORDER_COLOR
                border.strokeWidth = if (host.options.movable) 2 * unit else unit
                drawRoundRect(card, radius, radius, border)
            }
        }
        if (layer >= 0) canvas.restoreToCount(layer)
    }

    private fun drawBackdrop(canvas: Canvas, radius: Float) {
        val options = host.options
        val alpha = (options.opacity * 255).toInt()
        val shader = backdropShader.takeIf { options.background == LyricsCardBackground.COVER }
        if (shader == null) {
            shade.color = if (options.background == LyricsCardBackground.BLACK) Color.argb(alpha, 0, 0, 0)
            else Color.argb(alpha, 27, 29, 39)
            canvas.drawRoundRect(card, radius, radius, shade)
            return
        }
        val backdrop = requireNotNull(artwork).backdrop
        val scale = maxOf(card.width() / backdrop.width, card.height() / backdrop.height)
        backdropMatrix.setScale(scale, scale)
        backdropMatrix.postTranslate(0f, -(backdrop.height * scale - card.height()) / 2)
        shader.setLocalMatrix(backdropMatrix)
        fill.shader = shader
        fill.alpha = alpha
        canvas.drawRoundRect(card, radius, radius, fill)
        fill.shader = null
        shade.color = Color.argb((158 * options.opacity).toInt(), 8, 8, 14)
        canvas.drawRoundRect(card, radius, radius, shade)
    }

    private fun drawLyrics(canvas: Canvas) {
        val open = expansion.value
        val closedTop = if (host.options.mini) MINI_PADDING else PADDING_TOP
        val top = (closedTop + open * (PADDING_TOP + CONTROLS_HEIGHT - closedTop)) * unit
        val position = host.lyricsPositionMs()
        canvas.withTranslation(padding, top) {
            drawSlot(this, main, position)
            val behindAlpha = when {
                behind.current != null && behind.leaving != null -> 1f
                behind.current != null -> behind.mix
                behind.leaving != null -> 1f - behind.mix
                else -> 0f
            }
            if (behindAlpha > 0f) {
                withTranslation(0f, behindTop.value) {
                    shade.color = Color.argb((30 * behindAlpha).toInt(), 255, 255, 255)
                    drawRect(0f, -BEHIND_GAP / 2 * unit, innerWidth.toFloat(), (1 - BEHIND_GAP / 2) * unit, shade)
                    drawSlot(this, behind, position)
                }
            }
        }
    }

    private fun drawSlot(canvas: Canvas, slot: Slot, position: Long) {
        val eased = 1f - (1f - slot.mix) * (1f - slot.mix)
        slot.leaving?.let { block ->
            canvas.withTranslation(0f, -eased * 9f * unit) { block.draw(this, position, (1f - eased * 1.6f).coerceAtLeast(0f)) }
        }
        slot.current?.let { block ->
            canvas.withTranslation(0f, (1f - eased) * 9f * unit) { block.draw(this, position, eased) }
        }
    }

    private fun drawControls(canvas: Canvas) {
        val open = expansion.value
        if (open <= 0.01f) return
        val layer = canvas.saveLayerAlpha(0f, 0f, width.toFloat(), height.toFloat(), (open * open * 255).toInt())
        canvas.withTranslation(0f, -(1f - open) * 14f * unit) {
            drawHeader(this)
            drawSlider(this)
            drawButtons(this)
        }
        canvas.restoreToCount(layer)
    }

    private fun drawHeader(canvas: Canvas) {
        label.textSize = 14.5f * unit
        label.textAlign = Paint.Align.LEFT
        label.color = Color.WHITE
        val text = listOf(host.title, host.artist).filter { it.isNotBlank() }.joinToString("  •  ", prefix = "♪ ")
        val fitted = TextUtils.ellipsize(text, label, innerWidth.toFloat(), TextUtils.TruncateAt.END)
        canvas.drawText(fitted, 0, fitted.length, padding, HEADER_BASELINE * unit, label)
    }

    private fun playedFraction(): Float {
        scrubFraction?.let { return it }
        val duration = host.durationMs
        return if (duration <= 0L) 0f else (host.playbackPositionMs().toFloat() / duration).coerceIn(0f, 1f)
    }

    private fun drawSlider(canvas: Canvas) {
        val left = padding
        val right = width - padding
        val y = SLIDER_Y * unit
        val fraction = playedFraction()
        val knob = left + (right - left) * fraction
        drawWave(canvas, left, knob, y)
        shade.color = Color.argb(77, 255, 255, 255)
        canvas.drawRoundRect(left, y - 2 * unit, right, y + 2 * unit, 2 * unit, 2 * unit, shade)
        shade.color = accent
        canvas.drawRoundRect(left, y - 2 * unit, knob, y + 2 * unit, 2 * unit, 2 * unit, shade)
        shade.color = Color.WHITE
        canvas.drawCircle(knob, y, 9f * unit, shade)
        shade.color = accent
        canvas.drawCircle(knob, y, 6.6f * unit, shade)

        label.typeface = Typeface.DEFAULT
        label.textSize = 11.5f * unit
        label.color = Color.argb(214, 255, 255, 255)
        label.textAlign = Paint.Align.LEFT
        canvas.drawText(clockText((fraction * host.durationMs).toLong()), left, TIMES_BASELINE * unit, label)
        label.textAlign = Paint.Align.RIGHT
        canvas.drawText(clockText(host.durationMs), right, TIMES_BASELINE * unit, label)
        label.typeface = Typeface.DEFAULT_BOLD
    }

    /** Three overlapping hills behind the played part, moving while the music plays. */
    private fun drawWave(canvas: Canvas, left: Float, knob: Float, y: Float) {
        // It spans the played part, but never so little that the hills turn into a spike.
        val length = (knob - left).coerceAtLeast(90 * unit)
        val time = if (host.isPlaying) uptimeMillis() / 1_000f else 0f
        canvas.withClip(left, y - 20 * unit, knob, y) {
            for (hill in 0 until 3) {
                val height = (15f - hill * 3.5f) * unit
                path.rewind()
                path.moveTo(left, y)
                for (step in 0..WAVE_STEPS) {
                    val x = step / WAVE_STEPS.toFloat()
                    val wave = sin(2 * PI * (x * (1.1 + hill * .5) - time * (.12 + hill * .05)) + hill * 2.1).toFloat()
                    // Flat at both ends, so the wave seems to grow out of the bar.
                    val envelope = sin(PI * x).toFloat()
                    path.lineTo(left + x * length, y - height * envelope * (.55f + .45f * wave))
                }
                path.lineTo(left + length, y)
                path.close()
                shade.color = ColorUtils.setAlphaComponent(ColorUtils.blendARGB(accent, Color.WHITE, .3f - hill * .15f), 105 + hill * 35)
                drawPath(path, shade)
            }
        }
    }

    private fun buttonX(index: Int) = width / 2f + (index - 1) * minOf(innerWidth * .33f, 110f * unit)

    private fun drawButtons(canvas: Canvas) {
        val y = BUTTONS_Y * unit
        for (index in 0 until 3) {
            val x = buttonX(index)
            shade.color = Color.argb(38, 255, 255, 255)
            canvas.drawCircle(x, y, BUTTON_RADIUS * unit, shade)
            shade.color = Color.WHITE
            canvas.withTranslation(x, y) {
                withScale(unit, unit) {
                    when (index) {
                        0 -> withScale(-1f, 1f) { drawSkip(this) }
                        1 -> if (host.isPlaying) drawPause(this) else drawPlay(this)
                        else -> drawSkip(this)
                    }
                }
            }
        }
    }

    private fun drawSkip(canvas: Canvas) {
        path.rewind()
        path.moveTo(-6.5f, -7f)
        path.lineTo(4f, 0f)
        path.lineTo(-6.5f, 7f)
        path.close()
        canvas.drawPath(path, shade)
        canvas.drawRoundRect(4.4f, -7f, 6.8f, 7f, .8f, .8f, shade)
    }

    private fun drawPlay(canvas: Canvas) {
        path.rewind()
        path.moveTo(-5.5f, -8.5f)
        path.lineTo(8.5f, 0f)
        path.lineTo(-5.5f, 8.5f)
        path.close()
        canvas.drawPath(path, shade)
    }

    private fun drawPause(canvas: Canvas) {
        canvas.drawRoundRect(-6f, -7.5f, -2f, 7.5f, 1f, 1f, shade)
        canvas.drawRoundRect(2f, -7.5f, 6f, 7.5f, 1f, 1f, shade)
    }

    private fun chipRect(index: Int): RectF {
        val column = index % 4
        val bottom = cardHeight.value - (if (index < 4) 16f + CHIP_ROW else 16f) * unit
        val gap = 7f * unit
        val side = 16f * unit
        val chipWidth = (width - 2 * side - 3 * gap) / 4
        val left = side + column * (chipWidth + gap)
        return RectF(left, bottom - 33f * unit, left + chipWidth, bottom)
    }

    private fun drawChips(canvas: Canvas) {
        val open = expansion.value
        if (open <= 0.01f) return
        val options = host.options
        val chips = listOf(
            host.labels.romaji to options.showRomaji,
            host.labels.translation to options.showTranslation,
            host.labels.mini to options.mini,
            host.labels.more to false,
            host.labels.appear to options.appearWhenSung,
            host.labels.move to options.movable,
            host.labels.lock to !options.movable,
            host.labels.reset to false,
        )
        label.textAlign = Paint.Align.CENTER
        canvas.withSave {
            chips.forEachIndexed { index, (text, on) ->
                val rect = chipRect(index)
                shade.color = if (on) Color.argb((255 * open).toInt(), 255, 255, 255) else Color.argb((38 * open).toInt(), 255, 255, 255)
                drawRoundRect(rect, rect.height() / 2, rect.height() / 2, shade)
                label.textSize = 12.5f * unit
                val room = rect.width() - 10f * unit
                val wanted = label.measureText(text)
                if (wanted > room) label.textSize *= room / wanted
                label.color = ColorUtils.setAlphaComponent(if (on) Color.rgb(28, 28, 34) else Color.WHITE, (255 * open).toInt())
                val baseline = rect.centerY() - (label.ascent() + label.descent()) / 2
                drawText(text, rect.centerX(), baseline, label)
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_OUTSIDE -> collapse()
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                downRawX = event.rawX
                downRawY = event.rawY
                dragging = false
                if (!isNarrow && event.y > cardHeight.value) return false
                if (isExpanded) keepOpen()
                if (isExpanded && host.durationMs > 0L && abs(event.y - SLIDER_Y * unit) < 20f * unit) scrub(event.x)
            }
            MotionEvent.ACTION_MOVE -> if (scrubFraction != null) scrub(event.x) else drag(event)
            MotionEvent.ACTION_UP -> release(event)
            MotionEvent.ACTION_CANCEL -> {
                scrubFraction = null
                pull.target = 0f
                if (dragging) onMove(event.rawX - downRawX, event.rawY - downRawY, true)
                dragging = false
            }
        }
        invalidate()
        return true
    }

    private fun scrub(x: Float) {
        scrubFraction = ((x - padding) / (width - 2 * padding)).coerceIn(0f, 1f)
    }

    private fun drag(event: MotionEvent) {
        if (isNarrow) return
        if (!host.options.movable) {
            // The card follows the finger up, so the gesture explains itself.
            if (!isExpanded) {
                pull.value = (event.rawY - downRawY).coerceAtMost(0f)
                pull.target = pull.value
            }
            return
        }
        val x = event.rawX - downRawX
        val y = event.rawY - downRawY
        if (!dragging && abs(x) <= touchSlop && abs(y) <= touchSlop) return
        dragging = true
        if (isExpanded) keepOpen()
        onMove(x, y, false)
    }

    private fun release(event: MotionEvent) {
        if (isNarrow) {
            untuck()
            return
        }
        pull.target = 0f
        if (dragging) {
            dragging = false
            onMove(event.rawX - downRawX, event.rawY - downRawY, true)
            return
        }
        val fraction = scrubFraction
        if (fraction != null) {
            scrubFraction = null
            keepOpen()
            host.seekTo((fraction * host.durationMs).toLong())
            return
        }
        val moved = abs(event.x - downX) > touchSlop || abs(event.y - downY) > touchSlop
        when {
            moved -> if (downRawY - event.rawY > 3 * touchSlop) {
                if (isExpanded) collapse() else tuck()
            }
            !isExpanded -> expand()
            else -> press(event.x, event.y)
        }
    }

    private fun press(x: Float, y: Float) {
        keepOpen()
        val chip = (0 until 8).firstOrNull { index ->
            chipRect(index).apply { inset(-3f * unit, -3f * unit) }.contains(x, y)
        }
        val button = (0 until 3).firstOrNull { index ->
            abs(x - buttonX(index)) < 30f * unit && abs(y - BUTTONS_Y * unit) < 30f * unit
        }
        when {
            chip == 0 -> host.toggleRomaji()
            chip == 1 -> host.toggleTranslation()
            chip == 2 -> {
                host.toggleMini()
                collapse()
            }
            chip == 3 -> {
                collapse()
                host.openApp()
            }
            chip == 4 -> host.toggleAppearWhenSung()
            chip == 5 -> host.setMovable(true)
            chip == 6 -> host.setMovable(false)
            chip == 7 -> host.resetPlace()
            button == 0 -> host.previous()
            button == 1 -> host.playPause()
            button == 2 -> host.next()
            else -> collapse()
        }
        if (chip == 0 || chip == 1) expandedLyricsHeight = 0f
        tick()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        if (w == oldw) return
        if (!isTucked && w > TAB_WIDTH_DP * unit * 1.5f) isNarrow = false
        tick()
    }

    companion object {
        const val TAB_WIDTH_DP = 96
        private const val TAB_HEIGHT = 26f
        private const val DEFAULT_ACCENT = 0xFFFF8A2A.toInt()
        private const val CORNER = 30f
        private const val PADDING_TOP = 15f
        private const val PADDING_BOTTOM = 17f
        private const val MINI_PADDING = 11f
        private const val BEHIND_GAP = 18f
        private const val HEADER_BASELINE = 30f
        private const val SLIDER_Y = 63f
        private const val TIMES_BASELINE = 88f
        private const val BUTTONS_Y = 118f
        private const val BUTTON_RADIUS = 23f
        private const val CONTROLS_HEIGHT = 140f
        private const val CHIPS_HEIGHT = 88f
        private const val CHIP_ROW = 40f
        private val BORDER_COLOR = Color.argb(36, 255, 255, 255)
        private const val WAVE_STEPS = 40
        private const val CROSSFADE_MS = 240f
        private const val SETTLE_DISTANCE = .002f
        private const val MAX_FRAME_MS = 34L
        private const val EXPANDED_MS = 7_000L
        private const val PAUSED_HIDE_MS = 3_000L
        private const val IDLE_CHECK_MS = 250L

        private fun clockText(positionMs: Long): String {
            val seconds = positionMs / 1_000
            val minutes = (seconds / 60).toString().padStart(2, '0')
            return "$minutes:${(seconds % 60).toString().padStart(2, '0')}"
        }
    }
}
