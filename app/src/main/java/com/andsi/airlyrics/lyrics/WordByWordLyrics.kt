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
)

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
