package com.andsi.airlyrics.lyrics.display

import com.andsi.airlyrics.lyrics.WordByWordLine
import com.andsi.airlyrics.lyrics.WordByWordSegment
import com.andsi.airlyrics.lyrics.parser.LrcLine
import kotlin.math.abs

/** One line as the lyrics card shows it. */
internal class CardLine(
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val segments: List<WordByWordSegment> = emptyList(),
    val romaji: String = "",
    val translation: String = "",
    val voice: VoiceStyle? = null,
    internal val voiceId: String? = null,
    internal val isGroup: Boolean = false,
    internal val isBackground: Boolean = false,
    readRomaji: () -> List<WordByWordSegment> = { emptyList() },
) {
    /** The [romaji] with the time of the syllables it stands for. Empty if the line has no words with their time. */
    val timedRomaji: List<WordByWordSegment> by lazy(LazyThreadSafetyMode.NONE, readRomaji)

    /** Sung over another line, so it is shown below it and smaller. */
    var isSecondary = false
        internal set

    /** The first line after the singer changes. */
    var opensVoice = false
        internal set
    internal var parent: CardLine? = null

    internal fun overlaps(other: CardLine): Boolean = sharedMs(other) >= MIN_OVERLAP_MS

    internal fun sharedMs(other: CardLine): Long = minOf(endMs, other.endMs) - maxOf(startMs, other.startMs)
}

/** What the card shows at one moment. */
internal data class CardMoment(val main: CardLine?, val behind: CardLine?) {
    companion object {
        val SILENCE = CardMoment(null, null)
    }
}

internal class LyricsCardTimeline private constructor(val lines: List<CardLine>) {
    private val leading = lines.filterNot { it.isSecondary }
    private val following = lines.filter { it.isSecondary }

    /** The main line and, while another voice sings over it, the second one. Silence when nobody sings for a while. */
    fun at(positionMs: Long): CardMoment {
        val main = leadingAt(positionMs)
        // It stays for a moment after it ends, so there is time to read it.
        val behind = following.lastOrNull { positionMs >= it.startMs && positionMs < it.endMs + BEHIND_HOLD_MS }
            ?: return CardMoment(main, null)
        if (main != null && (main.overlaps(behind) || behind.parent === main)) return CardMoment(main, behind)
        // The second voice may come in first: keep the place for the line that is about to start.
        val coming = leading.firstOrNull { it.startMs > positionMs && it.overlaps(behind) }
        return when {
            coming != null && coming.startMs - positionMs < COMING_MS -> CardMoment(coming, behind)
            main != null && positionMs < main.endMs -> CardMoment(main, behind)
            positionMs < behind.endMs -> CardMoment(behind, null)
            else -> CardMoment(main, null)
        }
    }

    private fun leadingAt(positionMs: Long): CardLine? {
        val nextIndex = leading.indexOfFirst { it.startMs > positionMs }.let { if (it < 0) leading.size else it }
        val next = leading.getOrNull(nextIndex)
        val started = leading.subList(0, nextIndex)
        started.lastOrNull { positionMs < it.endMs }?.let { return it }
        val lastEndMs = started.maxOfOrNull { it.endMs }
        val held = lastEndMs != null &&
            (positionMs - lastEndMs < HOLD_MS || (next != null && next.startMs - lastEndMs < SILENCE_MS))
        if (held) return started.last()
        // Slide in just before the voice does.
        return next?.takeIf { it.startMs - positionMs < LEAD_MS }
    }

    companion object {
        val EMPTY = LyricsCardTimeline(emptyList())

        fun of(plainLines: List<LrcLine>, wordLines: List<WordByWordLine>): LyricsCardTimeline {
            val lines = if (wordLines.isEmpty()) fromPlainLines(plainLines) else fromWordLines(plainLines, wordLines)
            if (lines.isEmpty()) return EMPTY
            markSecondary(lines)
            markVoiceChanges(lines)
            return LyricsCardTimeline(lines)
        }

        private fun fromPlainLines(plainLines: List<LrcLine>): List<CardLine> {
            val timed = plainLines.filterNot { it.isMetadata }
            return timed.mapIndexedNotNull { index, line ->
                val text = line.text.trim()
                val translation = line.translation.orEmpty().trim()
                if (text.isEmpty() && translation.isEmpty()) return@mapIndexedNotNull null
                val next = timed.asSequence().drop(index + 1).firstOrNull { it.timeMs > line.timeMs }
                CardLine(
                    startMs = line.timeMs,
                    endMs = minOf(next?.timeMs ?: Long.MAX_VALUE, line.timeMs + MAX_PLAIN_LINE_MS),
                    text = text.ifEmpty { translation },
                    translation = translation.takeUnless { text.isEmpty() || sameWords(it, text) }.orEmpty(),
                )
            }
        }

        private fun fromWordLines(plainLines: List<LrcLine>, wordLines: List<WordByWordLine>): List<CardLine> {
            val voices = VoiceLayout.of(wordLines)
            return wordLines.filter { it.text.isNotBlank() || it.segments.any { word -> word.text.isNotBlank() } }
                .sortedBy { it.startMs }
                .map { line ->
                    val text = line.segments.joinToString("") { it.text }.trim().ifEmpty { line.text.trim() }
                    val translation = line.translatedText.ifBlank {
                        if (line.isBackground) "" else translationFor(line, text, plainLines)
                    }.trim()
                    CardLine(
                        startMs = line.startMs,
                        endMs = line.endMs,
                        text = text,
                        segments = line.segments,
                        romaji = line.romajiFor(text).orEmpty(),
                        translation = translation.takeUnless { sameWords(it, text) }.orEmpty(),
                        voice = voices.styleOf(line),
                        voiceId = line.voice?.id,
                        isGroup = line.voice?.isGroup == true,
                        isBackground = line.isBackground,
                        readRomaji = line::timedRomaji,
                    )
                }
        }

        private fun translationFor(line: WordByWordLine, text: String, plainLines: List<LrcLine>): String {
            val near = plainLines.filter { !it.isMetadata && abs(it.timeMs - line.startMs) <= SAME_LINE_MS }
            // Two singers can start together, so the words decide before the clock does.
            val match = near.firstOrNull { sameWords(it.text, text) }
                ?: near.minByOrNull { abs(it.timeMs - line.startMs) }
            return match?.translation.orEmpty()
        }

        private fun markSecondary(lines: List<CardLine>) {
            val main = lines.filter { !it.isBackground && !it.text.isInParentheses() }
            lines.forEach { line ->
                line.isSecondary = line.isBackground ||
                    (line.text.isInParentheses() && main.any(line::overlaps))
                if (line.isBackground) line.parent = parentOf(line, main)
            }

            // Duets: whoever comes in first leads; when both start together, the order of the file decides.
            val singers = main.mapNotNull { it.voiceId }.distinct()
                .sortedBy { id -> id.filter(Char::isDigit).toIntOrNull() ?: Int.MAX_VALUE }
            val chosen = mutableListOf<CardLine>()
            main.sortedWith(
                compareBy(
                    { (it.startMs + SAME_START_MS / 2) / SAME_START_MS },
                    { if (it.isGroup) -1 else singers.indexOf(it.voiceId) },
                ),
            ).forEach { line ->
                line.isSecondary = line.voiceId != null &&
                    chosen.any { it.voiceId != line.voiceId && line.isDuetWith(it) }
                if (!line.isSecondary) chosen += line
            }
        }

        private fun parentOf(line: CardLine, main: List<CardLine>): CardLine? =
            main.filter { it.voiceId == line.voiceId && line.sharedMs(it) > -PARENT_GAP_MS }
                .maxByOrNull { line.sharedMs(it) }

        /** Stepping on the end of the previous line is just taking turns, not a duet. */
        private fun CardLine.isDuetWith(other: CardLine): Boolean {
            val shared = sharedMs(other)
            return shared >= DUET_MIN_MS && shared * 2 >= minOf(endMs - startMs, other.endMs - other.startMs)
        }

        private fun markVoiceChanges(lines: List<CardLine>) {
            // The second voice keeps its own count, or every line of a duet would repeat both names.
            var lastMain: String? = null
            var lastBehind: String? = null
            lines.forEach { line ->
                val previous = if (line.isSecondary) lastBehind else lastMain
                line.opensVoice = line.voice != null && line.voiceId != previous &&
                    (line.parent == null || line.parent?.voiceId != line.voiceId)
                if (line.isSecondary) lastBehind = line.voiceId else lastMain = line.voiceId
            }
        }

        private fun String.isInParentheses(): Boolean {
            val text = trim()
            return text.length > 2 && text.first() in "(\uFF08" && text.last() in ")\uFF09" &&
                text.indexOfFirst { it in ")\uFF09" } == text.lastIndex
        }

        private fun sameWords(first: String, second: String): Boolean =
            first.words().let { it.isNotEmpty() && it == second.words() }

        private fun String.words(): String = filter(Char::isLetterOrDigit).lowercase()
    }
}

private const val MIN_OVERLAP_MS = 150L
private const val BEHIND_HOLD_MS = 350L
private const val COMING_MS = 1_500L
private const val HOLD_MS = 1_500L
private const val SILENCE_MS = 6_000L
private const val LEAD_MS = 500L
private const val MAX_PLAIN_LINE_MS = 8_000L
private const val SAME_LINE_MS = 120L
private const val SAME_START_MS = 150L
private const val DUET_MIN_MS = 500L
private const val PARENT_GAP_MS = 300L
