package com.example.ui.theme

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.model.AccentMode
import com.example.data.model.AnimationMode
import com.example.data.model.AppSettings
import com.example.data.model.ThemePreference

@Immutable
data class GlassTokens(
    val isDark: Boolean,
    val baseFill: Color,
    val elevatedFill: Color,
    val pillFill: Color,
    val activePillFill: Color,
    val specularTop: Color,
    val specularBottom: Color,
    val subtleDivider: Color,
    val accentGlow: Color,
    val ambientPrimary: Color,
    val ambientSecondary: Color,
    val ambientTertiary: Color,
    val scrim: Color,
    val blurDp: Float = 16f,
    val frostAmount: Float = 0.50f,
)

val LocalGlassTokens = compositionLocalOf {
    GlassTokens(
        isDark = true,
        baseFill = Color.White.copy(alpha = 0.08f),
        elevatedFill = Color.White.copy(alpha = 0.13f),
        pillFill = Color.White.copy(alpha = 0.10f),
        activePillFill = Color.White.copy(alpha = 0.24f),
        specularTop = Color.White.copy(alpha = 0.30f),
        specularBottom = Color.White.copy(alpha = 0.06f),
        subtleDivider = Color.White.copy(alpha = 0.12f),
        accentGlow = DarkPrimary,
        ambientPrimary = AmbientPalette.DefaultDark.primary,
        ambientSecondary = AmbientPalette.DefaultDark.secondary,
        ambientTertiary = AmbientPalette.DefaultDark.tertiary,
        scrim = Color(0xFF060911).copy(alpha = 0.65f),
    )
}

val LocalReducedMotion = compositionLocalOf { false }
val LocalAnimationMode = compositionLocalOf { AnimationMode.FULL }

private val KiraDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = Color(0xFF051923),
    primaryContainer = Color(0xFF153B4A),
    onPrimaryContainer = Color(0xFFBDF5FF),
    secondary = DarkSecondary,
    onSecondary = Color(0xFF1E1338),
    secondaryContainer = Color(0xFF332757),
    onSecondaryContainer = Color(0xFFECE5FF),
    tertiary = DarkTertiary,
    onTertiary = Color(0xFF3D0E26),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = Color.White.copy(alpha = 0.14f),
    error = DarkError,
    onError = Color(0xFF2B0808),
)

private val KiraLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF0C4A6E),
    secondary = LightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = Color(0xFF4C1D95),
    tertiary = LightTertiary,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = Color(0xFF0F172A).copy(alpha = 0.12f),
    error = LightError,
    onError = Color.White,
)

private val KiraShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp),
)

@Composable
fun rememberSystemReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        val scale = try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            )
        } catch (_: Exception) {
            1f
        }
        scale == 0f
    }
}

@Composable
fun KiraMusicTheme(
    settings: AppSettings = AppSettings(),
    ambientPalette: AmbientPalette? = null,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (settings.themePreference) {
        ThemePreference.SYSTEM -> systemDark
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }
    val systemReduced = rememberSystemReducedMotion()
    val effectiveAnimationMode = when {
        settings.animationMode == AnimationMode.OFF -> AnimationMode.OFF
        settings.animationMode == AnimationMode.REDUCED || systemReduced -> AnimationMode.REDUCED
        else -> AnimationMode.FULL
    }
    val reducedMotion = effectiveAnimationMode != AnimationMode.FULL

    val targetPalette = ambientPalette
        ?: if (isDark) AmbientPalette.DefaultDark else AmbientPalette.DefaultLight

    val crossfadeDuration = when (effectiveAnimationMode) {
        AnimationMode.OFF -> 0
        AnimationMode.REDUCED -> 140
        AnimationMode.FULL -> 900
    }
    val animPrimary by animateColorAsState(
        targetValue = targetPalette.primary,
        animationSpec = tween(durationMillis = crossfadeDuration),
        label = "ambientPrimary",
    )
    val animSecondary by animateColorAsState(
        targetValue = targetPalette.secondary,
        animationSpec = tween(durationMillis = crossfadeDuration),
        label = "ambientSecondary",
    )
    val animTertiary by animateColorAsState(
        targetValue = targetPalette.tertiary,
        animationSpec = tween(durationMillis = crossfadeDuration),
        label = "ambientTertiary",
    )

    val customColor = Color(settings.customAccentArgb.toInt()).copy(alpha = 1f)
    val baseAccent = when (settings.accentMode) {
        AccentMode.CUSTOM -> {
            if (isDark) {
                Color(
                    red = (customColor.red * 0.85f + 0.15f).coerceIn(0f, 1f),
                    green = (customColor.green * 0.85f + 0.15f).coerceIn(0f, 1f),
                    blue = (customColor.blue * 0.85f + 0.15f).coerceIn(0f, 1f),
                    alpha = 1f,
                )
            } else {
                Color(
                    red = (customColor.red * 0.62f).coerceIn(0f, 1f),
                    green = (customColor.green * 0.62f).coerceIn(0f, 1f),
                    blue = (customColor.blue * 0.62f).coerceIn(0f, 1f),
                    alpha = 1f,
                )
            }
        }
        AccentMode.ALBUM_ART -> {
            if (isDark) {
                Color(
                    red = (animPrimary.red * 0.55f + 0.45f).coerceIn(0f, 1f),
                    green = (animPrimary.green * 0.55f + 0.45f).coerceIn(0f, 1f),
                    blue = (animPrimary.blue * 0.55f + 0.45f).coerceIn(0f, 1f),
                    alpha = 1f,
                )
            } else {
                Color(
                    red = (animPrimary.red * 0.58f).coerceIn(0f, 1f),
                    green = (animPrimary.green * 0.58f).coerceIn(0f, 1f),
                    blue = (animPrimary.blue * 0.58f).coerceIn(0f, 1f),
                    alpha = 1f,
                )
            }
        }
    }

    val colorScheme = if (isDark) {
        KiraDarkColorScheme.copy(primary = baseAccent)
    } else {
        KiraLightColorScheme.copy(primary = baseAccent)
    }

    // Map user's frost/transparency slider (0..1) directly to glass panel alpha tokens
    val frost = settings.glassTransparency.coerceIn(0f, 1f)
    val glassTokens = if (isDark) {
        val baseAlpha = 0.04f + frost * 0.14f      // 0.04 .. 0.18
        val elevatedAlpha = 0.08f + frost * 0.18f  // 0.08 .. 0.26
        val pillAlpha = 0.06f + frost * 0.16f      // 0.06 .. 0.22
        GlassTokens(
            isDark = true,
            baseFill = Color.White.copy(alpha = baseAlpha),
            elevatedFill = Color.White.copy(alpha = elevatedAlpha),
            pillFill = Color.White.copy(alpha = pillAlpha),
            activePillFill = Color(0xFF0C1220).copy(alpha = 0.48f),
            specularTop = Color.White.copy(alpha = 0.24f + frost * 0.22f),
            specularBottom = Color.White.copy(alpha = 0.05f + frost * 0.05f),
            subtleDivider = Color.White.copy(alpha = 0.10f + frost * 0.08f),
            accentGlow = baseAccent.copy(alpha = 1f),
            ambientPrimary = animPrimary,
            ambientSecondary = animSecondary,
            ambientTertiary = animTertiary,
            scrim = Color(0xFF060911).copy(alpha = 0.72f),
            blurDp = settings.glassBlurDp,
            frostAmount = frost,
        )
    } else {
        val baseAlpha = 0.34f + frost * 0.50f      // 0.34 .. 0.84
        val elevatedAlpha = 0.48f + frost * 0.44f  // 0.48 .. 0.92
        val pillAlpha = 0.28f + frost * 0.52f      // 0.28 .. 0.80
        GlassTokens(
            isDark = false,
            baseFill = Color.White.copy(alpha = baseAlpha),
            elevatedFill = Color.White.copy(alpha = elevatedAlpha),
            pillFill = Color.White.copy(alpha = pillAlpha),
            activePillFill = Color.White.copy(alpha = 0.88f),
            specularTop = Color.White.copy(alpha = 0.76f + frost * 0.22f),
            specularBottom = Color(0xFF1E293B).copy(alpha = 0.08f + frost * 0.06f),
            subtleDivider = Color(0xFF0F172A).copy(alpha = 0.08f + frost * 0.06f),
            accentGlow = baseAccent.copy(alpha = 1f),
            ambientPrimary = animPrimary,
            ambientSecondary = animSecondary,
            ambientTertiary = animTertiary,
            scrim = Color(0xFFF1F5FC).copy(alpha = 0.65f),
            blurDp = settings.glassBlurDp,
            frostAmount = frost,
        )
    }

    val view = androidx.compose.ui.platform.LocalView.current
    if (!view.isInEditMode) {
        LaunchedEffect(isDark) {
            val window = (view.context as? android.app.Activity)?.window ?: return@LaunchedEffect
            androidx.core.view.WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !isDark
                isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(
        LocalGlassTokens provides glassTokens,
        LocalReducedMotion provides reducedMotion,
        LocalAnimationMode provides effectiveAnimationMode,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KiraTypography,
            shapes = KiraShapes,
            content = content,
        )
    }
}
