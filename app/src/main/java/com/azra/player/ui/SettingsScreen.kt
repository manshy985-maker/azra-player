package com.azra.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.azra.player.BuildConfig
import com.azra.player.NowArt
import com.azra.player.data.Song
import com.azra.player.theme.AppearanceSettings
import com.azra.player.theme.ThemeSeeds

@Composable
fun SettingsScreen(
    settings: AppearanceSettings,
    art: NowArt?,
    currentSong: Song?,
    currentSeeds: ThemeSeeds,
    songCount: Int,
    onUpdate: SettingsUpdate,
    onRescan: () -> Unit,
    contentPadding: PaddingValues,
) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = contentPadding) {
        item { ScreenHeader("Theme", "Your player takes its colors from the album art") }
        item { PreviewCard(art, currentSong) }
        item {
            SettingGroup("Mode") { ThemeModeSelector(settings, onUpdate) }
        }
        item {
            SettingGroup("Album colors", "How the cover art colors the app") {
                SwitchRow(
                    title = "Color the whole app",
                    subtitle = "Off: only the Now Playing screen follows the cover",
                    checked = settings.albumColorsEverywhere,
                    onChange = { on -> onUpdate { it.copy(albumColorsEverywhere = on) } },
                )
                Labeled("Palette style") { PaletteStyleSelector(settings, art, onUpdate) }
                Labeled("Tint strength") { IntensitySlider(settings, onUpdate) }
                SwitchRow(
                    title = "High contrast text",
                    subtitle = "Brighter text and outlines on any cover",
                    checked = settings.highContrast,
                    onChange = { on -> onUpdate { it.copy(highContrast = on) } },
                )
            }
        }
        item {
            SettingGroup("Pick from the current cover", "Your pick is remembered for that album") {
                CoverSwatches(settings, art, onUpdate)
            }
        }
        item {
            SettingGroup("Now Playing") {
                Labeled("Background") { BackgroundSelector(settings, onUpdate) }
                Labeled("Artwork") { ArtShapeSelector(settings, onUpdate) }
            }
        }
        item {
            SettingGroup("Saved themes") {
                LockSwitch(settings, currentSeeds, onUpdate)
                SaveThemeButton(settings, currentSeeds, onUpdate)
                SavedThemesList(settings, onUpdate)
            }
        }
        item {
            SettingGroup("Fallback accent", "Used for songs without cover art, or when album colors are off") {
                AccentPicker(settings, onUpdate)
            }
        }
        item {
            SettingGroup("Library", "$songCount songs found on this phone") {
                OutlinedButton(onClick = onRescan) {
                    Icon(Icons.Rounded.Refresh, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Rescan music")
                }
            }
        }
        item {
            Text(
                "Azra Player ${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            )
        }
    }
}

/** A small mock player in the live theme, plus the theme's color roles. */
@Composable
private fun PreviewCard(art: NowArt?, song: Song?) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = cs.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Box(Modifier.background(Brush.linearGradient(listOf(cs.primaryContainer, cs.tertiaryContainer.copy(alpha = 0.6f), cs.surfaceContainer)))) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AlbumArt(
                        art?.albumId ?: 0L,
                        song?.uri,
                        Modifier.size(72.dp),
                        RoundedCornerShape(18.dp),
                        sizePx = 384,
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("LIVE PREVIEW", style = MaterialTheme.typography.labelSmall, color = cs.onPrimaryContainer.copy(alpha = 0.7f))
                        Text(
                            song?.title ?: "Play a song to theme from its cover",
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onPrimaryContainer,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (song != null) {
                            Text(song.artist, style = MaterialTheme.typography.bodySmall, color = cs.primary, maxLines = 1)
                        }
                    }
                }
                LinearProgressIndicator(
                    progress = { 0.42f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = cs.primary,
                    trackColor = cs.onSurface.copy(alpha = 0.12f),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    listOf(
                        cs.primary, cs.secondary, cs.tertiary, cs.primaryContainer, cs.surfaceContainerHigh, cs.background,
                    ).forEach { ColorDot(it, size = 26.dp) }
                    Spacer(Modifier.weight(1f))
                    Text(
                        if (art?.colors != null) "From cover" else "Fallback",
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
