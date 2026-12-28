package com.andsi.airlyrics.lyrics.providers

import com.andsi.airlyrics.core.model.SongIdentity
import kotlin.math.abs

/** Tells whether what a service found is the song that was asked for. */
internal object SongMatch {
    private const val EXACT_TITLE = .6
    private const val PLAIN_TITLE = .45
    private const val ARTIST = .3
    private const val ALBUM = .1
    private const val DURATION_TOLERANCE_MS = 4_000L

    private val notes = Regex("""\s*[(\[\uFF08\u3010].*?[)\]\uFF09\u3011]|\s+-\s+.*$|\s+feat\..*$""", RegexOption.IGNORE_CASE)

    /** Songs need the title and also the artist or the album, since the title alone is often shared. Null if they differ. */
    fun score(wanted: SongIdentity, titles: List<String>, artists: List<String>, albums: List<String>): Double? {
        val title = wanted.title.key()
        if (title.isEmpty()) return null
        val plainTitle = withoutNotes(wanted.title).key()
        val titleScore = when {
            titles.any { it.key() == title } -> EXACT_TITLE
            plainTitle.isNotEmpty() && titles.any { withoutNotes(it).key() == plainTitle } -> PLAIN_TITLE
            else -> return null
        }
        val sameArtist = sameArtist(wanted.artist, artists)
        val album = withoutNotes(wanted.album).key()
        val sameAlbum = album.isNotEmpty() && albums.any { withoutNotes(it).key() == album }
        if (!sameArtist && !sameAlbum) return null
        return titleScore + (if (sameArtist) ARTIST else 0.0) + (if (sameAlbum) ALBUM else 0.0)
    }

    fun sameArtist(wanted: String, found: List<String>): Boolean {
        val artist = wanted.key()
        return artist.isNotEmpty() && found.any { name -> name.key().let { it.length > 1 && (it in artist || artist in it) } }
    }

    /** An unknown duration is not held against anybody. */
    fun sameDuration(wantedMs: Long, foundMs: Long, toleranceMs: Long = DURATION_TOLERANCE_MS): Boolean =
        wantedMs <= 0L || foundMs <= 0L || abs(wantedMs - foundMs) <= toleranceMs

    fun withoutNotes(text: String): String = text.replace(notes, "").trim()

    private fun String.key(): String = SongIdentity.normalizeText(this).filter(Char::isLetterOrDigit)
}
