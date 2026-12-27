package com.andsi.airlyrics.lyrics.archive

import com.andsi.airlyrics.core.model.SongIdentity
import java.text.Normalizer
import kotlin.math.abs

/** One song file of the archive, described by its own header and its file name. */
internal data class ArchiveSong(
    val path: String,
    val titles: List<String>,
    val artists: List<String>,
    val album: String,
    val durationMs: Long,
) {
    fun identity() = SongIdentity(titles.firstOrNull().orEmpty(), artists.firstOrNull().orEmpty(), album, durationMs)

    companion object {
        private val titleTag = Regex("""<ttm:title[^>]*>([^<]*)</ttm:title>""")
        private val metaTag = Regex("""<[\w-]+:meta\s+key="([^"]*)"\s+value="([^"]*)["]""")
        private val bodyDuration = Regex("""<body[^>]*\sdur="([\d:.]+)s?["]""")
        private val trackNumber = Regex("""^\d{1,3}\s*-\s+""")
        private val entity = Regex("""&(#x[0-9a-fA-F]+|#\d+|amp|lt|gt|quot|apos);""")

        fun read(path: String, ttml: String): ArchiveSong {
            // The header ends where the first lyric begins.
            val header = ttml.take(ttml.indexOf("<p ").takeIf { it >= 0 } ?: ttml.length)
            val meta = metaTag.findAll(header).groupBy({ it.groupValues[1] }, { it.groupValues[2].decoded() })
            // "02 - Artist - Title - Other title"
            val name = path.substringAfterLast('/').removeSuffix(".ttml").replace(trackNumber, "").split(Regex("""\s+-\s+"""))
            return ArchiveSong(
                path = path,
                titles = (listOfNotNull(titleTag.find(header)?.groupValues?.get(1)?.decoded()) + name.drop(1).ifEmpty { name })
                    .map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
                artists = (meta["artists"].orEmpty() + name.take(1).filter { name.size > 1 }).distinct(),
                album = meta["album"]?.firstOrNull().orEmpty(),
                durationMs = bodyDuration.find(header)?.groupValues?.get(1)?.let(::clockMs) ?: 0L,
            )
        }

        private fun clockMs(clock: String): Long {
            val seconds = clock.split(':').fold(0.0) { total, part -> total * 60 + (part.toDoubleOrNull() ?: return 0L) }
            return (seconds * 1_000).toLong()
        }

        private fun String.decoded(): String = replace(entity) { match ->
            when (val name = match.groupValues[1]) {
                "amp" -> "&"
                "lt" -> "<"
                "gt" -> ">"
                "quot" -> "\""
                "apos" -> "'"
                else -> {
                    val code = if (name.startsWith("#x")) name.drop(2).toIntOrNull(16) else name.drop(1).toIntOrNull()
                    if (code != null && Character.isValidCodePoint(code)) String(Character.toChars(code)) else match.value
                }
            }
        }
    }
}

internal class LyricsArchiveCatalog(val songs: List<ArchiveSong>) {
    /**
     * The file for exactly this recording. Titles come translated or romanized depending on the player, so the
     * artist, the album or the exact length can confirm them, and a different length rules a version out.
     */
    fun find(song: SongIdentity): ArchiveSong? {
        val title = song.title.key()
        val plainTitle = song.title.withoutNotes().key()
        val artist = song.artist.key()
        val album = song.album.withoutNotes().key()
        if (title.isEmpty()) return null
        val wantsVoice = !withoutVoice.containsMatchIn(song.title)
        return songs.mapNotNull { candidate ->
            val exact = candidate.titles.any { it.key() == title }
            val plain = plainTitle.isNotEmpty() && candidate.titles.any { it.withoutNotes().key() == plainTitle }
            if (!exact && !plain) return@mapNotNull null
            if (!wantsVoice && candidate.titles.none { withoutVoice.containsMatchIn(it) }) return@mapNotNull null

            val lengthKnown = song.durationMs > 0L && candidate.durationMs > 0L
            val difference = abs(song.durationMs - candidate.durationMs)
            if (lengthKnown && difference > OTHER_VERSION_MS) return@mapNotNull null
            val sameLength = lengthKnown && difference <= SAME_LENGTH_MS
            val sameArtist = artist.isNotEmpty() &&
                candidate.artists.any { name -> name.key().let { it.length > 1 && (it in artist || artist in it) } }
            val sameAlbum = album.isNotEmpty() && candidate.album.withoutNotes().key() == album
            if (!sameArtist && !sameAlbum && !sameLength) return@mapNotNull null

            var score = if (exact) 6 else 3
            if (sameArtist) score += 3
            if (sameAlbum) score += 2
            if (sameLength) score += 4
            candidate to score * 100_000L - (if (lengthKnown) difference else 0L)
        }.maxByOrNull { it.second }?.first
    }

    /**
     * For choosing by hand: anything that resembles [query], best first, with how sure it is from 0 to 1. Only what
     * the query says counts, so an empty field neither helps nor hurts.
     */
    fun search(query: SongIdentity): List<Pair<ArchiveSong, Double>> {
        val title = query.title.key()
        val plainTitle = query.title.withoutNotes().key()
        val artist = query.artist.key()
        val album = query.album.key()
        return songs.map { song ->
            var points = 0.0
            var possible = 0.0
            fun count(weight: Double, likeness: Double) {
                points += weight * likeness
                possible += weight
            }
            if (title.isNotEmpty()) {
                count(
                    TITLE_WEIGHT,
                    song.titles.maxOfOrNull { maxOf(it.key().likeness(title), it.withoutNotes().key().likeness(plainTitle) * .95) } ?: 0.0,
                )
            }
            if (artist.isNotEmpty()) count(ARTIST_WEIGHT, song.artists.maxOfOrNull { it.key().likeness(artist) } ?: 0.0)
            if (album.isNotEmpty() && song.album.isNotEmpty()) count(ALBUM_WEIGHT, song.album.key().likeness(album))
            if (query.durationMs > 0L && song.durationMs > 0L) {
                val difference = abs(query.durationMs - song.durationMs)
                count(LENGTH_WEIGHT, (1.0 - (difference - SAME_LENGTH_MS).coerceAtLeast(0L) / 20_000.0).coerceAtLeast(0.0))
            }
            song to if (possible > 0.0) points / possible else 0.0
        }.filter { it.second >= WORTH_SHOWING }.sortedByDescending { it.second }.take(MAX_SHOWN)
    }

    private companion object {
        const val TITLE_WEIGHT = .55
        const val ARTIST_WEIGHT = .2
        const val ALBUM_WEIGHT = .1
        const val LENGTH_WEIGHT = .15
        const val WORTH_SHOWING = .25
        const val MAX_SHOWN = 30

        /** Below this, two names share letters by chance. */
        const val CHANCE = .4

        /** Players round the length, and discs add or cut a moment of silence. */
        const val SAME_LENGTH_MS = 2_500L
        const val OTHER_VERSION_MS = 9_000L
        val notes = Regex("""\s*[(\[\u3010].*?[)\]\u3011]""")
        val withoutVoice = Regex("""instrumental|off\s*vocal|karaoke|\u30AB\u30E9\u30AA\u30B1|\binst\b""", RegexOption.IGNORE_CASE)

        fun String.withoutNotes(): String = Normalizer.normalize(this, Normalizer.Form.NFKC).replace(notes, "").trim()

        fun String.key(): String = SongIdentity.normalizeText(Normalizer.normalize(this, Normalizer.Form.NFKC))
            .filter(Char::isLetterOrDigit)

        /** From 0 to 1: equal, one inside the other, or how many pairs of letters they share. */
        fun String.likeness(other: String): Double {
            if (isEmpty() || other.isEmpty()) return 0.0
            if (this == other) return 1.0
            val (short, long) = if (length <= other.length) this to other else other to this
            if (short.length < 2) return 0.0
            val inside = if (short in long) .7 + .3 * short.length / long.length else 0.0
            val left = short.zipWithNext().toMutableList()
            val shared = long.zipWithNext().count { left.remove(it) }
            val pairs = 2.0 * shared / (short.length + long.length - 2)
            return maxOf(inside, if (pairs < CHANCE) 0.0 else pairs)
        }
    }
}
