package com.azra.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.azra.player.data.Album
import com.azra.player.data.Artist
import com.azra.player.data.Song
import com.azra.player.theme.AppearanceSettings
import com.azra.player.theme.SongSort
import com.azra.player.theme.ThemeSeeds
import com.azra.player.theme.rememberColorScheme

@Composable
fun SongsScreen(
    songs: List<Song>,
    loading: Boolean,
    sort: SongSort,
    onSort: (SongSort) -> Unit,
    currentId: Long?,
    isPlaying: Boolean,
    actions: SongActions,
    contentPadding: PaddingValues,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val shown = remember(songs, query, sort) {
        val q = query.trim().lowercase()
        val filtered = if (q.isEmpty()) songs else songs.filter {
            it.title.lowercase().contains(q) || it.artist.lowercase().contains(q) || it.album.lowercase().contains(q)
        }
        when (sort) {
            SongSort.Title -> filtered.sortedBy { it.title.lowercase() }
            SongSort.Recent -> filtered.sortedByDescending { it.dateAdded }
            SongSort.Artist -> filtered.sortedWith(compareBy({ it.artist.lowercase() }, { it.album.lowercase() }, { it.track }))
        }
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = contentPadding) {
        item { ScreenHeader("Songs", if (songs.isEmpty()) null else "${songs.size} tracks on this phone") }
        item { SearchField(query, { query = it }) }
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(onClick = { actions.shuffle(shown) }, enabled = shown.isNotEmpty()) {
                    Icon(Icons.Rounded.Shuffle, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Shuffle")
                }
                ChoiceRow(SongSort.entries, sort, { it.label }, onSort, Modifier.weight(1f))
            }
        }
        when {
            loading && songs.isEmpty() -> item {
                Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            }
            songs.isEmpty() -> item {
                EmptyState("No music found", "Copy audio files to your phone (Music or Download folder), then tap Rescan on the Theme tab.")
            }
        }
        itemsIndexed(shown, key = { _, s -> s.id }) { index, song ->
            SongRow(song, song.id == currentId, isPlaying, onClick = { actions.play(shown, index) }, actions = actions)
        }
    }
}

@Composable
fun AlbumsScreen(albums: List<Album>, contentPadding: PaddingValues, onOpen: (Long) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(152.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding(),
            bottom = contentPadding.calculateBottomPadding() + 16.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            ScreenHeader("Albums", "${albums.size} albums", Modifier.padding(start = 0.dp))
        }
        items(albums, key = { it.id }) { album ->
            Column(
                Modifier
                    .clickable { onOpen(album.id) },
            ) {
                AlbumArt(
                    album.id,
                    album.firstSongUri,
                    Modifier.fillMaxWidth().aspectRatio(1f),
                    RoundedCornerShape(20.dp),
                    sizePx = 384,
                )
                Spacer(Modifier.height(8.dp))
                Text(album.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurface)
                Text(album.artist, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun ArtistsScreen(artists: List<Artist>, contentPadding: PaddingValues, onOpen: (String) -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = contentPadding) {
        item { ScreenHeader("Artists", "${artists.size} artists") }
        items(artists, key = { it.name }) { artist ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onOpen(artist.name) }
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AlbumArt(artist.coverAlbumId, artist.songs.first().uri, Modifier.size(56.dp), CircleShape)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(artist.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "${artist.songs.size} songs · ${artist.albumCount} albums",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** Album page. When [seeds] is given it wears the album's own colors. */
@Composable
fun AlbumDetailScreen(
    album: Album,
    seeds: ThemeSeeds?,
    settings: AppearanceSettings,
    currentId: Long?,
    isPlaying: Boolean,
    actions: SongActions,
    onBack: () -> Unit,
    contentPadding: PaddingValues,
) {
    if (seeds != null) {
        MaterialTheme(colorScheme = rememberColorScheme(seeds, settings), typography = MaterialTheme.typography) {
            AlbumDetailContent(album, currentId, isPlaying, actions, onBack, contentPadding)
        }
    } else {
        AlbumDetailContent(album, currentId, isPlaying, actions, onBack, contentPadding)
    }
}

@Composable
private fun AlbumDetailContent(
    album: Album,
    currentId: Long?,
    isPlaying: Boolean,
    actions: SongActions,
    onBack: () -> Unit,
    contentPadding: PaddingValues,
) {
    val cs = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize().background(cs.background)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(460.dp)
                .background(Brush.verticalGradient(listOf(cs.primaryContainer, cs.background))),
        )
        LazyColumn(contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 16.dp)) {
            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .statusBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(Modifier.fillMaxWidth().padding(4.dp)) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = cs.onPrimaryContainer)
                        }
                    }
                    AlbumArt(
                        album.id,
                        album.firstSongUri,
                        Modifier
                            .size(236.dp)
                            .shadow(28.dp, RoundedCornerShape(26.dp), ambientColor = cs.primary, spotColor = cs.primary),
                        RoundedCornerShape(26.dp),
                        sizePx = 720,
                    )
                    Spacer(Modifier.height(20.dp))
                    Text(
                        album.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = cs.onBackground,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp),
                    )
                    Text(album.artist, style = MaterialTheme.typography.titleMedium, color = cs.primary)
                    Text(
                        "${album.songs.size} songs • ${formatTime(album.durationMs)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = { actions.play(album.songs, 0) }) {
                            Icon(Icons.Rounded.PlayArrow, null)
                            Spacer(Modifier.width(6.dp))
                            Text("Play")
                        }
                        FilledTonalButton(onClick = { actions.shuffle(album.songs) }) {
                            Icon(Icons.Rounded.Shuffle, null)
                            Spacer(Modifier.width(6.dp))
                            Text("Shuffle")
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
            itemsIndexed(album.songs, key = { _, s -> s.id }) { index, song ->
                SongRow(
                    song,
                    song.id == currentId,
                    isPlaying,
                    onClick = { actions.play(album.songs, index) },
                    actions = actions,
                    leadingNumber = song.track.takeIf { it > 0 } ?: (index + 1),
                )
            }
        }
    }
}

@Composable
fun ArtistDetailScreen(
    artist: Artist,
    currentId: Long?,
    isPlaying: Boolean,
    actions: SongActions,
    onBack: () -> Unit,
    contentPadding: PaddingValues,
) {
    val cs = MaterialTheme.colorScheme
    LazyColumn(
        Modifier.fillMaxSize().background(cs.background),
        contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 16.dp),
    ) {
        item {
            Column(Modifier.fillMaxWidth().statusBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth().padding(4.dp)) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                }
                AlbumArt(artist.coverAlbumId, artist.songs.first().uri, Modifier.size(160.dp), CircleShape, sizePx = 480)
                Spacer(Modifier.height(14.dp))
                Text(artist.name, style = MaterialTheme.typography.headlineSmall, color = cs.onBackground, textAlign = TextAlign.Center)
                Text("${artist.songs.size} songs · ${artist.albumCount} albums", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = { actions.play(artist.songs, 0) }) {
                        Icon(Icons.Rounded.PlayArrow, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Play")
                    }
                    FilledTonalButton(onClick = { actions.shuffle(artist.songs) }) {
                        Icon(Icons.Rounded.Shuffle, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Shuffle")
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
        itemsIndexed(artist.songs, key = { _, s -> s.id }) { index, song ->
            SongRow(song, song.id == currentId, isPlaying, onClick = { actions.play(artist.songs, index) }, actions = actions)
        }
    }
}
