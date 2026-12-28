package com.andsi.airlyrics.lyrics.parser

import com.andsi.airlyrics.lyrics.LyricVoice
import com.andsi.airlyrics.lyrics.WordByWordLine
import com.andsi.airlyrics.lyrics.WordByWordSegment
import com.andsi.airlyrics.lyrics.display.cutRomaji
import java.util.Locale
import kotlin.math.abs

internal fun ParsedTtmlDocument.toLineLrc(): String {
    return lines
        .filter { line ->
            line.text.isNotBlank() || line.translations.any { it.isNotBlank() }
        }
        .sortedBy { it.startMs }
        .joinToString("\n") { line ->
            val original = line.text.trim()
            val translations = line.translations
                .asSequence()
                .map { it.trim() }
                .filter { it.isNotBlank() && it != original }
                .distinct()
                .toList()
            val storedText = when {
                original.isNotBlank() && translations.isNotEmpty() -> {
                    "$original / ${translations.joinToString(" / ")}"
                }
                original.isNotBlank() -> original
                translations.isNotEmpty() -> translations.joinToString(" / ")
                else -> ""
            }
            "[${formatTtmlLrcTime(line.startMs)}]$storedText"
        }
}

/** With [allowLineOnly] a few lines without word timing do not cost the rest of the song its own. */
internal fun ParsedTtmlDocument.toParsedWordByWordLyrics(allowLineOnly: Boolean = false): ParsedWordByWordLyrics {
    val visibleLines = lines.filter { line ->
        line.text.isNotBlank() || line.translations.any { it.isNotBlank() }
    }
    val hasCompleteWordTiming = visibleLines.isNotEmpty() && visibleLines.all { line ->
        line.text.isNotBlank() && line.segments.any { it.text.isNotBlank() }
    }
    val hasSomeWordTiming = visibleLines.any { line -> line.segments.any { it.text.isNotBlank() } }
    val wordByWordLines = if (hasCompleteWordTiming || (allowLineOnly && hasSomeWordTiming)) {
        lines.flatMap { line -> listOfNotNull(line.mainVocals(voices), line.backingVocals(voices)) }
            .sortedBy { it.startMs }
    } else {
        emptyList()
    }

    val hasTranslation = lines.any { line ->
        line.translations.any { translation ->
            translation.isNotBlank() && translation.trim() != line.text.trim()
        }
    }

    return ParsedWordByWordLyrics(
        wordByWordLines = wordByWordLines,
        lineLrc = toLineLrc(),
        hasTranslation = hasTranslation,
    )
}

private fun ParsedTtmlLine.mainVocals(voices: Map<String, LyricVoice>): WordByWordLine? {
    if (text.isBlank()) return null
    return WordByWordLine(
        startMs = startMs,
        endMs = endMs,
        text = text,
        segments = segments.toWordSegments(),
        isLineOnly = segments.none { it.text.isNotBlank() },
        romanizedText = romanization,
        voice = voiceFrom(voices),
        romanizedParts = romanizedParts(),
    )
}

/** Each piece of the romanization goes with the segment that starts at the same time. Empty if they do not fit. */
private fun ParsedTtmlLine.romanizedParts(): List<String> {
    val letters = romanizationTimes.sumOf { it.second }
    if (segments.isEmpty() || romanizationTimes.size < 2 || letters != romanization.count(Char::isLetterOrDigit)) return emptyList()
    val counts = IntArray(segments.size)
    for ((startMs, count) in romanizationTimes) {
        val nearest = segments.indices.minBy { abs(segments[it].startMs - startMs) }
        if (abs(segments[nearest].startMs - startMs) > SAME_SYLLABLE_MS) return emptyList()
        counts[nearest] += count
    }
    return cutRomaji(romanization, counts.toList())
}

private const val SAME_SYLLABLE_MS = 80L

private fun ParsedTtmlLine.backingVocals(voices: Map<String, LyricVoice>): WordByWordLine? {
    val vocals = background ?: return null
    return WordByWordLine(
        startMs = vocals.startMs,
        endMs = vocals.endMs,
        text = vocals.text,
        segments = vocals.segments.toWordSegments(),
        isBackground = true,
        translatedText = vocals.translations.joinToString(" / "),
        isLineOnly = vocals.segments.isEmpty(),
        romanizedText = vocals.romanization,
        voice = voiceFrom(voices),
    )
}

private fun List<ParsedTtmlSegment>.toWordSegments() = map { WordByWordSegment(it.text, it.startMs, it.endMs) }

private fun ParsedTtmlLine.voiceFrom(voices: Map<String, LyricVoice>): LyricVoice? =
    agentId?.let { id -> voices[id] ?: LyricVoice(id, isGroup = id == GROUP_AGENT_ID) }

// Apple reserves this agent for everyone singing together.
private const val GROUP_AGENT_ID = "v1000"

private fun formatTtmlLrcTime(timeMs: Long): String {
    val minutes = timeMs / 60_000L
    val seconds = (timeMs % 60_000L) / 1_000L
    val centiseconds = (timeMs % 1_000L) / 10L
    return "%02d:%02d.%02d".format(Locale.ROOT, minutes, seconds, centiseconds)
}
