package com.azra.player.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.ColorUtils
import kotlin.math.hypot

private object Lab {
    fun of(color: Int): DoubleArray = DoubleArray(3).also { ColorUtils.colorToLAB(color, it) }

    /** True if the Lab color can be shown on an sRGB screen without clipping. */
    fun inGamut(l: Double, a: Double, b: Double): Boolean {
        val xyz = DoubleArray(3)
        ColorUtils.LABToXYZ(l, a, b, xyz)
        val x = xyz[0] / 100.0
        val y = xyz[1] / 100.0
        val z = xyz[2] / 100.0
        val r = 3.2404542 * x - 1.5371385 * y - 0.4985314 * z
        val g = -0.9692660 * x + 1.8760108 * y + 0.0415560 * z
        val bl = 0.0556434 * x - 0.2040259 * y + 1.0572252 * z
        val lo = -0.002
        val hi = 1.002
        return r in lo..hi && g in lo..hi && bl in lo..hi
    }
}

fun chromaOf(color: Int): Double {
    val lab = Lab.of(color)
    return hypot(lab[1], lab[2])
}

/**
 * One hue at every lightness ("tone" 0 = black, 100 = white), like Material You's
 * tonal palettes. Tones are perceptual Lab lightness, so tone 80 is equally light
 * whether the cover is yellow or blue, which keeps text readable on any cover.
 */
class TonalPalette(seed: Int, private val chroma: Double) {
    private val dirA: Double
    private val dirB: Double
    private val cache = HashMap<Int, Color>()

    init {
        val lab = Lab.of(seed)
        val c = hypot(lab[1], lab[2])
        if (c < 0.5) {
            dirA = 0.0
            dirB = 0.0
        } else {
            dirA = lab[1] / c
            dirB = lab[2] / c
        }
    }

    fun tone(t: Int): Color = cache.getOrPut(t) { Color(solve(t.toDouble())) }

    private fun solve(l: Double): Int {
        if (l >= 100.0) return android.graphics.Color.WHITE
        if (l <= 0.0) return android.graphics.Color.BLACK
        if (Lab.inGamut(l, dirA * chroma, dirB * chroma)) return ColorUtils.LABToColor(l, dirA * chroma, dirB * chroma)
        // Keep hue and lightness, lower the chroma until it fits on screen.
        var lo = 0.0
        var hi = chroma
        repeat(16) {
            val mid = (lo + hi) / 2
            if (Lab.inGamut(l, dirA * mid, dirB * mid)) lo = mid else hi = mid
        }
        return ColorUtils.LABToColor(l, dirA * lo, dirB * lo)
    }
}

object SchemeFactory {

    fun create(
        seeds: ThemeSeeds,
        dark: Boolean,
        amoled: Boolean,
        style: PaletteStyle,
        intensity: Float,
        highContrast: Boolean,
    ): ColorScheme {
        val c1 = chromaOf(seeds.primary)
        val c2 = chromaOf(seeds.secondary)
        val c3 = chromaOf(seeds.tertiary)
        val k = intensity.coerceIn(0f, 1f).toDouble()

        val (pc, sc, tc) = when (style) {
            PaletteStyle.Vibrant -> Triple((c1 * 1.25).coerceAtMost(95.0), (c2 * 1.1).coerceAtMost(70.0), (c3 * 1.1).coerceAtMost(70.0))
            PaletteStyle.Muted -> Triple((c1 * 0.65).coerceAtMost(32.0), (c2 * 0.5).coerceAtMost(24.0), (c3 * 0.5).coerceAtMost(24.0))
            PaletteStyle.Dominant -> Triple(c1, (c2 * 0.9).coerceAtMost(60.0), (c3 * 0.9).coerceAtMost(60.0))
            PaletteStyle.Pastel -> Triple((c1 * 0.75).coerceAtMost(42.0), (c2 * 0.6).coerceAtMost(32.0), (c3 * 0.6).coerceAtMost(32.0))
            PaletteStyle.Mono -> Triple(c1.coerceAtMost(6.0), 0.0, c3.coerceAtMost(4.0))
        }
        // Neutral surfaces: the intensity slider decides how much of the cover bleeds in.
        val nc = if (style == PaletteStyle.Mono) 0.0 else (c1 * 0.35 * k).coerceAtMost(3.0 + 15.0 * k)
        val nvc = if (style == PaletteStyle.Mono) 0.0 else (nc * 1.4).coerceAtMost(22.0)

        val p = TonalPalette(seeds.primary, pc)
        val s = TonalPalette(seeds.secondary, sc)
        val t = TonalPalette(seeds.tertiary, tc)
        val n = TonalPalette(seeds.primary, nc)
        val nv = TonalPalette(seeds.primary, nvc)
        return if (dark) dark(p, s, t, n, nv, amoled, highContrast) else light(p, s, t, n, nv, highContrast)
    }

    private fun dark(
        p: TonalPalette, s: TonalPalette, t: TonalPalette, n: TonalPalette, nv: TonalPalette,
        amoled: Boolean, hc: Boolean,
    ): ColorScheme {
        val bg = if (amoled) Color.Black else n.tone(6)
        val on = n.tone(if (hc) 98 else 90)
        val onVariant = nv.tone(if (hc) 90 else 80)
        return darkColorScheme(
            primary = p.tone(if (hc) 85 else 80),
            onPrimary = p.tone(if (hc) 10 else 20),
            primaryContainer = p.tone(30),
            onPrimaryContainer = p.tone(if (hc) 98 else 90),
            inversePrimary = p.tone(40),
            secondary = s.tone(80),
            onSecondary = s.tone(20),
            secondaryContainer = s.tone(30),
            onSecondaryContainer = s.tone(90),
            tertiary = t.tone(80),
            onTertiary = t.tone(20),
            tertiaryContainer = t.tone(30),
            onTertiaryContainer = t.tone(90),
            background = bg,
            onBackground = on,
            surface = bg,
            onSurface = on,
            surfaceVariant = nv.tone(30),
            onSurfaceVariant = onVariant,
            surfaceTint = p.tone(80),
            inverseSurface = n.tone(90),
            inverseOnSurface = n.tone(20),
            outline = nv.tone(if (hc) 75 else 60),
            outlineVariant = nv.tone(30),
            scrim = Color.Black,
            surfaceBright = n.tone(24),
            surfaceDim = bg,
            surfaceContainerLowest = if (amoled) Color.Black else n.tone(4),
            surfaceContainerLow = n.tone(if (amoled) 6 else 10),
            surfaceContainer = n.tone(if (amoled) 9 else 12),
            surfaceContainerHigh = n.tone(if (amoled) 13 else 17),
            surfaceContainerHighest = n.tone(if (amoled) 17 else 22),
        )
    }

    private fun light(
        p: TonalPalette, s: TonalPalette, t: TonalPalette, n: TonalPalette, nv: TonalPalette,
        hc: Boolean,
    ): ColorScheme {
        val bg = n.tone(98)
        val on = n.tone(if (hc) 2 else 10)
        return lightColorScheme(
            primary = p.tone(if (hc) 30 else 40),
            onPrimary = p.tone(100),
            primaryContainer = p.tone(90),
            onPrimaryContainer = p.tone(if (hc) 5 else 10),
            inversePrimary = p.tone(80),
            secondary = s.tone(40),
            onSecondary = s.tone(100),
            secondaryContainer = s.tone(90),
            onSecondaryContainer = s.tone(10),
            tertiary = t.tone(40),
            onTertiary = t.tone(100),
            tertiaryContainer = t.tone(90),
            onTertiaryContainer = t.tone(10),
            background = bg,
            onBackground = on,
            surface = bg,
            onSurface = on,
            surfaceVariant = nv.tone(90),
            onSurfaceVariant = nv.tone(if (hc) 20 else 30),
            surfaceTint = p.tone(40),
            inverseSurface = n.tone(20),
            inverseOnSurface = n.tone(95),
            outline = nv.tone(if (hc) 35 else 50),
            outlineVariant = nv.tone(80),
            scrim = Color.Black,
            surfaceBright = bg,
            surfaceDim = n.tone(87),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = n.tone(96),
            surfaceContainer = n.tone(94),
            surfaceContainerHigh = n.tone(92),
            surfaceContainerHighest = n.tone(90),
        )
    }
}
