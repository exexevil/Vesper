package com.example.ui.theme

import android.provider.Settings
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.AccentPreset
import com.example.domain.model.AppSettings
import com.example.domain.model.PaletteAccent
import com.example.domain.model.SurfaceStyle

@Immutable
data class VesperTokens(
    val settings: AppSettings,
    val accent: Color,
    val accentSecondary: Color,
    val accentTertiary: Color,
    val glassFill: Color,
    val glassFillElevated: Color,
    val hairline: Color,
    val cardCorner: Dp,
    val artworkCorner: Dp,
    val spacingUnit: Dp,
    val reduceMotion: Boolean,
    val ambientEnabled: Boolean,
)

val LocalVesperTokens = staticCompositionLocalOf {
    VesperTokens(
        settings = AppSettings(),
        accent = VesperDefaultAccent,
        accentSecondary = Color(0xFF1F2A3A),
        accentTertiary = Color(0xFF111319),
        glassFill = VesperSurface.copy(alpha = 0.72f),
        glassFillElevated = VesperSurfaceElevated.copy(alpha = 0.82f),
        hairline = VesperHairline,
        cardCorner = 18.dp,
        artworkCorner = 14.dp,
        spacingUnit = 16.dp,
        reduceMotion = false,
        ambientEnabled = true,
    )
}

object VesperTheme {
    val tokens: VesperTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalVesperTokens.current
}

@Composable
fun VesperAppTheme(
    settings: AppSettings,
    dynamicPalette: PaletteAccent?,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val systemAnimatorScale = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1.0f,
            )
        }.getOrDefault(1.0f)
    }

    val reduceMotion = settings.reduceAnimations || systemAnimatorScale == 0f
    val ambientEnabled = !settings.disableAmbientEffects && settings.playerAmbientTint

    val useDynamicAccent = (settings.accentPreset == AccentPreset.FROM_ARTWORK && dynamicPalette != null) ||
        (settings.dynamicArtworkColors && dynamicPalette != null && settings.accentPreset == AccentPreset.FROM_ARTWORK)

    val accentColor = remember(settings.accentPreset, dynamicPalette, useDynamicAccent) {
        if (useDynamicAccent && dynamicPalette != null) {
            Color(dynamicPalette.primaryArgb)
        } else {
            Color(settings.accentPreset.argb)
        }
    }

    val secondaryWash = remember(dynamicPalette, settings.dynamicArtworkColors, settings.disableAmbientEffects) {
        if (settings.dynamicArtworkColors && !settings.disableAmbientEffects && dynamicPalette != null) {
            Color(dynamicPalette.secondaryArgb)
        } else {
            Color(0xFF1A2230)
        }
    }

    val tertiaryWash = remember(dynamicPalette, settings.dynamicArtworkColors, settings.disableAmbientEffects) {
        if (settings.dynamicArtworkColors && !settings.disableAmbientEffects && dynamicPalette != null) {
            Color(dynamicPalette.tertiaryArgb)
        } else {
            Color(0xFF101217)
        }
    }

    val panelAlpha = if (settings.surfaceStyle == SurfaceStyle.SOLID) {
        1.0f
    } else {
        // Keep translucent surfaces high-contrast and legible.
        settings.glassIntensity.coerceIn(0.42f, 0.96f)
    }

    val tokens = remember(settings, accentColor, secondaryWash, tertiaryWash, panelAlpha, reduceMotion, ambientEnabled) {
        VesperTokens(
            settings = settings,
            accent = accentColor,
            accentSecondary = secondaryWash,
            accentTertiary = tertiaryWash,
            glassFill = VesperSurface.copy(alpha = panelAlpha),
            glassFillElevated = VesperSurfaceElevated.copy(alpha = (panelAlpha + 0.08f).coerceAtMost(0.98f)),
            hairline = if (settings.surfaceStyle == SurfaceStyle.TRANSLUCENT) VesperHairlineStrong else VesperHairline,
            cardCorner = settings.cardCornerRadiusDp.dp,
            artworkCorner = settings.artworkCornerRadiusDp.dp,
            spacingUnit = (16f * settings.density.spacingMultiplier).dp,
            reduceMotion = reduceMotion,
            ambientEnabled = ambientEnabled,
        )
    }

    val colorScheme = remember(accentColor) {
        darkColorScheme(
            primary = accentColor,
            onPrimary = Color(0xFF0A0D12),
            primaryContainer = accentColor.copy(alpha = 0.2f),
            onPrimaryContainer = VesperOnSurface,
            secondary = VesperOnSurfaceMuted,
            onSecondary = Color(0xFF0E0F12),
            secondaryContainer = VesperSurfaceElevated,
            onSecondaryContainer = VesperOnSurface,
            tertiary = VesperSuccess,
            background = VesperBase,
            onBackground = VesperOnSurface,
            surface = VesperSurface,
            onSurface = VesperOnSurface,
            surfaceVariant = VesperSurfaceElevated,
            onSurfaceVariant = VesperOnSurfaceMuted,
            surfaceContainerLowest = VesperBase,
            surfaceContainerLow = VesperSurface,
            surfaceContainer = VesperSurfaceElevated,
            surfaceContainerHigh = VesperSurfaceHigh,
            surfaceContainerHighest = Color(0xFF2B303C),
            outline = VesperHairlineStrong,
            outlineVariant = VesperHairline,
            error = VesperError,
            onError = Color(0xFF1A0909),
        )
    }

    val typography = remember(settings.textScale) {
        buildVesperTypography(settings.textScale.multiplier)
    }

    val shapes = remember(settings.cardCornerRadiusDp) {
        Shapes(
            small = RoundedCornerShape((settings.cardCornerRadiusDp * 0.6f).dp),
            medium = RoundedCornerShape(settings.cardCornerRadiusDp.dp),
            large = RoundedCornerShape((settings.cardCornerRadiusDp * 1.25f).coerceAtMost(28f).dp),
        )
    }

    CompositionLocalProvider(LocalVesperTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content,
        )
    }
}
