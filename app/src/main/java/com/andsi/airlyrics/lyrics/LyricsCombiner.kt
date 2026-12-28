package com.andsi.airlyrics.lyrics

import com.andsi.airlyrics.lyrics.parser.LrcLine
import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs

/**
 * Completes one version of a song with what others know about it: the words and their timing always come from one of
 * them, and the romaji and the translation can be lent by others. Lines are paired by what they say, so a version
 * with another timing also helps, and one that says something else is left out.
 */
internal class LyricsCombiner(private val aids: ReadingAids) {
    /**
     * The best version that can be made, by [ReadingAids.rank]. In a tie, one that has everything on its own goes first,
     * and then the first one found. Null if there is none to start from.
     */
    fun best(found: List<LyricsProviderResult>, onlyWords: Boolean): LyricsProviderResult? = found
        .filter { !onlyWords || it.precision == LyricsPrecision.WORD }
        .map { base -> if (aids.score(base) == ReadingAids.BEST) base else complete(base, found) }
        .sortedByDescending { LyricsSources.decode(it.providerId).isCombined.not() }
        .maxByOrNull(aids::rank)

    /** [base] with the romaji and the translation it lacks, as far as the [others] have them. */
    fun complete(base: LyricsProviderResult, others: List<LyricsProviderResult>): LyricsProviderResult {
        if (!base.canBeShared()) return base
        val lenders = others.filter { it !== base && it.canBeShared() }
        val known = LyricsSources.decode(base.providerId)
        val (withRomaji, romajiFrom) = lend(base, lenders, ::withRomaji)
        val (lyrics, translationFrom) = lend(withRomaji, lenders, ::withTranslation)
        if (romajiFrom == null && translationFrom == null) return base
        val hasRomaji = base.wordByWordLines.any { it.romanizedText.isNotBlank() }
        val hasTranslation = base.lyricLines().any { !it.translation.isNullOrBlank() }
        return lyrics.copy(
            providerId = LyricsSources(
                words = known.words,
                romaji = romajiFrom ?: known.romaji ?: known.words.takeIf { hasRomaji },
                translation = translationFrom ?: known.translation ?: known.words.takeIf { hasTranslation },
            ).encode(),
        )
    }

    /** What the best lender adds, and who that is. */
    private fun lend(
        base: LyricsProviderResult,
        lenders: List<LyricsProviderResult>,
        add: (LyricsProviderResult, LyricsProviderResult) -> LyricsProviderResult?,
    ): Pair<LyricsProviderResult, String?> {
        var best = base
        var from: String? = null
        for (lender in lenders) {
            val score = aids.score(best)
            if (score == ReadingAids.BEST) break
            val richer = add(base, lender) ?: continue
            if (aids.score(richer) > score) {
                best = richer
                from = LyricsSources.decode(lender.providerId).words
            }
        }
        return best to from
    }

    /** Some lyrics have conditions of their own, such as an expiry date or an attribution that goes with them. */
    private fun LyricsProviderResult.canBeShared() = !isUntimed && access == null && unisonOrigin == null

    private fun withRomaji(base: LyricsProviderResult, lender: LyricsProviderResult): LyricsProviderResult? {
        val wanted = base.wordByWordLines.filter { !it.isBackground && LanguageGuess.needsRomanization(it.text) }
        val known = Lines(lender.wordByWordLines.filter { it.text.isNotBlank() }.map { Line(it.startMs, it.text, it.romanizedText) })
        val pairing = known.pair(wanted.map { Line(it.startMs, it.text) }) ?: return null
        return base.copy(
            wordByWordLines = base.wordByWordLines.map { line ->
                if (line.romanizedText.isNotBlank() || !LanguageGuess.needsRomanization(line.text)) return@map line
                line.copy(romanizedText = pairing.valueFor(Line(line.startMs, line.text)).orEmpty())
            },
        )
    }

    private fun withTranslation(base: LyricsProviderResult, lender: LyricsProviderResult): LyricsProviderResult? {
        val lines = base.linesToTranslate()
        val backing = lender.wordByWordLines.filter { it.isBackground && it.text.isNotBlank() }
        val known = Lines(
            lender.lyricLines().map { Line(it.timeMs, it.text, it.translation.orEmpty()) } +
                backing.map { Line(it.startMs, it.text, it.translatedText) },
            sharesLongLines = true,
        )
        val pairing = known.pair(lines.map { Line(it.timeMs, it.text) }) ?: return null
        return base.copy(
            // One language at a time: what the lender does not translate stays without a translation.
            lineLrc = lines.joinToString("\n") { line ->
                val translation = pairing.valueFor(Line(line.timeMs, line.text))
                val tag = "%02d:%02d.%02d".format(Locale.ROOT, line.timeMs / 60_000, line.timeMs / 1_000 % 60, line.timeMs % 1_000 / 10)
                "[$tag]${line.text}${translation?.let { " / $it" }.orEmpty()}"
            },
            translatedLrc = null,
            wordByWordLines = base.wordByWordLines.map { line ->
                line.copy(translatedText = pairing.valueFor(Line(line.startMs, line.text)).orEmpty(), translatedSegments = emptyList())
            },
        )
    }

    /**
     * The words know every line, while in line by line lyrics two singers who start together look like a line and its
     * translation. For the same reason, no two lines keep exactly the same time.
     */
    private fun LyricsProviderResult.linesToTranslate(): List<LrcLine> {
        val plain = lyricLines()
        val words = wordByWordLines.filter { !it.isBackground && it.text.isNotBlank() }
        val lines = if (words.size < plain.size) plain else words.sortedBy { it.startMs }.map { LrcLine(it.startMs, it.text.trim()) }
        var lastTime = -1L
        return lines.map { line ->
            lastTime = maxOf(line.timeMs / 10, lastTime + 1)
            line.copy(timeMs = lastTime * 10)
        }
    }

    private class Line(val timeMs: Long, text: String, val value: String = "") {
        private val plain = Normalizer.normalize(text, Normalizer.Form.NFKC).lowercase(Locale.ROOT)
        val key = plain.filter(Char::isLetterOrDigit)

        /** Some write the backing voices in parentheses after the line, and others apart or not at all. */
        val leadKey = plain.replace(parentheses, "").filter(Char::isLetterOrDigit).ifEmpty { key }
        val leadValue: String get() = if (leadKey == key) value else value.replace(parentheses, " ").replace(spaces, " ")
    }

    /** The lines of a lender with what they carry, which can be nothing. */
    private class Lines(lines: List<Line>, private val sharesLongLines: Boolean = false) {
        private val lines = lines.filter { it.key.isNotEmpty() }
        private val byText = this.lines.groupBy { it.key }
        private val byLead = this.lines.groupBy { it.leadKey }

        /** Null unless nearly every line of the song is also here, and at least half of them bring something. */
        fun pair(wanted: List<Line>): Pairing? {
            val asked = wanted.filter { it.key.isNotEmpty() }
            if (asked.isEmpty() || lines.none { it.value.isNotBlank() }) return null
            val shifts = asked.mapNotNull { line -> byText[line.key]?.singleOrNull()?.let { it.timeMs - line.timeMs } }.sorted()
            val pairing = Pairing(shifts.getOrNull(shifts.size / 2), if (sharesLongLines) piecesOf(asked) else emptyMap())
            val answers = asked.map(pairing::find)
            val isSameSong = answers.count { it != null } * 5 >= asked.size * 4
            return pairing.takeIf { isSameSong && answers.count { !it.isNullOrBlank() } * 2 >= asked.size }
        }

        /** A line that the lender has whole and here is cut in two or three: each part takes what the whole one carries. */
        private fun piecesOf(asked: List<Line>): Map<String, Line> {
            val whole = byText - asked.mapTo(mutableSetOf()) { it.key }
            val pieces = mutableMapOf<String, Line>()
            for (start in asked.indices) {
                if (asked[start].key in byText) continue
                for (size in 2..MAX_PIECES) {
                    val part = asked.drop(start).take(size).takeIf { it.size == size } ?: break
                    val line = whole[part.joinToString("") { it.key }]?.first() ?: continue
                    part.forEach { pieces.putIfAbsent(it.key, line) }
                }
            }
            return pieces
        }

        inner class Pairing(private val shiftMs: Long?, private val pieces: Map<String, Line>) {
            fun valueFor(line: Line): String? = find(line)?.takeIf { it.isNotBlank() }

            /** Null if the line is not here, and empty if it is but carries nothing. */
            fun find(line: Line): String? {
                if (line.key.isEmpty()) return null
                byText[line.key]?.let { return nearest(it, line).value.trim() }
                byLead[line.leadKey]?.let { return nearest(it, line).leadValue.trim() }
                return joined(line) ?: pieces[line.key]?.value?.trim() ?: similar(line)
            }

            private fun nearest(same: List<Line>, line: Line): Line =
                same.filter { it.value.isNotBlank() }.minByOrNull { distance(it, line) } ?: same.first()

            /** Versions often cut a long line in two or three. */
            private fun joined(line: Line): String? = lines.indices.firstNotNullOfOrNull { start ->
                if (!line.key.startsWith(lines[start].key)) return@firstNotNullOfOrNull null
                (2..MAX_PIECES).firstNotNullOfOrNull { size ->
                    lines.subList(start, minOf(start + size, lines.size))
                        .takeIf { pieces -> pieces.size == size && pieces.joinToString("") { it.key } == line.key }
                }?.let { pieces -> if (pieces.any { it.value.isBlank() }) "" else pieces.joinToString(" ") { it.value.trim() } }
            }

            /** The same line written a little differently, sung at the same moment. */
            private fun similar(line: Line): String? {
                if (shiftMs == null) return null
                return lines.filter { distance(it, line) <= SAME_MOMENT_MS }
                    .map { it to likeness(it.key, line.key) }
                    .filter { it.second >= MIN_LIKENESS }
                    .maxByOrNull { it.second }?.first?.value?.trim()
            }

            private fun distance(known: Line, line: Line): Long = abs(known.timeMs - line.timeMs - (shiftMs ?: 0L))
        }

        /** Share of letter pairs in common, from 0 to 1. */
        private fun likeness(first: String, second: String): Double {
            val left = first.zipWithNext().toMutableList()
            val right = second.zipWithNext()
            if (left.isEmpty() || right.isEmpty()) return 0.0
            val total = left.size + right.size
            return right.count { left.remove(it) } * 2.0 / total
        }
    }

    companion object {
        private const val MAX_PIECES = 3
        private val parentheses = Regex("""\([^)]*\)""")
        private val spaces = Regex("""\s+""")
        private const val SAME_MOMENT_MS = 1_500L
        private const val MIN_LIKENESS = .7
    }
}
