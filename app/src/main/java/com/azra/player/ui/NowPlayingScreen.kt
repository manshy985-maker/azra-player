@file:OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)

package com.azra.player.ui

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.azra.player.NowArt
import com.azra.player.data.Song
import com.azra.player.playback.PlaybackState
import com.azra.player.playback.albumId
import com.azra.player.theme.ArtShape
import com.azra.player.theme.BackgroundStyle
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

class PlayerActions(
    val toggle: () -> Unit,
    val next: () -> Unit,
    val previous: () -> Unit,
    val seek: (Long) -> Unit,
    val shuffle: () -> Unit,
    val repeat: () -> Unit,
)

@Composable
fun NowPlayingScreen(
    song: Song?,
    state: PlaybackState,
    art: NowArt?,
    background: BackgroundStyle,
    artShape: ArtShape,
    actions: PlayerActions,
    onCollapse: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenTheme: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val collapse by rememberUpdatedState(onCollapse)
    var dragY by remember { mutableFloatStateOf(0f) }
    val meta = state.current?.mediaMetadata
    val title = song?.title ?: meta?.title?.toString() ?: ""
    val artist = song?.artist ?: meta?.artist?.toString() ?: ""

    Box(
        Modifier
            .fillMaxSize()
            .background(cs.background)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (dragY > 260f) collapse()
                        dragY = 0f
                    },
                    onDragCancel = { dragY = 0f },
                ) { _, amount -> dragY = (dragY + amount).coerceAtLeast(0f) }
            },
    ) {
        PlayerBackground(background, art?.bitmap)
        Column(
            Modifier
                .fillMaxSize()
                .graphicsLayer { translationY = dragY * 0.5f }
                .systemBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onCollapse) {
                    Icon(Icons.Rounded.KeyboardArrowDown, "Close player", Modifier.size(32.dp), tint = cs.onBackground)
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("NOW PLAYING", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    Text(
                        song?.album ?: meta?.albumTitle?.toString() ?: "",
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onOpenTheme) {
                    Icon(Icons.Rounded.Palette, "Theme studio", tint = cs.primary)
                }
            }

            Spacer(Modifier.weight(1f))
            PlayerArtwork(
                albumId = song?.albumId ?: state.current?.albumId ?: 0L,
                bitmap = art?.bitmap,
                shape = artShape,
                playing = state.isPlaying,
                onSwipeNext = actions.next,
                onSwipePrevious = actions.previous,
                modifier = Modifier.fillMaxWidth(0.92f),
            )
            Spacer(Modifier.weight(1f))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = cs.onBackground,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee(),
                    )
                    Text(
                        artist,
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            SeekBar(state, actions.seek)
            Spacer(Modifier.height(8.dp))
            Controls(state, actions)
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onOpenQueue) {
                    Icon(Icons.AutoMirrored.Rounded.QueueMusic, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Up next")
                }
                Spacer(Modifier.weight(1f))
                // Tap the current palette to open the theme studio.
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onOpenTheme)
                        .background(cs.surfaceContainerHigh.copy(alpha = 0.7f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ColorDot(cs.primary, size = 16.dp)
                    ColorDot(cs.secondary, size = 16.dp)
                    ColorDot(cs.tertiary, size = 16.dp)
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun PlayerArtwork(
    albumId: Long,
    bitmap: Bitmap?,
    shape: ArtShape,
    playing: Boolean,
    onSwipeNext: () -> Unit,
    onSwipePrevious: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val next by rememberUpdatedState(onSwipeNext)
    val previous by rememberUpdatedState(onSwipePrevious)
    var dragX by remember { mutableFloatStateOf(0f) }
    val offsetX by animateFloatAsState(dragX, spring(dampingRatio = 0.7f), label = "artDrag")

    val rotation = remember { Animatable(0f) }
    LaunchedEffect(playing, shape) {
        if (shape == ArtShape.Vinyl) {
            while (isActive && playing) {
                rotation.animateTo(rotation.value + 360f, tween(16_000, easing = LinearEasing))
                rotation.snapTo(rotation.value % 360f)
            }
        } else {
            rotation.snapTo(0f)
        }
    }
    val scale by animateFloatAsState(
        targetValue = if (playing || shape == ArtShape.Vinyl) 1f else 0.86f,
        animationSpec = spring(dampingRatio = 0.6f),
        label = "artScale",
    )
    val corner = when (shape) {
        ArtShape.Rounded -> RoundedCornerShape(28.dp)
        ArtShape.Square -> RoundedCornerShape(6.dp)
        ArtShape.Vinyl -> CircleShape
    }

    Box(
        modifier
            .aspectRatio(1f)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        when {
                            dragX < -160f -> next()
                            dragX > 160f -> previous()
                        }
                        dragX = 0f
                    },
                    onDragCancel = { dragX = 0f },
                ) { _, amount -> dragX += amount }
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offsetX * 0.5f
            }
            .shadow(36.dp, corner, ambientColor = cs.primary, spotColor = cs.primary)
            .clip(corner)
            .graphicsLayer { rotationZ = rotation.value },
    ) {
        Crossfade(targetState = bitmap, animationSpec = tween(600), label = "art") { b ->
            if (b != null) {
                Image(b.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else {
                ArtPlaceholder(albumId, Modifier.fillMaxSize())
            }
        }
        if (shape == ArtShape.Vinyl) {
            // Grooves and the spindle hole.
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension / 2
                for (i in 1..6) {
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.10f),
                        radius = r * (0.35f + i * 0.1f),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f),
                    )
                }
            }
            Box(
                Modifier
                    .align(Alignment.Center)
                    .fillMaxSize(0.13f)
                    .clip(CircleShape)
                    .background(cs.background)
                    .border(3.dp, cs.primary.copy(alpha = 0.6f), CircleShape),
            )
        }
    }
}

@Composable
private fun SeekBar(state: PlaybackState, onSeek: (Long) -> Unit) {
    val cs = MaterialTheme.colorScheme
    var dragging by remember { mutableStateOf<Float?>(null) }
    val duration = state.durationMs.coerceAtLeast(1)
    val fraction = dragging ?: (state.positionMs.toFloat() / duration).coerceIn(0f, 1f)
    Column {
        Slider(
            value = fraction,
            onValueChange = { dragging = it },
            onValueChangeFinished = {
                dragging?.let { onSeek((it * duration).toLong()) }
                dragging = null
            },
            colors = SliderDefaults.colors(
                thumbColor = cs.primary,
                activeTrackColor = cs.primary,
                inactiveTrackColor = cs.onSurface.copy(alpha = 0.16f),
            ),
        )
        Row(Modifier.fillMaxWidth()) {
            Text(formatTime((fraction * duration).toLong()), style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            Text(formatTime(state.durationMs), style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
        }
    }
}

@Composable
private fun Controls(state: PlaybackState, actions: PlayerActions) {
    val cs = MaterialTheme.colorScheme
    val corner by animateDpAsState(if (state.isPlaying) 26.dp else 44.dp, label = "playCorner")
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = actions.shuffle) {
            Icon(Icons.Rounded.Shuffle, "Shuffle", tint = if (state.shuffle) cs.primary else cs.onSurfaceVariant)
        }
        IconButton(onClick = actions.previous, modifier = Modifier.size(60.dp)) {
            Icon(Icons.Rounded.SkipPrevious, "Previous", Modifier.size(38.dp), tint = cs.onBackground)
        }
        Surface(
            onClick = actions.toggle,
            shape = RoundedCornerShape(corner),
            color = cs.primary,
            shadowElevation = 8.dp,
            modifier = Modifier.size(84.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    if (state.isPlaying) "Pause" else "Play",
                    Modifier.size(42.dp),
                    tint = cs.onPrimary,
                )
            }
        }
        IconButton(onClick = actions.next, modifier = Modifier.size(60.dp)) {
            Icon(Icons.Rounded.SkipNext, "Next", Modifier.size(38.dp), tint = cs.onBackground)
        }
        IconButton(onClick = actions.repeat) {
            Icon(
                if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                "Repeat",
                tint = if (state.repeatMode != Player.REPEAT_MODE_OFF) cs.primary else cs.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun PlayerBackground(style: BackgroundStyle, bitmap: Bitmap?) {
    val cs = MaterialTheme.colorScheme
    when (style) {
        BackgroundStyle.Solid -> Unit
        BackgroundStyle.Gradient -> Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to cs.primaryContainer,
                        0.55f to cs.surfaceContainer,
                        1f to cs.background,
                    ),
                ),
        )
        BackgroundStyle.Blur -> BlurredCover(bitmap)
        BackgroundStyle.Living -> LivingColors()
    }
}

/** The cover shrunk to a few pixels and stretched back up: a soft blur on every Android version. */
@Composable
private fun BlurredCover(bitmap: Bitmap?) {
    val cs = MaterialTheme.colorScheme
    val small = remember(bitmap) {
        bitmap?.let { runCatching { Bitmap.createScaledBitmap(it, 24, 24, true).asImageBitmap() }.getOrNull() }
    }
    Crossfade(targetState = small, animationSpec = tween(700), label = "blur") { img ->
        if (img != null) {
            Image(
                img,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.25f
                        scaleY = 1.25f
                    }
                    .then(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(40.dp) else Modifier),
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.High,
            )
        }
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(cs.background.copy(alpha = 0.30f), cs.background.copy(alpha = 0.88f)))),
    )
}

/** Three soft blobs of the theme colors drifting slowly behind the player. */
@Composable
private fun LivingColors() {
    val cs = MaterialTheme.colorScheme
    val a = cs.primary
    val b = cs.secondary
    val c = cs.tertiary
    val alpha = if (cs.background.luminance() < 0.5f) 0.50f else 0.32f
    val transition = rememberInfiniteTransition(label = "living")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(16_000, easing = LinearEasing)),
        label = "phase",
    )
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val radius = max(w, h) * 0.62f
        fun blob(color: Color, offset: Float, cx: Float, cy: Float, ax: Float, ay: Float) {
            val angle = (phase + offset) * 2.0 * PI
            val center = Offset(w * (cx + ax * cos(angle).toFloat()), h * (cy + ay * sin(angle).toFloat()))
            drawCircle(
                brush = Brush.radialGradient(listOf(color.copy(alpha = alpha), Color.Transparent), center, radius),
                radius = radius,
                center = center,
            )
        }
        blob(a, 0f, 0.20f, 0.18f, 0.16f, 0.07f)
        blob(b, 0.33f, 0.88f, 0.42f, 0.12f, 0.12f)
        blob(c, 0.66f, 0.30f, 0.88f, 0.18f, 0.06f)
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(0.5f to Color.Transparent, 1f to cs.background.copy(alpha = 0.7f))),
    )
}

@Composable
fun MiniPlayer(song: Song?, state: PlaybackState, onClick: () -> Unit, onToggle: () -> Unit, onNext: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val meta = state.current?.mediaMetadata
    val progress = if (state.durationMs > 0) (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f
    Surface(
        onClick = onClick,
        color = cs.primaryContainer,
        contentColor = cs.onPrimaryContainer,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Column {
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                AlbumArt(song?.albumId ?: state.current?.albumId ?: 0L, song?.uri, Modifier.size(46.dp), RoundedCornerShape(12.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        song?.title ?: meta?.title?.toString() ?: "",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        song?.artist ?: meta?.artist?.toString() ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = cs.onPrimaryContainer.copy(alpha = 0.75f),
                    )
                }
                IconButton(onClick = onToggle) {
                    Icon(if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (state.isPlaying) "Pause" else "Play")
                }
                IconButton(onClick = onNext) { Icon(Icons.Rounded.SkipNext, "Next") }
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 6.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = cs.primary,
                trackColor = cs.onPrimaryContainer.copy(alpha = 0.15f),
            )
        }
    }
}

@Composable
fun QueueSheet(state: PlaybackState, onDismiss: () -> Unit, onPlay: (Int) -> Unit, onRemove: (Int) -> Unit) {
    val cs = MaterialTheme.colorScheme
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = cs.surfaceContainerLow) {
        Text(
            "Up next · ${state.queue.size}",
            style = MaterialTheme.typography.titleLarge,
            color = cs.onSurface,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        )
        val start = state.queue.indexOfFirst { it.index == state.currentIndex }.coerceAtLeast(0)
        val listState = rememberLazyListState(initialFirstVisibleItemIndex = start)
        LazyColumn(state = listState, modifier = Modifier.fillMaxHeight(0.75f)) {
            items(state.queue, key = { it.index }) { entry ->
                val md = entry.item.mediaMetadata
                val isCurrent = entry.index == state.currentIndex
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onPlay(entry.index) }
                        .background(if (isCurrent) cs.primary.copy(alpha = 0.12f) else Color.Transparent)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AlbumArt(entry.item.albumId ?: 0L, null, Modifier.size(44.dp), RoundedCornerShape(10.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            md.title?.toString() ?: "",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isCurrent) cs.primary else cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            md.artist?.toString() ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (isCurrent) {
                        PlayingBars(state.isPlaying, Modifier.padding(horizontal = 12.dp))
                    } else {
                        IconButton(onClick = { onRemove(entry.index) }) {
                            Icon(Icons.Rounded.Close, "Remove", tint = cs.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
