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
        if (song.title.isBlank()) return emptyList()
        val written = entries.mapNotNull { entry ->
            SongMatch.score(song, entry.titles, entry.artists, entry.albums)?.let { Match(entry, it) }
        }
        return written.ifEmpty {
            entries.mapNotNull { entry -> SongMatch.scoreBySound(song, entry.titles, entry.artists)?.let { Match(entry, it) } }
            // File names start with the date, so among equals the newest correction wins.
        }.sortedWith(compareByDescending<Match> { it.score }.thenByDescending { it.entry.file })
    }

    companion object {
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
    }
}
