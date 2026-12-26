package com.andsi.airlyrics.lyrics.display

import com.andsi.airlyrics.lyrics.LyricVoice
import com.andsi.airlyrics.lyrics.WordByWordLine
import kotlin.math.abs

internal enum class VoiceSide { START, CENTER, END }

/** Where and how one singer is drawn. [colorIndex] 0 is the lead voice, [GROUP_COLOR_INDEX] everyone at once. */
internal data class VoiceStyle(
    val name: String,
    val isEveryone: Boolean,
    val side: VoiceSide,
    val colorIndex: Int,
    val knownColor: Int? = null,
) {
    /** Opaque RGB color. The lead voice keeps the user's own highlight unless the singer has a known color. */
    fun rgb(accent: Int): Int {
        knownColor?.let { return it }
        return when (colorIndex) {
            GROUP_COLOR_INDEX -> GROUP_COLOR
            0 -> accent and 0xFFFFFF
            else -> rotateHue(accent, colorIndex * GOLDEN_ANGLE)
        }
    }

    companion object {
        const val GROUP_COLOR_INDEX = -1
    }
}

internal class VoiceLayout private constructor(
    private val styles: Map<String, VoiceStyle>,
    private val openings: Set<WordByWordLine>,
) {
    fun styleOf(line: WordByWordLine): VoiceStyle? = line.voice?.let { styles[it.id] }

    /** The singer's name is only shown where the voice changes. */
    fun opensVoice(line: WordByWordLine): Boolean = line in openings

    companion object {
        val NONE = VoiceLayout(emptyMap(), emptySet())

        fun of(lines: List<WordByWordLine>): VoiceLayout {
            val singing = lines.mapNotNull { it.voice }.distinctBy { it.id }
            if (singing.size < 2) return NONE

            val people = singing.count { !it.isGroup }
            var order = 0
            val takenColors = mutableSetOf<Int>()
            val styles = singing.sortedWith(compareBy(::voiceNumber)).associate { voice ->
                val everyone = (voice.isGroup && voice.name.contains(',')) ||
                    voice.name.split(',', '、', '/', '&').size > 2
                voice.id to if (voice.isGroup && people > 1) {
                    VoiceStyle(voice.name, everyone, VoiceSide.CENTER, VoiceStyle.GROUP_COLOR_INDEX)
                } else {
                    val index = order++
                    VoiceStyle(
                        name = voice.name,
                        isEveryone = everyone,
                        side = if (index % 2 == 0) VoiceSide.START else VoiceSide.END,
                        colorIndex = index,
                        // "Name (Echo)" is still that singer, but two voices must not share a color.
                        knownColor = KNOWN_VOICE_COLORS[voice.name.substringBefore('(').trim()]?.takeIf(takenColors::add),
                    )
                }
            }
            val openings = lines.filterIndexedTo(mutableSetOf()) { index, line ->
                line.voice != null && line.voice.id != lines.getOrNull(index - 1)?.voice?.id
            }
            return VoiceLayout(styles, openings)
        }

        // Files number the singers (v1, v2, v1000 for the group); that order decides who is the lead.
        private fun voiceNumber(voice: LyricVoice): Int =
            voice.id.filter(Char::isDigit).toIntOrNull() ?: Int.MAX_VALUE
    }
}

/** Romaji worth a row of its own, or null when the line is already written that way. */
internal fun WordByWordLine.romajiFor(original: String): String? =
    romanizedText.trim().takeIf { it.isNotEmpty() && it.comparable() != original.comparable() }

private fun String.comparable(): String = filter(Char::isLetterOrDigit).lowercase()

private fun rotateHue(color: Int, degrees: Double): Int {
    val r = (color shr 16 and 0xFF) / 255.0
    val g = (color shr 8 and 0xFF) / 255.0
    val b = (color and 0xFF) / 255.0
    val max = maxOf(r, g, b)
    val delta = max - minOf(r, g, b)
    val base = when {
        delta == 0.0 -> DEFAULT_HUE
        max == r -> 60 * (((g - b) / delta) % 6)
        max == g -> 60 * ((b - r) / delta + 2)
        else -> 60 * ((r - g) / delta + 4)
    }
    val hue = ((base + degrees) % 360 + 360) % 360
    // A pale or dark highlight would leave every voice looking alike.
    val saturation = (if (max == 0.0) 0.0 else delta / max).coerceIn(.45, .75)
    val value = max.coerceAtLeast(.95)
    val chroma = value * saturation
    val x = chroma * (1 - abs((hue / 60) % 2 - 1))
    val (r1, g1, b1) = when ((hue / 60).toInt()) {
        0 -> Triple(chroma, x, 0.0)
        1 -> Triple(x, chroma, 0.0)
        2 -> Triple(0.0, chroma, x)
        3 -> Triple(0.0, x, chroma)
        4 -> Triple(x, 0.0, chroma)
        else -> Triple(chroma, 0.0, x)
    }
    fun channel(component: Double) = ((component + value - chroma) * 255).toInt().coerceIn(0, 255)
    return (channel(r1) shl 16) or (channel(g1) shl 8) or channel(b1)
}

private const val GOLDEN_ANGLE = 137.5
private const val DEFAULT_HUE = 193.0
// Not white: the unsung text usually is, and the karaoke would be invisible.
private const val GROUP_COLOR = 0xD9C2FF

// Names as the lyric files write them, not interface text.
private val KNOWN_VOICE_COLORS = mapOf(
    "初音ミク" to 0x4FD8CE,
    "鏡音リン" to 0xFFB03B,
    "鏡音レン" to 0xFFE65C,
    "巡音ルカ" to 0xFF9EB8,
    "KAITO" to 0x6C9DFF,
    "MEIKO" to 0xFF6B6B,
)
