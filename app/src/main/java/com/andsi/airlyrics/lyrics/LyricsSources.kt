package com.andsi.airlyrics.lyrics

/**
 * Where each part of some lyrics comes from. When several sources are put together, this is saved in the place of the
 * only one, such as "apple+romaji:amll+translation:musixmatch".
 */
internal data class LyricsSources(
    val words: String,
    val romaji: String? = null,
    val translation: String? = null,
    val isByLine: Boolean = false,
) {
    val isCombined: Boolean get() = listOfNotNull(romaji, translation).any { it != words }

    /** Says who has what only when there is more than one. */
    fun encode(): String {
        if (!isCombined) return words
        return listOfNotNull(words, LINES.takeIf { isByLine }, romaji?.let { ROMAJI + it }, translation?.let { TRANSLATION + it }).joinToString(SEPARATOR)
    }

    companion object {
        private const val SEPARATOR = "+"
        private const val LINES = "lines"
        private const val ROMAJI = "romaji:"
        private const val TRANSLATION = "translation:"

        fun decode(providerId: String): LyricsSources {
            val parts = providerId.split(SEPARATOR).map { it.trim() }
            fun role(prefix: String) = parts.drop(1).firstOrNull { it.startsWith(prefix) }?.removePrefix(prefix)
            return LyricsSources(parts.first(), role(ROMAJI), role(TRANSLATION), LINES in parts.drop(1))
        }
    }
}
