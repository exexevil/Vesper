package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.SurfaceStyle
import com.example.ui.theme.VesperBase
import com.example.ui.theme.VesperTheme

/**
 * Lightweight glass-inspired surface: translucent layered fill + subtle hairline border.
 * Intentionally avoids full-screen real-time blur so scrolling stays smooth on mid/low-end phones.
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    elevated: Boolean = false,
    alphaOverride: Float? = null,
    borderColor: Color? = null,
    borderWidth: Dp = 0.75.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val tokens = VesperTheme.tokens
    val resolvedShape = shape ?: RoundedCornerShape(tokens.cardCorner)
    val baseFill = if (elevated) tokens.glassFillElevated else tokens.glassFill
    val fill = if (alphaOverride != null) {
        val alpha = if (tokens.settings.surfaceStyle == SurfaceStyle.SOLID) 1f else alphaOverride
        baseFill.copy(alpha = alpha.coerceIn(0.32f, 0.99f))
    } else {
        baseFill
    }
    val stroke = borderColor ?: tokens.hairline

    Box(
        modifier = modifier
            .clip(resolvedShape)
            .background(fill, resolvedShape)
            .border(BorderStroke(borderWidth, stroke), resolvedShape),
        content = content,
    )
}

/**
 * Calm, subtle layered background canvas behind library screens.
 * Uses a static tonal gradient so library scrolling never pays shader or animation costs.
 */
@Composable
fun VesperBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val tokens = VesperTheme.tokens
    val subtleTopWash = if (tokens.ambientEnabled && tokens.settings.dynamicArtworkColors) {
        tokens.accentSecondary.copy(alpha = 0.24f)
    } else {
        Color(0xFF151923)
    }
    Box(
        modifier = modifier.background(
            Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to subtleTopWash,
                    0.35f to VesperBase,
                    1.0f to VesperBase,
                ),
            ),
        ),
        content = content,
    )
}
