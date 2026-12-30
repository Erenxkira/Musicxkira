package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.data.auth.onGoogleSignInClicked
import com.example.data.model.ARTIST_REGION_FILTERS
import com.example.data.model.ArtistItem
import com.example.data.model.OnboardingStep
import com.example.ui.OnboardingUiState
import com.example.ui.components.FrostedBarSurface
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassEmptyOrErrorState
import com.example.ui.components.GlassPanel
import com.example.ui.components.LiquidAmbientBackground
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.LocalReducedMotion
import com.google.firebase.auth.FirebaseUser

@Composable
fun OnboardingFlow(
    state: OnboardingUiState,
    onGoogleSignedIn: (FirebaseUser, Boolean, () -> Unit) -> Unit,
    onArtistSearchChange: (String) -> Unit,
    onRetryLoadArtists: () -> Unit,
    onRegionFilterChange: (String) -> Unit = {},
    onFinishWithArtists: (List<ArtistItem>) -> Unit,
    onSkipArtists: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var step by rememberSaveable { mutableStateOf(OnboardingStep.WELCOME) }
    var isSigningIn by remember { mutableStateOf(false) }
    var loginError by remember { mutableStateOf<String?>(null) }

    val selectedMap = remember { mutableStateMapOf<String, ArtistItem>() }

    BackHandler(enabled = step != OnboardingStep.WELCOME) {
        step = when (step) {
            OnboardingStep.ARTISTS -> OnboardingStep.LOGIN
            OnboardingStep.LOGIN -> OnboardingStep.WELCOME
            OnboardingStep.WELCOME -> OnboardingStep.WELCOME
        }
    }

    LiquidAmbientBackground(intensity = 1.2f, modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
            contentAlignment = Alignment.TopCenter,
        ) {
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val forward = targetState.ordinal >= initialState.ordinal
                    val slideIn = slideInHorizontally(
                        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                    ) { if (forward) it else -it / 2 } + fadeIn(tween(220))
                    val slideOut = slideOutHorizontally(
                        tween(200)
                    ) { if (forward) -it / 3 else it } + fadeOut(tween(180))
                    slideIn togetherWith slideOut
                },
                label = "onboardingStep",
                modifier = Modifier.fillMaxSize(),
            ) { currentStep ->
                when (currentStep) {
                    OnboardingStep.WELCOME -> WelcomeStep(
                        onGetStarted = { step = OnboardingStep.LOGIN },
                    )

                    OnboardingStep.LOGIN -> LoginStep(
                        isSigningIn = isSigningIn || state.isSyncingCloud,
                        errorMessage = loginError ?: state.authMessage,
                        onBack = { step = OnboardingStep.WELCOME },
                        onSignInSuccess = { user ->
                            isSigningIn = false
                            loginError = null
                            // ViewModel checks Firestore: returning users skip straight to Home without flicker
                            onGoogleSignedIn(user, true) {
                                step = OnboardingStep.ARTISTS
                            }
                        },
                        onSignInStarted = {
                            isSigningIn = true
                            loginError = null
                        },
                        onSignInError = { msg ->
                            isSigningIn = false
                            loginError = msg
                        },
                        onSignInCancelled = {
                            isSigningIn = false
                        },
                        onSkip = {
                            loginError = null
                            step = OnboardingStep.ARTISTS
                        },
                    )

                    OnboardingStep.ARTISTS -> ArtistPickerStep(
                        state = state,
                        selectedMap = selectedMap,
                        isEditingFromSettings = false,
                        onBack = { step = OnboardingStep.LOGIN },
                        onSearchChange = onArtistSearchChange,
                        onRetry = onRetryLoadArtists,
                        onRegionFilterChange = onRegionFilterChange,
                        onPrimaryAction = {
                            onFinishWithArtists(selectedMap.values.toList())
                        },
                        onSkip = onSkipArtists,
                    )
                }
            }
        }
    }
}

@Composable
fun EditFavoriteArtistsScreen(
    state: OnboardingUiState,
    initialSelected: List<ArtistItem>,
    onBack: () -> Unit,
    onArtistSearchChange: (String) -> Unit,
    onRetryLoadArtists: () -> Unit,
    onRegionFilterChange: (String) -> Unit = {},
    onSave: (List<ArtistItem>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedMap = remember {
        mutableStateMapOf<String, ArtistItem>().apply {
            initialSelected.forEach { put(it.id, it) }
        }
    }

    BackHandler(onBack = onBack)

    LiquidAmbientBackground(intensity = 1.1f, modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
        ) {
            ArtistPickerStep(
                state = state,
                selectedMap = selectedMap,
                isEditingFromSettings = true,
                onBack = onBack,
                onSearchChange = onArtistSearchChange,
                onRetry = onRetryLoadArtists,
                onRegionFilterChange = onRegionFilterChange,
                onPrimaryAction = { onSave(selectedMap.values.toList()) },
                onSkip = onBack,
            )
        }
    }
}

@Composable
private fun WelcomeStep(
    onGetStarted: () -> Unit,
) {
    val glass = LocalGlassTokens.current
    val reducedMotion = LocalReducedMotion.current
    val scrollState = rememberScrollState()

    val infinite = rememberInfiniteTransition(label = "welcomePulse")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .widthIn(max = 560.dp)
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = stringResource(R.string.onboarding_step_label, 1, 3),
                style = MaterialTheme.typography.labelMedium,
                color = glass.accentGlow.copy(alpha = 1f),
            )
            Spacer(modifier = Modifier.height(20.dp))

            // Brand emblem surrounded by breathing ambient rings
            Box(
                modifier = Modifier.size(164.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val maxR = size.minDimension / 2f
                    val ring1 = if (reducedMotion) maxR * 0.78f else maxR * (0.58f + pulse * 0.42f)
                    val alpha1 = if (reducedMotion) 0.25f else (1f - pulse) * 0.38f
                    drawCircle(
                        color = glass.accentGlow.copy(alpha = alpha1),
                        radius = ring1,
                        style = Stroke(width = 2.dp.toPx()),
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                glass.ambientPrimary.copy(alpha = 0.28f),
                                Color.Transparent,
                            )
                        ),
                        radius = maxR * 0.88f,
                    )
                }

                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .border(
                            width = 1.4.dp,
                            color = glass.accentGlow.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(28.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.kira_icon_fg_1798508153462),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = stringResource(R.string.onboarding_welcome_title),
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.onboarding_welcome_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(28.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                WelcomeFeatureCard(
                    icon = Icons.Rounded.GraphicEq,
                    title = stringResource(R.string.onboarding_feature_stream_title),
                    body = stringResource(R.string.onboarding_feature_stream_body),
                )
                WelcomeFeatureCard(
                    icon = Icons.Rounded.Lyrics,
                    title = stringResource(R.string.onboarding_feature_lyrics_title),
                    body = stringResource(R.string.onboarding_feature_lyrics_body),
                )
                WelcomeFeatureCard(
                    icon = Icons.Rounded.AutoAwesome,
                    title = stringResource(R.string.onboarding_feature_taste_title),
                    body = stringResource(R.string.onboarding_feature_taste_body),
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onGetStarted,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .testTag("onboarding_get_started_button"),
        ) {
            Text(
                text = stringResource(R.string.onboarding_get_started),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
        }
    }
}

@Composable
private fun WelcomeFeatureCard(
    icon: ImageVector,
    title: String,
    body: String,
) {
    val glass = LocalGlassTokens.current
    GlassPanel(
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(glass.accentGlow.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = glass.accentGlow.copy(alpha = 1f),
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun LoginStep(
    isSigningIn: Boolean,
    errorMessage: String?,
    onBack: () -> Unit,
    onSignInStarted: () -> Unit,
    onSignInSuccess: (FirebaseUser) -> Unit,
    onSignInError: (String) -> Unit,
    onSignInCancelled: () -> Unit,
    onSkip: () -> Unit,
) {
    val glass = LocalGlassTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .widthIn(max = 560.dp)
            .padding(horizontal = 24.dp, vertical = 14.dp),
    ) {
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
                        .testTag("onboarding_login_back_button"),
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
                text = stringResource(R.string.onboarding_step_label, 2, 3),
                style = MaterialTheme.typography.labelMedium,
                color = glass.accentGlow.copy(alpha = 1f),
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            GlassPanel(
                shape = RoundedCornerShape(30.dp),
                elevated = true,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(24.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(glass.accentGlow.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudSync,
                            contentDescription = null,
                            tint = glass.accentGlow.copy(alpha = 1f),
                            modifier = Modifier.size(36.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = stringResource(R.string.onboarding_login_title),
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = stringResource(R.string.onboarding_login_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )

                    if (!errorMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.error.copy(alpha = 0.14f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    Button(
                        onClick = {
                            onSignInStarted()
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onAuthSuccess = onSignInSuccess,
                                onAuthError = onSignInError,
                                onAuthCancelled = onSignInCancelled,
                            )
                        },
                        enabled = !isSigningIn,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("onboarding_google_sign_in_button"),
                    ) {
                        if (isSigningIn) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = stringResource(R.string.onboarding_sign_in_google),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = onSkip,
            enabled = !isSigningIn,
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("onboarding_login_skip_button"),
        ) {
            Text(
                text = stringResource(R.string.onboarding_skip_for_now),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            )
        }
    }
}

@Composable
private fun ArtistPickerStep(
    state: OnboardingUiState,
    selectedMap: MutableMap<String, ArtistItem>,
    isEditingFromSettings: Boolean,
    onBack: () -> Unit,
    onSearchChange: (String) -> Unit,
    onRetry: () -> Unit,
    onRegionFilterChange: (String) -> Unit = {},
    onPrimaryAction: () -> Unit,
    onSkip: () -> Unit,
) {
    val glass = LocalGlassTokens.current
    val showingSearch = state.artistSearchQuery.isNotBlank()
    val displayedArtists = remember(showingSearch, state.artistSearchResults, state.artistsCatalog) {
        if (showingSearch) state.artistSearchResults else state.artistsCatalog
    }
    val isLoading = if (showingSearch) state.isSearchingArtists else state.isLoadingArtists
    val selectedCount = selectedMap.size

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = if (maxWidth >= 600.dp) 3 else 2

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter),
        ) {
            // Header + Search bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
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
                                .testTag("artist_picker_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        if (!isEditingFromSettings) {
                            Text(
                                text = stringResource(R.string.onboarding_step_label, 3, 3),
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.accentGlow.copy(alpha = 1f),
                            )
                        }
                        Text(
                            text = stringResource(R.string.onboarding_artists_title),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.onboarding_artists_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                OutlinedTextField(
                    value = state.artistSearchQuery,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.onboarding_search_artists_hint),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = glass.accentGlow,
                        )
                    },
                    trailingIcon = {
                        if (state.artistSearchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchChange("") },
                                modifier = Modifier.testTag("artist_search_clear_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_clear_search),
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = glass.accentGlow,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                        focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.30f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("artist_search_input"),
                )

                androidx.compose.foundation.lazy.LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(ARTIST_REGION_FILTERS.size) { idx ->
                        val region = ARTIST_REGION_FILTERS[idx]
                        GlassChip(
                            label = region,
                            selected = !showingSearch && state.selectedRegionFilter == region,
                            onClick = {
                                if (showingSearch) onSearchChange("")
                                onRegionFilterChange(region)
                            },
                            modifier = Modifier.testTag("artist_region_$region"),
                        )
                    }
                }
            }

            // Grid content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                when {
                    isLoading -> {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(color = glass.accentGlow)
                            Text(
                                text = stringResource(R.string.onboarding_loading_artists),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    !showingSearch && state.artistError != null && displayedArtists.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            GlassEmptyOrErrorState(
                                icon = Icons.Rounded.ErrorOutline,
                                title = stringResource(R.string.onboarding_artists_error_title),
                                body = state.artistError,
                                actionLabel = stringResource(R.string.action_retry),
                                onAction = onRetry,
                            )
                        }
                    }

                    displayedArtists.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            GlassEmptyOrErrorState(
                                icon = Icons.Rounded.PersonSearch,
                                title = stringResource(R.string.onboarding_no_artists_title),
                                body = stringResource(R.string.onboarding_no_artists_body),
                                actionLabel = if (showingSearch) {
                                    stringResource(R.string.cd_clear_search)
                                } else {
                                    stringResource(R.string.action_retry)
                                },
                                onAction = {
                                    if (showingSearch) onSearchChange("") else onRetry()
                                },
                            )
                        }
                    }

                    else -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(columns),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 4.dp,
                                bottom = 140.dp,
                            ),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("artist_picker_grid"),
                        ) {
                            items(
                                items = displayedArtists,
                                key = { it.id },
                            ) { artist ->
                                val isSelected = selectedMap.containsKey(artist.id)
                                ArtistSelectableCard(
                                    artist = artist,
                                    selected = isSelected,
                                    onClick = {
                                        if (isSelected) {
                                            selectedMap.remove(artist.id)
                                        } else {
                                            selectedMap[artist.id] = artist
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom frosted selection dock
        FrostedBarSurface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 0.dp, bottomEnd = 0.dp),
            borderWidth = 1.dp,
            tintStrength = 0.16f,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_selected_count, selectedCount),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (selectedCount > 0) {
                            glass.accentGlow.copy(alpha = 1f)
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.testTag("artist_selected_count"),
                    )
                    Text(
                        text = if (selectedCount >= 3) {
                            stringResource(R.string.onboarding_great_selection)
                        } else {
                            stringResource(R.string.onboarding_suggest_three)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 10.dp),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!isEditingFromSettings) {
                        TextButton(
                            onClick = onSkip,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("artist_picker_skip_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.onboarding_skip),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            )
                        }
                    }

                    Button(
                        onClick = onPrimaryAction,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("artist_picker_continue_button"),
                    ) {
                        Text(
                            text = if (isEditingFromSettings) {
                                stringResource(R.string.onboarding_save)
                            } else {
                                stringResource(R.string.onboarding_continue)
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtistSelectableCard(
    artist: ArtistItem,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val glass = LocalGlassTokens.current
    val reducedMotion = LocalReducedMotion.current

    val scale by animateFloatAsState(
        targetValue = if (selected && !reducedMotion) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "artistCardScale",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            glass.accentGlow
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = if (glass.isDark) 0.14f else 0.10f)
        },
        animationSpec = tween(if (reducedMotion) 80 else 220),
        label = "artistCardBorder",
    )
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            glass.accentGlow.copy(alpha = if (glass.isDark) 0.18f else 0.14f)
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = if (glass.isDark) 0.42f else 0.58f)
        },
        animationSpec = tween(if (reducedMotion) 80 else 220),
        label = "artistCardFill",
    )

    val initials = remember(artist.name) {
        artist.name.split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifEmpty { "♪" }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(22.dp))
            .background(containerColor)
            .border(
                width = if (selected) 2.2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(22.dp),
            )
            .clickable(onClick = onClick)
            .padding(12.dp)
            .testTag("artist_card_${artist.id}"),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .aspectRatio(1f),
                contentAlignment = Alignment.Center,
            ) {
                SubcomposeAsyncImage(
                    model = artist.photoUrl,
                    contentDescription = artist.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(glass.ambientPrimary.copy(alpha = 0.2f)),
                    loading = {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(glass.ambientPrimary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = initials,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = glass.accentGlow.copy(alpha = 1f),
                            )
                        }
                    },
                    error = {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            glass.ambientPrimary.copy(alpha = 0.35f),
                                            glass.accentGlow.copy(alpha = 0.25f),
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = initials,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    },
                )

                androidx.compose.animation.AnimatedVisibility(
                    visible = selected,
                    enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                    exit = scaleOut() + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(28.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(glass.accentGlow)
                            .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color(0xFF0A101D),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = artist.name,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    ),
                    color = if (selected) {
                        glass.accentGlow.copy(alpha = 1f)
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                if (artist.isVerified) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = glass.accentGlow,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}
