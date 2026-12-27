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
import androidx.core.graphics.withTranslation
import com.andsi.airlyrics.lyrics.display.CardLine
import com.andsi.airlyrics.lyrics.display.VoiceSide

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
    /** Each syllable shows up when it is sung instead of waiting in gray. */
    val appearWhenSung: Boolean = true,
    val movable: Boolean = false,
)

/** One lyric line laid out for the card: romaji, words and translation. */
internal class LyricsCardBlock(
    val line: CardLine,
    private val width: Int,
    unit: Float,
    accent: Int,
    options: LyricsCardOptions,
    singleLine: Boolean,
) {
    private val softEdge = 7f * unit
    private val sungColor: Int
    private val unsungColor: Int
    private val words: StaticLayout
    private val above: StaticLayout?
    private val below: StaticLayout?
    private val wordsTop: Float
    private val belowTop: Float
    private val karaoke = options.karaoke && !options.translationOnly && line.segments.isNotEmpty()
    private val scrolls: Boolean
    private val appears = karaoke && options.appearWhenSung
    private val rise = 4f * unit

    /** The end of each timed segment, counted in characters of the shown text. */
    private val segmentEnds: IntArray
    val height: Float

    init {
        val voice = line.voice.takeIf { options.separateVoices }
        val voiceColor = voice?.let { ColorUtils.setAlphaComponent(it.rgb(accent), 255) }
        val isLead = voice == null || voice.colorIndex == 0
        sungColor = if (isLead) Color.WHITE else ColorUtils.blendARGB(Color.WHITE, voiceColor ?: Color.WHITE, .28f)
        unsungColor = ColorUtils.setAlphaComponent(sungColor, UNSUNG_ALPHA)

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
        val layer = if (alpha < 1f) canvas.saveLayerAlpha(-softEdge, -softEdge, width + softEdge, height + softEdge, (alpha * 255).toInt()) else -1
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
        canvas.withClip(-softEdge, -softEdge, width + softEdge, words.height + softEdge) {
            translate(shift, 0f)
            if (appears) {
                drawAppearing(this, positionMs)
                return@withClip
            }
            for (row in 0 until words.lineCount) {
                val start = words.getLineStart(row)
                val end = words.getLineEnd(row)
                when {
                    sung >= end || (row == words.lineCount - 1 && sung >= words.text.length) -> words.paint.color = sungColor
                    sung <= start -> words.paint.color = unsungColor
                    else -> {
                        val edge = edgeAt(row, sung)
                        words.paint.color = Color.WHITE
                        words.paint.shader = LinearGradient(
                            edge - softEdge, 0f, edge + softEdge, 0f, sungColor, unsungColor, Shader.TileMode.CLAMP,
                        )
                    }
                }
                withClip(-softEdge, words.getLineTop(row).toFloat(), words.width + softEdge, words.getLineBottom(row).toFloat()) {
                    words.draw(this)
                }
                words.paint.shader = null
            }
        }
    }

    /** Every syllable fades in from left to right while it rises to its place. */
    private fun drawAppearing(canvas: Canvas, positionMs: Long) {
        var from = 0
        line.segments.forEachIndexed { index, segment ->
            val start = from
            val end = segmentEnds[index]
            from = end
            if (positionMs < segment.startMs || end <= start) return@forEachIndexed
            val length = (segment.endMs - segment.startMs).coerceAtLeast(1L)
            val progress = ((positionMs - segment.startMs).toFloat() / length).coerceAtMost(1f)
            val climb = ((positionMs - segment.startMs).toFloat() / length.coerceIn(280L, 700L)).coerceAtMost(1f)
            val drop = rise * (1f - climb) * (1f - climb)
            for (row in words.getLineForOffset(start)..words.getLineForOffset((end - 1).coerceAtLeast(start))) {
                val rowStart = maxOf(start, words.getLineStart(row))
                val rowEnd = minOf(end, words.getLineEnd(row))
                if (rowEnd <= rowStart) continue
                val left = words.getPrimaryHorizontal(rowStart)
                val right = if (rowEnd >= words.getLineEnd(row)) words.getLineRight(row) else words.getPrimaryHorizontal(rowEnd)
                // A syllable split between two rows fills the first one before the second.
                val rowProgress = ((progress * (end - start) - (rowStart - start)) / (rowEnd - rowStart)).coerceIn(0f, 1f)
                if (rowProgress <= 0f || right <= left) continue
                words.paint.color = sungColor
                if (rowProgress < 1f) {
                    val edge = left - softEdge + (right - left + 2 * softEdge) * rowProgress
                    words.paint.color = Color.WHITE
                    words.paint.shader = LinearGradient(
                        edge - softEdge, 0f, edge + softEdge, 0f,
                        sungColor, ColorUtils.setAlphaComponent(sungColor, 0), Shader.TileMode.CLAMP,
                    )
                }
                val top = words.getLineTop(row).toFloat()
                val bottom = words.getLineBottom(row) + rise
                canvas.withClip(left, top, right, bottom) {
                    translate(0f, drop)
                    // The neighboring rows must not leak into the space of the climb.
                    withClip(left, top, right, words.getLineBottom(row).toFloat()) { words.draw(this) }
                }
                words.paint.shader = null
            }
        }
    }

    private companion object {
        const val UNSUNG_ALPHA = 92
        const val MIN_SINGLE_LINE_SCALE = .78f
        val SMALL_COLOR = Color.argb(222, 232, 230, 238)
    }
}
