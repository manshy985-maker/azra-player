package com.azra.player

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.LruCache
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.azra.player.data.Album
import com.azra.player.data.Artist
import com.azra.player.data.MusicRepository
import com.azra.player.data.Song
import com.azra.player.data.toAlbums
import com.azra.player.data.toArtists
import com.azra.player.playback.PlaybackState
import com.azra.player.playback.PlayerConnection
import com.azra.player.theme.AlbumColors
import com.azra.player.theme.AppearanceSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Cover of the song that is playing now, with the colors found in it. */
data class NowArt(val albumId: Long, val bitmap: Bitmap?, val colors: AlbumColors?)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val azra = app as AzraApplication
    private val repository = MusicRepository(app)
    val artwork = azra.artwork
    private val colorCache = LruCache<Long, AlbumColors>(96)

    private val player = PlayerConnection(app, viewModelScope)
    val playback: StateFlow<PlaybackState> = player.state

    val settings: StateFlow<AppearanceSettings> =
        azra.settings.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AppearanceSettings())

    private val _songs = MutableStateFlow<List<Song>>(emptyList())
    val songs: StateFlow<List<Song>> = _songs.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    val albums: StateFlow<List<Album>> = songs.map { it.toAlbums() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val artists: StateFlow<List<Artist>> = songs.map { it.toArtists() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val currentSong: StateFlow<Song?> = combine(playback, songs) { state, list ->
        state.currentId?.let { id -> list.firstOrNull { it.id == id } }
    }.distinctUntilChanged().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val nowArt: StateFlow<NowArt?> = currentSong
        .map { song -> song?.let { it.albumId to it.uri } }
        .distinctUntilChanged { a, b -> a?.first == b?.first }
        .mapLatest { key ->
            key?.let { (albumId, uri) ->
                val bitmap = artwork.load(albumId, uri, 720)
                NowArt(albumId, bitmap, bitmap?.let { colorsFor(albumId, it) })
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private suspend fun colorsFor(albumId: Long, bitmap: Bitmap): AlbumColors {
        colorCache.get(albumId)?.let { return it }
        return withContext(Dispatchers.Default) { AlbumColors.from(bitmap) }.also { colorCache.put(albumId, it) }
    }

    /** Colors of any album (used to tint the album page before it is played). */
    suspend fun albumColors(albumId: Long, songUri: Uri?): AlbumColors? {
        colorCache.get(albumId)?.let { return it }
        val bitmap = artwork.load(albumId, songUri, 720) ?: return null
        return colorsFor(albumId, bitmap)
    }

    fun refresh() {
        viewModelScope.launch {
            _loading.value = true
            artwork.clearMisses()
            _songs.value = runCatching { repository.loadSongs() }.getOrDefault(emptyList())
            _loading.value = false
        }
    }

    fun play(list: List<Song>, index: Int) = player.playSongs(list, index)
    fun shuffle(list: List<Song>) = player.playSongs(list, 0, shuffle = true)
    fun playNext(song: Song) = player.playNext(song)
    fun addToQueue(song: Song) = player.addToQueue(song)
    fun togglePlay() = player.togglePlay()
    fun next() = player.next()
    fun previous() = player.previous()
    fun seekTo(ms: Long) = player.seekTo(ms)
    fun toggleShuffle() = player.toggleShuffle()
    fun cycleRepeat() = player.cycleRepeat()
    fun playQueueIndex(index: Int) = player.playQueueIndex(index)
    fun removeQueueIndex(index: Int) = player.removeQueueIndex(index)

    fun updateSettings(transform: (AppearanceSettings) -> AppearanceSettings) {
        viewModelScope.launch { azra.settings.update(transform) }
    }

    override fun onCleared() {
        player.release()
    }
}
