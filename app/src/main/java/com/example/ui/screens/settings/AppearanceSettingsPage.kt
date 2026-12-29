package com.example.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOff
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VerticalAlignBottom
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ACCENT_COLOR_PRESETS
import com.example.data.model.AccentMode
import com.example.data.model.AnimationMode
import com.example.data.model.AppSettings
import com.example.data.model.ArtworkStyle
import com.example.data.model.GlassStyle
import com.example.data.model.PageTransition
import com.example.data.model.PaletteStyle
import com.example.data.model.PerformanceProfile
import com.example.data.model.ThemePreference
import com.example.ui.components.GlassChip
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.rememberKiraHaptics
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceSettingsPage(
    settings: AppSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onResetTips: () -> Unit,
) {
    val glass = LocalGlassTokens.current
    val haptic = rememberKiraHaptics()
    var showGlassDialog by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showTransitionDialog by remember { mutableStateOf(false) }

    SettingsSubPageScaffold(
        title = "Appearance",
        onBack = onBack,
    ) {
        // THEME
        item(key = "app_theme_label") { SettingsGroupLabel("Theme") }
        item(key = "app_theme_card") {
            SettingsGroupCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Theme",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    SettingsSegmentedBar(
                        options = listOf("System", "Light", "Dark"),
                        selectedIndex = ThemePreference.entries.indexOf(settings.themePreference).coerceAtLeast(0),
                        onSelect = { idx ->
                            val pref = ThemePreference.entries.getOrElse(idx) { ThemePreference.SYSTEM }
                            onUpdateSettings { it.copy(themePreference = pref) }
                        },
                    )
                }
                SettingsRowDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.Layers,
                    title = "Material look",
                    subtitle = "Solid Material 3 surfaces without translucent glass or blur",
                    checked = settings.materialLook,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(materialLook = enabled) } },
                    testTag = "switch_material_look",
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.Contrast,
                    title = "Pure black",
                    subtitle = "True OLED black background with neutral gray cards in dark mode",
                    checked = settings.pureBlack,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(pureBlack = enabled) } },
                    testTag = "switch_pure_black",
                )
            }
        }

        // COLOUR
        item(key = "app_color_label") { SettingsGroupLabel("Colour") }
        item(key = "app_color_card") {
            SettingsGroupCard {
                SettingsToggleRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Color from artwork",
                    subtitle = "Tint buttons, progress and ambient glow with the current cover",
                    checked = settings.accentMode == AccentMode.ALBUM_ART,
                    onCheckedChange = { enabled ->
                        onUpdateSettings {
                            it.copy(accentMode = if (enabled) AccentMode.ALBUM_ART else AccentMode.CUSTOM)
                        }
                    },
                    testTag = "switch_color_from_artwork",
                )
                SettingsRowDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SettingsIconLead(Icons.Rounded.Palette)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Accent colour",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ACCENT_COLOR_PRESETS.forEach { (label, argb) ->
                            val selected = settings.accentMode == AccentMode.CUSTOM && settings.customAccentArgb == argb
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb.toInt()))
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                                        shape = CircleShape,
                                    )
                                    .clickable {
                                        haptic()
                                        onUpdateSettings {
                                            it.copy(
                                                accentMode = AccentMode.CUSTOM,
                                                customAccentArgb = argb,
                                            )
                                        }
                                    }
                                    .testTag("accent_swatch_$label"),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = label,
                                        tint = Color(0xFF0B1020),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Palette style",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PaletteStyle.entries.forEach { style ->
                            GlassChip(
                                label = style.label,
                                selected = settings.paletteStyle == style,
                                onClick = {
                                    haptic()
                                    onUpdateSettings { it.copy(paletteStyle = style) }
                                },
                                modifier = Modifier.testTag("palette_${style.name}"),
                            )
                        }
                    }
                }
                SettingsRowDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.WaterDrop,
                    title = "Mini player takes the cover's colour",
                    subtitle = "Subtly tint the floating mini player with the playing artwork",
                    checked = settings.miniPlayerTint,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(miniPlayerTint = enabled) } },
                    testTag = "switch_mini_tint",
                )
            }
        }

        // GLASS
        item(key = "app_glass_label") { SettingsGroupLabel("Glass") }
        item(key = "app_glass_card") {
            SettingsGroupCard {
                SettingsNavRow(
                    leading = { SettingsIconLead(Icons.Rounded.WaterDrop) },
                    title = "Glass style",
                    subtitle = settings.glassStyle.subtitle,
                    trailingText = settings.glassStyle.label,
                    onClick = { showGlassDialog = true },
                    testTag = "glass_style_row",
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.BlurOn,
                    title = "Lighter Liquid Glass",
                    subtitle = "Softens blur intensity for smoother scrolling",
                    checked = settings.lighterGlass,
                    enabled = !settings.materialLook && !settings.liteMode,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(lighterGlass = enabled) } },
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.BlurOn,
                    title = "Frosted top edge",
                    subtitle = "Subtle translucent fade under the status bar",
                    checked = settings.frostedTopEdge,
                    enabled = !settings.materialLook && !settings.liteMode,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(frostedTopEdge = enabled) } },
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.Layers,
                    title = "Solid system bars",
                    subtitle = "Give top and bottom system bars a clean solid backing",
                    checked = settings.solidSystemBars,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(solidSystemBars = enabled) } },
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.BlurOff,
                    title = "Reduce dynamic blur",
                    subtitle = "Swap heavy blur effects for crisp solid fills",
                    checked = settings.reduceDynamicBlur,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(reduceDynamicBlur = enabled) } },
                )
                if (!settings.materialLook && !settings.liteMode && !settings.reduceDynamicBlur && settings.glassStyle != GlassStyle.SOLID) {
                    SettingsRowDivider()
                    SettingsSliderRow(
                        icon = Icons.Rounded.BlurOn,
                        title = "Glass blur",
                        valueText = "${settings.glassBlurDp.roundToInt()} dp",
                        value = settings.glassBlurDp,
                        valueRange = 0f..28f,
                        onValueChange = { v -> onUpdateSettings { it.copy(glassBlurDp = v) } },
                        testTag = "slider_glass_blur",
                    )
                    SettingsRowDivider()
                    SettingsSliderRow(
                        icon = Icons.Rounded.WaterDrop,
                        title = "Glass frost",
                        valueText = "${(settings.glassTransparency * 100f).roundToInt()}%",
                        value = settings.glassTransparency,
                        valueRange = 0f..1f,
                        onValueChange = { v -> onUpdateSettings { it.copy(glassTransparency = v) } },
                        testTag = "slider_glass_frost",
                    )
                }
            }
        }

        // ARTWORK
        item(key = "app_artwork_label") { SettingsGroupLabel("Artwork") }
        item(key = "app_artwork_card") {
            SettingsGroupCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SettingsIconLead(Icons.Rounded.Album)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Artwork style",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    SettingsSegmentedBar(
                        options = ArtworkStyle.entries.map { it.label },
                        selectedIndex = ArtworkStyle.entries.indexOf(settings.artworkStyle).coerceAtLeast(0),
                        onSelect = { idx ->
                            val style = ArtworkStyle.entries.getOrElse(idx) { ArtworkStyle.ROUNDED }
                            onUpdateSettings { it.copy(artworkStyle = style) }
                        },
                    )
                }
            }
        }

        // SMOOTHNESS & FEEL
        item(key = "app_smoothness_label") { SettingsGroupLabel("Smoothness") }
        item(key = "app_smoothness_card") {
            SettingsGroupCard {
                SettingsNavRow(
                    leading = { SettingsIconLead(Icons.Rounded.Speed) },
                    title = "Performance profile",
                    subtitle = settings.performanceProfile.subtitle,
                    trailingText = settings.performanceProfile.label,
                    onClick = { showProfileDialog = true },
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.Bolt,
                    title = "Lite mode",
                    subtitle = "Turns off glass blur and heavy animations for slower phones",
                    checked = settings.liteMode,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(liteMode = enabled) } },
                    testTag = "switch_lite_mode",
                )
                SettingsRowDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SettingsIconLead(Icons.Rounded.Animation)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Animations",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    SettingsSegmentedBar(
                        options = AnimationMode.entries.map { it.label },
                        selectedIndex = AnimationMode.entries.indexOf(settings.animationMode).coerceAtLeast(0),
                        onSelect = { idx ->
                            val mode = AnimationMode.entries.getOrElse(idx) { AnimationMode.FULL }
                            onUpdateSettings { it.copy(animationMode = mode) }
                        },
                    )
                }
                SettingsRowDivider()
                SettingsSliderRow(
                    icon = Icons.Rounded.TouchApp,
                    title = "Haptic feedback",
                    valueText = when {
                        settings.hapticStrength == 0 -> "Off"
                        settings.hapticStrength < 35 -> "${settings.hapticStrength}% · Subtle"
                        settings.hapticStrength < 75 -> "${settings.hapticStrength}% · Crisp"
                        else -> "${settings.hapticStrength}% · Strong"
                    },
                    value = settings.hapticStrength.toFloat(),
                    valueRange = 0f..100f,
                    steps = 9,
                    onValueChange = { v -> onUpdateSettings { it.copy(hapticStrength = v.roundToInt()) } },
                    onValueChangeFinished = { haptic() },
                    testTag = "slider_haptics",
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.Lightbulb,
                    title = "Show tips",
                    subtitle = "Helpful one-time gesture hints inside Home and Library",
                    checked = settings.showTips,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(showTips = enabled) } },
                )
                SettingsRowDivider()
                SettingsNavRow(
                    leading = { SettingsIconLead(Icons.Rounded.Replay) },
                    title = "Show tips again",
                    subtitle = "Bring back any dismissed hints across the app",
                    onClick = onResetTips,
                )
            }
        }

        // DOCK & PAGES
        item(key = "app_dock_label") { SettingsGroupLabel("Dock & pages") }
        item(key = "app_dock_card") {
            SettingsGroupCard {
                SettingsToggleRow(
                    icon = Icons.Rounded.VerticalAlignBottom,
                    title = "Compact dock",
                    subtitle = "Slide the navigation bar into a sleek compact strip to free space",
                    checked = settings.dockSlidesAway,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(dockSlidesAway = enabled) } },
                )
                SettingsRowDivider()
                SettingsNavRow(
                    leading = { SettingsIconLead(Icons.Rounded.SwapHoriz) },
                    title = "Page transitions",
                    subtitle = "Animation style when opening Settings or overlays",
                    trailingText = settings.pageTransition.label,
                    onClick = { showTransitionDialog = true },
                )
            }
        }
    }

    if (showGlassDialog) {
        OptionPickerDialog(
            title = "Glass style",
            options = GlassStyle.entries.map { Triple(it, it.label, it.subtitle) },
            selected = settings.glassStyle,
            onSelect = {
                onUpdateSettings { s -> s.copy(glassStyle = it) }
                showGlassDialog = false
            },
            onDismiss = { showGlassDialog = false },
        )
    }
    if (showProfileDialog) {
        OptionPickerDialog(
            title = "Performance profile",
            options = PerformanceProfile.entries.map { Triple(it, it.label, it.subtitle) },
            selected = settings.performanceProfile,
            onSelect = {
                onUpdateSettings { s -> s.copy(performanceProfile = it) }
                showProfileDialog = false
            },
            onDismiss = { showProfileDialog = false },
        )
    }
    if (showTransitionDialog) {
        OptionPickerDialog(
            title = "Page transitions",
            options = PageTransition.entries.map { Triple(it, it.label, null) },
            selected = settings.pageTransition,
            onSelect = {
                onUpdateSettings { s -> s.copy(pageTransition = it) }
                showTransitionDialog = false
            },
            onDismiss = { showTransitionDialog = false },
        )
    }
}

@Composable
private fun <T> OptionPickerDialog(
    title: String,
    options: List<Triple<T, String, String?>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    val glass = LocalGlassTokens.current
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEach { (value, label, subtitle) ->
                    val isSelected = value == selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(value) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (isSelected) Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (isSelected) glass.accentGlow.copy(alpha = 1f) else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (!subtitle.isNullOrBlank()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}
