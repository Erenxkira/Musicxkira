package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.LocalReducedMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Animated liquid ambient backdrop painted behind frosted glass layers using colors
 * extracted from the currently playing album artwork.
 */
@Composable
fun LiquidAmbientBackground(
    modifier: Modifier = Modifier,
    intensity: Float = 1f,
    content: @Composable BoxScope.() -> Unit,
) {
    val glass = LocalGlassTokens.current
    val reducedMotion = LocalReducedMotion.current
    val bgBase = MaterialTheme.colorScheme.background

    val phase = if (!reducedMotion) {
        val infiniteTransition = rememberInfiniteTransition(label = "liquidOrbs")
        val value by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 18_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "orbPhase",
        )
        value
    } else {
        0.7f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBase),
    ) {
        if (glass.materialLook || glass.liteMode) {
            content()
            return@Box
        }
        val blurModifier = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S && glass.blurDp > 0.5f) {
            Modifier.graphicsLayer {
                renderEffect = android.graphics.RenderEffect.createBlurEffect(
                    glass.blurDp * 1.6f,
                    glass.blurDp * 1.6f,
                    android.graphics.Shader.TileMode.CLAMP,
                ).asComposeRenderEffect()
            }
        } else {
            Modifier
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(blurModifier)
        ) {
            val w = size.width
            val h = size.height
            val orb1Alpha = (if (glass.isDark) 0.56f else 0.72f) * intensity
            val orb2Alpha = (if (glass.isDark) 0.44f else 0.60f) * intensity
            val orb3Alpha = (if (glass.isDark) 0.36f else 0.54f) * intensity

            val c1 = Offset(
                x = w * (0.22f + 0.14f * cos(phase)),
                y = h * (0.18f + 0.08f * sin(phase)),
            )
            val c2 = Offset(
                x = w * (0.82f + 0.12f * sin(phase * 0.9f)),
                y = h * (0.42f + 0.11f * cos(phase * 0.8f)),
            )
            val c3 = Offset(
                x = w * (0.36f + 0.16f * sin(phase * 0.6f + 1.2f)),
                y = h * (0.82f + 0.08f * cos(phase * 0.7f + 0.5f)),
            )

            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        glass.ambientPrimary.copy(alpha = if (glass.isDark) 0.24f * intensity else 0.28f * intensity),
                        bgBase,
                        glass.ambientSecondary.copy(alpha = if (glass.isDark) 0.18f * intensity else 0.20f * intensity),
                    )
                )
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glass.ambientPrimary.copy(alpha = orb1Alpha),
                        Color.Transparent,
                    ),
                    center = c1,
                    radius = w * 0.95f,
                ),
                center = c1,
                radius = w * 0.95f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glass.ambientSecondary.copy(alpha = orb2Alpha),
                        Color.Transparent,
                    ),
                    center = c2,
                    radius = w * 0.88f,
                ),
                center = c2,
                radius = w * 0.88f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glass.ambientTertiary.copy(alpha = orb3Alpha),
                        Color.Transparent,
                    ),
                    center = c3,
                    radius = w * 0.92f,
                ),
                center = c3,
                radius = w * 0.92f,
            )
        }
        content()
    }
}

/**
 * Translucent liquid glass panel with soft specular top-to-bottom edge highlight
 * and subtle inner sheen.
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    elevated: Boolean = false,
    fillColor: Color? = null,
    borderWidth: Dp = 1.dp,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val glass = LocalGlassTokens.current
    val resolvedFill = fillColor ?: if (elevated) glass.elevatedFill else glass.baseFill
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val reducedMotion = LocalReducedMotion.current

    val pressScale by animateFloatAsState(
        targetValue = if (onClick != null && pressed && !reducedMotion) 0.975f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "glassPressScale",
    )

    val sheenBrush = remember(glass.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (glass.isDark) 0.09f else 0.34f),
                Color.Transparent,
                Color.White.copy(alpha = if (glass.isDark) 0.02f else 0.08f),
            )
        )
    }

    val borderBrush = remember(glass.specularTop, glass.specularBottom) {
        Brush.verticalGradient(
            colors = listOf(
                glass.specularTop,
                glass.specularTop.copy(alpha = glass.specularTop.alpha * 0.32f),
                glass.specularBottom,
            )
        )
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .background(resolvedFill, shape)
            .background(sheenBrush, shape)
            .border(width = borderWidth, brush = borderBrush, shape = shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = ripple(color = glass.accentGlow.copy(alpha = 0.25f)),
                        onClick = onClick,
                    )
                } else {
                    Modifier
                }
            )
            .padding(contentPadding),
        content = content,
    )
}

/**
 * High-opacity (92-95%) frosted surface for persistent floating bars (mini player, bottom nav bar)
 * so scrolling content behind never bleeds through. Any backdrop blur is applied strictly to the
 * background layer, never to the bar's own text or icons.
 */
@Composable
fun FrostedBarSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    borderWidth: Dp = 1.1.dp,
    tintStrength: Float = 0.14f,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val glass = LocalGlassTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val reducedMotion = LocalReducedMotion.current

    val pressScale by animateFloatAsState(
        targetValue = if (onClick != null && pressed && !reducedMotion) 0.985f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "frostedBarPress",
    )

    val effectiveAlpha = if (glass.materialLook || glass.liteMode || glass.glassStyle == com.example.data.model.GlassStyle.SOLID) 1f else 0.94f
    val appliedTint = if (glass.miniPlayerTint) tintStrength else 0f
    val baseSurface = if (glass.isDark) {
        val base = if (glass.pureBlack) Color(0xFF0A0A0A) else Color(0xFF0E1422)
        Color(
            red = (base.red * (1f - appliedTint) + glass.ambientPrimary.red * appliedTint).coerceIn(0f, 1f),
            green = (base.green * (1f - appliedTint) + glass.ambientPrimary.green * appliedTint).coerceIn(0f, 1f),
            blue = (base.blue * (1f - appliedTint) + glass.ambientPrimary.blue * appliedTint).coerceIn(0f, 1f),
            alpha = effectiveAlpha,
        )
    } else {
        val base = Color(0xFFF6F8FC)
        Color(
            red = (base.red * (1f - appliedTint * 0.6f) + glass.ambientPrimary.red * (appliedTint * 0.6f)).coerceIn(0f, 1f),
            green = (base.green * (1f - appliedTint * 0.6f) + glass.ambientPrimary.green * (appliedTint * 0.6f)).coerceIn(0f, 1f),
            blue = (base.blue * (1f - appliedTint * 0.6f) + glass.ambientPrimary.blue * (appliedTint * 0.6f)).coerceIn(0f, 1f),
            alpha = effectiveAlpha,
        )
    }

    val sheenBrush = remember(glass.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (glass.isDark) 0.08f else 0.45f),
                Color.Transparent,
                Color.White.copy(alpha = if (glass.isDark) 0.02f else 0.10f),
            )
        )
    }

    val borderBrush = remember(glass.specularTop, glass.specularBottom) {
        Brush.verticalGradient(
            colors = listOf(
                glass.specularTop.copy(alpha = if (glass.isDark) 0.34f else 0.95f),
                glass.specularTop.copy(alpha = if (glass.isDark) 0.12f else 0.45f),
                glass.specularBottom,
            )
        )
    }

    val blurBgModifier = if (
        android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S && glass.blurDp > 0.5f
    ) {
        Modifier.graphicsLayer {
            renderEffect = android.graphics.RenderEffect.createBlurEffect(
                glass.blurDp.coerceIn(4f, 24f),
                glass.blurDp.coerceIn(4f, 24f),
                android.graphics.Shader.TileMode.CLAMP,
            ).asComposeRenderEffect()
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = ripple(color = glass.accentGlow.copy(alpha = 0.25f)),
                        onClick = onClick,
                    )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Dedicated blurred background layer — never blurs foreground text or icons
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(blurBgModifier)
                .background(baseSurface, shape)
                .background(sheenBrush, shape)
        )
        // Crisp unblurred specular rim border
        Box(
            modifier = Modifier
                .matchParentSize()
                .border(width = borderWidth, brush = borderBrush, shape = shape)
        )
        // Crisp unblurred foreground content
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content,
        )
    }
}

/**
 * Spring-like tactile press feedback that respects reduced-motion settings.
 */
fun Modifier.springPress(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.91f,
): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "springPress",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun GlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
) {
    val glass = LocalGlassTokens.current
    val fill = if (selected) glass.activePillFill else glass.pillFill
    val textColor = if (selected) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    GlassPanel(
        modifier = modifier.heightIn(min = 48.dp),
        shape = CircleShape,
        fillColor = fill,
        borderWidth = if (selected) 1.2.dp else 0.8.dp,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.align(Alignment.Center),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = if (selected) glass.accentGlow else textColor,
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = textColor,
                maxLines = 1,
                softWrap = false,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun TrackArtworkImage(
    artworkUrl: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
) {
    val glass = LocalGlassTokens.current
    val context = LocalContext.current
    val request = remember(artworkUrl) {
        ImageRequest.Builder(context)
            .data(artworkUrl)
            .crossfade(true)
            .build()
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        glass.ambientPrimary.copy(alpha = 0.45f),
                        glass.ambientSecondary.copy(alpha = 0.45f),
                    )
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (artworkUrl.isNullOrBlank()) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = contentDescription,
                tint = Color.White.copy(alpha = 0.82f),
                modifier = Modifier.fillMaxSize(0.42f),
            )
        } else {
            SubcomposeAsyncImage(
                model = request,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.35f),
                            modifier = Modifier.fillMaxSize(0.36f),
                        )
                    }
                },
                error = {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = contentDescription,
                            tint = Color.White.copy(alpha = 0.82f),
                            modifier = Modifier.fillMaxSize(0.42f),
                        )
                    }
                },
            )
        }
    }
}

@Composable
fun GlassEmptyOrErrorState(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val glass = LocalGlassTokens.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        GlassPanel(
            shape = CircleShape,
            elevated = true,
            modifier = Modifier.size(72.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = glass.accentGlow,
                modifier = Modifier
                    .size(32.dp)
                    .align(Alignment.Center),
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onAction,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                modifier = Modifier.height(48.dp),
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
fun GlassShimmerBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
) {
    val glass = LocalGlassTokens.current
    val reducedMotion = LocalReducedMotion.current
    val alpha = if (!reducedMotion) {
        val transition = rememberInfiniteTransition(label = "shimmer")
        val anim by transition.animateFloat(
            initialValue = 0.06f,
            targetValue = 0.16f,
            animationSpec = infiniteRepeatable(
                animation = tween(950, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "shimmerAlpha",
        )
        anim
    } else {
        0.10f
    }
    val tint = if (glass.isDark) Color.White else Color(0xFF0F172A)
    Box(
        modifier = modifier
            .clip(shape)
            .background(tint.copy(alpha = alpha), shape)
    )
}
