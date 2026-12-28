package com.andsi.airlyrics.lyrics.parser

import com.andsi.airlyrics.lyrics.LyricVoice

internal enum class TtmlTimingMode {
    UNSPECIFIED,
    LINE,
    WORD
}

internal data class ParsedTtmlDocument(
    val lines: List<ParsedTtmlLine>,
    val timingMode: TtmlTimingMode = TtmlTimingMode.UNSPECIFIED,
    val voices: Map<String, LyricVoice> = emptyMap(),
)

internal data class ParsedTtmlLine(
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val segments: List<ParsedTtmlSegment> = emptyList(),
    val translations: List<String> = emptyList(),
    val key: String? = null,
    val romanization: String = "",
    val agentId: String? = null,
    val background: ParsedTtmlBackground? = null,
    /** When each piece of the [romanization] starts, and how many letters it has. */
    val romanizationTimes: List<Pair<Long, Int>> = emptyList(),
)

/** Backing vocals written inside a lyric line (x-bg). */
internal data class ParsedTtmlBackground(
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val segments: List<ParsedTtmlSegment> = emptyList(),
    val translations: List<String> = emptyList(),
    val romanization: String = "",
)

internal data class ParsedTtmlSegment(
    val text: String,
    val startMs: Long,
    val endMs: Long,
)
