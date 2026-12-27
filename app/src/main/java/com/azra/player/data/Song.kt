package com.azra.player.data

import android.content.ContentUris
import android.net.Uri
import android.provider.MediaStore

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val dateAdded: Long,
    val track: Int,
) {
    val uri: Uri get() = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
    val artUri: Uri get() = albumArtUri(albumId)
}

data class Album(val id: Long, val title: String, val artist: String, val songs: List<Song>) {
    val durationMs: Long get() = songs.sumOf { it.durationMs }
    val firstSongUri: Uri? get() = songs.firstOrNull()?.uri
}

data class Artist(val name: String, val songs: List<Song>) {
    val albumCount: Int get() = songs.map { it.albumId }.distinct().size
    val coverAlbumId: Long get() = songs.first().albumId
}

private val ALBUM_ART_BASE: Uri = Uri.parse("content://media/external/audio/albumart")

fun albumArtUri(albumId: Long): Uri = ContentUris.withAppendedId(ALBUM_ART_BASE, albumId)

fun List<Song>.toAlbums(): List<Album> = groupBy { it.albumId }
    .map { (id, list) ->
        val artist = list.groupingBy { it.artist }.eachCount().maxByOrNull { it.value }?.key ?: "Unknown artist"
        Album(id, list.first().album, artist, list.sortedWith(compareBy({ it.track }, { it.title.lowercase() })))
    }
    .sortedBy { it.title.lowercase() }

fun List<Song>.toArtists(): List<Artist> = groupBy { it.artist }
    .map { (name, list) -> Artist(name, list.sortedBy { it.title.lowercase() }) }
    .sortedBy { it.name.lowercase() }
