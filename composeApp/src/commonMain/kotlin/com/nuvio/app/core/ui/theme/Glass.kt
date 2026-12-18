package com.nuvio.app.core.ui.theme

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.nuvio.app.core.ui.glass.LiquidGlassBackdropHost
import com.nuvio.app.core.ui.glass.LocalLiquidGlassBackdrop
import com.nuvio.app.core.ui.glass.isLiquidGlassAvailable
import com.nuvio.app.core.ui.rememberArtworkDominantColor

/** iOS « Liquid Glass » look of the title and links screens. */
object Glass {
    /** Accent used when no colour can be read from the artwork. */
    val DefaultAccent = Color(0xFFD04A8A)
    val CornerRadius = 22.dp
    val ScreenPadding = 20.dp
    val MinTouchTarget = 44.dp
    val TextSecondary = Color.White.copy(alpha = 0.65f)
    val TextTertiary = Color.White.copy(alpha = 0.55f)
    val Divider = Color.White.copy(alpha = 0.12f)

    val ImdbColor = Color(0xFFF5C518)
    val TmdbColor = Color(0xFF5FD0E6)
    val KitsuColor = Color(0xFFFF6B6B)
    val MalColor = Color(0xFF8FA8FF)
}

/** The artwork's dominant colour (kmpalette), #D04A8A when none is found. */
@Composable
fun rememberGlassAccent(artworkUrl: String?): Color =
    rememberArtworkDominantColor(url = artworkUrl, enabled = !artworkUrl.isNullOrBlank()) ?: Glass.DefaultAccent

/** A lighter version of the accent, for text links (« Afficher plus »). */
fun Color.glassAccentLight(): Color = Color(
    red = red + (1f - red) * 0.45f,
    green = green + (1f - green) * 0.45f,
    blue = blue + (1f - blue) * 0.45f,
)

/** Fill at 160° (top, slightly left, to bottom right): white 16 % to 5 %, or the accent 55 % to 45 %. */
private fun DrawScope.drawGlassFill(tint: Color?) {
    val colors = if (tint != null) {
        listOf(tint.copy(alpha = 0.55f), tint.copy(alpha = 0.45f))
    } else {
        listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.05f))
    }
    drawRect(brush = glassBrush(colors, size))
}

private fun glassBrush(colors: List<Color>, size: Size): Brush {
    // 160° in CSS terms: direction (sin 160°, -cos 160°) = (0.34, 0.94).
    val dx = 0.342f
    val dy = 0.940f
    val half = (kotlin.math.abs(size.width * dx) + kotlin.math.abs(size.height * dy)) / 2f
    val center = Offset(size.width / 2f, size.height / 2f)
    return Brush.linearGradient(
        colors = colors,
        start = Offset(center.x - dx * half, center.y - dy * half),
        end = Offset(center.x + dx * half, center.y + dy * half),
    )
}

/**
 * Glass surface: 160° white gradient (or the accent with [tint]), 0.5 dp white 28 % edge, 1 dp
 * white 35 % rim on top, black 35 % shadow, and the screen behind blurred by 24 dp through Kyant
 * Backdrop when the screen provides one ([LocalLiquidGlassBackdrop]). Without it, the gradient alone.
 */
@Composable
fun Modifier.glass(shape: Shape, tint: Color? = null): Modifier {
    val backdrop = LocalLiquidGlassBackdrop.current
    val ready = backdrop != null && ((backdrop as? LiquidGlassBackdropHost)?.isReady ?: true) &&
        isLiquidGlassAvailable()
    // Built on a fresh Modifier: chaining on `this` would repeat the padding and size given before.
    val surface = if (ready) {
        Modifier.drawBackdrop(
            backdrop = backdrop!!,
            shape = { shape },
            effects = { blur(24.dp.toPx()) },
            onDrawSurface = { drawGlassFill(tint) },
        )
    } else {
        Modifier.clip(shape).drawBehind { drawGlassFill(tint) }
    }
    return this
        .shadow(
            elevation = 8.dp,
            shape = shape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = 0.35f),
            spotColor = Color.Black.copy(alpha = 0.35f),
        )
        .then(surface)
        .border(0.5.dp, Color.White.copy(alpha = 0.28f), shape)
        // Top rim: a light line fading out within the first few dp.
        .border(
            width = 1.dp,
            brush = Brush.verticalGradient(
                0f to Color.White.copy(alpha = 0.35f),
                0.18f to Color.Transparent,
                1f to Color.Transparent,
            ),
            shape = shape,
        )
}

/** Round 44 dp glass button over the artwork (back, refresh…). */
@Composable
fun GlassCircleButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(Glass.MinTouchTarget)
            .glass(CircleShape)
            .clip(CircleShape)
            .clickable(onClick = onClick, role = Role.Button),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = Color.White, modifier = Modifier.size(22.dp))
    }
}
