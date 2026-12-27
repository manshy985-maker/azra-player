package com.azra.player.theme

enum class ThemeMode(val label: String) {
    System("System"), Light("Light"), Dark("Dark"), Amoled("AMOLED black"),
}

/** Which color from the cover leads the theme. */
enum class PaletteStyle(val label: String) {
    Vibrant("Vibrant"), Muted("Muted"), Dominant("Dominant"), Pastel("Pastel"), Mono("Mono"),
}

enum class BackgroundStyle(val label: String) {
    Living("Living colors"), Gradient("Gradient"), Blur("Blurred cover"), Solid("Solid"),
}

enum class ArtShape(val label: String) {
    Rounded("Rounded"), Square("Square"), Vinyl("Spinning vinyl"),
}

enum class SongSort(val label: String) {
    Title("A–Z"), Recent("Recently added"), Artist("Artist"),
}

/** The three colors a full theme is grown from. */
data class ThemeSeeds(val primary: Int, val secondary: Int, val tertiary: Int)

data class SavedTheme(val name: String, val seeds: ThemeSeeds)

data class AppearanceSettings(
    val themeMode: ThemeMode = ThemeMode.Dark,
    val paletteStyle: PaletteStyle = PaletteStyle.Vibrant,
    /** How strongly the cover colors tint backgrounds and surfaces, 0..1. */
    val intensity: Float = 0.6f,
    val background: BackgroundStyle = BackgroundStyle.Living,
    /** When false, only the Now Playing screen follows the cover. */
    val albumColorsEverywhere: Boolean = true,
    val highContrast: Boolean = false,
    /** When set, these colors are used for every song. */
    val lockedSeeds: ThemeSeeds? = null,
    /** Accent used when there is no cover art or album colors are off. */
    val customSeed: Int = DEFAULT_SEED,
    val artShape: ArtShape = ArtShape.Rounded,
    val savedThemes: List<SavedTheme> = emptyList(),
    /** Color the user picked by hand from a given album's cover. */
    val albumOverrides: Map<Long, Int> = emptyMap(),
    val songSort: SongSort = SongSort.Title,
)

const val DEFAULT_SEED: Int = 0xFF7C5CFF.toInt()

val ACCENT_PRESETS: List<Int> = listOf(
    0xFF7C5CFF, 0xFF3D7BFF, 0xFF00A6C8, 0xFF13B38B, 0xFF6CC24A, 0xFFE8C547,
    0xFFFF9F43, 0xFFFF5E57, 0xFFE84393, 0xFFB15CFF, 0xFF8D6E63, 0xFF90A4AE,
).map { it.toInt() }
