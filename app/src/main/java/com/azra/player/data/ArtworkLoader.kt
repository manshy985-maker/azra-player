package com.azra.player.data

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.withContext
import java.util.Collections

/**
 * Loads album covers with three fallbacks (MediaStore thumbnail, legacy album-art
 * provider, picture embedded in the file) and keeps them in a memory cache.
 * Every bitmap it returns is a software bitmap, so Palette can read its pixels.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ArtworkLoader(private val context: Context) {

    private val cache = object : LruCache<String, Bitmap>(40 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }
    private val missing: MutableSet<String> = Collections.synchronizedSet(HashSet())
    private val io = Dispatchers.IO.limitedParallelism(4)

    fun cached(albumId: Long, size: Int): Bitmap? = cache.get(key(albumId, size))

    suspend fun load(albumId: Long, songUri: Uri?, size: Int): Bitmap? {
        val key = key(albumId, size)
        cache.get(key)?.let { return it }
        if (key in missing) return null
        return withContext(io) {
            val bitmap = (fromMediaStore(albumId, size)
                ?: fromLegacyArt(albumId, size)
                ?: songUri?.let { fromEmbedded(it, size) })
                ?.toSoftware()
            if (bitmap != null) cache.put(key, bitmap) else missing += key
            bitmap
        }
    }

    fun clearMisses() = missing.clear()

    private fun key(albumId: Long, size: Int) = "$albumId@$size"

    private fun fromMediaStore(albumId: Long, size: Int): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return runCatching {
            val uri = ContentUris.withAppendedId(MediaStore.Audio.Albums.EXTERNAL_CONTENT_URI, albumId)
            context.contentResolver.loadThumbnail(uri, Size(size, size), null)
        }.getOrNull()
    }

    private fun fromLegacyArt(albumId: Long, size: Int): Bitmap? = runCatching {
        context.contentResolver.openInputStream(albumArtUri(albumId))
            ?.use { it.readBytes() }
            ?.let { decodeSampled(it, size) }
    }.getOrNull()

    private fun fromEmbedded(uri: Uri, size: Int): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            retriever.embeddedPicture?.let { decodeSampled(it, size) }
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun decodeSampled(bytes: ByteArray, size: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= size && bounds.outHeight / (sample * 2) >= size) sample *= 2
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
    }

    private fun Bitmap.toSoftware(): Bitmap =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && config == Bitmap.Config.HARDWARE) {
            copy(Bitmap.Config.ARGB_8888, false)
        } else {
            this
        }
}
