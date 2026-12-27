@file:OptIn(ExperimentalMaterial3Api::class)

package com.azra.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.azra.player.NowArt
import com.azra.player.theme.ACCENT_PRESETS
import com.azra.player.theme.AppearanceSettings
import com.azra.player.theme.ArtShape
import com.azra.player.theme.BackgroundStyle
import com.azra.player.theme.ColorTools
import com.azra.player.theme.PaletteStyle
import com.azra.player.theme.SavedTheme
import com.azra.player.theme.ThemeMode
import com.azra.player.theme.ThemeSeeds

typealias SettingsUpdate = ((AppearanceSettings) -> AppearanceSettings) -> Unit

/** Quick theme controls on the Now Playing screen. */
@Composable
fun ThemeSheet(
    settings: AppearanceSettings,
    art: NowArt?,
    currentSeeds: ThemeSeeds,
    onUpdate: SettingsUpdate,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text("Theme studio", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
            Labeled("Pick a color from this cover") { CoverSwatches(settings, art, onUpdate) }
            Labeled("Palette style") { PaletteStyleSelector(settings, art, onUpdate) }
            Labeled("Tint strength") { IntensitySlider(settings, onUpdate) }
            Labeled("Background") { BackgroundSelector(settings, onUpdate) }
            Labeled("Artwork") { ArtShapeSelector(settings, onUpdate) }
            LockSwitch(settings, currentSeeds, onUpdate)
            SaveThemeButton(settings, currentSeeds, onUpdate)
        }
    }
}

@Composable
fun Labeled(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        content()
    }
}

/**
 * Every distinct color found in the playing song's cover. Tapping one makes it the
 * lead color for that album (remembered); "Auto" goes back to the palette style.
 */
@Composable
fun CoverSwatches(settings: AppearanceSettings, art: NowArt?, onUpdate: SettingsUpdate) {
    val colors = art?.colors
    if (colors == null) {
        Text(
            "Play a song that has cover art to pick colors from it.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    val albumId = art.albumId
    val override = settings.albumOverrides[albumId]
    if (settings.lockedSeeds != null) {
        Text(
            "Colors are locked. Turn off \"Keep these colors\" to follow covers again.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AssistChip(
            onClick = { onUpdate { it.copy(albumOverrides = it.albumOverrides - albumId, lockedSeeds = null) } },
            label = { Text("Auto") },
            leadingIcon = { Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(18.dp)) },
        )
        colors.swatches.forEach { swatch ->
            ColorDot(
                Color(swatch),
                size = 40.dp,
                selected = override == swatch,
                onClick = {
                    onUpdate { it.copy(albumOverrides = it.albumOverrides + (albumId to swatch), lockedSeeds = null) }
                },
            )
        }
    }
}

@Composable
fun PaletteStyleSelector(settings: AppearanceSettings, art: NowArt?, onUpdate: SettingsUpdate) {
    val colors = art?.colors
    ChoiceRow(
        options = PaletteStyle.entries,
        selected = settings.paletteStyle,
        label = { it.label },
        onSelect = { style -> onUpdate { it.copy(paletteStyle = style) } },
        // Each chip previews the lead color that style would take from the current cover.
        leading = if (colors != null) { style -> ColorDot(Color(colors.seedFor(style)), size = 16.dp) } else null,
    )
}

@Composable
fun IntensitySlider(settings: AppearanceSettings, onUpdate: SettingsUpdate) {
    var local by remember(settings.intensity) { mutableFloatStateOf(settings.intensity) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Subtle", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Slider(
            value = local,
            onValueChange = { local = it },
            onValueChangeFinished = { onUpdate { it.copy(intensity = local) } },
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
        )
        Text("Bold", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun ThemeModeSelector(settings: AppearanceSettings, onUpdate: SettingsUpdate) {
    ChoiceRow(ThemeMode.entries, settings.themeMode, { it.label }, { mode -> onUpdate { it.copy(themeMode = mode) } })
}

@Composable
fun BackgroundSelector(settings: AppearanceSettings, onUpdate: SettingsUpdate) {
    ChoiceRow(BackgroundStyle.entries, settings.background, { it.label }, { bg -> onUpdate { it.copy(background = bg) } })
}

@Composable
fun ArtShapeSelector(settings: AppearanceSettings, onUpdate: SettingsUpdate) {
    ChoiceRow(ArtShape.entries, settings.artShape, { it.label }, { shape -> onUpdate { it.copy(artShape = shape) } })
}

@Composable
fun LockSwitch(settings: AppearanceSettings, currentSeeds: ThemeSeeds, onUpdate: SettingsUpdate) {
    SwitchRow(
        title = "Keep these colors",
        subtitle = "Use the current colors for every song instead of following each cover",
        checked = settings.lockedSeeds != null,
        onChange = { on -> onUpdate { it.copy(lockedSeeds = if (on) currentSeeds else null) } },
    )
}

@Composable
fun SaveThemeButton(settings: AppearanceSettings, currentSeeds: ThemeSeeds, onUpdate: SettingsUpdate) {
    var dialog by remember { mutableStateOf(false) }
    FilledTonalButton(onClick = { dialog = true }, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Rounded.BookmarkAdd, null)
        Spacer(Modifier.width(8.dp))
        Text("Save these colors as a theme")
    }
    if (dialog) {
        var name by remember { mutableStateOf("Theme ${settings.savedThemes.size + 1}") }
        AlertDialog(
            onDismissRequest = { dialog = false },
            title = { Text("Save theme") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ColorDot(Color(currentSeeds.primary), size = 28.dp)
                        ColorDot(Color(currentSeeds.secondary), size = 28.dp)
                        ColorDot(Color(currentSeeds.tertiary), size = 28.dp)
                    }
                    OutlinedTextField(value = name, onValueChange = { name = it.take(30) }, singleLine = true, label = { Text("Name") })
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val theme = SavedTheme(name.ifBlank { "My theme" }, currentSeeds)
                        onUpdate { it.copy(savedThemes = it.savedThemes + theme) }
                        dialog = false
                    },
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { dialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun SavedThemesList(settings: AppearanceSettings, onUpdate: SettingsUpdate) {
    if (settings.savedThemes.isEmpty()) {
        Text(
            "No saved themes yet. When a cover gives you colors you love, save them here.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        settings.savedThemes.forEachIndexed { index, theme ->
            val active = settings.lockedSeeds == theme.seeds
            Surface(
                onClick = { onUpdate { it.copy(lockedSeeds = if (active) null else theme.seeds) } },
                shape = RoundedCornerShape(16.dp),
                color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Row(Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.sweepGradient(
                                    listOf(
                                        Color(theme.seeds.primary),
                                        Color(theme.seeds.secondary),
                                        Color(theme.seeds.tertiary),
                                        Color(theme.seeds.primary),
                                    ),
                                ),
                            ),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(theme.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            if (active) "In use — tap to follow covers again" else "Tap to use",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = {
                        onUpdate { s -> s.copy(savedThemes = s.savedThemes.filterIndexed { i, _ -> i != index }) }
                    }) {
                        Icon(Icons.Rounded.Delete, "Delete theme", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

/** Fallback accent: presets plus a hue slider. */
@Composable
fun AccentPicker(settings: AppearanceSettings, onUpdate: SettingsUpdate) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ACCENT_PRESETS.forEach { preset ->
                ColorDot(
                    Color(preset),
                    size = 36.dp,
                    selected = settings.customSeed == preset,
                    onClick = { onUpdate { it.copy(customSeed = preset) } },
                )
            }
        }
        var hue by remember(settings.customSeed) { mutableFloatStateOf(ColorTools.hue(settings.customSeed)) }
        Box(
            Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Brush.horizontalGradient((0..6).map { Color.hsl(it * 60f % 360f, 0.7f, 0.55f) })),
        )
        Slider(
            value = hue,
            onValueChange = { hue = it },
            valueRange = 0f..359f,
            onValueChangeFinished = { onUpdate { it.copy(customSeed = ColorTools.fromHue(hue)) } },
        )
    }
}
