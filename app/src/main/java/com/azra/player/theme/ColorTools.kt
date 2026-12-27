package com.azra.player.theme

import androidx.core.graphics.ColorUtils
import kotlin.math.abs

object ColorTools {
    private fun hsl(color: Int): FloatArray = FloatArray(3).also { ColorUtils.colorToHSL(color, it) }

    fun saturation(color: Int): Float = hsl(color)[1]

    fun hueDistance(a: Int, b: Int): Float {
        val d = abs(hsl(a)[0] - hsl(b)[0])
        return if (d > 180f) 360f - d else d
    }

    fun shiftHue(color: Int, degrees: Float): Int {
        val h = hsl(color)
        h[0] = ((h[0] + degrees) % 360f + 360f) % 360f
        return ColorUtils.HSLToColor(h)
    }

    /** Perceptual distance between two colors (CIE76 in Lab). */
    fun distance(a: Int, b: Int): Double {
        val la = DoubleArray(3).also { ColorUtils.colorToLAB(a, it) }
        val lb = DoubleArray(3).also { ColorUtils.colorToLAB(b, it) }
        return ColorUtils.distanceEuclidean(la, lb)
    }

    fun fromHue(hue: Float, saturation: Float = 0.7f, lightness: Float = 0.55f): Int =
        ColorUtils.HSLToColor(floatArrayOf(hue, saturation, lightness))

    fun hue(color: Int): Float = hsl(color)[0]
}
