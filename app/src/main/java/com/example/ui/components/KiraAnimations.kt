package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AnimationMode
import com.example.ui.theme.LocalAnimationMode
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.rememberKiraHaptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val FavoriteRose = Color(0xFFFB7185)
private val FavoriteRoseLight = Color(0xFFFDA4AF)
private val FavoriteViolet = Color(0xFFC084FC)

/**
 * Tactile heart button with spring pop, shockwave ring, and radiating particle burst
 * when the user likes/saves a track. Always reserves at least a 48.dp touch target.
 */
@Composable
fun AnimatedFavoriteButton(
    isFavorite: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 22.dp,
    inactiveTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    showContainerCircle: Boolean = false,
    testTag: String? = null,
) {
    val animMode = LocalAnimationMode.current
    val reducedMotion = LocalReducedMotion.current
    val glass = LocalGlassTokens.current
    val haptic = rememberKiraHaptics()

    val iconScale = remember { Animatable(1f) }
    val burstProgress = remember { Animatable(0f) }
    var previousFavorite by remember { mutableStateOf(isFavorite) }

    LaunchedEffect(isFavorite) {
        if (isFavorite && !previousFavorite && animMode != AnimationMode.OFF) {
            if (reducedMotion) {
                iconScale.snapTo(0.88f)
                iconScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                )
            } else {
                burstProgress.snapTo(0f)
                launch {
                    iconScale.snapTo(0.66f)
                    iconScale.animateTo(
                        targetValue = 1.36f,
                        animationSpec = tween(durationMillis = 135, easing = FastOutSlowInEasing),
                    )
                    iconScale.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    )
                }
                launch {
                    burstProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
                    )
                }
            }
        } else if (!isFavorite && previousFavorite && animMode != AnimationMode.OFF) {
            iconScale.snapTo(0.84f)
            iconScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
        previousFavorite = isFavorite
    }

    val tint by animateColorAsState(
        targetValue = if (isFavorite) FavoriteRose else inactiveTint,
        animationSpec = tween(if (animMode == AnimationMode.OFF) 0 else 180),
        label = "favHeartTint",
    )

    val containerModifier = if (showContainerCircle) {
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (isFavorite) FavoriteRose.copy(alpha = 0.16f) else glass.pillFill)
    } else {
        Modifier.size(48.dp)
    }

    Box(
        modifier = modifier
            .then(containerModifier)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        val progress = burstProgress.value
        if (progress > 0f && progress < 1f && !reducedMotion && animMode != AnimationMode.OFF) {
            Canvas(modifier = Modifier.size(48.dp)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxRadius = size.minDimension * 0.48f

                // Expanding shockwave ring
                val ringRadius = maxRadius * (0.34f + progress * 0.56f)
                val ringAlpha = (1f - progress).coerceIn(0f, 1f) * 0.72f
                drawCircle(
                    color = FavoriteRose.copy(alpha = ringAlpha),
                    radius = ringRadius,
                    center = center,
                    style = Stroke(width = (3.dp.toPx() * (1f - progress * 0.65f)).coerceAtLeast(1f)),
                )

                // 8 radiating sparkle dots
                val particleCount = 8
                for (i in 0 until particleCount) {
                    val angle = (2.0 * PI * i / particleCount) - (PI / 2.0)
                    val distFactor = if (i % 2 == 0) 1.0f else 0.78f
                    val distance = maxRadius * (0.28f + progress * 0.72f) * distFactor
                    val px = center.x + (cos(angle) * distance).toFloat()
                    val py = center.y + (sin(angle) * distance).toFloat()
                    val particleColor = when (i % 3) {
                        0 -> FavoriteRose
                        1 -> FavoriteRoseLight
                        else -> FavoriteViolet
                    }
                    val pAlpha = (1f - progress * progress).coerceIn(0f, 1f)
                    val pRadius = (if (i % 2 == 0) 3.4.dp else 2.5.dp).toPx() * (1f - progress * 0.5f)
                    drawCircle(
                        color = particleColor.copy(alpha = pAlpha),
                        radius = pRadius.coerceAtLeast(0.8f),
                        center = Offset(px, py),
                    )
                }
            }
        }

        IconButton(
            onClick = {
                haptic()
                onToggle()
            },
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = stringResource(R.string.cd_favorite),
                tint = tint,
                modifier = Modifier
                    .size(iconSize)
                    .scale(iconScale.value),
            )
        }
    }
}

/**
 * Cold-launch brand intro overlay with animated aurora ring, equalizer wave bars,
 * glowing emblem pop, and wordmark reveal. Automatically dismisses after ~1.3s.
 */
@Composable
fun KiraSplashOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val animMode = LocalAnimationMode.current
    val reducedMotion = LocalReducedMotion.current
    val glass = LocalGlassTokens.current

    val logoScale = remember { Animatable(0.6f) }
    val logoAlpha = remember { Animatable(0f) }
    val ringProgress = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val textOffsetY = remember { Animatable(24f) }
    val overlayAlpha = remember { Animatable(1f) }
    val overlayScale = remember { Animatable(1f) }

    val infinite = rememberInfiniteTransition(label = "splashEq")
    val barPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "splashBarPhase",
    )

    LaunchedEffect(Unit) {
        if (animMode == AnimationMode.OFF) {
            delay(220L)
            onFinished()
            return@LaunchedEffect
        }
        val short = reducedMotion
        launch {
            logoAlpha.animateTo(1f, tween(if (short) 160 else 320))
        }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow,
                ),
            )
        }
        launch {
            ringProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(if (short) 360 else 900, easing = FastOutSlowInEasing),
            )
        }
        delay(if (short) 120L else 240L)
        launch {
            textAlpha.animateTo(1f, tween(if (short) 180 else 380))
        }
        launch {
            textOffsetY.animateTo(0f, tween(if (short) 180 else 420, easing = FastOutSlowInEasing))
        }
        delay(if (short) 420L else 760L)
        launch {
            overlayScale.animateTo(1.06f, tween(300, easing = FastOutSlowInEasing))
        }
        overlayAlpha.animateTo(0f, tween(300, easing = FastOutSlowInEasing))
        onFinished()
    }

    val accent = glass.accentGlow.copy(alpha = 1f)
    val bgTop = if (glass.isDark) Color(0xFF070A12) else Color(0xFFF3F6FC)
    val bgBottom = if (glass.isDark) Color(0xFF0F172A) else Color(0xFFE6EEF9)

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = overlayAlpha.value
                scaleX = overlayScale.value
                scaleY = overlayScale.value
            }
            .background(Brush.verticalGradient(listOf(bgTop, bgBottom)))
            .testTag("kira_splash_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        // Ambient radial aurora glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * 0.46f)
            val baseR = size.minDimension * 0.56f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = if (glass.isDark) 0.28f else 0.20f),
                        Color(0xFF818CF8).copy(alpha = if (glass.isDark) 0.14f else 0.10f),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = baseR * (0.72f + ringProgress.value * 0.35f),
                ),
                center = center,
                radius = baseR * 1.15f,
            )

            // Expanding wave rings
            val rp = ringProgress.value
            val r1 = size.minDimension * (0.18f + rp * 0.24f)
            val r2 = size.minDimension * (0.14f + rp * 0.34f)
            drawCircle(
                color = accent.copy(alpha = ((1f - rp) * 0.55f).coerceAtLeast(0f)),
                radius = r1,
                center = center,
                style = Stroke(width = 2.dp.toPx()),
            )
            drawCircle(
                color = Color(0xFFFB7185).copy(alpha = ((1f - rp) * 0.35f).coerceAtLeast(0f)),
                radius = r2,
                center = center,
                style = Stroke(width = 1.5.dp.toPx()),
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Emblem circle with rotating gradient ring
            Box(
                modifier = Modifier
                    .size(108.dp)
                    .scale(logoScale.value)
                    .alpha(logoAlpha.value),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                accent,
                                Color(0xFF818CF8),
                                Color(0xFFFB7185),
                                accent,
                            )
                        ),
                        startAngle = barPhase * 57.3f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF0E1B2E),
                                    Color(0xFF1E293B),
                                )
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = stringResource(R.string.app_name),
                        tint = accent,
                        modifier = Modifier.size(44.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = textAlpha.value
                    translationY = textOffsetY.value
                },
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.splash_tagline),
                    style = MaterialTheme.typography.labelLarge.copy(
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = accent,
                )
                Spacer(modifier = Modifier.height(20.dp))

                // Mini live equalizer bars
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.height(22.dp),
                ) {
                    for (i in 0 until 5) {
                        val factor = if (reducedMotion) 0.6f else (0.35f + 0.65f * ((sin(barPhase + i * 0.9f) + 1f) / 2f))
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height((6 + 16 * factor).dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(accent, Color(0xFFFB7185))
                                    )
                                )
                        )
                    }
                }
            }
        }
    }
}
