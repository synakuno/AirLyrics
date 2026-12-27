package com.andsi.airlyrics.lyrics.search

import com.andsi.airlyrics.core.model.SongIdentity
import java.text.Normalizer
import kotlin.math.abs

private const val SAME_LENGTH_MS = 3_000L
private const val EXACT_LENGTH_MS = 1_500L

/** A title this long is not shared by chance with another song of the same length. */
private const val TELLING_TITLE_LENGTH = 12

private val notes = Regex("""\s*[(\[\u3010].*?[)\]\u3011]""")
private val versions = Regex(
    """\b(live|concert|remix|mix|acoustic|unplugged|instrumental|inst|off vocal|cover|karaoke|demo|session|sped up|slowed|nightcore)\b""" +
        """|\u73B0\u573A|\u4F34\u594F|\u7FFB\u5531|\u6DF7\u97F3|\u30AB\u30E9\u30AA\u30B1""",
)
private val separators = Regex("""\s*(?:[&,;/+\u3001\u00D7]|\bfeat\b\.?|\bft\b\.?|\bwith\b|\band\b)\s*""")

private fun String.plain(): String = Normalizer.normalize(this, Normalizer.Form.NFKC).lowercase()

private fun String.withoutNotes(): String = plain().replace(notes, "").trim()

private fun String.letters(): String = plain().filter(Char::isLetterOrDigit)

private fun String.versionMarks(): Set<String> = versions.findAll(plain()).map { it.value }.toSet()

private fun String.names(): Set<String> = plain().split(separators).map { it.letters() }.filter { it.length > 1 }.toSet()

/**
 * Whether [candidate] is this recording under other spelling: quotes and notes around the title, the composer
 * instead of the singer, another edition of the album. The length has to agree, and versions are never mixed.
 */
internal fun SongIdentity.resemblesRecording(candidate: SongIdentity): Boolean {
    if (durationMs <= 0L || candidate.durationMs <= 0L) return false
    val difference = abs(durationMs - candidate.durationMs)
    if (difference > SAME_LENGTH_MS) return false
    if (title.versionMarks() != candidate.title.versionMarks()) return false
    val wanted = title.withoutNotes().letters()
    if (wanted.isEmpty() || wanted != candidate.title.withoutNotes().letters()) return false

    val names = artist.names()
    val others = candidate.artist.names()
    if (names.any { name -> others.any { it == name || (minOf(it.length, name.length) >= 4 && (it in name || name in it)) } }) return true
    val disc = album.withoutNotes().letters()
    if (disc.isNotEmpty() && disc == candidate.album.withoutNotes().letters()) return true
    return difference <= EXACT_LENGTH_MS && wanted.length >= TELLING_TITLE_LENGTH
}

/** What to type in a search box, from the exact names to the title alone. */
internal fun SongIdentity.searchTerms(): List<String> {
    val exact = "${title.trim()} ${artist.trim()}"
    val simple = title.replace(notes, "").replace(Regex("""["\u201C\u201D\u300C\u300D]"""), "").trim().ifEmpty { title.trim() }
    return listOf(exact, "$simple ${artist.trim()}", simple).distinct()
}
