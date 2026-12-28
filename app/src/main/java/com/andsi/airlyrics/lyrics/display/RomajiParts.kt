package com.andsi.airlyrics.lyrics.display

import com.andsi.airlyrics.lyrics.WordByWordLine
import java.text.Normalizer
import java.util.Locale

/** One or more words of romaji, over the characters of the line from [from] on, and where else it could be cut. */
internal data class RomajiPiece(
    val text: String,
    val startMs: Long,
    val endMs: Long,
    val from: Int,
    val cuts: List<RomajiCut> = emptyList(),
) {
    /** The two halves at one of the [cuts]. */
    fun splitAt(cut: RomajiCut): Pair<RomajiPiece, RomajiPiece> =
        RomajiPiece(text.take(cut.at), startMs, cut.startMs, from, cuts.filter { it.at < cut.at }) to
            RomajiPiece(
                text.drop(cut.at), cut.startMs, endMs, cut.from, cuts.filter { it.at > cut.at }.map { it.copy(at = it.at - cut.at) },
            )
}

/** The letters of a piece from [at] on are the reading of the characters from [from] on. */
internal data class RomajiCut(val at: Int, val from: Int, val startMs: Long)

/**
 * The romaji with the time of the syllables it stands for, to light it up as they are sung. Empty without word timing.
 * Many sources time several words at once, so those are cut again to keep each word over its own characters.
 */
internal fun WordByWordLine.timedRomaji(): List<RomajiPiece> {
    val parts = romajiParts()
    val heads = parts.indices.filter { parts[it].isNotBlank() }
    val starts = segments.runningFold(0) { at, segment -> at + segment.text.length }
    return heads.flatMapIndexed { order, head ->
        // Several segments can share one piece of romaji.
        val group = head until heads.getOrElse(order + 1) { segments.size }
        val from = starts[head]
        val sung = segments.slice(group)
        val whole = RomajiPiece(parts[head], sung.first().startMs, maxOf(sung.first().startMs, sung.maxOf { it.endMs }), from)
        val clusters = clustersOf(sung.joinToString("") { it.text })
        val readings = RomajiAligner(parts[head]).run { byWord(clusters) ?: bySound(clusters) } ?: return@flatMapIndexed listOf(whole)
        var place = from
        var letter = 0
        val cuts = clusters.indices.mapNotNull { index ->
            val cut = RomajiCut(letter, place, timeAt(place, starts)).takeIf { letter > 0 && readings[index].isNotBlank() }
            place += clusters[index].length
            letter += readings[index].length
            cut
        }
        whole.copy(cuts = cuts).words()
    }
}

/** Cuts at each space that has a character to go with. */
private fun RomajiPiece.words(): List<RomajiPiece> {
    val space = cuts.firstOrNull { text[it.at - 1].isWhitespace() } ?: return listOf(this)
    val (word, rest) = splitAt(space)
    return listOf(word) + rest.words()
}

/** When the character at [place] is sung, if those of each segment last the same. */
private fun WordByWordLine.timeAt(place: Int, starts: List<Int>): Long {
    val index = segments.indices.last { starts[it] <= place && segments[it].text.isNotEmpty() }
    val segment = segments[index]
    return segment.startMs + (segment.endMs - segment.startMs) * (place - starts[index]) / segment.text.length
}

/** The romaji cut in one part for each segment. They come from the file, or else from how each character is read. */
internal fun WordByWordLine.romajiParts(): List<String> {
    val romaji = romanizedText.trim()
    if (romaji.isEmpty() || segments.isEmpty()) return emptyList()
    if (romanizedParts.size == segments.size && romanizedParts.joinToString("") == romaji) return romanizedParts
    // A small kana changes the one before, so they are read together even if they are timed apart.
    val heads = segments.indices.filter { it == 0 || !leansOnTheLast(segments[it - 1].text, segments[it].text) }
    val texts = heads.mapIndexed { order, head ->
        segments.subList(head, heads.getOrElse(order + 1) { segments.size }).joinToString("") { it.text }
    }
    val readings = RomajiAligner(romaji).run { byWord(texts) ?: bySound(texts) ?: byLength(texts) }
    return segments.indices.map { index -> heads.indexOf(index).let { if (it < 0) "" else readings[it] } }
}

private fun leansOnTheLast(last: String, text: String): Boolean =
    last.lastOrNull()?.let(::isKana) == true && text.firstOrNull()?.let { hiragana(it) in LEANING } == true

/** The shortest pieces of a text that are read on their own. */
private fun clustersOf(text: String): List<String> = buildList {
    var start = 0
    for (index in 1..text.length) {
        val next = text.getOrNull(index)
        val last = text[index - 1]
        val goesOn = next != null && (
            !next.isLetterOrDigit() && next !in OPENING || isKana(last) && hiragana(next) in LEANING ||
                isPlainLetter(next) && (isPlainLetter(last) || last in "'\u2019-") || !text.substring(start, index).any(Char::isLetterOrDigit)
            )
        if (!goesOn) {
            add(text.substring(start, index))
            start = index
        }
    }
}

/** Cuts [romaji] so that each part has as many letters as [counts] says. Spaces and signs stay with the letters before. */
internal fun cutRomaji(romaji: String, counts: List<Int>): List<String> {
    val letters = romaji.indices.filter { romaji[it].isLetterOrDigit() }
    var used = 0
    val starts = counts.map { count ->
        val start = when {
            used == 0 -> 0
            used >= letters.size -> romaji.length
            // An opening sign goes with what it opens.
            else -> letters[used].let { letter -> letter - romaji.substring(0, letter).takeLastWhile { it in OPENING }.length }
        }
        used += count
        start
    }
    return starts.mapIndexed { index, start -> romaji.substring(start, maxOf(start, starts.getOrElse(index + 1) { romaji.length })) }
}

private const val OPENING = "([{\u300C\u300E\uFF08\u201C\u00AB"

private const val SMALL_KANA = "\u3041\u3043\u3045\u3047\u3049\u3083\u3085\u3087\u308E"

/** Small kana, the small tsu and the mark of a long vowel. */
private const val LEANING = "$SMALL_KANA\u3063\u30FC"

private fun isKana(letter: Char) = letter in '\u3041'..'\u3096' || letter in '\u30A1'..'\u30FA' || letter == '\u30FC'

private fun isHangul(letter: Char) = letter in '\uAC00'..'\uD7A3'

private fun isPlainLetter(letter: Char) =
    letter.isLetterOrDigit() && !isKana(letter) && !Character.isIdeographic(letter.code) && !isHangul(letter) && letter != '\u3005'

private fun hiragana(letter: Char): Char = if (letter in '\u30A1'..'\u30F6') letter - 0x60 else letter

/** Finds which letters of the [romaji] belong to each piece of the original line. */
private class RomajiAligner(private val romaji: String) {
    private val letters: String = romaji.filter(Char::isLetterOrDigit).map(::plain).joinToString("")

    /** The letters that open a word. */
    private val opens: BooleanArray = romaji.indices.filter { romaji[it].isLetterOrDigit() }.let { places ->
        BooleanArray(places.size) { index -> index > 0 && romaji.substring(places[index - 1], places[index]).any(Char::isWhitespace) }
    }

    /** Chinese is romanized with one word for each character, and Korean keeps its own spaces. */
    fun byWord(texts: List<String>): List<String>? {
        val line = texts.joinToString("")
        if (line.any(::isKana)) return null
        val words = romaji.split(blanks).map { word -> word.count(Char::isLetterOrDigit) }.filter { it > 0 }
        val tokens = tokensOf(texts)
        if (tokens.isEmpty() || tokens.any { it is Hangul } || tokens.size != words.size) return null
        val counts = IntArray(texts.size)
        tokens.forEachIndexed { index, token -> counts[token.segment] += words[index] }
        return cutRomaji(romaji, counts.toList())
    }

    /** Each character takes the letters that sound the most like it, looking at the whole line. */
    fun bySound(texts: List<String>): List<String>? {
        val tokens = tokensOf(texts)
        if (tokens.isEmpty() || letters.length > LONGEST || tokens.size > LONGEST) return null
        val size = letters.length
        val costs = Array(tokens.size + 1) { FloatArray(size + 1) { Float.MAX_VALUE } }
        val taken = Array(tokens.size + 1) { IntArray(size + 1) }
        costs[0][0] = 0f
        tokens.forEachIndexed { index, token ->
            for (from in 0..size) {
                val before = costs[index][from]
                if (before == Float.MAX_VALUE) continue
                for (to in from..minOf(size, from + token.longest)) {
                    val cost = before + token.cost(letters, opens, from, to) + if ((from + 1 until to).any { opens[it] }) .2f else 0f
                    if (cost < costs[index + 1][to]) {
                        costs[index + 1][to] = cost
                        taken[index + 1][to] = to - from
                    }
                }
            }
        }
        if (costs[tokens.size][size] > tokens.size * WORST_SOUND) return null
        val counts = IntArray(texts.size)
        var at = size
        for (index in tokens.size downTo 1) {
            counts[tokens[index - 1].segment] += taken[index][at]
            at -= taken[index][at]
        }
        return cutRomaji(romaji, counts.toList())
    }

    /** Without anything better, whole words go more or less where they are sung. */
    fun byLength(texts: List<String>): List<String> {
        val lengths = texts.map { text -> text.count(Char::isLetterOrDigit) }
        val total = lengths.sum()
        val counts = IntArray(texts.size)
        val words = romaji.split(blanks).map { word -> word.count(Char::isLetterOrDigit) }
        var done = 0
        for (word in words) {
            val place = done.toFloat() / letters.length.coerceAtLeast(1) * total
            var sung = 0
            val segment = lengths.indexOfFirst { length ->
                sung += length
                sung > place
            }.coerceAtLeast(0)
            counts[segment] += word
            done += word
        }
        return cutRomaji(romaji, counts.toList())
    }

    private fun tokensOf(texts: List<String>): List<Token> = buildList {
        texts.forEachIndexed { segment, text ->
            var at = 0
            while (at < text.length) {
                val letter = text[at]
                when {
                    isKana(letter) -> {
                        val next = text.getOrNull(at + 1)?.let(::hiragana)
                        val pair = next?.takeIf { it in SMALL_KANA }?.let { "${hiragana(letter)}$it" }.orEmpty()
                        add(Kana(segment, hiragana(letter), pair.getOrNull(1)))
                        if (pair.isNotEmpty()) at++
                    }
                    isHangul(letter) -> add(Hangul(segment, letter))
                    Character.isIdeographic(letter.code) || letter == '\u3005' -> add(Kanji(segment))
                    letter.isLetterOrDigit() -> {
                        val end = (at until text.length).firstOrNull { !isPlainLetter(text[it]) } ?: text.length
                        add(Foreign(segment, text.substring(at, maxOf(end, at + 1)).map(::plain).filter(Char::isLetterOrDigit).joinToString("")))
                        at = maxOf(end, at + 1) - 1
                    }
                }
                at++
            }
        }
    }

    /** Something that is sung, and what it costs to read it as a stretch of the romaji. */
    private abstract class Token(val segment: Int, val longest: Int) {
        abstract fun cost(letters: String, opens: BooleanArray, from: Int, to: Int): Float
    }

    private class Kana(segment: Int, private val base: Char, private val small: Char?) : Token(segment, 4) {
        private val readings = readingsOf(base, small)

        override fun cost(letters: String, opens: BooleanArray, from: Int, to: Int): Float {
            val text = letters.substring(from, to)
            return when (base) {
                // It doubles the consonant that follows.
                '\u3063' -> when {
                    text.isEmpty() -> .3f
                    text.length == 1 && (letters.getOrNull(to) == text[0] || (text == "t" && letters.startsWith("ch", to))) -> 0f
                    else -> text.length.toFloat()
                }
                // It makes the vowel before longer.
                '\u30FC' -> when {
                    text.isEmpty() -> .1f
                    text.length == 1 && (text[0] == letters.getOrNull(from - 1) || (text == "u" && letters.getOrNull(from - 1) == 'o')) -> 0f
                    else -> text.length.toFloat()
                }
                else -> {
                    // A long vowel can be written with a single letter.
                    val skipped = if (text.isEmpty()) if (base in "\u3046\u304A\u3044\u3042\u3048") .45f else 1.5f else Float.MAX_VALUE
                    minOf(skipped, readings.minOf { distance(it, text) }.toFloat())
                }
            }
        }
    }

    /** It can be read in many ways, but always in whole syllables. */
    private class Kanji(segment: Int) : Token(segment, 10) {
        override fun cost(letters: String, opens: BooleanArray, from: Int, to: Int): Float {
            val size = to - from
            if (size == 0) return 1.2f
            val last = letters[to - 1]
            val next = letters.getOrNull(to)
            val usual = (size - 3.5f) * (size - 3.5f) * .02f
            val end = when {
                last in VOWELS || next == null || opens[to] -> 0f
                last == 'n' && next !in VOWELS + 'y' -> 0f
                last in 'a'..'z' && (last == next || (last == 't' && next == 'c')) -> .02f
                else -> 1f
            }
            val before = letters.getOrNull(from - 1)
            val opening = letters[from]
            val second = letters.getOrNull(from + 1)
            val start = when {
                opens[from] -> 0f
                opening == 'n' && second != null && second !in VOWELS + 'y' -> 1f
                before == null || before in VOWELS + 'n' || before == opening || (before == 't' && opening == 'c') -> 0f
                else -> 1f
            }
            val vowels = (from until to).count { letters[it] in VOWELS }
            return .05f + usual + end + start + if (vowels == 0) 1f else 0f
        }
    }

    private class Hangul(segment: Int, letter: Char) : Token(segment, 7) {
        private val reading = (letter - '\uAC00').let { code ->
            KOREAN_STARTS[code / 588] + KOREAN_VOWELS[code % 588 / 28] + KOREAN_ENDS[code % 28]
        }

        override fun cost(letters: String, opens: BooleanArray, from: Int, to: Int): Float = distance(reading, letters.substring(from, to)) * .4f
    }

    private class Foreign(segment: Int, private val word: String) : Token(segment, word.length + 3) {
        override fun cost(letters: String, opens: BooleanArray, from: Int, to: Int): Float {
            if (from == to) return 1.5f
            if (to - from < word.length - 3) return Float.MAX_VALUE / 1e6f
            return distance(word, letters.substring(from, to)) * .7f
        }
    }

    companion object {
        private const val LONGEST = 240
        private const val WORST_SOUND = .45f
        private const val VOWELS = "aeiou"
        private val blanks = Regex("""\s+""")
        private val rows = mapOf(
            "\u3042\u3044\u3046\u3048\u304A" to "a i u e o", "\u304B\u304D\u304F\u3051\u3053" to "ka ki ku ke ko",
            "\u304C\u304E\u3050\u3052\u3054" to "ga gi gu ge go", "\u3055\u3057\u3059\u305B\u305D" to "sa shi/si su se so",
            "\u3056\u3058\u305A\u305C\u305E" to "za ji/zi zu ze zo", "\u305F\u3061\u3064\u3066\u3068" to "ta chi/ti tsu/tu te to",
            "\u3060\u3062\u3065\u3067\u3069" to "da ji/di zu/du/dzu de do", "\u306A\u306B\u306C\u306D\u306E" to "na ni nu ne no",
            "\u306F\u3072\u3075\u3078\u307B" to "ha/wa hi fu/hu he/e ho", "\u3070\u3073\u3076\u3079\u307C" to "ba bi bu be bo",
            "\u3071\u3074\u3077\u307A\u307D" to "pa pi pu pe po", "\u307E\u307F\u3080\u3081\u3082" to "ma mi mu me mo",
            "\u3084\u3086\u3088" to "ya yu yo", "\u3089\u308A\u308B\u308C\u308D" to "ra ri ru re ro",
            "\u308F\u3090\u3091\u3092\u3093" to "wa i/wi e/we o/wo n/m", "\u3094" to "vu/bu",
            "\u3041\u3043\u3045\u3047\u3049" to "a i u e o", "\u3083\u3085\u3087\u308E" to "ya yu yo wa", "\u3095\u3096" to "ka ke/ka/ga",
        )
        private val sounds: Map<Char, List<String>> = rows.flatMap { (kana, romaji) ->
            kana.toList().zip(romaji.split(' ').map { it.split('/') })
        }.toMap()
        private val KOREAN_STARTS = "g kk n d tt r m b pp s ss  j jj ch k t p h".split(' ')
        private val KOREAN_VOWELS = "a ae ya yae eo e yeo ye o wa wae oe yo u wo we wi yu eu ui i".split(' ')
        private val KOREAN_ENDS = " k k k n n n t l k m l l l p l m p p t t ng t t k t p t".split(' ')

        private fun readingsOf(base: Char, small: Char?): List<String> {
            val readings = sounds[base] ?: return listOf("")
            if (small == null) return readings
            val ending = sounds.getValue(small).first()
            return readings.flatMap { reading ->
                val consonant = reading.dropLast(1)
                when {
                    small in "\u3083\u3085\u3087" && consonant in listOf("sh", "ch", "j") -> listOf(consonant + ending.drop(1), consonant + ending)
                    consonant.isEmpty() -> listOf("w$ending", "y$ending")
                    else -> listOf(consonant + ending)
                }
            }
        }

        private fun plain(letter: Char): Char =
            Normalizer.normalize(letter.toString(), Normalizer.Form.NFKD).first().lowercase(Locale.ROOT).first()

        private fun distance(left: String, right: String): Int {
            if (left == right) return 0
            var previous = IntArray(right.length + 1) { it }
            for (row in 1..left.length) {
                val current = IntArray(right.length + 1)
                current[0] = row
                for (column in 1..right.length) {
                    val change = previous[column - 1] + if (left[row - 1] == right[column - 1]) 0 else 1
                    current[column] = minOf(change, previous[column] + 1, current[column - 1] + 1)
                }
                previous = current
            }
            return previous[right.length]
        }
    }
}
