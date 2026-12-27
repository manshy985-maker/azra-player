package com.azra.player.theme

import android.graphics.Bitmap
import androidx.palette.graphics.Palette

/** The colors found in one album cover. */
data class AlbumColors(
    val vibrant: Int?,
    val lightVibrant: Int?,
    val darkVibrant: Int?,
    val muted: Int?,
    val lightMuted: Int?,
    val darkMuted: Int?,
    val dominant: Int,
    /** Distinct colors in the cover, most common first. Shown so the user can pick one. */
    val swatches: List<Int>,
) {
    fun seedFor(style: PaletteStyle): Int = when (style) {
        PaletteStyle.Vibrant -> vibrant ?: lightVibrant ?: darkVibrant ?: dominant
        PaletteStyle.Muted -> muted ?: darkMuted ?: lightMuted ?: dominant
        PaletteStyle.Dominant, PaletteStyle.Mono -> dominant
        PaletteStyle.Pastel -> lightVibrant ?: lightMuted ?: vibrant ?: dominant
    }

    /**
     * Primary comes from the chosen style (or the user's pick); secondary and tertiary
     * are other colorful hues from the same cover, so the theme feels like the artwork
     * rather than one flat tint.
     */
    fun seedsFor(style: PaletteStyle, primaryOverride: Int? = null): ThemeSeeds {
        val primary = primaryOverride ?: seedFor(style)
        val colorful = (listOfNotNull(vibrant, darkVibrant, lightVibrant, muted, darkMuted, lightMuted) + swatches)
            .filter { ColorTools.saturation(it) > 0.18f }
            .distinct()
        val coverSecondary = colorful.firstOrNull { ColorTools.hueDistance(it, primary) > 28f }
        val secondary = coverSecondary ?: ColorTools.shiftHue(primary, 35f)
        // Prefer a third hue from the cover; with a two-color cover, reuse another shade of
        // the cover's second color rather than inventing a hue that is not in the artwork.
        val tertiary = colorful.firstOrNull {
            ColorTools.hueDistance(it, primary) > 28f && ColorTools.hueDistance(it, secondary) > 28f
        } ?: colorful.firstOrNull { it != secondary && ColorTools.hueDistance(it, primary) > 28f }
            ?: coverSecondary
            ?: ColorTools.shiftHue(primary, -60f)
        return ThemeSeeds(primary, secondary, tertiary)
    }

    companion object {
        fun from(bitmap: Bitmap): AlbumColors {
            val palette = Palette.from(bitmap)
                .maximumColorCount(24)
                .resizeBitmapArea(192 * 192)
                .generate()
            val byPopulation = palette.swatches.sortedByDescending { it.population }.map { it.rgb }
            val distinct = ArrayList<Int>()
            for (c in byPopulation) {
                if (distinct.none { ColorTools.distance(it, c) < 16.0 }) distinct += c
            }
            return AlbumColors(
                vibrant = palette.vibrantSwatch?.rgb,
                lightVibrant = palette.lightVibrantSwatch?.rgb,
                darkVibrant = palette.darkVibrantSwatch?.rgb,
                muted = palette.mutedSwatch?.rgb,
                lightMuted = palette.lightMutedSwatch?.rgb,
                darkMuted = palette.darkMutedSwatch?.rgb,
                dominant = palette.dominantSwatch?.rgb ?: byPopulation.firstOrNull() ?: DEFAULT_SEED,
                swatches = distinct.take(10),
            )
        }
    }
}
