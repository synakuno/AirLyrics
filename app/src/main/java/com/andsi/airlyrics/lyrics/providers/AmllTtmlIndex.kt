package com.andsi.airlyrics.lyrics.providers

import com.andsi.airlyrics.core.model.SongIdentity
import org.json.JSONException
import org.json.JSONObject

/** The catalogue of AMLL TTML DB: one song file per line, without durations. */
internal class AmllTtmlIndex(private val entries: List<Entry>) {
    data class Entry(val file: String, val titles: List<String>, val artists: List<String>, val albums: List<String>)

    data class Match(val entry: Entry, val score: Double)

    /** Best first. Songs need the title and also the artist or the album, since the title alone is often shared. */
    fun search(song: SongIdentity): List<Match> {
        val title = song.title.key()
        val plainTitle = song.title.withoutNotes().key()
        val artist = song.artist.key()
        val album = song.album.withoutNotes().key()
        if (title.isEmpty()) return emptyList()
        return entries.mapNotNull { entry ->
            val titleScore = when {
                entry.titles.any { it.key() == title } -> EXACT_TITLE
                plainTitle.isNotEmpty() && entry.titles.any { it.withoutNotes().key() == plainTitle } -> PLAIN_TITLE
                else -> return@mapNotNull null
            }
            val sameArtist = artist.isNotEmpty() &&
                entry.artists.any { name -> name.key().let { it.length > 1 && (it in artist || artist in it) } }
            val sameAlbum = album.isNotEmpty() && entry.albums.any { it.withoutNotes().key() == album }
            if (!sameArtist && !sameAlbum) return@mapNotNull null
            Match(entry, titleScore + (if (sameArtist) ARTIST else 0.0) + (if (sameAlbum) ALBUM else 0.0))
            // File names start with the date, so among equals the newest correction wins.
        }.sortedWith(compareByDescending<Match> { it.score }.thenByDescending { it.entry.file })
    }

    companion object {
        private const val EXACT_TITLE = .6
        private const val PLAIN_TITLE = .45
        private const val ARTIST = .3
        private const val ALBUM = .1
        private val notes = Regex("""\s*[(\[\uFF08\u3010].*?[)\]\uFF09\u3011]|\s+-\s+.*$|\s+feat\..*$""", RegexOption.IGNORE_CASE)

        fun parse(lines: Sequence<String>): AmllTtmlIndex = AmllTtmlIndex(
            lines.filter { it.isNotBlank() }.mapNotNull { line ->
                try {
                    val json = JSONObject(line)
                    val fields = mutableMapOf<String, List<String>>()
                    val metadata = json.getJSONArray("metadata")
                    for (index in 0 until metadata.length()) {
                        val field = metadata.getJSONArray(index)
                        val values = field.getJSONArray(1)
                        fields[field.getString(0)] = List(values.length()) { values.getString(it) }
                    }
                    Entry(
                        file = json.getString("rawLyricFile"),
                        titles = fields["musicName"].orEmpty(),
                        artists = fields["artists"].orEmpty(),
                        albums = fields["album"].orEmpty(),
                    )
                } catch (_: JSONException) {
                    null
                }
            }.toList(),
        )

        private fun String.withoutNotes(): String = replace(notes, "").trim()

        private fun String.key(): String = SongIdentity.normalizeText(this).filter(Char::isLetterOrDigit)
    }
}
