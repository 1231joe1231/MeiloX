package com.ljyh.mei.mix

import com.ljyh.mei.source.api.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

@Serializable
internal data class MixTrack(
    val source: String, val id: String, val title: String, val artists: List<String>,
    val album: String = "", val duration: Long = 0, val artwork: String = "",
    val isrc: String? = null, val version: String? = null, val explicit: Boolean = false,
    val alternate: Boolean = false,
) {
    init {
        require(source.isNotBlank() && id.isNotEmpty() && duration >= 0)
        require(artwork.isEmpty() || (artwork.startsWith("https://") && '?' !in artwork && '#' !in artwork && '@' !in artwork))
    }

    val ref get() = TrackRef(source, id)
    fun track() = Track(ref, title, artists.map { SourceArtist(it) }, SourceAlbum(album),
        duration, artwork, isrc, version, explicit, alternate)

    companion object {
        fun from(t: Track) = MixTrack(t.ref.providerId, t.ref.trackId, t.title, t.artists.map { it.name },
            t.album.title, t.durationMs.coerceAtLeast(0),
            t.artworkUrl.substringBefore('?').substringBefore('#').takeIf { it.startsWith("https://") && '@' !in it }.orEmpty(),
            t.isrc, t.version, t.explicit, t.hasAlternateVersion)
    }
}

@Serializable
internal data class Mix(val name: String, val tracks: List<MixTrack> = emptyList(),
                        val id: String = UUID.randomUUID().toString()) {
    init { require(name.isNotBlank() && name.length <= 120 && UUID.fromString(id).toString() == id) }

    fun append(songs: List<MixTrack>) = copy(tracks = (tracks + songs).distinctBy { it.ref })
    fun move(index: Int, target: Int): Mix {
        require(index in tracks.indices && target in tracks.indices)
        return copy(tracks = tracks.toMutableList().apply { add(target, removeAt(index)) })
    }
}

@Serializable
internal data class MixLibrary(val lists: List<Mix>, val format: Int = 1) {
    init {
        require(format == 1 && lists.distinctBy { it.id }.size == lists.size)
        require(lists.all { mix -> mix.tracks.distinctBy { it.ref }.size == mix.tracks.size })
    }

    fun replace(old: Mix, next: Mix?): MixLibrary {
        require(old in lists && (next == null || next.id == old.id))
        return copy(lists = lists.mapNotNull { if (it == old) next else it })
    }

    // Restore never overwrites edits or removes tracks from the device.
    fun merge(backup: MixLibrary): MixLibrary {
        val byId = backup.lists.associateBy { it.id }
        val existing = lists.mapTo(hashSetOf()) { it.id }
        return copy(lists = lists.map { current ->
            byId[current.id]?.let { current.append(it.tracks) } ?: current
        } + backup.lists.filterNot { it.id in existing })
    }

    fun bytes() = codec.encodeToString(this).encodeToByteArray().also { require(it.size <= LIMIT) }

    companion object {
        private val codec = Json { encodeDefaults = true }
        const val LIMIT = 32 * 1024 * 1024
        fun parse(bytes: ByteArray): MixLibrary {
            require(bytes.size <= LIMIT)
            val data = bytes.decodeToString(throwOnInvalidSequence = true)
            return codec.decodeFromString<MixLibrary>(data)
        }
    }
}
