package com.ljyh.mei.mix

import com.ljyh.mei.source.api.*
import org.junit.Assert.*
import org.junit.Test

class MixLibraryTest {
    private fun song(source: String, id: String) = MixTrack.from(Track(TrackRef(source, id),
        "Example", listOf(SourceArtist("Artist")), artworkUrl = "https://images.example.org/art?private=test"))
    private val a = song("netease", "42")
    private val b = song("qqmusic", "42")
    private val c = song("qqmusic", "43")
    private val list = Mix("Drive").append(listOf(a, b))

    @Test fun preservesBothProvidersAndSkipsOnlyRepeats() {
        val copy = list.append(listOf(b, c, a, c))
        assertEquals(listOf(a, b, c), copy.tracks)
        assertEquals(listOf(a, b), list.tracks)
        assertEquals(listOf(a.ref, b.ref, c.ref), copy.tracks.map { it.track().ref })
    }

    @Test fun saveRestoreAndMove() {
        val library = MixLibrary(listOf(list.move(1, 0), Mix("Empty")))
        val saved = library.bytes()
        assertFalse(saved.decodeToString().contains("private"))
        assertEquals(library, MixLibrary.parse(saved))
        assertEquals(listOf(b, a), MixLibrary.parse(saved).lists.first().tracks)
        assertEquals(emptyList<Mix>(), MixLibrary.parse(MixLibrary(emptyList()).bytes()).lists)
    }

    @Test fun largePlaylistKeepsOrderAcrossPages() {
        val tracks = List(1050) { song(if (it % 2 == 0) "netease" else "qqmusic", it.toString()) }
        val db = MixLibrary(listOf(Mix("Large").append(tracks + tracks)))
        assertEquals(tracks, MixLibrary.parse(db.bytes()).lists.single().tracks)
    }

    @Test fun mergeTwiceIsSafeAndPreservesLocalChanges() {
        val db = MixLibrary(listOf(list))
        val newer = db.replace(list, list.copy(name = "Road").move(1, 0))
        val backup = MixLibrary(listOf(list.append(listOf(c)), Mix("Other")))
        val result = newer.merge(backup)
        assertEquals(listOf(b, a, c), result.lists.first().tracks)
        assertEquals("Road", result.lists.first().name)
        assertEquals(result, result.merge(backup))
        assertEquals(1, result.replace(result.lists.first(), null).lists.size)
        assertTrue(runCatching { result.replace(list, null) }.isFailure)
    }

    @Test fun rejectsCorruptionAndUnknownFormats() {
        for (raw in listOf("{}", "{", """{"format":2,"lists":[]}""", """{"lists":[{"name":" " }]}""")) {
            assertTrue(runCatching { MixLibrary.parse(raw.encodeToByteArray()) }.isFailure)
        }
    }
}
