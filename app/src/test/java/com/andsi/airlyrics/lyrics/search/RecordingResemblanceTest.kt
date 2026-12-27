package com.andsi.airlyrics.lyrics.search

import com.andsi.airlyrics.core.model.SongIdentity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordingResemblanceTest {
    private val song = SongIdentity("\u201CCAN'T GET YOU OUTTA MY HEAD\u201D (A-4)", "LOREN&MASH", "EVANGELION-VOX", 273_000L)

    @Test
    fun otherSpellingsOfTheSameRecordingAreAccepted() {
        assertTrue(song.resemblesRecording(SongIdentity("Can't Get You Outta My Head (A-4)", "LOREN / MASH", "Evangelion:Vox", 274_000L)))
        assertTrue(song.resemblesRecording(SongIdentity("CAN\u2019T GET YOU OUTTA MY HEAD", "\u9DFA\u5DE3\u8A69\u90CE", "EVANGELION-VOX", 271_000L)))
        assertTrue(song.resemblesRecording(SongIdentity("CAN'T GET YOU OUTTA MY HEAD", "\u9DFA\u5DE3\u8A69\u90CE", "", 273_400L)))
    }

    @Test
    fun otherSongsAndVersionsAreNot() {
        assertFalse(song.resemblesRecording(SongIdentity("Can't Get You Out of My Head", "LOREN", "EVANGELION-VOX", 273_000L)))
        assertFalse(song.resemblesRecording(SongIdentity("Can't Get You Outta My Head (Live)", "LOREN&MASH", "", 273_000L)))
        assertFalse(song.resemblesRecording(SongIdentity("Can't Get You Outta My Head", "LOREN&MASH", "", 240_000L)))
        assertFalse(SongIdentity("Hello", "Adele", "25", 295_000L).resemblesRecording(SongIdentity("Hello", "Lionel Richie", "", 295_200L)))
    }

    @Test
    fun searchesGoFromTheExactNamesToTheTitleAlone() {
        assertEquals(
            listOf("${song.title} LOREN&MASH", "CAN'T GET YOU OUTTA MY HEAD LOREN&MASH", "CAN'T GET YOU OUTTA MY HEAD"),
            song.searchTerms(),
        )
        assertEquals(listOf("Song Artist", "Song"), SongIdentity("Song", "Artist", "", 1L).searchTerms())
    }
}
