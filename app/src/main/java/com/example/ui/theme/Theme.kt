package com.example.ui.theme

import android.provider.Settings
import android.view.HapticFeedbackConstants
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.example.data.model.AccentMode
import com.example.data.model.AnimationMode
import com.example.data.model.AppSettings
import com.example.data.model.GlassStyle
import com.example.data.model.PaletteStyle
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
    val materialLook: Boolean = false,
    val pureBlack: Boolean = false,
    val glassStyle: GlassStyle = GlassStyle.LIQUID_GLASS,
    val miniPlayerTint: Boolean = true,
    val frostedTopEdge: Boolean = true,
    val solidSystemBars: Boolean = false,
    val liteMode: Boolean = false,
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
val LocalHapticStrength = compositionLocalOf { 60 }

/** Returns a real tactile feedback callback scaled to the user's haptic strength setting (0..100). */
@Composable
fun rememberKiraHaptics(): () -> Unit {
    val view = LocalView.current
    val strength = LocalHapticStrength.current
    return remember(view, strength) {
        {
            if (strength > 0) {
                val constant = when {
                    strength >= 75 -> HapticFeedbackConstants.LONG_PRESS
                    strength >= 35 -> HapticFeedbackConstants.VIRTUAL_KEY
                    else -> HapticFeedbackConstants.KEYBOARD_TAP
                }
                view.performHapticFeedback(constant)
            }
        }
    }
}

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

private fun applyPaletteStyle(color: Color, style: PaletteStyle): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(
        android.graphics.Color.argb(
            255,
            (color.red * 255).toInt().coerceIn(0, 255),
            (color.green * 255).toInt().coerceIn(0, 255),
            (color.blue * 255).toInt().coerceIn(0, 255),
        ),
        hsv,
    )
    when (style) {
        PaletteStyle.TONAL -> Unit
        PaletteStyle.VIBRANT -> {
            hsv[1] = (hsv[1] * 1.32f).coerceIn(0f, 0.95f)
            hsv[2] = (hsv[2] * 1.06f).coerceIn(0.2f, 1f)
        }
        PaletteStyle.EXPRESSIVE -> {
            hsv[0] = (hsv[0] + 22f) % 360f
            hsv[1] = (hsv[1] * 1.25f).coerceIn(0f, 0.92f)
        }
        PaletteStyle.NEUTRAL -> {
            hsv[1] = (hsv[1] * 0.32f).coerceIn(0f, 0.25f)
        }
        PaletteStyle.MONOCHROME -> {
            hsv[1] = 0f
        }
    }
    return Color(android.graphics.Color.HSVToColor(hsv))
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
    val baseAnim = settings.effectiveAnimationMode
    val effectiveAnimationMode = when {
        baseAnim == AnimationMode.OFF -> AnimationMode.OFF
        baseAnim == AnimationMode.REDUCED || systemReduced -> AnimationMode.REDUCED
        else -> AnimationMode.FULL
    }
    val reducedMotion = effectiveAnimationMode != AnimationMode.FULL

    val rawPalette = ambientPalette
        ?: if (isDark) AmbientPalette.DefaultDark else AmbientPalette.DefaultLight
    val styledPalette = remember(rawPalette, settings.paletteStyle) {
        AmbientPalette(
            primary = applyPaletteStyle(rawPalette.primary, settings.paletteStyle),
            secondary = applyPaletteStyle(rawPalette.secondary, settings.paletteStyle),
            tertiary = applyPaletteStyle(rawPalette.tertiary, settings.paletteStyle),
        )
    }

    val crossfadeDuration = when (effectiveAnimationMode) {
        AnimationMode.OFF -> 0
        AnimationMode.REDUCED -> 140
        AnimationMode.FULL -> 900
    }
    val animPrimary by animateColorAsState(
        targetValue = styledPalette.primary,
        animationSpec = tween(durationMillis = crossfadeDuration),
        label = "ambientPrimary",
    )
    val animSecondary by animateColorAsState(
        targetValue = styledPalette.secondary,
        animationSpec = tween(durationMillis = crossfadeDuration),
        label = "ambientSecondary",
    )
    val animTertiary by animateColorAsState(
        targetValue = styledPalette.tertiary,
        animationSpec = tween(durationMillis = crossfadeDuration),
        label = "ambientTertiary",
    )

    val customColor = applyPaletteStyle(
        Color(settings.customAccentArgb.toInt()).copy(alpha = 1f),
        settings.paletteStyle,
    )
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
        val bg = if (settings.pureBlack) Color.Black else DarkBackground
        val surf = if (settings.pureBlack) Color(0xFF0A0A0A) else DarkSurface
        val surfVar = if (settings.pureBlack) Color(0xFF171717) else Color(0xFF1E293B)
        KiraDarkColorScheme.copy(
            primary = baseAccent,
            secondary = animSecondary,
            tertiary = animTertiary,
            background = bg,
            surface = surf,
            surfaceVariant = surfVar,
        )
    } else {
        KiraLightColorScheme.copy(
            primary = baseAccent,
            secondary = animSecondary,
            tertiary = animTertiary,
        )
    }

    val effectiveBlur = settings.effectiveBlurDp
    val isSolidLook = settings.materialLook || settings.liteMode || settings.glassStyle == GlassStyle.SOLID
    val isFrosted = settings.glassStyle == GlassStyle.FROSTED
    val frost = when {
        isSolidLook -> 1f
        isFrosted -> (settings.glassTransparency + 0.25f).coerceIn(0.65f, 1f)
        else -> settings.glassTransparency.coerceIn(0f, 1f)
    }

    val glassTokens = if (isDark) {
        val baseFill = when {
            isSolidLook && settings.pureBlack -> Color(0xFF141414)
            isSolidLook -> Color(0xFF161D2E)
            else -> Color.White.copy(alpha = 0.04f + frost * 0.14f)
        }
        val elevatedFill = when {
            isSolidLook && settings.pureBlack -> Color(0xFF1E1E1E)
            isSolidLook -> Color(0xFF1F2940)
            else -> Color.White.copy(alpha = 0.08f + frost * 0.18f)
        }
        val pillFill = when {
            isSolidLook && settings.pureBlack -> Color(0xFF1B1B1B)
            isSolidLook -> Color(0xFF232F48)
            else -> Color.White.copy(alpha = 0.06f + frost * 0.16f)
        }
        GlassTokens(
            isDark = true,
            baseFill = baseFill,
            elevatedFill = elevatedFill,
            pillFill = pillFill,
            activePillFill = if (settings.pureBlack) Color(0xFF282828) else Color(0xFF0C1220).copy(alpha = if (isSolidLook) 0.96f else 0.48f),
            specularTop = if (isSolidLook) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.24f + frost * 0.22f),
            specularBottom = if (isSolidLook) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.05f + frost * 0.05f),
            subtleDivider = Color.White.copy(alpha = 0.10f + frost * 0.06f),
            accentGlow = baseAccent.copy(alpha = 1f),
            ambientPrimary = animPrimary,
            ambientSecondary = animSecondary,
            ambientTertiary = animTertiary,
            scrim = if (settings.pureBlack) Color.Black.copy(alpha = 0.85f) else Color(0xFF060911).copy(alpha = 0.72f),
            blurDp = effectiveBlur,
            frostAmount = frost,
            materialLook = settings.materialLook,
            pureBlack = settings.pureBlack,
            glassStyle = settings.glassStyle,
            miniPlayerTint = settings.miniPlayerTint,
            frostedTopEdge = settings.frostedTopEdge && !isSolidLook,
            solidSystemBars = settings.solidSystemBars,
            liteMode = settings.liteMode,
        )
    } else {
        val baseFill = if (isSolidLook) Color(0xFFFFFFFF) else Color.White.copy(alpha = 0.34f + frost * 0.50f)
        val elevatedFill = if (isSolidLook) Color(0xFFF1F5F9) else Color.White.copy(alpha = 0.48f + frost * 0.44f)
        val pillFill = if (isSolidLook) Color(0xFFE9EEF5) else Color.White.copy(alpha = 0.28f + frost * 0.52f)
        GlassTokens(
            isDark = false,
            baseFill = baseFill,
            elevatedFill = elevatedFill,
            pillFill = pillFill,
            activePillFill = Color.White.copy(alpha = 0.94f),
            specularTop = if (isSolidLook) Color(0xFF0F172A).copy(alpha = 0.08f) else Color.White.copy(alpha = 0.76f + frost * 0.22f),
            specularBottom = if (isSolidLook) Color(0xFF0F172A).copy(alpha = 0.06f) else Color(0xFF1E293B).copy(alpha = 0.08f + frost * 0.06f),
            subtleDivider = Color(0xFF0F172A).copy(alpha = 0.08f + frost * 0.05f),
            accentGlow = baseAccent.copy(alpha = 1f),
            ambientPrimary = animPrimary,
            ambientSecondary = animSecondary,
            ambientTertiary = animTertiary,
            scrim = Color(0xFFF1F5FC).copy(alpha = 0.65f),
            blurDp = effectiveBlur,
            frostAmount = frost,
            materialLook = settings.materialLook,
            pureBlack = false,
            glassStyle = settings.glassStyle,
            miniPlayerTint = settings.miniPlayerTint,
            frostedTopEdge = settings.frostedTopEdge && !isSolidLook,
            solidSystemBars = settings.solidSystemBars,
            liteMode = settings.liteMode,
        )
    }

    val view = LocalView.current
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
        LocalHapticStrength provides settings.hapticStrength,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KiraTypography,
            shapes = KiraShapes,
            content = content,
        )
    }
}
