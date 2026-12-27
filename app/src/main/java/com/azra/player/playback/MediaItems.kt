package com.azra.player.playback

import android.content.ContentUris
import android.provider.MediaStore
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.azra.player.data.Song

fun Song.toMediaItem(): MediaItem = MediaItem.Builder()
    .setMediaId(id.toString())
    .setUri(uri)
    .setMediaMetadata(
        MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setArtworkUri(artUri)
            .setIsPlayable(true)
            .setIsBrowsable(false)
            .build(),
    )
    .build()

/** Items can lose their URI when passed to the session; rebuild it from the MediaStore id. */
fun MediaItem.withPlayableUri(): MediaItem {
    if (localConfiguration != null) return this
    val id = mediaId.toLongOrNull() ?: return this
    return buildUpon()
        .setUri(ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id))
        .build()
}

/** Album id is the last segment of the artwork URI we set in [toMediaItem]. */
val MediaItem.albumId: Long? get() = mediaMetadata.artworkUri?.lastPathSegment?.toLongOrNull()
