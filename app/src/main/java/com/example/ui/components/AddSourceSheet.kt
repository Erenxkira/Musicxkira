package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Api
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CUSTOM_API_EXAMPLE
import com.example.data.model.JSON_PLAYLIST_EXAMPLE
import com.example.data.model.MusicSourceItem
import com.example.data.model.MusicSourceType
import com.example.data.model.SourceTestResult
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalGlassTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddOrEditSourceSheet(
    editingSource: MusicSourceItem?,
    testResult: SourceTestResult,
    onTestSource: (MusicSourceType, String, String) -> Unit,
    onClearTestResult: () -> Unit,
    onSave: (
        id: String?,
        name: String,
        type: MusicSourceType,
        url: String,
        artist: String,
        artworkUrl: String,
        lyricsUrl: String,
        apiKey: String,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    val glass = LocalGlassTokens.current
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedType by remember(editingSource) {
        mutableStateOf(editingSource?.type ?: MusicSourceType.DIRECT_AUDIO)
    }
    var name by remember(editingSource) { mutableStateOf(editingSource?.name.orEmpty()) }
    var url by remember(editingSource) { mutableStateOf(editingSource?.url.orEmpty()) }
    var artist by remember(editingSource) { mutableStateOf(editingSource?.artist.orEmpty()) }
    var artworkUrl by remember(editingSource) { mutableStateOf(editingSource?.artworkUrl.orEmpty()) }
    var lyricsUrl by remember(editingSource) { mutableStateOf(editingSource?.lyricsUrl.orEmpty()) }
    var apiKey by remember(editingSource) { mutableStateOf(editingSource?.apiKey.orEmpty()) }
    var showApiKey by remember { mutableStateOf(false) }
    var copiedExample by remember { mutableStateOf(false) }

    LaunchedEffect(url, apiKey, selectedType) {
        // Clear stale test status when user changes the link, key, or type
        if (testResult !is SourceTestResult.Idle && testResult !is SourceTestResult.Testing) {
            onClearTestResult()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(
                    if (editingSource == null) R.string.sources_add else R.string.sources_edit
                ),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            // Type selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GlassChip(
                    label = "Audio URL",
                    selected = selectedType == MusicSourceType.DIRECT_AUDIO,
                    leadingIcon = Icons.Rounded.Link,
                    onClick = { selectedType = MusicSourceType.DIRECT_AUDIO },
                    modifier = Modifier.testTag("source_type_direct"),
                )
                GlassChip(
                    label = "Radio stream",
                    selected = selectedType == MusicSourceType.RADIO_STREAM,
                    leadingIcon = Icons.Rounded.Radio,
                    onClick = { selectedType = MusicSourceType.RADIO_STREAM },
                    modifier = Modifier.testTag("source_type_radio"),
                )
                GlassChip(
                    label = "JSON playlist",
                    selected = selectedType == MusicSourceType.JSON_PLAYLIST,
                    leadingIcon = Icons.Rounded.ViewList,
                    onClick = { selectedType = MusicSourceType.JSON_PLAYLIST },
                    modifier = Modifier.testTag("source_type_json"),
                )
                GlassChip(
                    label = "Custom API",
                    selected = selectedType == MusicSourceType.CUSTOM_API,
                    leadingIcon = Icons.Rounded.Api,
                    onClick = { selectedType = MusicSourceType.CUSTOM_API },
                    modifier = Modifier.testTag("source_type_custom_api"),
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.sources_name_label)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("source_name_input"),
            )

            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                label = {
                    Text(
                        if (selectedType == MusicSourceType.CUSTOM_API) {
                            "API endpoint URL template"
                        } else {
                            stringResource(R.string.sources_url_label)
                        }
                    )
                },
                placeholder = {
                    Text(
                        when (selectedType) {
                            MusicSourceType.DIRECT_AUDIO -> "https://example.com/song.mp3"
                            MusicSourceType.RADIO_STREAM -> "https://stream.example.com/live"
                            MusicSourceType.JSON_PLAYLIST -> "https://example.com/playlist.json"
                            MusicSourceType.CUSTOM_API -> "https://api.example.com/search?q={query}"
                            else -> "https://"
                        }
                    )
                },
                supportingText = if (selectedType == MusicSourceType.CUSTOM_API) {
                    {
                        Text("Use {query} where the search text goes. Add {key} if your API expects the key in the URL; otherwise it is sent as Bearer / X-API-Key header.")
                    }
                } else null,
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("source_url_input"),
            )

            if (selectedType == MusicSourceType.CUSTOM_API) {
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("API key (optional, stored on device)") },
                    singleLine = true,
                    visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showApiKey = !showApiKey }) {
                            Icon(
                                imageVector = if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showApiKey) "Hide API key" else "Show API key",
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("source_api_key_input"),
                )
            }

            if (selectedType != MusicSourceType.JSON_PLAYLIST && selectedType != MusicSourceType.CUSTOM_API) {
                OutlinedTextField(
                    value = artist,
                    onValueChange = { artist = it },
                    label = { Text(stringResource(R.string.sources_artist_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            OutlinedTextField(
                value = artworkUrl,
                onValueChange = { artworkUrl = it },
                label = { Text(stringResource(R.string.sources_artwork_url_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            if (selectedType != MusicSourceType.JSON_PLAYLIST && selectedType != MusicSourceType.CUSTOM_API) {
                OutlinedTextField(
                    value = lyricsUrl,
                    onValueChange = { lyricsUrl = it },
                    label = { Text(stringResource(R.string.sources_lyrics_url_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Live Test result banner
            when (testResult) {
                is SourceTestResult.Idle -> Unit
                is SourceTestResult.Testing -> {
                    GlassPanel(
                        shape = RoundedCornerShape(16.dp),
                        fillColor = glass.pillFill,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = glass.accentGlow,
                            )
                            Text(
                                text = stringResource(R.string.sources_testing),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                is SourceTestResult.Success -> {
                    GlassPanel(
                        shape = RoundedCornerShape(16.dp),
                        fillColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("source_test_success"),
                        contentPadding = PaddingValues(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = testResult.summary,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                is SourceTestResult.Failure -> {
                    GlassPanel(
                        shape = RoundedCornerShape(16.dp),
                        fillColor = MaterialTheme.colorScheme.error.copy(alpha = 0.16f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("source_test_error"),
                        contentPadding = PaddingValues(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = testResult.error,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            // JSON / API Format Example panel
            if (selectedType == MusicSourceType.JSON_PLAYLIST || selectedType == MusicSourceType.CUSTOM_API) {
                val exampleText = if (selectedType == MusicSourceType.CUSTOM_API) {
                    CUSTOM_API_EXAMPLE
                } else {
                    JSON_PLAYLIST_EXAMPLE
                }
                GlassPanel(
                    shape = RoundedCornerShape(18.dp),
                    elevated = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("json_example_panel"),
                    contentPadding = PaddingValues(12.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (selectedType == MusicSourceType.CUSTOM_API) {
                                    "Supported JSON response"
                                } else {
                                    stringResource(R.string.sources_json_example_title)
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            TextButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(exampleText))
                                    copiedExample = true
                                },
                                modifier = Modifier.height(48.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    stringResource(
                                        if (copiedExample) R.string.sources_copied else R.string.sources_copy_example
                                    )
                                )
                            }
                        }
                        Text(
                            text = exampleText,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .padding(10.dp),
                        )
                    }
                }
            }

            // Test + Save buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { onTestSource(selectedType, url, apiKey) },
                    enabled = url.isNotBlank() && testResult !is SourceTestResult.Testing,
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("source_test_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.sources_test))
                }

                Button(
                    onClick = {
                        onSave(
                            editingSource?.id,
                            name.trim(),
                            selectedType,
                            url.trim(),
                            artist.trim(),
                            artworkUrl.trim(),
                            lyricsUrl.trim(),
                            apiKey.trim(),
                        )
                    },
                    enabled = name.isNotBlank() && url.isNotBlank(),
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("source_save_button"),
                ) {
                    Text(stringResource(R.string.action_save))
                }
            }
        }
    }
}
