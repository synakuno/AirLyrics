package com.andsi.airlyrics.floating

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.SpannableString
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.withClip
import androidx.core.graphics.withScale
import androidx.core.graphics.withTranslation
import com.andsi.airlyrics.core.model.LyricsCardBackground
import com.andsi.airlyrics.lyrics.display.CardLine
import com.andsi.airlyrics.lyrics.display.VoiceSide
import java.text.BreakIterator

/** How the card shows its lines. */
internal data class LyricsCardOptions(
    val mini: Boolean = false,
    val showRomaji: Boolean = true,
    val showTranslation: Boolean = true,
    val translationOnly: Boolean = false,
    val karaoke: Boolean = true,
    val separateVoices: Boolean = true,
    val showVoiceNames: Boolean = true,
    val textScale: Float = 1f,
    val everyoneLabel: String = "",
    val appearWhenSung: Boolean = true,
    val lift: Boolean = true,
    val glow: Boolean = true,
    val hideInSilence: Boolean = true,
    val movable: Boolean = false,
    val background: LyricsCardBackground = LyricsCardBackground.COVER,
    val opacity: Float = 1f,
    val alwaysOnDisplay: Boolean = true,
)

/** One lyric line laid out for the card: romaji, words and translation. */
internal class LyricsCardBlock(
    val line: CardLine,
    private val width: Int,
    private val unit: Float,
    accent: Int,
    options: LyricsCardOptions,
    singleLine: Boolean,
) {
    private val softEdge = (if (options.appearWhenSung) 10f else 7f) * unit
    private val bleed = 14f * unit
    private val sungColor: Int
    private val unsungColor: Int
    private val words: StaticLayout
    private val above: StaticLayout?
    private val below: StaticLayout?
    private val wordsTop: Float
    private val belowTop: Float
    private val karaoke = options.karaoke && !options.translationOnly && line.segments.isNotEmpty()
    private val scrolls: Boolean
    private val lifts = options.lift
    private val glows = options.glow
    private val rise = (if (options.appearWhenSung) 4f else 1.1f) * unit
    private val glyphs: List<Glyph>

    /** One character with the time and place it is sung at. */
    private class Glyph(
        val from: Int,
        val to: Int,
        val row: Int,
        val left: Float,
        val right: Float,
        val startMs: Long,
        val segment: Int,
        val segmentMiddle: Float,
    )

    /** The end of each timed segment, counted in characters of the shown text. */
    private val segmentEnds: IntArray
    val height: Float

    init {
        val voice = line.voice.takeIf { options.separateVoices }
        val voiceColor = voice?.let { ColorUtils.setAlphaComponent(it.rgb(accent), 255) }
        val isLead = voice == null || voice.colorIndex == 0
        sungColor = if (isLead) Color.WHITE else ColorUtils.blendARGB(Color.WHITE, voiceColor ?: Color.WHITE, .28f)
        unsungColor = ColorUtils.setAlphaComponent(sungColor, if (options.appearWhenSung) 0 else UNSUNG_ALPHA)

        val alignment = when (voice?.side) {
            VoiceSide.END -> Layout.Alignment.ALIGN_OPPOSITE
            VoiceSide.CENTER -> Layout.Alignment.ALIGN_CENTER
            else -> Layout.Alignment.ALIGN_NORMAL
        }
        val scale = options.textScale * unit
        val secondary = line.isSecondary
        val shown = if (options.translationOnly && line.translation.isNotEmpty()) line.translation else line.text
        val wordSize = scale * when {
            singleLine -> 16.5f
            secondary -> 16f
            else -> 21.5f
        }
        words = fitWords(shown, wordSize, alignment, singleLine)
        scrolls = singleLine && words.width > width

        val smallSize = scale * if (secondary) 12f else 13.5f
        val name = voice?.takeIf { options.showVoiceNames && line.opensVoice }
            ?.let { if (it.isEveryone) options.everyoneLabel else it.name }.orEmpty().trim()
        val romaji = line.romaji.takeIf { options.showRomaji && !options.translationOnly }.orEmpty()
        above = if (singleLine) null else smallRow(name, romaji, voiceColor ?: accent, smallSize, alignment)
        below = line.translation.takeIf { !singleLine && options.showTranslation && !options.translationOnly && it.isNotEmpty() }
            ?.let { layout(it, paint(smallSize, SMALL_COLOR, bold = false), alignment) }
        wordsTop = above?.let { it.height + unit }?.toFloat() ?: 0f
        belowTop = wordsTop + words.height + 1.5f * unit
        height = below?.let { belowTop + it.height } ?: (wordsTop + words.height)

        // Segments keep the spaces of the file while the shown text is trimmed.
        val leadingBlanks = line.segments.joinToString("") { it.text }.let { it.length - it.trimStart().length }
        var end = -leadingBlanks
        segmentEnds = IntArray(line.segments.size) { index ->
            end += line.segments[index].text.length
            end.coerceIn(0, shown.length)
        }
        glyphs = if (karaoke) glyphsOf(shown) else emptyList()
    }

    private fun glyphsOf(shown: String): List<Glyph> = buildList {
        val breaks = BreakIterator.getCharacterInstance().apply { setText(shown) }
        var start = 0
        line.segments.forEachIndexed { index, segment ->
            val end = segmentEnds[index]
            val length = (segment.endMs - segment.startMs).coerceAtLeast(1L)
            val middle = if (end > start) (leftOf(start) + rightOf(end)) / 2 else 0f
            var from = start
            while (from < end) {
                val to = breaks.following(from).let { if (it == BreakIterator.DONE) end else minOf(it, end) }
                if (shown.substring(from, to).isNotBlank()) {
                    val startMs = segment.startMs + length * (from - start) / (end - start)
                    add(Glyph(from, to, words.getLineForOffset(from), leftOf(from), rightOf(to), startMs, index, middle))
                }
                from = to
            }
            start = maxOf(start, end)
        }
    }

    private fun leftOf(offset: Int) = words.getPrimaryHorizontal(offset)

    private fun rightOf(end: Int): Float {
        val row = words.getLineForOffset((end - 1).coerceAtLeast(0))
        return if (end >= words.getLineEnd(row)) words.getLineRight(row) else words.getPrimaryHorizontal(end)
    }

    private fun fitWords(text: String, size: Float, alignment: Layout.Alignment, singleLine: Boolean): StaticLayout {
        if (singleLine) {
            val full = paint(size, sungColor, bold = true)
            val wanted = Layout.getDesiredWidth(text, full)
            if (wanted > width) full.textSize = size * (width / wanted).coerceAtLeast(MIN_SINGLE_LINE_SCALE)
            val needed = Layout.getDesiredWidth(text, full).toInt() + 1
            return layout(text, full, alignment, maxOf(width, needed))
        }
        val normal = layout(text, paint(size, sungColor, bold = true), alignment)
        if (normal.lineCount <= 2) return normal
        val smaller = layout(text, paint(size * .86f, sungColor, bold = true), alignment)
        return if (smaller.lineCount <= 2) smaller
        else layout(text, paint(size * .76f, sungColor, bold = true), alignment)
    }

    private fun smallRow(name: String, romaji: String, nameColor: Int, size: Float, alignment: Layout.Alignment): StaticLayout? {
        val text = listOf(name, romaji).filter { it.isNotEmpty() }.joinToString("  ")
        if (text.isEmpty()) return null
        val styled = SpannableString(text).apply {
            if (name.isNotEmpty()) {
                setSpan(ForegroundColorSpan(nameColor), 0, name.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                setSpan(StyleSpan(Typeface.BOLD), 0, name.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        return layout(styled, paint(size, SMALL_COLOR, bold = false), alignment)
    }

    private fun paint(size: Float, color: Int, bold: Boolean) = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }

    private fun layout(text: CharSequence, paint: TextPaint, alignment: Layout.Alignment, width: Int = this.width) =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(alignment)
            .setIncludePad(false)
            .setLineSpacing(0f, 1.04f)
            .build()

    /** Characters already sung at [positionMs], with the fraction of the one being sung. */
    internal fun sungCharacters(positionMs: Long): Float {
        val total = words.text.length.toFloat()
        if (!karaoke) return total
        var done = 0f
        for (index in line.segments.indices) {
            val segment = line.segments[index]
            val end = segmentEnds[index].toFloat()
            if (positionMs >= segment.endMs) {
                done = end
                continue
            }
            if (positionMs <= segment.startMs) return done
            val progress = (positionMs - segment.startMs).toFloat() / (segment.endMs - segment.startMs)
            return done + (end - done) * progress
        }
        return total
    }

    private fun edgeAt(row: Int, sung: Float): Float {
        val index = sung.toInt()
        val from = words.getPrimaryHorizontal(index)
        val next = index + 1
        val to = if (next >= words.getLineEnd(row)) words.getLineRight(row) else words.getPrimaryHorizontal(next)
        return from + (to - from) * (sung - index)
    }

    fun draw(canvas: Canvas, positionMs: Long, alpha: Float) {
        if (alpha <= 0f) return
        val layer = if (alpha < 1f) canvas.saveLayerAlpha(-bleed, -bleed, width + bleed, height + bleed, (alpha * 255).toInt()) else -1
        above?.draw(canvas)
        canvas.withTranslation(0f, wordsTop) { drawWords(this, positionMs) }
        below?.let { canvas.withTranslation(0f, belowTop) { it.draw(this) } }
        if (layer >= 0) canvas.restoreToCount(layer)
    }

    private fun drawWords(canvas: Canvas, positionMs: Long) {
        val sung = sungCharacters(positionMs)
        val shift = if (scrolls) {
            val edge = if (sung >= words.text.length) words.width.toFloat() else edgeAt(0, sung)
            -(edge - width * .55f).coerceIn(0f, (words.width - width).toFloat())
        } else 0f
        canvas.withClip(-bleed, -bleed, width + bleed, words.height + bleed) {
            translate(shift, 0f)
            if (karaoke) drawGlyphs(this, positionMs, sung) else words.draw(this)
        }
    }

    /**
     * Every character climbs to its place as it is sung and stays there, the light sweeps the row with a soft edge,
     * and the syllables that are held swell and glow.
     */
    private fun drawGlyphs(canvas: Canvas, positionMs: Long, sung: Float) {
        val paint = words.paint
        val text = words.text
        val centers = FloatArray(words.lineCount) { row -> lightCenter(row, sung) }
        for (glyph in glyphs) {
            val segment = line.segments[glyph.segment]
            val center = centers[glyph.row]
            val lit = center - softEdge >= glyph.right + unit
            val dark = center + softEdge <= glyph.left - unit
            if (dark && Color.alpha(unsungColor) == 0) continue

            val climbMs = (segment.endMs - glyph.startMs).coerceIn(MIN_CLIMB_MS, MAX_CLIMB_MS)
            val climb = smooth((positionMs - glyph.startMs).toFloat() / climbMs)
            val drop = if (lifts) rise - (rise + REST_HEIGHT * unit) * climb else 0f
            val held = if (glows && segment.endMs - segment.startMs >= HELD_MS) hold(positionMs, segment.startMs, segment.endMs) else 0f

            paint.color = if (dark) unsungColor else sungColor
            if (!lit && !dark) {
                paint.color = Color.WHITE
                paint.shader = LinearGradient(
                    center - softEdge, 0f, center + softEdge, 0f, sungColor, unsungColor, Shader.TileMode.CLAMP,
                )
            }
            val glow = held * smooth((center + softEdge * 2 - glyph.left) / (softEdge * 3))
            if (glow > .02f) {
                paint.setShadowLayer(9f * unit * glow, 0f, 0f, ColorUtils.setAlphaComponent(sungColor, (glow * 225).toInt()))
            }
            val baseline = words.getLineBaseline(glyph.row).toFloat()
            val scale = 1f + HELD_SCALE * held
            canvas.withTranslation(0f, drop) {
                withScale(scale, scale, glyph.segmentMiddle, baseline) {
                    drawTextRun(
                        text, glyph.from, glyph.to, words.getLineStart(glyph.row), words.getLineEnd(glyph.row),
                        glyph.left, baseline, false, paint,
                    )
                }
            }
            paint.shader = null
            paint.clearShadowLayer()
        }
        paint.color = sungColor
    }

    /** Where the light is in one row; it comes in from before the first character and leaves past the last one. */
    private fun lightCenter(row: Int, sung: Float): Float {
        val left = words.getLineLeft(row)
        val right = words.getLineRight(row)
        val start = words.getLineStart(row)
        val end = words.getLineEnd(row)
        val edge = when {
            sung <= start -> left
            sung >= end || sung >= words.text.length -> right
            else -> edgeAt(row, sung)
        }
        // Past the row, one more step takes the soft edge out of sight.
        if (sung <= start) return left - softEdge - 2 * unit
        if (edge >= right) return right + softEdge + 2 * unit
        return left - softEdge + (edge - left) / (right - left).coerceAtLeast(1f) * (right - left + 2 * softEdge)
    }

    private companion object {
        const val UNSUNG_ALPHA = 92
        const val MIN_CLIMB_MS = 380L
        const val MAX_CLIMB_MS = 900L
        const val REST_HEIGHT = 1.2f
        const val HELD_MS = 1_000L
        const val HELD_SCALE = .06f
        const val HELD_FADE_MS = 600f

        fun smooth(value: Float): Float = value.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }

        /** Grows while the note is held and fades out after it. */
        fun hold(positionMs: Long, startMs: Long, endMs: Long): Float =
            if (positionMs < endMs) smooth((positionMs - startMs) / ((endMs - startMs) * .6f))
            else 1f - smooth((positionMs - endMs) / HELD_FADE_MS)

        const val MIN_SINGLE_LINE_SCALE = .78f
        val SMALL_COLOR = Color.argb(222, 232, 230, 238)
    }
}
