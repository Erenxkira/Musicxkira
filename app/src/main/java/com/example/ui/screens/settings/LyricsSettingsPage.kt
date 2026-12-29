package com.example.ui.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.FormatAlignLeft
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MotionPhotosAuto
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppSettings
import com.example.data.model.LyricsAlignment
import com.example.data.model.LyricsAnimationStyle
import com.example.ui.components.GlassPanel
import com.example.ui.theme.LocalGlassTokens
import kotlin.math.roundToInt

@Composable
fun LyricsSettingsPage(
    settings: AppSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    val glass = LocalGlassTokens.current
    var showAnimDialog by remember { mutableStateOf(false) }

    val sizePercent = ((settings.lyricsTextSizeSp / 19f) * 100f).roundToInt()
    val sizeTier = when {
        sizePercent < 88 -> "Compact"
        sizePercent <= 112 -> "Standard"
        sizePercent <= 130 -> "Large"
        else -> "Extra large"
    }

    SettingsSubPageScaffold(
        title = "Lyrics",
        onBack = onBack,
    ) {
        item(key = "lyrics_display_label") {
            SettingsGroupLabel("Display")
        }
        item(key = "lyrics_display_card") {
            SettingsGroupCard {
                SettingsToggleRow(
                    icon = Icons.Rounded.Lyrics,
                    title = "Show lyrics in Now Playing",
                    subtitle = "Enable the lyrics view for songs with LRCLIB matches",
                    checked = settings.lyricsEnabled,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(lyricsEnabled = enabled) } },
                    testTag = "switch_lyrics_enabled",
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Synced lyrics",
                    subtitle = "Lights up the lines as they're sung",
                    checked = settings.syncedLyricsEnabled,
                    enabled = settings.lyricsEnabled,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(syncedLyricsEnabled = enabled) } },
                    testTag = "switch_synced_lyrics",
                )
                SettingsRowDivider()
                SettingsSliderRow(
                    icon = Icons.Rounded.FormatSize,
                    title = "Lyrics text size",
                    valueText = "$sizePercent% · $sizeTier",
                    value = settings.lyricsTextSizeSp,
                    valueRange = 14f..28f,
                    steps = 13,
                    onValueChange = { v -> onUpdateSettings { it.copy(lyricsTextSizeSp = v) } },
                    testTag = "slider_lyrics_size",
                )
                SettingsRowDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SettingsIconLead(Icons.Rounded.FormatAlignLeft)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Lyrics alignment",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    SettingsSegmentedBar(
                        options = LyricsAlignment.entries.map { it.label },
                        selectedIndex = LyricsAlignment.entries.indexOf(settings.lyricsAlignment).coerceAtLeast(0),
                        onSelect = { idx ->
                            val align = LyricsAlignment.entries.getOrElse(idx) { LyricsAlignment.CENTER }
                            onUpdateSettings { it.copy(lyricsAlignment = align) }
                        },
                    )
                }
            }
        }

        item(key = "lyrics_effects_label") {
            SettingsGroupLabel("Effects")
        }
        item(key = "lyrics_effects_card") {
            SettingsGroupCard {
                SettingsNavRow(
                    leading = { SettingsIconLead(Icons.Rounded.MotionPhotosAuto) },
                    title = "Lyrics animation",
                    subtitle = settings.lyricsAnimation.subtitle,
                    trailingText = settings.lyricsAnimation.label,
                    onClick = { showAnimDialog = true },
                    testTag = "lyrics_animation_row",
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.BrightnessHigh,
                    title = "Glow on the sung line",
                    subtitle = "A soft halo around the line being sung",
                    checked = settings.lyricsGlow,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(lyricsGlow = enabled) } },
                    testTag = "switch_lyrics_glow",
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.BlurOn,
                    title = "Blur unfocused lyrics",
                    subtitle = "Keeps the spotlight on the current line",
                    checked = settings.lyricsBlurUnfocused,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(lyricsBlurUnfocused = enabled) } },
                    testTag = "switch_lyrics_blur",
                )
            }
        }

        item(key = "lyrics_page_label") {
            SettingsGroupLabel("Lyrics page")
        }
        item(key = "lyrics_page_card") {
            SettingsGroupCard {
                SettingsToggleRow(
                    icon = Icons.Rounded.Fullscreen,
                    title = "Lyrics take the screen",
                    subtitle = "Auto-hide controls after a few seconds — tap to reveal",
                    checked = settings.lyricsTakeScreen,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(lyricsTakeScreen = enabled) } },
                    testTag = "switch_lyrics_take_screen",
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.Smartphone,
                    title = "Keep the screen on for lyrics",
                    subtitle = "Prevents the display from dimming while reading lyrics",
                    checked = settings.lyricsKeepScreenOn,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(lyricsKeepScreenOn = enabled) } },
                    testTag = "switch_lyrics_keep_on",
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.VisibilityOff,
                    title = "Hide navigation bar on lyrics page",
                    subtitle = "Hides the system gesture bar while lyrics are open",
                    checked = settings.lyricsHideNavBar,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(lyricsHideNavBar = enabled) } },
                    testTag = "switch_lyrics_hide_nav",
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.VisibilityOff,
                    title = "Hide status bar on lyrics page",
                    subtitle = "Hides the clock and icons while lyrics are open",
                    checked = settings.lyricsHideStatusBar,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(lyricsHideStatusBar = enabled) } },
                    testTag = "switch_lyrics_hide_status",
                )
            }
        }

        item(key = "lyrics_preview_card") {
            val previewAlign = when (settings.lyricsAlignment) {
                LyricsAlignment.LEFT -> TextAlign.Start
                LyricsAlignment.CENTER -> TextAlign.Center
                LyricsAlignment.RIGHT -> TextAlign.End
            }
            GlassPanel(
                shape = RoundedCornerShape(20.dp),
                fillColor = glass.pillFill,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(18.dp),
            ) {
                Text(
                    text = "Music feels lighter in KiraTune",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = settings.lyricsTextSizeSp.sp,
                        lineHeight = (settings.lyricsTextSizeSp + 7f).sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = previewAlign,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        item(key = "lyrics_sources_label") {
            SettingsGroupLabel("Sources")
        }
        item(key = "lyrics_sources_card") {
            SettingsGroupCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "LRCLIB (active)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Time-synced and plain lyrics fetched from the public LRCLIB catalog. Custom audio sources can also supply a direct .lrc URL.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (showAnimDialog) {
        AlertDialog(
            onDismissRequest = { showAnimDialog = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Lyrics animation") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LyricsAnimationStyle.entries.forEach { style ->
                        val selected = settings.lyricsAnimation == style
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onUpdateSettings { it.copy(lyricsAnimation = style) }
                                    showAnimDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (selected) Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (selected) glass.accentGlow.copy(alpha = 1f) else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = style.label,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = style.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAnimDialog = false }) { Text("Close") }
            },
        )
    }
}
