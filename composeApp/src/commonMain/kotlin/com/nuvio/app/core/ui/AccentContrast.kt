package com.nuvio.app.core.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Thumb of a switch that is on, drawn over the accent: white, except over a light accent (the
 * « Blanc » theme), where a white thumb on a white track could not be seen.
 */
fun checkedSwitchThumbColor(accent: Color): Color =
    if (accent.alpha > 0.8f && accent.luminance() > 0.6f) Color(0xFF111111) else Color.White

/** Text and icons drawn over the accent: dark over a light accent (« Blanc »), else white. */
fun contentOnAccent(accent: Color): Color =
    // A translucent accent (« Liquid glass ») lets the dark screen through: white stays readable.
    if (accent.alpha > 0.8f && accent.luminance() > 0.6f) Color(0xFF111111) else Color.White
