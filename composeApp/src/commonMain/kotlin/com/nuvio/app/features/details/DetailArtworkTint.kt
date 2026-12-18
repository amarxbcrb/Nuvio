package com.nuvio.app.features.details

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Colour taken from the title's artwork, for the « Liquid glass » accent: the play button and the
 * page background follow the film or series instead of a fixed colour. Null: no artwork colour.
 */
internal val LocalDetailArtworkTint = staticCompositionLocalOf<Color?> { null }

/** The artwork colour made usable behind white text: not too dark, not too pale. */
internal fun Color.asGlassTint(): Color {
    val max = maxOf(red, green, blue)
    if (max <= 0.01f) return Color(0xFF3A3A40)
    // Brings the brightest channel to 0.62 so dark and pale artworks give the same strength.
    val scale = 0.62f / max
    return Color(
        red = (red * scale).coerceIn(0f, 1f),
        green = (green * scale).coerceIn(0f, 1f),
        blue = (blue * scale).coerceIn(0f, 1f),
    )
}
