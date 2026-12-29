package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatAlignLeft
import androidx.compose.material.icons.rounded.FormatAlignRight
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ACCENT_COLOR_PRESETS
import com.example.data.model.AccentMode
import com.example.data.model.AnimationMode
import com.example.data.model.AppSettings
import com.example.data.model.ArtworkStyle
import com.example.data.model.LyricsAlignment
import com.example.data.model.MusicSourceItem
import com.example.data.model.MusicSourceType
import com.example.data.model.RepeatModeOption
import com.example.data.model.ThemePreference
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassPanel
import com.example.ui.components.LiquidAmbientBackground
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.TabularTimestampStyle
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    allSources: List<MusicSourceItem>,
    localTrackCount: Int,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onResetDefaults: () -> Unit,
    onToggleSourceEnabled: (MusicSourceItem, Boolean) -> Unit,
    onSetDefaultSource: (String) -> Unit,
    onAddCustomSource: () -> Unit,
    onEditCustomSource: (MusicSourceItem) -> Unit,
    onDeleteCustomSource: (String) -> Unit,
    onImportLocalFiles: () -> Unit,
    onClearLocalFiles: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalGlassTokens.current
    var showResetDialog by remember { mutableStateOf(false) }
    var sourcePendingDelete by remember { mutableStateOf<MusicSourceItem?>(null) }

    BackHandler(onBack = onBack)

    LiquidAmbientBackground(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 10.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header
                item(key = "settings_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GlassPanel(
                            shape = CircleShape,
                            elevated = true,
                            modifier = Modifier.size(48.dp),
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("settings_back_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_back),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.settings_title),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // SECTION: APPEARANCE
                item(key = "section_appearance") {
                    SettingsSectionCard(
                        icon = Icons.Rounded.Palette,
                        title = stringResource(R.string.settings_section_appearance),
                    ) {
                        Text(
                            text = "Theme",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            GlassChip(
                                label = stringResource(R.string.theme_system),
                                selected = settings.themePreference == ThemePreference.SYSTEM,
                                leadingIcon = Icons.Rounded.SettingsBrightness,
                                onClick = {
                                    onUpdateSettings { it.copy(themePreference = ThemePreference.SYSTEM) }
                                },
                                modifier = Modifier.testTag("settings_theme_system"),
                            )
                            GlassChip(
                                label = stringResource(R.string.theme_light),
                                selected = settings.themePreference == ThemePreference.LIGHT,
                                leadingIcon = Icons.Rounded.LightMode,
                                onClick = {
                                    onUpdateSettings { it.copy(themePreference = ThemePreference.LIGHT) }
                                },
                                modifier = Modifier.testTag("settings_theme_light"),
                            )
                            GlassChip(
                                label = stringResource(R.string.theme_dark),
                                selected = settings.themePreference == ThemePreference.DARK,
                                leadingIcon = Icons.Rounded.DarkMode,
                                onClick = {
                                    onUpdateSettings { it.copy(themePreference = ThemePreference.DARK) }
                                },
                                modifier = Modifier.testTag("settings_theme_dark"),
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.settings_accent_color),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            GlassChip(
                                label = stringResource(R.string.settings_accent_album_art),
                                selected = settings.accentMode == AccentMode.ALBUM_ART,
                                leadingIcon = Icons.Rounded.AutoAwesome,
                                onClick = {
                                    onUpdateSettings { it.copy(accentMode = AccentMode.ALBUM_ART) }
                                },
                                modifier = Modifier.testTag("accent_album_art"),
                            )
                            GlassChip(
                                label = stringResource(R.string.settings_accent_custom),
                                selected = settings.accentMode == AccentMode.CUSTOM,
                                leadingIcon = Icons.Rounded.Palette,
                                onClick = {
                                    onUpdateSettings { it.copy(accentMode = AccentMode.CUSTOM) }
                                },
                                modifier = Modifier.testTag("accent_custom"),
                            )
                        }

                        if (settings.accentMode == AccentMode.CUSTOM) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ACCENT_COLOR_PRESETS.forEach { (label, argb) ->
                                    val selected = settings.customAccentArgb == argb
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(Color(argb.toInt()))
                                            .border(
                                                width = if (selected) 3.dp else 1.dp,
                                                color = if (selected) Color.White else Color.White.copy(alpha = 0.3f),
                                                shape = CircleShape,
                                            )
                                            .clickable {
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
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        LabeledSliderRow(
                            label = stringResource(R.string.settings_glass_blur),
                            valueText = "${settings.glassBlurDp.roundToInt()} dp",
                            value = settings.glassBlurDp,
                            valueRange = 0f..28f,
                            onValueChange = { v ->
                                onUpdateSettings { it.copy(glassBlurDp = v) }
                            },
                            testTag = "slider_glass_blur",
                        )

                        LabeledSliderRow(
                            label = stringResource(R.string.settings_glass_transparency),
                            valueText = "${(settings.glassTransparency * 100).roundToInt()}%",
                            value = settings.glassTransparency,
                            valueRange = 0f..1f,
                            onValueChange = { v ->
                                onUpdateSettings { it.copy(glassTransparency = v) }
                            },
                            testTag = "slider_glass_frost",
                        )
                    }
                }

                // SECTION: ARTWORK & MOTION
                item(key = "section_artwork_motion") {
                    SettingsSectionCard(
                        icon = Icons.Rounded.Animation,
                        title = stringResource(R.string.settings_section_artwork),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_animation),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AnimationMode.entries.forEach { mode ->
                                GlassChip(
                                    label = mode.label,
                                    selected = settings.animationMode == mode,
                                    onClick = {
                                        onUpdateSettings { it.copy(animationMode = mode) }
                                    },
                                    modifier = Modifier.testTag("anim_mode_${mode.name}"),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.settings_artwork_style),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ArtworkStyle.entries.forEach { style ->
                                GlassChip(
                                    label = style.label,
                                    selected = settings.artworkStyle == style,
                                    leadingIcon = if (style == ArtworkStyle.SPINNING_DISC) Icons.Rounded.Album else null,
                                    onClick = {
                                        onUpdateSettings { it.copy(artworkStyle = style) }
                                    },
                                    modifier = Modifier.testTag("artwork_style_${style.name}"),
                                )
                            }
                        }
                    }
                }

                // SECTION: LYRICS
                item(key = "section_lyrics") {
                    SettingsSectionCard(
                        icon = Icons.Rounded.Lyrics,
                        title = stringResource(R.string.settings_section_lyrics),
                    ) {
                        SettingsSwitchRow(
                            title = stringResource(R.string.settings_lyrics_enabled),
                            subtitle = "Show synced and plain lyrics in Now Playing",
                            checked = settings.lyricsEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(lyricsEnabled = enabled) }
                            },
                            testTag = "switch_lyrics_enabled",
                        )

                        LabeledSliderRow(
                            label = stringResource(R.string.settings_lyrics_size),
                            valueText = "${settings.lyricsTextSizeSp.roundToInt()} sp",
                            value = settings.lyricsTextSizeSp,
                            valueRange = 14f..28f,
                            onValueChange = { v ->
                                onUpdateSettings { it.copy(lyricsTextSizeSp = v) }
                            },
                            testTag = "slider_lyrics_size",
                        )

                        Text(
                            text = stringResource(R.string.settings_lyrics_alignment),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            LyricsAlignment.entries.forEach { align ->
                                val icon = when (align) {
                                    LyricsAlignment.LEFT -> Icons.Rounded.FormatAlignLeft
                                    LyricsAlignment.CENTER -> Icons.Rounded.FormatAlignCenter
                                    LyricsAlignment.RIGHT -> Icons.Rounded.FormatAlignRight
                                }
                                GlassChip(
                                    label = align.label,
                                    selected = settings.lyricsAlignment == align,
                                    leadingIcon = icon,
                                    onClick = {
                                        onUpdateSettings { it.copy(lyricsAlignment = align) }
                                    },
                                    modifier = Modifier.testTag("lyrics_align_${align.name}"),
                                )
                            }
                        }

                        // Live Lyrics Preview
                        val previewAlign = when (settings.lyricsAlignment) {
                            LyricsAlignment.LEFT -> TextAlign.Start
                            LyricsAlignment.CENTER -> TextAlign.Center
                            LyricsAlignment.RIGHT -> TextAlign.End
                        }
                        GlassPanel(
                            shape = RoundedCornerShape(14.dp),
                            fillColor = glass.pillFill,
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(12.dp),
                        ) {
                            Text(
                                text = "Preview: Music feels lighter in liquid glass",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = settings.lyricsTextSizeSp.sp,
                                    lineHeight = (settings.lyricsTextSizeSp + 7f).sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = previewAlign,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                // SECTION: PLAYBACK
                item(key = "section_playback") {
                    SettingsSectionCard(
                        icon = Icons.Rounded.GraphicEq,
                        title = stringResource(R.string.settings_section_playback),
                    ) {
                        SettingsSwitchRow(
                            title = stringResource(R.string.settings_autoplay_next),
                            subtitle = stringResource(R.string.settings_autoplay_next_desc),
                            checked = settings.autoplayNext,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(autoplayNext = enabled) }
                            },
                            testTag = "switch_autoplay",
                        )

                        LabeledSliderRow(
                            label = stringResource(R.string.settings_crossfade),
                            valueText = if (settings.crossfadeSeconds == 0) "Off" else "${settings.crossfadeSeconds}s",
                            value = settings.crossfadeSeconds.toFloat(),
                            valueRange = 0f..12f,
                            steps = 11,
                            onValueChange = { v ->
                                onUpdateSettings { it.copy(crossfadeSeconds = v.roundToInt()) }
                            },
                            testTag = "slider_crossfade",
                        )

                        SettingsSwitchRow(
                            title = stringResource(R.string.settings_default_shuffle),
                            subtitle = "Shuffle tracks automatically when starting a list",
                            checked = settings.defaultShuffle,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(defaultShuffle = enabled) }
                            },
                            testTag = "switch_default_shuffle",
                        )

                        Text(
                            text = stringResource(R.string.settings_default_repeat),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            RepeatModeOption.entries.forEach { repeat ->
                                val label = when (repeat) {
                                    RepeatModeOption.OFF -> "Off"
                                    RepeatModeOption.ALL -> "All"
                                    RepeatModeOption.ONE -> "One"
                                }
                                GlassChip(
                                    label = label,
                                    selected = settings.defaultRepeat == repeat,
                                    onClick = {
                                        onUpdateSettings { it.copy(defaultRepeat = repeat) }
                                    },
                                    modifier = Modifier.testTag("default_repeat_${repeat.name}"),
                                )
                            }
                        }
                    }
                }

                // SECTION: MUSIC SOURCES
                item(key = "section_sources_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, start = 4.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.settings_section_sources),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                        )
                        Button(
                            onClick = onAddCustomSource,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("add_source_button"),
                        ) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.sources_add),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                items(allSources, key = { "source_${it.id}" }) { source ->
                    SourceRowCard(
                        source = source,
                        isDefault = settings.defaultSourceId == source.id,
                        localTrackCount = localTrackCount,
                        onToggleEnabled = { enabled -> onToggleSourceEnabled(source, enabled) },
                        onSetDefault = { onSetDefaultSource(source.id) },
                        onEdit = { onEditCustomSource(source) },
                        onDelete = { sourcePendingDelete = source },
                        onImportLocalFiles = onImportLocalFiles,
                        onClearLocalFiles = onClearLocalFiles,
                    )
                }

                // Reset to defaults button
                item(key = "reset_defaults") {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { showResetDialog = true },
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("reset_defaults_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.settings_reset_defaults),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text(stringResource(R.string.settings_reset_dialog_title)) },
            text = { Text(stringResource(R.string.settings_reset_dialog_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        onResetDefaults()
                        showResetDialog = false
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Text(stringResource(R.string.action_reset))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    sourcePendingDelete?.let { source ->
        AlertDialog(
            onDismissRequest = { sourcePendingDelete = null },
            shape = RoundedCornerShape(28.dp),
            title = { Text(stringResource(R.string.sources_delete_title)) },
            text = { Text("${source.name}: ${stringResource(R.string.sources_delete_body)}") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCustomSource(source.id)
                        sourcePendingDelete = null
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { sourcePendingDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun SettingsSectionCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit,
) {
    val glass = LocalGlassTokens.current
    GlassPanel(
        shape = RoundedCornerShape(26.dp),
        elevated = true,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = glass.accentGlow,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun LabeledSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    testTag: String,
    steps: Int = 0,
) {
    val glass = LocalGlassTokens.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
            )
            Text(
                text = valueText,
                style = TabularTimestampStyle.copy(fontWeight = FontWeight.SemiBold),
                color = glass.accentGlow.copy(alpha = 1f),
                maxLines = 1,
                softWrap = false,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = glass.accentGlow,
                activeTrackColor = glass.accentGlow,
                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SourceRowCard(
    source: MusicSourceItem,
    isDefault: Boolean,
    localTrackCount: Int,
    onToggleEnabled: (Boolean) -> Unit,
    onSetDefault: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onImportLocalFiles: () -> Unit,
    onClearLocalFiles: () -> Unit,
) {
    val glass = LocalGlassTokens.current
    val icon = when (source.type) {
        MusicSourceType.AUDIUS -> Icons.Rounded.GraphicEq
        MusicSourceType.LOCAL -> Icons.Rounded.FolderOpen
        MusicSourceType.DIRECT_AUDIO -> Icons.Rounded.Link
        MusicSourceType.RADIO_STREAM -> Icons.Rounded.Radio
        MusicSourceType.JSON_PLAYLIST -> Icons.Rounded.ViewList
    }
    val subtitle = when (source.type) {
        MusicSourceType.AUDIUS -> "Built-in · Public Audius catalog"
        MusicSourceType.LOCAL -> "Built-in · $localTrackCount imported ${if (localTrackCount == 1) "file" else "files"}"
        else -> "${source.type.label} · ${source.url}"
    }

    GlassPanel(
        shape = RoundedCornerShape(22.dp),
        elevated = true,
        fillColor = if (isDefault) glass.activePillFill else glass.baseFill,
        borderWidth = if (isDefault) 1.2.dp else 0.8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("source_card_${source.id}"),
        contentPadding = PaddingValues(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassPanel(
                    shape = CircleShape,
                    fillColor = glass.pillFill,
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = glass.accentGlow,
                        modifier = Modifier
                            .size(20.dp)
                            .align(Alignment.Center),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = source.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (isDefault) {
                            Box(
                                modifier = Modifier
                                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.sources_default_badge),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Switch(
                    checked = source.isEnabled,
                    onCheckedChange = onToggleEnabled,
                    modifier = Modifier.testTag("source_switch_${source.id}"),
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                TextButton(
                    onClick = onSetDefault,
                    enabled = !isDefault && source.isEnabled,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(
                        imageVector = if (isDefault) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isDefault) {
                            stringResource(R.string.sources_default_badge)
                        } else {
                            stringResource(R.string.sources_set_default)
                        },
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (source.type == MusicSourceType.LOCAL) {
                    TextButton(
                        onClick = onImportLocalFiles,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("import_local_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.sources_import_local),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (localTrackCount > 0) {
                        IconButton(onClick = onClearLocalFiles) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.sources_clear_local),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else if (!source.isBuiltIn) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_source_${source.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.sources_edit),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_source_${source.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
