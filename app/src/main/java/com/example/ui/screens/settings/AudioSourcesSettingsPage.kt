package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Api
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AppSettings
import com.example.data.model.MusicSourceItem
import com.example.data.model.MusicSourceType
import com.example.data.model.SourceTestResult
import com.example.ui.components.GlassPanel
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.rememberKiraHaptics

@Composable
fun AudioSourcesSettingsPage(
    settings: AppSettings,
    allSources: List<MusicSourceItem>,
    localTrackCount: Int,
    youtubeKeyTestResult: SourceTestResult,
    onBack: () -> Unit,
    onToggleSourceEnabled: (MusicSourceItem, Boolean) -> Unit,
    onSetDefaultSource: (String) -> Unit,
    onMoveSourceOrder: (Int, Int) -> Unit,
    onAddCustomSource: () -> Unit,
    onEditCustomSource: (MusicSourceItem) -> Unit,
    onDeleteCustomSource: (String) -> Unit,
    onImportLocalFiles: () -> Unit,
    onClearLocalFiles: () -> Unit,
    onSaveYouTubeApiKey: (String) -> Unit,
    onClearYouTubeApiKey: () -> Unit,
    onTestYouTubeApiKey: (String) -> Unit,
) {
    val glass = LocalGlassTokens.current
    val haptic = rememberKiraHaptics()
    var sourcePendingDelete by remember { mutableStateOf<MusicSourceItem?>(null) }

    val enabledCount = allSources.count { it.isEnabled }

    SettingsSubPageScaffold(
        title = "Audio sources",
        onBack = onBack,
        headerExtra = {
            Text(
                text = "$enabledCount of ${allSources.size} active · Top sources appear first in Home and Search.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    ) {
        items(allSources.size, key = { idx -> "src_${allSources[idx].id}" }) { index ->
            val source = allSources[index]
            val isDefault = settings.defaultSourceId == source.id
            SourcePriorityCard(
                rank = index + 1,
                source = source,
                isDefault = isDefault,
                canMoveUp = index > 0,
                canMoveDown = index < allSources.lastIndex,
                localTrackCount = localTrackCount,
                savedYouTubeApiKey = settings.youtubeApiKey,
                youtubeKeyTestResult = youtubeKeyTestResult,
                onMoveUp = {
                    haptic()
                    onMoveSourceOrder(index, index - 1)
                },
                onMoveDown = {
                    haptic()
                    onMoveSourceOrder(index, index + 1)
                },
                onToggleEnabled = { enabled ->
                    haptic()
                    onToggleSourceEnabled(source, enabled)
                },
                onSetDefault = {
                    haptic()
                    onSetDefaultSource(source.id)
                },
                onEdit = { onEditCustomSource(source) },
                onDelete = { sourcePendingDelete = source },
                onImportLocalFiles = onImportLocalFiles,
                onClearLocalFiles = onClearLocalFiles,
                onSaveYouTubeApiKey = onSaveYouTubeApiKey,
                onClearYouTubeApiKey = onClearYouTubeApiKey,
                onTestYouTubeApiKey = onTestYouTubeApiKey,
            )
        }

        // Outlined "+ Add your own source" card matching inspiration screenshot
        item(key = "add_source_outlined_card") {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, glass.accentGlow.copy(alpha = 0.45f)),
                onClick = {
                    haptic()
                    onAddCustomSource()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 68.dp)
                    .testTag("add_source_button"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = glass.accentGlow.copy(alpha = 1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Add your own source",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = glass.accentGlow.copy(alpha = 1f),
                    )
                }
            }
        }
    }

    sourcePendingDelete?.let { pending ->
        AlertDialog(
            onDismissRequest = { sourcePendingDelete = null },
            shape = RoundedCornerShape(28.dp),
            title = { Text(stringResource(R.string.sources_delete_title)) },
            text = { Text("${pending.name}: ${stringResource(R.string.sources_delete_body)}") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteCustomSource(pending.id)
                        sourcePendingDelete = null
                    }
                ) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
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
private fun SourcePriorityCard(
    rank: Int,
    source: MusicSourceItem,
    isDefault: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    localTrackCount: Int,
    savedYouTubeApiKey: String,
    youtubeKeyTestResult: SourceTestResult,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onSetDefault: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onImportLocalFiles: () -> Unit,
    onClearLocalFiles: () -> Unit,
    onSaveYouTubeApiKey: (String) -> Unit,
    onClearYouTubeApiKey: () -> Unit,
    onTestYouTubeApiKey: (String) -> Unit,
) {
    val glass = LocalGlassTokens.current
    val statusDotColor = when {
        !source.isEnabled -> Color(0xFF94A3B8)
        source.type == MusicSourceType.YOUTUBE && savedYouTubeApiKey.isBlank() -> Color(0xFFF59E0B)
        else -> Color(0xFF22C55E)
    }
    val statusLabel = when {
        !source.isEnabled -> "Off"
        source.type == MusicSourceType.YOUTUBE && savedYouTubeApiKey.isBlank() -> "API key needed"
        source.type == MusicSourceType.LOCAL -> "$localTrackCount imported"
        source.type == MusicSourceType.CUSTOM_API -> if (source.apiKey.isNotBlank()) "API key saved" else "Custom API"
        else -> "Ready"
    }
    val icon = when (source.type) {
        MusicSourceType.AUDIUS -> Icons.Rounded.Radio
        MusicSourceType.LOCAL -> Icons.Rounded.FolderOpen
        MusicSourceType.YOUTUBE -> Icons.Rounded.SmartDisplay
        MusicSourceType.DIRECT_AUDIO -> Icons.Rounded.Link
        MusicSourceType.RADIO_STREAM -> Icons.Rounded.Radio
        MusicSourceType.JSON_PLAYLIST -> Icons.Rounded.ViewList
        MusicSourceType.CUSTOM_API -> Icons.Rounded.Api
    }

    GlassPanel(
        shape = RoundedCornerShape(24.dp),
        elevated = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("source_card_${source.id}"),
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Numbered priority badge + up/down arrows
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$rank",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = glass.accentGlow.copy(alpha = 1f),
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(glass.pillFill),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (source.isEnabled) glass.accentGlow.copy(alpha = 1f) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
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
                                    .clip(CircleShape)
                                    .background(glass.accentGlow.copy(alpha = 0.22f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = "Default",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                    ),
                                    color = glass.accentGlow.copy(alpha = 1f),
                                )
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(statusDotColor),
                        )
                        Text(
                            text = "${source.type.label} · $statusLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Switch(
                    checked = source.isEnabled,
                    onCheckedChange = onToggleEnabled,
                    modifier = Modifier.testTag("source_toggle_${source.id}"),
                )
            }

            // Priority reorder + default + custom edit/delete row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                IconButton(
                    onClick = onMoveUp,
                    enabled = canMoveUp,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowUpward,
                        contentDescription = "Move source up",
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(
                    onClick = onMoveDown,
                    enabled = canMoveDown,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowDownward,
                        contentDescription = "Move source down",
                        modifier = Modifier.size(18.dp),
                    )
                }
                if (!isDefault) {
                    TextButton(onClick = onSetDefault) {
                        Icon(Icons.Rounded.StarBorder, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Default")
                    }
                } else {
                    TextButton(onClick = {}, enabled = false) {
                        Icon(Icons.Rounded.Star, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Primary")
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                if (!source.isBuiltIn) {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, stringResource(R.string.sources_edit), modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            stringResource(R.string.action_delete),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            if (source.type == MusicSourceType.LOCAL) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onImportLocalFiles,
                        shape = CircleShape,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Rounded.FolderOpen, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.sources_import_local))
                    }
                    if (localTrackCount > 0) {
                        TextButton(
                            onClick = onClearLocalFiles,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.sources_clear_local),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }

            if (source.type == MusicSourceType.YOUTUBE) {
                YouTubeApiKeyConfigBlock(
                    savedApiKey = savedYouTubeApiKey,
                    testResult = youtubeKeyTestResult,
                    onSaveKey = onSaveYouTubeApiKey,
                    onClearKey = onClearYouTubeApiKey,
                    onTestKey = onTestYouTubeApiKey,
                )
            }
        }
    }
}

@Composable
private fun YouTubeApiKeyConfigBlock(
    savedApiKey: String,
    testResult: SourceTestResult,
    onSaveKey: (String) -> Unit,
    onClearKey: () -> Unit,
    onTestKey: (String) -> Unit,
) {
    val glass = LocalGlassTokens.current
    var apiKeyInput by remember(savedApiKey) { mutableStateOf(savedApiKey) }
    var showKey by remember { mutableStateOf(false) }

    LaunchedEffect(savedApiKey) {
        if (apiKeyInput.isBlank() && savedApiKey.isNotBlank()) {
            apiKeyInput = savedApiKey
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = apiKeyInput,
            onValueChange = { apiKeyInput = it },
            label = { Text(stringResource(R.string.youtube_api_key_label)) },
            placeholder = { Text(stringResource(R.string.youtube_api_key_placeholder)) },
            singleLine = true,
            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { showKey = !showKey }) {
                    Icon(
                        imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = stringResource(
                            if (showKey) R.string.youtube_cd_hide_key else R.string.youtube_cd_show_key
                        ),
                    )
                }
            },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("youtube_api_key_input"),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = { onSaveKey(apiKeyInput.trim()) },
                enabled = apiKeyInput.isNotBlank(),
                shape = CircleShape,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.youtube_save_key))
            }
            OutlinedButton(
                onClick = { onTestKey(apiKeyInput.trim()) },
                enabled = apiKeyInput.isNotBlank() && testResult !is SourceTestResult.Testing,
                shape = CircleShape,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                if (testResult is SourceTestResult.Testing) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.youtube_test_key))
                }
            }
            if (savedApiKey.isNotBlank() || apiKeyInput.isNotBlank()) {
                TextButton(
                    onClick = {
                        apiKeyInput = ""
                        onClearKey()
                    },
                ) {
                    Text(stringResource(R.string.youtube_clear_key), color = MaterialTheme.colorScheme.error)
                }
            }
        }

        when (testResult) {
            is SourceTestResult.Success -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.Check, null, tint = Color(0xFF22C55E), modifier = Modifier.size(16.dp))
                Text(testResult.summary, style = MaterialTheme.typography.bodySmall, color = Color(0xFF22C55E))
            }
            is SourceTestResult.Failure -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.ErrorOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                Text(testResult.error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            else -> Unit
        }

        GlassPanel(
            shape = RoundedCornerShape(14.dp),
            fillColor = glass.pillFill,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.youtube_setup_title),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.youtube_setup_steps),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
