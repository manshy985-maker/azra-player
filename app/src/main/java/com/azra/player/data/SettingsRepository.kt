package com.azra.player.data

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.azra.player.theme.AppearanceSettings
import com.azra.player.theme.SavedTheme
import com.azra.player.theme.ThemeSeeds
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "azra_settings")

class SettingsRepository(private val context: Context) {

    val settings: Flow<AppearanceSettings> = context.dataStore.data.map { it.toSettings() }

    suspend fun update(transform: (AppearanceSettings) -> AppearanceSettings) {
        context.dataStore.edit { prefs -> prefs.write(transform(prefs.toSettings())) }
    }
}

private object Keys {
    val themeMode = stringPreferencesKey("theme_mode")
    val paletteStyle = stringPreferencesKey("palette_style")
    val intensity = floatPreferencesKey("intensity")
    val background = stringPreferencesKey("background")
    val albumEverywhere = booleanPreferencesKey("album_everywhere")
    val highContrast = booleanPreferencesKey("high_contrast")
    val locked = stringPreferencesKey("locked_seeds")
    val customSeed = intPreferencesKey("custom_seed")
    val artShape = stringPreferencesKey("art_shape")
    val saved = stringPreferencesKey("saved_themes")
    val overrides = stringPreferencesKey("album_overrides")
    val sort = stringPreferencesKey("song_sort")
}

private inline fun <reified T : Enum<T>> String?.toEnum(default: T): T =
    this?.let { name -> enumValues<T>().firstOrNull { it.name == name } } ?: default

private fun encodeSeeds(s: ThemeSeeds) = "${s.primary},${s.secondary},${s.tertiary}"

private fun decodeSeeds(raw: String?): ThemeSeeds? {
    val parts = raw?.split(',')?.mapNotNull { it.trim().toIntOrNull() } ?: return null
    return if (parts.size == 3) ThemeSeeds(parts[0], parts[1], parts[2]) else null
}

private fun Preferences.toSettings(): AppearanceSettings {
    val d = AppearanceSettings()
    return AppearanceSettings(
        themeMode = this[Keys.themeMode].toEnum(d.themeMode),
        paletteStyle = this[Keys.paletteStyle].toEnum(d.paletteStyle),
        intensity = this[Keys.intensity] ?: d.intensity,
        background = this[Keys.background].toEnum(d.background),
        albumColorsEverywhere = this[Keys.albumEverywhere] ?: d.albumColorsEverywhere,
        highContrast = this[Keys.highContrast] ?: d.highContrast,
        lockedSeeds = decodeSeeds(this[Keys.locked]),
        customSeed = this[Keys.customSeed] ?: d.customSeed,
        artShape = this[Keys.artShape].toEnum(d.artShape),
        savedThemes = this[Keys.saved].orEmpty().lines().mapNotNull { line ->
            val tab = line.lastIndexOf('\t')
            if (tab <= 0) return@mapNotNull null
            decodeSeeds(line.substring(tab + 1))?.let { SavedTheme(line.substring(0, tab), it) }
        },
        albumOverrides = this[Keys.overrides].orEmpty().split(';').mapNotNull { entry ->
            val (k, v) = entry.split(':').takeIf { it.size == 2 } ?: return@mapNotNull null
            val id = k.toLongOrNull() ?: return@mapNotNull null
            val color = v.toIntOrNull() ?: return@mapNotNull null
            id to color
        }.toMap(),
        songSort = this[Keys.sort].toEnum(d.songSort),
    )
}

private fun MutablePreferences.write(s: AppearanceSettings) {
    this[Keys.themeMode] = s.themeMode.name
    this[Keys.paletteStyle] = s.paletteStyle.name
    this[Keys.intensity] = s.intensity
    this[Keys.background] = s.background.name
    this[Keys.albumEverywhere] = s.albumColorsEverywhere
    this[Keys.highContrast] = s.highContrast
    val locked = s.lockedSeeds
    if (locked == null) remove(Keys.locked) else this[Keys.locked] = encodeSeeds(locked)
    this[Keys.customSeed] = s.customSeed
    this[Keys.artShape] = s.artShape.name
    this[Keys.saved] = s.savedThemes.joinToString("\n") { t ->
        t.name.replace('\t', ' ').replace('\n', ' ') + "\t" + encodeSeeds(t.seeds)
    }
    this[Keys.overrides] = s.albumOverrides.entries.joinToString(";") { "${it.key}:${it.value}" }
    this[Keys.sort] = s.songSort.name
}
