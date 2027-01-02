package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.BuildConfig
import com.example.R
import com.example.data.auth.onGoogleSignInClicked
import com.example.data.auth.signOutUser
import com.example.data.model.AppSettings
import com.example.data.model.ArtistItem
import com.example.data.model.AudioFormatInfo
import com.example.data.model.MusicSourceItem
import com.example.data.model.PageTransition
import com.example.data.model.SourceTestResult
import com.example.playback.AudioEffectsStatus
import com.example.ui.components.GlassPanel
import com.example.ui.components.LiquidAmbientBackground
import com.example.ui.components.UserAvatar
import com.example.ui.screens.settings.AppearanceSettingsPage
import com.example.ui.screens.settings.AudioSourcesSettingsPage
import com.example.ui.screens.settings.EqualizerSettingsPage
import com.example.ui.screens.settings.LyricsSettingsPage
import com.example.ui.screens.settings.PlaybackSettingsPage
import com.example.ui.screens.settings.SettingsGroupCard
import com.example.ui.screens.settings.SettingsGroupLabel
import com.example.ui.screens.settings.SettingsIconLead
import com.example.ui.screens.settings.SettingsNavRow
import com.example.ui.screens.settings.SettingsRowDivider
import com.example.ui.screens.settings.SoundAndQualitySettingsPage
import com.example.ui.theme.LocalGlassTokens
import com.google.firebase.auth.FirebaseUser

private enum class SettingsRoute {
    HUB,
    AUDIO_SOURCES,
    SOUND_AND_QUALITY,
    EQUALIZER,
    PLAYBACK,
    LYRICS,
    APPEARANCE,
}

@Composable
fun SettingsScreen(
    settings: AppSettings,
    allSources: List<MusicSourceItem>,
    localTrackCount: Int,
    audioFormat: AudioFormatInfo = AudioFormatInfo(),
    effectsStatus: AudioEffectsStatus = AudioEffectsStatus(),
    youtubeKeyTestResult: SourceTestResult = SourceTestResult.Idle,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onResetDefaults: () -> Unit,
    onResetTips: () -> Unit = {},
    onResetSessionHistory: () -> Unit = {},
    onToggleSourceEnabled: (MusicSourceItem, Boolean) -> Unit,
    onSetDefaultSource: (String) -> Unit,
    onMoveSourceOrder: (Int, Int) -> Unit = { _, _ -> },
    onAddCustomSource: () -> Unit,
    onEditCustomSource: (MusicSourceItem) -> Unit,
    onDeleteCustomSource: (String) -> Unit,
    onImportLocalFiles: () -> Unit,
    onClearLocalFiles: () -> Unit,
    onSaveYouTubeApiKey: (String) -> Unit = {},
    onClearYouTubeApiKey: () -> Unit = {},
    onTestYouTubeApiKey: (String) -> Unit = {},
    currentUser: FirebaseUser? = null,
    favoriteArtists: List<ArtistItem> = emptyList(),
    onGoogleSignedIn: (FirebaseUser) -> Unit = {},
    onSignedOut: () -> Unit = {},
    onEditFavoriteArtists: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    startOnAudioSources: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var currentRoute by rememberSaveable(startOnAudioSources) {
        mutableStateOf(if (startOnAudioSources) SettingsRoute.AUDIO_SOURCES else SettingsRoute.HUB)
    }

    AnimatedContent(
        targetState = currentRoute,
        transitionSpec = {
            when (settings.pageTransition) {
                PageTransition.NONE -> fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                PageTransition.FADE -> fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                PageTransition.PUSH -> {
                    if (targetState == SettingsRoute.HUB) {
                        (slideInHorizontally(tween(220)) { -it / 4 } + fadeIn(tween(180))) togetherWith
                            (slideOutHorizontally(tween(220)) { it / 3 } + fadeOut(tween(140)))
                    } else {
                        (slideInHorizontally(tween(220)) { it / 3 } + fadeIn(tween(180))) togetherWith
                            (slideOutHorizontally(tween(220)) { -it / 4 } + fadeOut(tween(140)))
                    }
                }
            }
        },
        modifier = modifier.fillMaxSize(),
        label = "settingsSubPage",
    ) { route ->
        when (route) {
            SettingsRoute.HUB -> SettingsHubPage(
                settings = settings,
                allSources = allSources,
                currentUser = currentUser,
                favoriteArtists = favoriteArtists,
                onBack = onBack,
                onNavigate = { currentRoute = it },
                onGoogleSignedIn = onGoogleSignedIn,
                onSignedOut = onSignedOut,
                onEditFavoriteArtists = onEditFavoriteArtists,
                onOpenAbout = onOpenAbout,
                onResetDefaults = onResetDefaults,
            )

            SettingsRoute.AUDIO_SOURCES -> AudioSourcesSettingsPage(
                settings = settings,
                allSources = allSources,
                localTrackCount = localTrackCount,
                youtubeKeyTestResult = youtubeKeyTestResult,
                onBack = { currentRoute = SettingsRoute.HUB },
                onToggleSourceEnabled = onToggleSourceEnabled,
                onSetDefaultSource = onSetDefaultSource,
                onMoveSourceOrder = onMoveSourceOrder,
                onAddCustomSource = onAddCustomSource,
                onEditCustomSource = onEditCustomSource,
                onDeleteCustomSource = onDeleteCustomSource,
                onImportLocalFiles = onImportLocalFiles,
                onClearLocalFiles = onClearLocalFiles,
                onSaveYouTubeApiKey = onSaveYouTubeApiKey,
                onClearYouTubeApiKey = onClearYouTubeApiKey,
                onTestYouTubeApiKey = onTestYouTubeApiKey,
            )

            SettingsRoute.SOUND_AND_QUALITY -> SoundAndQualitySettingsPage(
                settings = settings,
                audioFormat = audioFormat,
                effectsStatus = effectsStatus,
                onBack = { currentRoute = SettingsRoute.HUB },
                onUpdateSettings = onUpdateSettings,
                onOpenEqualizer = { currentRoute = SettingsRoute.EQUALIZER },
            )

            SettingsRoute.EQUALIZER -> EqualizerSettingsPage(
                settings = settings,
                effectsStatus = effectsStatus,
                onBack = { currentRoute = SettingsRoute.SOUND_AND_QUALITY },
                onUpdateSettings = onUpdateSettings,
            )

            SettingsRoute.PLAYBACK -> PlaybackSettingsPage(
                settings = settings,
                onBack = { currentRoute = SettingsRoute.HUB },
                onUpdateSettings = onUpdateSettings,
                onResetSessionHistory = onResetSessionHistory,
            )

            SettingsRoute.LYRICS -> LyricsSettingsPage(
                settings = settings,
                onBack = { currentRoute = SettingsRoute.HUB },
                onUpdateSettings = onUpdateSettings,
            )

            SettingsRoute.APPEARANCE -> AppearanceSettingsPage(
                settings = settings,
                onBack = { currentRoute = SettingsRoute.HUB },
                onUpdateSettings = onUpdateSettings,
                onResetTips = onResetTips,
            )
        }
    }
}

@Composable
private fun SettingsHubPage(
    settings: AppSettings,
    allSources: List<MusicSourceItem>,
    currentUser: FirebaseUser?,
    favoriteArtists: List<ArtistItem>,
    onBack: () -> Unit,
    onNavigate: (SettingsRoute) -> Unit,
    onGoogleSignedIn: (FirebaseUser) -> Unit,
    onSignedOut: () -> Unit,
    onEditFavoriteArtists: () -> Unit,
    onOpenAbout: () -> Unit,
    onResetDefaults: () -> Unit,
) {
    val glass = LocalGlassTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var searchQuery by remember { mutableStateOf("") }
    var showAccountDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    BackHandler(onBack = onBack)

    val q = searchQuery.trim().lowercase()
    fun matches(vararg keywords: String): Boolean =
        q.isEmpty() || keywords.any { it.lowercase().contains(q) }

    val showAccount = matches("account", "google", "sign in", "sign out", "profile", "sync")
    val showArtists = matches("artists", "favourite", "favorite", "taste", "recommendations")
    val showSources = matches("audio", "sources", "audius", "youtube", "api", "key", "local", "files", "radio", "stream", "priority", "order")
    val showSound = matches("sound", "quality", "equalizer", "eq", "bass", "clarity", "spatial", "loudness", "volume", "codec", "effects")
    val showPlayback = matches("playback", "crossfade", "fade", "autoplay", "shuffle", "repeat", "headphones", "video", "recents", "mute")
    val showLyrics = matches("lyrics", "synced", "text", "size", "alignment", "glow", "blur", "screen", "lrclib", "status bar")
    val showAppearance = matches("appearance", "theme", "light", "dark", "pure black", "oled", "material", "glass", "frost", "blur", "color", "colour", "accent", "palette", "artwork", "haptics", "tips", "dock", "lite", "performance", "animation")
    val showAbout = matches("about", "version", "build", "developer", "github", "ali", "kira", "source")
    val showReset = matches("reset", "defaults", "restore")
    val anyMatch = showAccount || showArtists || showSources || showSound || showPlayback || showLyrics || showAppearance || showAbout || showReset

    val enabledSourceCount = allSources.count { it.isEnabled }
    val activeEffectsCount = listOf(
        settings.equalizerEnabled,
        settings.loudnessNormalization,
        settings.clarityEnabled,
        settings.spatialAudioEnabled,
    ).count { it }

    LiquidAmbientBackground(modifier = Modifier.fillMaxSize()) {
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
                    .padding(horizontal = 16.dp)
                    .testTag("settings_screen"),
                contentPadding = PaddingValues(top = 10.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "hub_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                        Text(
                            text = stringResource(R.string.settings_title),
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.settings_search_hint),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.cd_clear_search),
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = CircleShape,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = glass.pillFill,
                                unfocusedContainerColor = glass.pillFill,
                                focusedBorderColor = glass.accentGlow.copy(alpha = 0.6f),
                                unfocusedBorderColor = Color.Transparent,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_search_input"),
                        )
                    }
                }

                if (!anyMatch) {
                    item(key = "hub_no_matches") {
                        Text(
                            text = stringResource(R.string.settings_no_matches),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                        )
                    }
                }

                // YOU
                if (showAccount || showArtists) {
                    item(key = "hub_you_label") {
                        SettingsGroupLabel(stringResource(R.string.settings_group_you))
                    }
                    item(key = "hub_you_card") {
                        SettingsGroupCard {
                            if (showAccount) {
                                SettingsNavRow(
                                    leading = { UserAvatar(user = currentUser, size = 32.dp) },
                                    title = "Account & integrations",
                                    subtitle = currentUser?.displayName?.takeIf { it.isNotBlank() }
                                        ?: currentUser?.email
                                        ?: stringResource(R.string.settings_account_subtitle_guest),
                                    onClick = { showAccountDialog = true },
                                    testTag = "hub_account_row",
                                )
                            }
                            if (showAccount && showArtists) SettingsRowDivider()
                            if (showArtists) {
                                SettingsNavRow(
                                    leading = {
                                        SettingsIconLead(
                                            Icons.Rounded.Favorite,
                                            tint = glass.accentGlow.copy(alpha = 1f),
                                        )
                                    },
                                    title = stringResource(R.string.settings_favorite_artists),
                                    subtitle = if (favoriteArtists.isEmpty()) {
                                        stringResource(R.string.settings_no_favorite_artists)
                                    } else {
                                        favoriteArtists.take(4).joinToString(", ") { it.name } +
                                            if (favoriteArtists.size > 4) " +${favoriteArtists.size - 4}" else ""
                                    },
                                    onClick = onEditFavoriteArtists,
                                    testTag = "settings_edit_artists_button",
                                )
                            }
                        }
                    }
                }

                // LISTENING
                if (showSources || showSound || showPlayback || showLyrics) {
                    item(key = "hub_listening_label") {
                        SettingsGroupLabel(stringResource(R.string.settings_group_listening))
                    }
                    item(key = "hub_listening_card") {
                        SettingsGroupCard {
                            var needsDivider = false
                            if (showSources) {
                                SettingsNavRow(
                                    leading = { SettingsIconLead(Icons.Rounded.Extension) },
                                    title = "Audio sources",
                                    subtitle = "$enabledSourceCount active · choose the priority order, YouTube key & local files",
                                    onClick = { onNavigate(SettingsRoute.AUDIO_SOURCES) },
                                    testTag = "hub_sources_row",
                                )
                                needsDivider = true
                            }
                            if (showSound) {
                                if (needsDivider) SettingsRowDivider()
                                SettingsNavRow(
                                    leading = { SettingsIconLead(Icons.Rounded.GraphicEq) },
                                    title = "Sound and quality",
                                    subtitle = if (activeEffectsCount > 0) {
                                        "Loudness, equalizer, bass & spatial · $activeEffectsCount on"
                                    } else {
                                        "Loudness, equalizer, clarity, spatial & output info"
                                    },
                                    onClick = { onNavigate(SettingsRoute.SOUND_AND_QUALITY) },
                                    testTag = "hub_sound_row",
                                )
                                needsDivider = true
                            }
                            if (showPlayback) {
                                if (needsDivider) SettingsRowDivider()
                                SettingsNavRow(
                                    leading = { SettingsIconLead(Icons.Rounded.PlayArrow) },
                                    title = "Playback",
                                    subtitle = "Crossfade, fade on pause, smart shuffle, autoplay & videos",
                                    onClick = { onNavigate(SettingsRoute.PLAYBACK) },
                                    testTag = "hub_playback_row",
                                )
                                needsDivider = true
                            }
                            if (showLyrics) {
                                if (needsDivider) SettingsRowDivider()
                                SettingsNavRow(
                                    leading = { SettingsIconLead(Icons.Rounded.Lyrics) },
                                    title = "Lyrics",
                                    subtitle = "Synced display, size, alignment, glow, blur & full screen",
                                    onClick = { onNavigate(SettingsRoute.LYRICS) },
                                    testTag = "hub_lyrics_row",
                                )
                            }
                        }
                    }
                }

                // LOOK AND FEEL
                if (showAppearance) {
                    item(key = "hub_look_label") {
                        SettingsGroupLabel(stringResource(R.string.settings_group_look_and_feel))
                    }
                    item(key = "hub_look_card") {
                        SettingsGroupCard {
                            SettingsNavRow(
                                leading = { SettingsIconLead(Icons.Rounded.Palette) },
                                title = "Appearance",
                                subtitle = "Theme, pure black, colours, Liquid Glass, smoothness & dock",
                                onClick = { onNavigate(SettingsRoute.APPEARANCE) },
                                testTag = "hub_appearance_row",
                            )
                        }
                    }
                }

                // APP
                if (showAbout || showReset) {
                    item(key = "hub_app_label") {
                        SettingsGroupLabel(stringResource(R.string.settings_group_app))
                    }
                    item(key = "hub_app_card") {
                        SettingsGroupCard {
                            if (showAbout) {
                                SettingsNavRow(
                                    leading = { SettingsIconLead(Icons.Rounded.Info) },
                                    title = stringResource(R.string.settings_about_title),
                                    subtitle = stringResource(R.string.settings_about_subtitle),
                                    trailingText = "v${BuildConfig.VERSION_NAME}",
                                    onClick = onOpenAbout,
                                    testTag = "settings_about_row",
                                )
                            }
                            if (showAbout && showReset) SettingsRowDivider()
                            if (showReset) {
                                SettingsNavRow(
                                    leading = {
                                        SettingsIconLead(
                                            Icons.Rounded.RestartAlt,
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    },
                                    title = stringResource(R.string.settings_reset_defaults),
                                    subtitle = "Restore theme, glass, lyrics, sound and playback preferences",
                                    onClick = { showResetDialog = true },
                                    testTag = "settings_reset_button",
                                )
                            }
                        }
                    }
                }

                item(key = "hub_footer") {
                    Text(
                        text = stringResource(
                            R.string.settings_footer_format,
                            BuildConfig.VERSION_NAME,
                            BuildConfig.VERSION_CODE,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 12.dp),
                    )
                }
            }
        }
    }

    if (showAccountDialog) {
        AlertDialog(
            onDismissRequest = { showAccountDialog = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Account & sync") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        UserAvatar(user = currentUser, size = 44.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = currentUser?.displayName?.takeIf { it.isNotBlank() }
                                    ?: stringResource(R.string.settings_guest_mode),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = currentUser?.email ?: stringResource(R.string.settings_guest_mode_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (!authError.isNullOrBlank()) {
                        Text(
                            text = authError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                if (currentUser != null) {
                    OutlinedButton(
                        onClick = {
                            authError = null
                            signOutUser(
                                credentialManager = credentialManager,
                                scope = scope,
                                onComplete = {
                                    onSignedOut()
                                    showAccountDialog = false
                                },
                            )
                        },
                        shape = CircleShape,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.settings_sign_out))
                    }
                } else {
                    Button(
                        onClick = {
                            isSigningIn = true
                            authError = null
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onAuthSuccess = { user ->
                                    isSigningIn = false
                                    authError = null
                                    onGoogleSignedIn(user)
                                    showAccountDialog = false
                                },
                                onAuthError = { msg ->
                                    isSigningIn = false
                                    authError = msg
                                },
                                onAuthCancelled = { isSigningIn = false },
                            )
                        },
                        enabled = !isSigningIn,
                        shape = CircleShape,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        if (isSigningIn) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Text(stringResource(R.string.onboarding_sign_in_google))
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showAccountDialog = false }) {
                    Text(stringResource(R.string.cd_close))
                }
            },
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text(stringResource(R.string.settings_reset_dialog_title)) },
            text = { Text(stringResource(R.string.settings_reset_dialog_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetDefaults()
                        showResetDialog = false
                    }
                ) {
                    Text(stringResource(R.string.action_reset), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}
