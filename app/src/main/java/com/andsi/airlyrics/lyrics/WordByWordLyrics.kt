package com.andsi.airlyrics.lyrics

data class WordByWordLine(
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val segments: List<WordByWordSegment> = emptyList(),
    val isBackground: Boolean = false,
    val translatedText: String = "",
    val translatedSegments: List<WordByWordSegment> = emptyList(),
    val isLineOnly: Boolean = false,
    val romanizedText: String = "",
    val voice: LyricVoice? = null,
    /** [romanizedText] cut in one part for each segment, when the file says how. */
    val romanizedParts: List<String> = emptyList(),
)

/** True if the lyrics say who sings each line, or which are the backing voices. */
internal val List<WordByWordLine>.haveVoices: Boolean
    get() = any { it.isBackground || it.voice?.isGroup == true } || mapNotNullTo(mutableSetOf()) { it.voice?.id }.size > 1

/** Who sings a line. The name can be empty when the file does not give one. */
data class LyricVoice(
    val id: String,
    val name: String = "",
    val isGroup: Boolean = false,
)

data class WordByWordSegment(
    val text: String,
    val startMs: Long,
    val endMs: Long,
)
