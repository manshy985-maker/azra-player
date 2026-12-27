package com.azra.player.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.azra.player.MainViewModel
import com.azra.player.theme.AlbumColors
import com.azra.player.theme.AzraTypography
import com.azra.player.theme.albumSeeds
import com.azra.player.theme.customSeeds
import com.azra.player.theme.isDark
import com.azra.player.theme.ThemeSeeds
import com.azra.player.theme.rememberColorScheme

private enum class Tab(val label: String, val icon: ImageVector) {
    Songs("Songs", Icons.Rounded.MusicNote),
    Albums("Albums", Icons.Rounded.Album),
    Artists("Artists", Icons.Rounded.Person),
    Theme("Theme", Icons.Rounded.Palette),
}

private sealed interface Detail {
    data class AlbumPage(val albumId: Long) : Detail
    data class ArtistPage(val name: String) : Detail
}

private data class Screen(val tab: Tab, val detail: Detail?)

@Composable
fun AzraApp(vm: MainViewModel) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val playback by vm.playback.collectAsStateWithLifecycle()
    val current by vm.currentSong.collectAsStateWithLifecycle()
    val nowArt by vm.nowArt.collectAsStateWithLifecycle()

    // Two schemes: the player always follows the cover; the rest of the app does if the user wants.
    val playerSeeds = albumSeeds(settings, nowArt?.colors, nowArt?.albumId) ?: customSeeds(settings)
    val appSeeds = if (settings.albumColorsEverywhere) playerSeeds else customSeeds(settings)
    val appScheme = rememberColorScheme(appSeeds, settings)
    val playerScheme = rememberColorScheme(playerSeeds, settings)
    val dark = settings.themeMode.isDark(isSystemInDarkTheme())
    SystemBarAppearance(dark)

    var expanded by rememberSaveable { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    var showTheme by remember { mutableStateOf(false) }
    val onUpdate: SettingsUpdate = { transform -> vm.updateSettings(transform) }

    CompositionLocalProvider(LocalArtwork provides vm.artwork) {
        MaterialTheme(colorScheme = appScheme, typography = AzraTypography) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                PermissionGate(onGranted = vm::refresh) {
                    LibraryScaffold(
                        vm = vm,
                        onExpand = { expanded = true },
                        currentSeeds = playerSeeds,
                        onUpdate = onUpdate,
                    )
                }
                AnimatedVisibility(
                    visible = expanded && playback.current != null,
                    enter = slideInVertically(tween(380)) { it } + fadeIn(tween(250)),
                    exit = slideOutVertically(tween(320)) { it } + fadeOut(tween(250)),
                ) {
                    MaterialTheme(colorScheme = playerScheme, typography = AzraTypography) {
                        NowPlayingScreen(
                            song = current,
                            state = playback,
                            art = nowArt,
                            background = settings.background,
                            artShape = settings.artShape,
                            actions = remember(vm) {
                                PlayerActions(
                                    toggle = vm::togglePlay,
                                    next = vm::next,
                                    previous = vm::previous,
                                    seek = vm::seekTo,
                                    shuffle = vm::toggleShuffle,
                                    repeat = vm::cycleRepeat,
                                )
                            },
                            onCollapse = { expanded = false },
                            onOpenQueue = { showQueue = true },
                            onOpenTheme = { showTheme = true },
                        )
                        if (showQueue) {
                            QueueSheet(
                                state = playback,
                                onDismiss = { showQueue = false },
                                onPlay = vm::playQueueIndex,
                                onRemove = vm::removeQueueIndex,
                            )
                        }
                        if (showTheme) {
                            ThemeSheet(
                                settings = settings,
                                art = nowArt,
                                currentSeeds = playerSeeds,
                                onUpdate = onUpdate,
                                onDismiss = { showTheme = false },
                            )
                        }
                    }
                }
                BackHandler(enabled = expanded) { expanded = false }
            }
        }
    }
}

@Composable
private fun LibraryScaffold(
    vm: MainViewModel,
    onExpand: () -> Unit,
    currentSeeds: ThemeSeeds,
    onUpdate: SettingsUpdate,
) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val playback by vm.playback.collectAsStateWithLifecycle()
    val songs by vm.songs.collectAsStateWithLifecycle()
    val albums by vm.albums.collectAsStateWithLifecycle()
    val artists by vm.artists.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val current by vm.currentSong.collectAsStateWithLifecycle()
    val nowArt by vm.nowArt.collectAsStateWithLifecycle()

    var tab by rememberSaveable { mutableStateOf(Tab.Songs) }
    var detail by remember { mutableStateOf<Detail?>(null) }
    BackHandler(enabled = detail != null) { detail = null }
    BackHandler(enabled = detail == null && tab != Tab.Songs) { tab = Tab.Songs }

    val actions = remember(vm) {
        SongActions(
            play = { list, index -> vm.play(list, index) },
            shuffle = { list -> vm.shuffle(list) },
            playNext = { song -> vm.playNext(song) },
            addToQueue = { song -> vm.addToQueue(song) },
        )
    }
    val cs = MaterialTheme.colorScheme

    Scaffold(
        containerColor = cs.background,
        bottomBar = {
            Column {
                if (playback.current != null) {
                    MiniPlayer(current, playback, onClick = onExpand, onToggle = vm::togglePlay, onNext = vm::next)
                }
                NavigationBar(containerColor = cs.surfaceContainer) {
                    Tab.entries.forEach { t ->
                        NavigationBarItem(
                            selected = tab == t,
                            onClick = {
                                tab = t
                                detail = null
                            },
                            icon = { Icon(t.icon, contentDescription = null) },
                            label = { Text(t.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        AnimatedContent(
            targetState = Screen(tab, detail),
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
            label = "screen",
        ) { screen ->
            when (val d = screen.detail) {
                is Detail.AlbumPage -> {
                    val album = albums.firstOrNull { it.id == d.albumId }
                    if (album != null) {
                        val colors by produceState<AlbumColors?>(null, album.id) {
                            value = vm.albumColors(album.id, album.firstSongUri)
                        }
                        AlbumDetailScreen(
                            album = album,
                            seeds = albumSeeds(settings, colors, album.id),
                            settings = settings,
                            currentId = playback.currentId,
                            isPlaying = playback.isPlaying,
                            actions = actions,
                            onBack = { detail = null },
                            contentPadding = padding,
                        )
                    }
                }
                is Detail.ArtistPage -> {
                    val artist = artists.firstOrNull { it.name == d.name }
                    if (artist != null) {
                        ArtistDetailScreen(artist, playback.currentId, playback.isPlaying, actions, { detail = null }, padding)
                    }
                }
                null -> when (screen.tab) {
                    Tab.Songs -> SongsScreen(
                        songs = songs,
                        loading = loading,
                        sort = settings.songSort,
                        onSort = { sort -> onUpdate { it.copy(songSort = sort) } },
                        currentId = playback.currentId,
                        isPlaying = playback.isPlaying,
                        actions = actions,
                        contentPadding = padding,
                    )
                    Tab.Albums -> AlbumsScreen(albums, padding) { detail = Detail.AlbumPage(it) }
                    Tab.Artists -> ArtistsScreen(artists, padding) { detail = Detail.ArtistPage(it) }
                    Tab.Theme -> SettingsScreen(
                        settings = settings,
                        art = nowArt,
                        currentSong = current,
                        currentSeeds = currentSeeds,
                        songCount = songs.size,
                        onUpdate = onUpdate,
                        onRescan = vm::refresh,
                        contentPadding = padding,
                    )
                }
            }
        }
    }
}

@Composable
private fun SystemBarAppearance(dark: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }
}

@Composable
private fun PermissionGate(onGranted: () -> Unit, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    val toRequest = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(audioPermission, Manifest.permission.POST_NOTIFICATIONS)
    } else {
        arrayOf(audioPermission)
    }
    fun isGranted() = ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED

    var granted by remember { mutableStateOf(isGranted()) }
    var asked by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        granted = isGranted()
        asked = true
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { granted = isGranted() }
    LaunchedEffect(granted) { if (granted) onGranted() }
    LaunchedEffect(Unit) { if (!granted && !asked) launcher.launch(toRequest) }

    if (granted) {
        content()
    } else {
        Column(
            Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            Icon(Icons.Rounded.LibraryMusic, null, Modifier.size(72.dp), tint = MaterialTheme.colorScheme.primary)
            Text("Let Azra find your music", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
            Text(
                "Azra plays the songs stored on this phone and themes itself from their album covers. " +
                    "It needs permission to read your music files.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Button(onClick = { launcher.launch(toRequest) }) { Text("Allow access") }
            if (asked) {
                TextButton(onClick = {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                    )
                }) { Text("Open app settings") }
            }
        }
    }
}
