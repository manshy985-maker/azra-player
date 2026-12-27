package com.azra.player.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

fun ThemeMode.isDark(systemDark: Boolean): Boolean = when (this) {
    ThemeMode.System -> systemDark
    ThemeMode.Light -> false
    ThemeMode.Dark, ThemeMode.Amoled -> true
}

/** Seeds used when there is no cover to follow. */
fun customSeeds(s: AppearanceSettings): ThemeSeeds = s.lockedSeeds ?: ThemeSeeds(
    s.customSeed,
    ColorTools.shiftHue(s.customSeed, 35f),
    ColorTools.shiftHue(s.customSeed, -60f),
)

/** Seeds for a cover, honouring a locked theme and the user's per-album pick. Null if there is no cover. */
fun albumSeeds(s: AppearanceSettings, colors: AlbumColors?, albumId: Long?): ThemeSeeds? {
    s.lockedSeeds?.let { return it }
    if (colors == null) return null
    return colors.seedsFor(s.paletteStyle, albumId?.let { s.albumOverrides[it] })
}

/** Builds the scheme for these seeds and fades smoothly from the previous one. */
@Composable
fun rememberColorScheme(seeds: ThemeSeeds, settings: AppearanceSettings): ColorScheme {
    val dark = settings.themeMode.isDark(isSystemInDarkTheme())
    val target = remember(seeds, dark, settings.themeMode, settings.paletteStyle, settings.intensity, settings.highContrast) {
        SchemeFactory.create(
            seeds = seeds,
            dark = dark,
            amoled = settings.themeMode == ThemeMode.Amoled,
            style = settings.paletteStyle,
            intensity = settings.intensity,
            highContrast = settings.highContrast,
        )
    }
    return animateColorScheme(target)
}

@Composable
fun animateColorScheme(target: ColorScheme): ColorScheme {
    val spec = remember { tween<Color>(durationMillis = 900, easing = FastOutSlowInEasing) }
    return target.copy(
        primary = anim(target.primary, spec),
        onPrimary = anim(target.onPrimary, spec),
        primaryContainer = anim(target.primaryContainer, spec),
        onPrimaryContainer = anim(target.onPrimaryContainer, spec),
        inversePrimary = anim(target.inversePrimary, spec),
        secondary = anim(target.secondary, spec),
        onSecondary = anim(target.onSecondary, spec),
        secondaryContainer = anim(target.secondaryContainer, spec),
        onSecondaryContainer = anim(target.onSecondaryContainer, spec),
        tertiary = anim(target.tertiary, spec),
        onTertiary = anim(target.onTertiary, spec),
        tertiaryContainer = anim(target.tertiaryContainer, spec),
        onTertiaryContainer = anim(target.onTertiaryContainer, spec),
        background = anim(target.background, spec),
        onBackground = anim(target.onBackground, spec),
        surface = anim(target.surface, spec),
        onSurface = anim(target.onSurface, spec),
        surfaceVariant = anim(target.surfaceVariant, spec),
        onSurfaceVariant = anim(target.onSurfaceVariant, spec),
        surfaceTint = anim(target.surfaceTint, spec),
        inverseSurface = anim(target.inverseSurface, spec),
        inverseOnSurface = anim(target.inverseOnSurface, spec),
        outline = anim(target.outline, spec),
        outlineVariant = anim(target.outlineVariant, spec),
        surfaceBright = anim(target.surfaceBright, spec),
        surfaceDim = anim(target.surfaceDim, spec),
        surfaceContainerLowest = anim(target.surfaceContainerLowest, spec),
        surfaceContainerLow = anim(target.surfaceContainerLow, spec),
        surfaceContainer = anim(target.surfaceContainer, spec),
        surfaceContainerHigh = anim(target.surfaceContainerHigh, spec),
        surfaceContainerHighest = anim(target.surfaceContainerHighest, spec),
    )
}

@Composable
private fun anim(color: Color, spec: AnimationSpec<Color>): Color =
    animateColorAsState(targetValue = color, animationSpec = spec, label = "scheme").value

val AzraTypography: Typography = Typography().let { t ->
    t.copy(
        headlineLarge = t.headlineLarge.copy(fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp),
        headlineMedium = t.headlineMedium.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.25).sp),
        headlineSmall = t.headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleLarge = t.titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = t.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    )
}
