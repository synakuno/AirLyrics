package com.andsi.airlyrics.floating

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.SpannableString
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.ForegroundColorSpan
import android.text.style.ReplacementSpan
import android.text.style.StyleSpan
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.withClip
import androidx.core.graphics.withScale
import androidx.core.graphics.withTranslation
import com.andsi.airlyrics.core.model.LyricsCardBackground
import com.andsi.airlyrics.lyrics.WordByWordSegment
import com.andsi.airlyrics.lyrics.display.CardLine
import com.andsi.airlyrics.lyrics.display.RomajiPiece
import com.andsi.airlyrics.lyrics.display.VoiceSide
import java.text.BreakIterator
import kotlin.math.abs
import kotlin.math.ceil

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

    /** The romaji over the syllables it stands for. Null if it goes in a row of its own, all at once. */
    private val reading: Reading?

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

    /** One syllable or more of the romaji, over the characters from [from] to [to]. */
    private class Syllable(val text: String, val endsWord: Boolean, val from: Int, val to: Int, val startMs: Long, val endMs: Long)

    private class Reading(val syllables: List<Syllable>, val paint: TextPaint, val lefts: FloatArray, val widths: FloatArray) {
        val height = paint.fontMetrics.let { it.descent - it.ascent }
    }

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
        val smallSize = scale * if (secondary) 12f else 13.5f

        // Segments keep the spaces of the file while the shown text is trimmed.
        val leadingBlanks = line.segments.joinToString("") { it.text }.let { it.length - it.trimStart().length }
        var end = -leadingBlanks
        segmentEnds = IntArray(line.segments.size) { index ->
            end += line.segments[index].text.length
            end.coerceIn(0, shown.length)
        }
        val pieces = if (karaoke && !singleLine && options.showRomaji && line.romaji.isNotEmpty()) line.timedRomaji else emptyList()
        val aligned = if (pieces.isEmpty()) null else fitReading(shown, pieces, leadingBlanks, wordSize, smallSize, alignment)
        reading = aligned?.second
        words = aligned?.first ?: fitWords(shown, wordSize, alignment, singleLine)
        scrolls = singleLine && words.width > width

        val name = voice?.takeIf { options.showVoiceNames && line.opensVoice }
            ?.let { if (it.isEveryone) options.everyoneLabel else it.name }.orEmpty().trim()
        val romaji = line.romaji.takeIf { reading == null && options.showRomaji && !options.translationOnly }.orEmpty()
        above = if (singleLine) null else smallRow(name, romaji, voiceColor ?: accent, smallSize, alignment)
        below = line.translation.takeIf { !singleLine && options.showTranslation && !options.translationOnly && it.isNotEmpty() }
            ?.let { layout(it, paint(smallSize, SMALL_COLOR, bold = false), alignment) }
        wordsTop = (above?.let { it.height + unit } ?: 0f) + (reading?.height ?: 0f)
        belowTop = wordsTop + words.height + 1.5f * unit
        height = below?.let { belowTop + it.height } ?: (wordsTop + words.height)

        glyphs = if (karaoke) glyphsOf(shown) else emptyList()
    }

    private fun syllablesOf(pieces: List<RomajiPiece>, shown: String, leadingBlanks: Int): List<Syllable> {
        val places = pieces.map { piece ->
            val start = (piece.from - leadingBlanks).coerceAtLeast(0)
            (start until shown.length).firstOrNull { !shown[it].isWhitespace() } ?: return emptyList()
        }
        return pieces.mapIndexed { index, piece ->
            val to = places.getOrElse(index + 1) { shown.length }
            if (to <= places[index]) return emptyList()
            Syllable(piece.text.trim(), piece.text.last().isWhitespace(), places[index], to, piece.startMs, piece.endMs)
        }
    }

    /** Cuts a piece whose characters go on in the next row, so that each row has its own romaji. */
    private fun cutAtRows(pieces: List<RomajiPiece>, syllables: List<Syllable>, layout: StaticLayout, leadingBlanks: Int): List<RomajiPiece>? {
        var hasCut = false
        val result = pieces.flatMapIndexed { index, piece ->
            val row = layout.getLineForOffset(syllables[index].from)
            val end = layout.getLineEnd(row)
            val cut = if (syllables[index].to <= end) null
            else piece.cuts.filter { it.from - leadingBlanks > syllables[index].from }.minByOrNull { abs(it.from - leadingBlanks - end) }
            if (cut == null) listOf(piece) else piece.splitAt(cut).toList().also { hasCut = true }
        }
        return result.takeIf { hasCut }
    }

    /** The words with room for the romaji of each syllable. Null if some part of it does not fit in the card. */
    private fun fitReading(
        text: String, pieces: List<RomajiPiece>, leadingBlanks: Int, size: Float, smallSize: Float, alignment: Layout.Alignment,
    ): Pair<StaticLayout, Reading>? {
        var fitted: Pair<StaticLayout, Reading>? = null
        for (scale in floatArrayOf(1f, .86f, .76f)) {
            var cut = pieces
            var attempt: Pair<StaticLayout, Reading>? = null
            // Each cut frees some room, which can move the end of the row.
            for (round in 0..MAX_ROW_CUTS) {
                val syllables = syllablesOf(cut, text, leadingBlanks).ifEmpty { return null }
                attempt = placeReading(text, syllables, size * scale, smallSize * scale, alignment) ?: break
                cut = cutAtRows(cut, syllables, attempt.first, leadingBlanks) ?: break
            }
            fitted = attempt ?: continue
            if (fitted.first.lineCount <= 2) break
        }
        return fitted
    }

    private fun placeReading(
        text: String, syllables: List<Syllable>, size: Float, smallSize: Float, alignment: Layout.Alignment,
    ): Pair<StaticLayout, Reading>? {
        val large = paint(size, sungColor, bold = true)
        val small = paint(smallSize, sungColor, bold = false).apply { typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) }
        val widths = FloatArray(syllables.size) { small.measureText(syllables[it].text) }
        if (widths.any { it > width }) return null
        val blank = small.measureText(" ")
        val spaced = SpannableString(text)
        syllables.forEachIndexed { index, syllable ->
            val gap = if (index == syllables.lastIndex) 0f else if (syllable.endsWord) blank else .5f * unit
            val lacking = widths[index] + gap - Layout.getDesiredWidth(text, syllable.from, syllable.to, large)
            if (lacking > 0f) {
                val last = text.offsetByCodePoints(syllable.to, -1)
                spaced.setSpan(RoomSpan(lacking), last, syllable.to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        val rowHeight = small.fontMetrics.let { it.descent - it.ascent }
        val layout = layout(spaced, large, alignment, spacing = rowHeight)
        val lefts = FloatArray(syllables.size) { layout.getPrimaryHorizontal(syllables[it].from) }
        if (!settle(layout, syllables, lefts, widths, .25f * unit)) return null
        return layout to Reading(syllables, small, lefts, widths)
    }

    /**
     * Moves the pieces that would touch another one, or leave the card, as little as possible. False if there is no room.
     */
    private fun settle(layout: StaticLayout, syllables: List<Syllable>, lefts: FloatArray, widths: FloatArray, gap: Float): Boolean {
        val rows = IntArray(syllables.size) { layout.getLineForOffset(syllables[it].from) }
        for (index in lefts.indices.reversed()) {
            val limit = if (index < lefts.lastIndex && rows[index] == rows[index + 1]) lefts[index + 1] - gap else width.toFloat()
            lefts[index] = minOf(lefts[index], limit - widths[index])
        }
        for (index in lefts.indices) {
            val limit = if (index > 0 && rows[index] == rows[index - 1]) lefts[index - 1] + widths[index - 1] + gap else 0f
            lefts[index] = maxOf(lefts[index], limit)
        }
        return lefts.indices.all { lefts[it] + widths[it] <= width + 1f }
    }

    /** Leaves room after a character, since its romaji is often wider. */
    private class RoomSpan(private val room: Float) : ReplacementSpan() {
        override fun getSize(paint: Paint, text: CharSequence, start: Int, end: Int, metrics: Paint.FontMetricsInt?): Int {
            metrics?.let(paint::getFontMetricsInt)
            return ceil(paint.measureText(text, start, end) + room).toInt()
        }

        override fun draw(
            canvas: Canvas, text: CharSequence, start: Int, end: Int, x: Float, top: Int, y: Int, bottom: Int, paint: Paint,
        ) = canvas.drawText(text, start, end, x, y.toFloat(), paint)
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

    private fun layout(text: CharSequence, paint: TextPaint, alignment: Layout.Alignment, width: Int = this.width, spacing: Float = 0f) =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(alignment)
            .setIncludePad(false)
            .setLineSpacing(spacing, 1.04f)
            .build()

    internal data class RomajiPlace(val row: Int, val left: Float, val right: Float, val wordLeft: Float)

    /** Where each piece of romaji goes, if they are over their syllables. */
    internal fun romajiPlaces(): List<RomajiPlace> = reading?.let { reading ->
        reading.syllables.mapIndexed { index, syllable ->
            val left = reading.lefts[index]
            RomajiPlace(words.getLineForOffset(syllable.from), left, left + reading.widths[index], leftOf(syllable.from))
        }
    }.orEmpty()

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
        canvas.withTranslation(0f, wordsTop) {
            drawWords(this, positionMs)
            reading?.let { drawReading(this, it, positionMs) }
        }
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
            val held = if (glows && segment.isHeld()) hold(positionMs, segment.startMs, segment.endMs) else 0f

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

    /** A long syllable or word. Several words timed at once take as long without any of them being held. */
    private fun WordByWordSegment.isHeld(): Boolean {
        val word = text.trim()
        return endMs - startMs >= HELD_MS && word.none(Char::isWhitespace) && word.count { it.isLetter() && it.code >= FIRST_ASIAN_LETTER } <= 3
    }

    /** The romaji moves and lights up like the words, at the same time as the syllables it stands for. */
    private fun drawReading(canvas: Canvas, reading: Reading, positionMs: Long) {
        val paint = reading.paint
        val soft = softEdge * SMALL_EDGE
        reading.syllables.forEachIndexed { index, syllable ->
            if (positionMs <= syllable.startMs && Color.alpha(unsungColor) == 0) return@forEachIndexed
            val left = reading.lefts[index]
            val width = reading.widths[index]
            val length = (syllable.endMs - syllable.startMs).coerceAtLeast(1L)
            val sung = ((positionMs - syllable.startMs).toFloat() / length).coerceIn(0f, 1f)
            val climb = smooth((positionMs - syllable.startMs).toFloat() / length.coerceIn(MIN_CLIMB_MS, MAX_CLIMB_MS))
            val drop = if (lifts) rise * SMALL_EDGE * (1 - climb) else 0f
            paint.color = if (sung <= 0f) unsungColor else sungColor
            if (sung > 0f && sung < 1f) {
                val center = left - soft + sung * (width + 2 * soft)
                paint.color = Color.WHITE
                paint.shader = LinearGradient(center - soft, 0f, center + soft, 0f, sungColor, unsungColor, Shader.TileMode.CLAMP)
            }
            val bottom = words.getLineTop(words.getLineForOffset(syllable.from)) - paint.fontMetrics.descent
            canvas.drawText(syllable.text, left, bottom + drop, paint)
            paint.shader = null
        }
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
        const val SMALL_EDGE = .65f
        const val MAX_ROW_CUTS = 4
        const val MIN_CLIMB_MS = 380L
        const val MAX_CLIMB_MS = 900L
        const val REST_HEIGHT = 1.2f
        const val HELD_MS = 1_000L
        const val FIRST_ASIAN_LETTER = 0x1100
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
