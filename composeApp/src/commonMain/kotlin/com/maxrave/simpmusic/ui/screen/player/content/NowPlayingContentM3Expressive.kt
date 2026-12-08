package com.maxrave.simpmusic.ui.screen.player.content

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.MarqueeAnimationMode
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.materialkolor.PaletteStyle
import com.materialkolor.ktx.themeColorOrNull
import com.materialkolor.rememberDynamicColorScheme
import com.maxrave.domain.mediaservice.handler.RepeatState
import com.maxrave.simpmusic.Platform
import com.maxrave.simpmusic.expect.ui.toReadableBitmap
import com.maxrave.simpmusic.extension.LeftToRight
import com.maxrave.simpmusic.extension.elapsedLabel
import com.maxrave.simpmusic.extension.formatDuration
import com.maxrave.simpmusic.extension.lengthLabel
import com.maxrave.simpmusic.extension.getScreenSizeInfo
import com.maxrave.simpmusic.extension.isElementVisible
import com.maxrave.simpmusic.extension.smoothScrimBrush
import com.maxrave.simpmusic.getPlatform
import com.maxrave.simpmusic.ui.component.LyricText
import com.maxrave.simpmusic.ui.component.ExplicitBadge
import com.maxrave.simpmusic.ui.component.rememberHeartBurstState
import com.maxrave.simpmusic.ui.component.rememberHolderPainter
import com.maxrave.simpmusic.ui.icon.AddCircleOutline
import com.maxrave.simpmusic.ui.icon.CheckCircle
import com.maxrave.simpmusic.ui.icon.CommentOutline
import com.maxrave.simpmusic.ui.icon.Favorite
import com.maxrave.simpmusic.ui.icon.FavoriteBorder
import com.maxrave.simpmusic.ui.icon.Headphones
import com.maxrave.simpmusic.ui.icon.Info
import com.maxrave.simpmusic.ui.icon.MoreVert
import com.maxrave.simpmusic.ui.icon.PlaylistAdd
import com.maxrave.simpmusic.ui.icon.QueueMusic
import com.maxrave.simpmusic.ui.icon.Repeat
import com.maxrave.simpmusic.ui.icon.RepeatOne
import com.maxrave.simpmusic.ui.icon.Shuffle
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.screen.player.content.applemusic.AudioOutputSheetHost
import com.maxrave.simpmusic.ui.screen.player.content.expressive.ExpressiveTransportRow
import com.maxrave.simpmusic.ui.screen.player.content.expressive.WavySeekBar
import com.maxrave.simpmusic.ui.theme.LocalAppColors
import com.maxrave.simpmusic.ui.theme.seed
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.UIEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.audio_output
import simpmusic.composeapp.generated.resources.comments
import simpmusic.composeapp.generated.resources.crossfading
import simpmusic.composeapp.generated.resources.now_playing_upper
import simpmusic.composeapp.generated.resources.radio_mix_upper

/**
 * The Material 3 Expressive ("Tonal pills") Now Playing style.
 *
 * A full dark tonal scheme is derived from the artwork palette (materialKolor Vibrant) and
 * everything renders through Material color roles — no black gradient, no hardcoded whites
 * on semantic surfaces. Layout skeleton (scroll, artwork pager sync, vertical rhythm,
 * below-the-fold cards, sticky toolbar) mirrors [NowPlayingContentSpotify] one-to-one so
 * both styles behave identically; only the presentation differs.
 *
 * Apple Music's animated artwork plays the Apple Music style's way instead (see
 * [AppleMusicAnimatedArtworkPage]), under controls that never hide.
 *
 * Canvas mode behaves exactly like Classic: when a canvas exists the page goes flat
 * black, the canvas plays fullscreen as the bottom layer of the current pager page and the
 * artwork card hides while keeping its layout slot. The info block fades with
 * [NowPlayingContentState.controlLayoutAlpha], a tap on the page toggles it via
 * [NowPlayingContentActions.onToggleControls], and while hidden
 * ([NowPlayingContentState.showControlLayout] false) the Classic "unfocused" metadata
 * overlay renders over the info area. The shell owns the auto-hide state machine.
 *
 * Liquid Glass is the default visual experience — album artwork is the visual centrepiece,
 * and all surfaces beneath the artwork card receive the Melora liquid-glass treatment with
 * artwork-derived colours. There is no separate flat-versus-glass toggle.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NowPlayingContentM3Expressive(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
) {
    NowPlayingExpressiveTheme(state = state) {
        NowPlayingM3ExpressiveLayout(state = state, actions = actions)
    }
}

/**
 * This style's colour system, shared with the fullscreen lyrics landscape layout, which renders
 * this style's track row and playback controls and must colour them the same way.
 */
@Composable
internal fun NowPlayingExpressiveTheme(
    state: NowPlayingContentState,
    content: @Composable () -> Unit,
) {
    // === 1. Color system: full dark scheme derived from the artwork ===
    // Seeded the way Material You seeds from a wallpaper: quantize the artwork and score the colours
    // by population and chroma. Not from the shell's palette colour: that is the cover's DARK
    // swatch, chosen for Classic's gradient, and on a light cover it is often a near-grey line whose
    // stray hue the Vibrant style below blows up into a colour the cover does not have (a pink
    // sleeve came out green). The app seed stands in until it resolves, and for a colourless cover.
    val artwork = state.screenData.bitmap
    val artworkSeed by produceState<Color?>(initialValue = null, artwork) {
        value =
            artwork?.let { image ->
                withContext(Dispatchers.Default) {
                    runCatching { image.toReadableBitmap(SEED_SAMPLE_PX, SEED_SAMPLE_PX).themeColorOrNull() }.getOrNull()
                }
            }
    }
    val seedColor = artworkSeed ?: seed
    // Track changes must GLIDE between palettes: the shell's startColor spring is quick, and a
    // whole tonal scheme snapping at once reads as a flash. 800ms matches the palette crossfade
    // feel of the other immersive screens.
    val animatedSeedColor by animateColorAsState(
        targetValue = seedColor,
        animationSpec = tween(durationMillis = 800),
        label = "m3eSeedColor",
    )
    val derivedScheme =
        rememberDynamicColorScheme(
            seedColor = animatedSeedColor,
            isDark = true,
            isAmoled = false,
            style = PaletteStyle.Vibrant,
        )
    MaterialExpressiveTheme(colorScheme = derivedScheme) {
        content()
    }
}

// The artwork is scored at this size: the seed depends on which colours cover the sleeve and how
// strongly, which a full-resolution read would only make slower to find.
private const val SEED_SAMPLE_PX = 112

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NowPlayingM3ExpressiveLayout(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
) {
    val screenInfo = getScreenSizeInfo()
    val localDensity = LocalDensity.current
    val colorScheme = MaterialTheme.colorScheme

    val isRepeatOne = state.controllerState.repeatState is RepeatState.One
    var showOutputSheet by rememberSaveable { mutableStateOf(false) }

    // Canvas mode fades the info block in and out. The shell's shared 500ms linear alpha exposes
    // a long half-blended phase in which container-backed buttons pick up the bright canvas
    // behind them and read lighter than the header's (which never fades, like Classic) — the
    // "top bar buttons are darker" report. Fading IN fast makes that frame effectively
    // invisible; fading OUT keeps Classic's relaxed 500ms feel. Steady states are untouched.
    val m3eControlsAlpha by animateFloatAsState(
        targetValue = if (state.showControlLayout) 1f else 0f,
        animationSpec =
            tween(
                durationMillis = if (state.showControlLayout) 180 else 500,
                easing = LinearEasing,
            ),
        label = "m3eControlsAlpha",
    )

    // === 2. Vertical rhythm — identical mechanism to NowPlayingContentSpotify ===
    // The pre-fold section fills exactly one screen: measured header/artwork/info heights,
    // and the artwork sits between two equal gaps of `middleLayoutPaddingDp`.
    var topAppBarHeightDp by rememberSaveable {
        mutableIntStateOf(0)
    }
    var middleLayoutHeightDp by rememberSaveable {
        mutableIntStateOf(0)
    }
    var infoLayoutHeightDp by rememberSaveable {
        mutableIntStateOf(0)
    }
    var middleLayoutPaddingDp by rememberSaveable {
        mutableIntStateOf(0)
    }
    val minimumPaddingDp by rememberSaveable {
        mutableIntStateOf(30)
    }
    LaunchedEffect(
        topAppBarHeightDp,
        middleLayoutHeightDp,
        screenInfo,
        minimumPaddingDp,
    ) {
        if (topAppBarHeightDp > 0 && middleLayoutHeightDp > 0 && screenInfo.hDP > 0) {
            val result = (screenInfo.hDP - topAppBarHeightDp - middleLayoutHeightDp - minimumPaddingDp) / 2
            middleLayoutPaddingDp =
                if (result > minimumPaddingDp) result else minimumPaddingDp
        }
    }

    // Video overlay controls (fullscreen / ±5s / subtitles) auto-hide after 3s.
    var showHideFullscreenOverlay by rememberSaveable {
        mutableStateOf(false)
    }
    LaunchedEffect(key1 = showHideFullscreenOverlay) {
        if (showHideFullscreenOverlay) {
            delay(3000)
            showHideFullscreenOverlay = false
        }
    }

    // === 3. Artwork pager ===
    // The artwork pager is the visual centrepiece of MELORA. Each page carries the full
    // album artwork refracted through liquid glass, with the colour palette derived from
    // the artwork. The pager fills the pre-fold area and responds to both programmatic
    // track changes and user gestures.
    Box(modifier = Modifier.fillMaxWidth()) {
        LeftToRight {
            HorizontalPager(
                state = state.artworkPagerState,
                modifier =
                    Modifier
                        .height(screenInfo.hDP.dp)
                        .fillMaxWidth(),
                beyondViewportPageCount = 1,
                userScrollEnabled = !isRepeatOne && state.artworkQueue.isNotEmpty(),
                key = { idx ->
                    val vid = state.artworkQueue.getOrNull(idx)?.videoId.orEmpty()
                    "artwork_${vid}_$idx"
                },
            ) { page ->
                ExpressiveArtworkCardPage(
                    state = state,
                    actions = actions,
                    page = page,
                    topAppBarHeightDp = topAppBarHeightDp,
                    middleLayoutPaddingDp = middleLayoutPaddingDp,
                    showHideFullscreenOverlay = showHideFullscreenOverlay,
                    onToggleFullscreenOverlay = {
                        showHideFullscreenOverlay = !showHideFullscreenOverlay
                    },
                )
            }
        }

        // === 4. Header row ===
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .onGloballyPositioned {
                        topAppBarHeightDp =
                            with(localDensity) {
                                it.size.height
                                    .toDp()
                                    .value
                                    .toInt()
                            }
                    }.padding(
                        top = with(localDensity) { WindowInsets.statusBars.getTop(localDensity).toDp() },
                        start = 20.dp,
                        end = 20.dp,
                    ),
        ) {
            IconButton(
                onClick = { actions.onDismiss() },
                shape = CircleShape,
                colors =
                    IconButtonDefaults.iconButtonColors(
                        containerColor = colorScheme.surfaceContainerHigh,
                        contentColor = colorScheme.onSurface,
                    ),
                modifier = Modifier.size(44.dp),
            ) {
                Icon(
                    imageVector = state.dismissIcon,
                    contentDescription = "",
                )
            }
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text =
                        stringResource(
                            if (state.screenData.isRadioQueue) Res.string.radio_mix_upper else Res.string.now_playing_upper,
                        ),
                    style = typo().bodyMedium,
                    color = Color.White,
                )
                Text(
                    text = state.screenData.playlistName,
                    style = typo().labelMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .wrapContentHeight(align = Alignment.CenterVertically)
                            .basicMarquee(
                                iterations = Int.MAX_VALUE,
                                animationMode = MarqueeAnimationMode.Immediately,
                            ).focusable(),
                )
            }
            IconButton(
                onClick = { actions.onShowMoreSheet() },
                shape = RoundedCornerShape(14.dp),
                colors =
                    IconButtonDefaults.iconButtonColors(
                        containerColor = colorScheme.surfaceContainerHigh,
                        contentColor = colorScheme.onSurface,
                    ),
                modifier = Modifier.size(44.dp),
            ) {
                Icon(
                    imageVector = SimpIcons.MoreVert,
                    contentDescription = "",
                )
            }
        }

        // === 5. Artwork card spacer ===
        // Reserves the same vertical space as the artwork card so the info layout keeps
        // its Y position. Spacer has no pointer input so pager swipes fall through.
        // Its ratio MUST match the card's slot (the video's shape capped at square while a
        // video plays, else square) or the fold math drifts from what the pager actually draws.
        Spacer(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .onGloballyPositioned { coords ->
                        middleLayoutHeightDp =
                            with(localDensity) {
                                coords.size.height
                                    .toDp()
                                    .value
                                    .toInt()
                            }
                    }.aspectRatio(state.expressiveCardSlotRatio()),
        )

        // === 6. Inline current-lyric line, centered in the lower gap ===
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .animateContentSize()
                    .height(
                        middleLayoutPaddingDp.dp,
                    ).fillMaxWidth(),
        ) {
            val inlineLyrics = state.screenData.lyricsData?.lyrics
            val hasSyncedLyrics =
                inlineLyrics != null &&
                    inlineLyrics.syncType != null &&
                    inlineLyrics.syncType != "UNSYNCED" &&
                    inlineLyrics.lines != null
            val currentLyricLineText =
                if (!hasSyncedLyrics ||
                    state.screenData.fullscreenCanvas() != null ||
                    state.currentLyricLineIndex < 0
                ) {
                    ""
                } else {
                    inlineLyrics
                        ?.lines
                        ?.getOrNull(state.currentLyricLineIndex)
                        ?.words
                        ?.stripRichSyncTimestamps()
                        .orEmpty()
                }
            Crossfade(
                targetState = currentLyricLineText,
                animationSpec = tween(durationMillis = 300),
                label = "inlineLyricLineExpressive",
            ) { lineText ->
                LyricText(
                    text = lineText,
                    style = typo().labelSmall,
                    color = Color.White,
                    maxLines = 1,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .basicMarquee(
                                iterations = Int.MAX_VALUE,
                                animationMode = MarqueeAnimationMode.Immediately,
                            ).focusable(),
                )
            }
        }

        // === 7. Info block ===
        Box {
            Column(
                Modifier
                    .alpha(m3eControlsAlpha)
                    .onGloballyPositioned {
                        infoLayoutHeightDp =
                            with(localDensity) {
                                it.size.height
                                    .toDp()
                                    .value
                                    .toInt()
                            }
                    },
            ) {
                ExpressiveTrackInfoRow(state = state, actions = actions)
                if (getPlatform() == Platform.Android) {
                    ExpressivePlaybackControls(
                        state = state,
                        actions = actions,
                        sliderModifier =
                            Modifier.isElementVisible {
                                actions.onToolbarVisibilityChange(!it && state.isExpanded && state.mainScrollState.value > 0)
                            },
                    )
                } else {
                    Spacer(Modifier.height(16.dp))
                }
                Spacer(Modifier.height(12.dp))
                ExpressiveConnectedGroup(
                    state = state,
                    actions = actions,
                    onOpenOutput = { showOutputSheet = true },
                )
                // Canvas-unfocused overlay — the area below the metadata row sits over a
                // dark scrim so the glass never reads as a hole next to artwork.
                this@Column.AnimatedVisibility(
                    visible = !state.showControlLayout,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .height(
                                    infoLayoutHeightDp.dp,
                                ).fillMaxWidth()
                                .clickable(
                                    onClick = {
                                        if (state.mainScrollState.value == 0) {
                                            actions.onToggleControls()
                                        }
                                    },
                                    indication = null,
                                    interactionSource =
                                        remember {
                                            MutableInteractionSource()
                                        },
                            ),
                        contentAlignment = Alignment.BottomStart,
                    ) {
                        // Gradient backdrop — transparent at top so the canvas shows through,
                        // fading to dark under the metadata row. This gradient is rendered
                        // through the liquid glass effect so the transition is seamless.
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .background(
                                        smoothScrimBrush(
                                            from = Color.Black.copy(alpha = 0f),
                                            to = Color.Black.copy(alpha = 0.85f),
                                        ),
                                    ),
                        )
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .animateContentSize(),
                        ) {
                            this@Column.AnimatedVisibility(
                                visible = state.currentLyricLineIndex > -1,
                                enter = fadeIn(),
                                exit = fadeOut(),
                            ) {
                                // Canvas subtitle — lyric line above the metadata
                                // row. White/yellow kept from Classic: the backdrop
                                // is black in both styles.
                                val lineText =
                                    state.screenData.lyricsData
                                        ?.lyrics
                                        ?.lines
                                        ?.getOrNull(state.currentLyricLineIndex)
                                        ?.words
                                        ?.stripRichSyncTimestamps()
                                if (!lineText.isNullOrBlank()) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        LyricText(
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 20.dp)
                                                    .padding(bottom = 4.dp)
                                                    .basicMarquee(
                                                        iterations = Int.MAX_VALUE,
                                                        animationMode = MarqueeAnimationMode.Immediately,
                                                    ).focusable(),
                                            text = lineText,
                                            style = typo().bodyMedium,
                                            color = Color.White,
                                            maxLines = 1,
                                        )
                                        val translatedLineText =
                                            state.screenData.lyricsData
                                                ?.translatedLyrics
                                                ?.first
                                                ?.lines
                                                ?.getOrNull(state.currentLyricLineIndex)
                                                ?.words
                                                ?.stripRichSyncTimestamps()
                                        if (!translatedLineText.isNullOrBlank()) {
                                            LyricText(
                                                modifier =
                                                    Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 20.dp)
                                                        .padding(bottom = 8.dp)
                                                        .basicMarquee(
                                                            iterations = Int.MAX_VALUE,
                                                            animationMode = MarqueeAnimationMode.Immediately,
                                                        ).focusable(),
                                                text = translatedLineText,
                                                alignmentText = lineText,
                                                style = typo().bodyMedium,
                                                color = LocalAppColors.current.lyricActive,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        // === 8. Below the fold ===
        ExpressiveBelowTheFold(state = state, actions = actions)
    }

    // === 9. Collapsed sticky toolbar ===
    ExpressiveCollapsedToolbar(state = state, actions = actions)
}

/**
 * Info row: thumbnail (when canvas is present), title, artist, explicit badge, like button.
 */
@Composable
internal fun ExpressiveTrackInfoRow(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
    showCanvasThumbnail: Boolean = true,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedVisibility(showCanvasThumbnail && state.screenData.fullscreenCanvas() != null) {
            AsyncImage(
                model =
                    ImageRequest
                        .Builder(LocalPlatformContext.current)
                        .data(state.screenData.thumbnailURL)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .diskCacheKey(state.screenData.thumbnailURL + "BIGGER")
                        .crossfade(true)
                        .build(),
                placeholder = rememberHolderPainter(square = true),
                error = rememberHolderPainter(square = true),
                contentDescription = null,
                contentScale = ContentScale.FillWidth,
                modifier =
                    Modifier
                        .heightIn(0.dp, 55.dp)
                        .width(55.dp)
                        .padding(end = 10.dp)
                        .clip(
                            RoundedCornerShape(4.dp),
                        ).align(Alignment.CenterVertically),
            )
        }

        Column(Modifier.weight(1f)) {
            Text(
                text = state.screenData.nowPlayingTitle,
                style = typo().titleMedium,
                color = Color.White,
                maxLines = 1,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .wrapContentHeight(align = Alignment.CenterVertically)
                        .basicMarquee(
                            iterations = Int.MAX_VALUE,
                            animationMode = MarqueeAnimationMode.Immediately,
                        ).focusable(),
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedVisibility(visible = state.screenData.isExplicit) {
                    ExplicitBadge(
                        modifier =
                            Modifier
                                .size(20.dp)
                                .padding(end = 4.dp),
                    )
                }
                Text(
                    text = state.screenData.artistName,
                    style = typo().bodyMedium,
                    color = state.secondaryTextColor(),
                    maxLines = 1,
                    modifier =
                        Modifier
                            .weight(1f)
                            .wrapContentHeight(align = Alignment.CenterVertically)
                            .basicMarquee(
                                iterations = Int.MAX_VALUE,
                                animationMode = MarqueeAnimationMode.Immediately,
                            ).focusable()
                            .clickable {
                                actions.onNavigateToArtist()
                            },
                )
            }
        }
        if (state.isUserLoggedIn) {
            Spacer(modifier = Modifier.size(12.dp))
            IconButton(
                onClick = { actions.onAddToYouTubeLiked() },
                shape = CircleShape,
                colors =
                    IconButtonDefaults.iconButtonColors(
                        containerColor = colorScheme.surfaceContainerHigh,
                        contentColor = colorScheme.onSurface,
                    ),
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = SimpIcons.Favorite,
                    contentDescription = "",
                    tint = if (state.controllerState.isLiked) colorScheme.primary else Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

/**
 * Playback controls: seek bar, time row, crossfade shimmer, transport row.
 */
@Composable
internal fun ColumnScope.ExpressivePlaybackControls(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
    sliderModifier: Modifier = Modifier,
    showShuffleAndRepeat: Boolean = false,
) = LeftToRight {
    val colorScheme = MaterialTheme.colorScheme
    Box(
        Modifier
            .padding(
                top = 15.dp,
            ).padding(horizontal = 20.dp)
            .then(sliderModifier),
    ) {
        WavySeekBar(
            progressFraction = state.sliderValue / 100f,
            isPlaying = state.controllerState.isPlaying,
            activeColor =
                if (state.timelineState.isCrossfading) {
                    state.sliderTrackColor
                } else {
                    colorScheme.primary
                },
            trackColor = colorScheme.secondaryContainer,
            thumbColor = colorScheme.primary,
            onSliderChange = actions.onSliderChange,
            onSliderChangeFinished = actions.onSliderChangeFinished,
        )
    }
    Row(
        Modifier
            .fillMaxWidth()
            .offset(y = (-8).dp)
            .padding(horizontal = 20.dp),
    ) {
        Text(
            text = state.timelineState.elapsedLabel(state.sliderValue / 100f),
            style = typo().bodyMedium,
            color = state.secondaryTextColor(),
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Left,
        )
        val sweepTransition = rememberInfiniteTransition(label = "m3eCrossfadeSweep")
        val crossfadeSweep by sweepTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(3200, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
            label = "m3eSweepHead",
        )
        AnimatedVisibility(
            enter = fadeIn(),
            exit = fadeOut(),
            visible = state.timelineState.isCrossfading,
        ) {
            val shimmerSpan = 140f
            val shimmerHead = crossfadeSweep * (shimmerSpan * 3f) - shimmerSpan
            val labelColor = typo().bodyMedium.color
            Text(
                text = stringResource(Res.string.crossfading),
                style =
                    typo().bodyMedium.copy(
                        brush =
                            Brush.horizontalGradient(
                                0f to labelColor.copy(alpha = 0.45f),
                                0.5f to Color.White,
                                1f to labelColor.copy(alpha = 0.45f),
                                startX = shimmerHead,
                                endX = shimmerHead + shimmerSpan,
                                tileMode = TileMode.Clamp,
                            ),
                    ),
                textAlign = TextAlign.Center,
            )
        }
        Text(
            text = state.timelineState.lengthLabel(),
            style = typo().bodyMedium,
            color = state.secondaryTextColor(),
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Right,
        )
    }
    Spacer(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(8.dp),
    )
    ExpressiveTransportRow(
        controllerState = state.controllerState,
        loading = state.timelineState.loading,
        onUIEvent = actions.onUIEvent,
        modifier = Modifier.padding(horizontal = 20.dp),
        showShuffleAndRepeat = showShuffleAndRepeat,
    )
}

/**
 * Connected button group: seven 48dp-tall slots with 3dp gaps and rounded end caps —
 * Info | Output | Shuffle | Repeat | Add-to-playlist | Queue | Comments.
 */
@Composable
private fun ExpressiveConnectedGroup(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
    onOpenOutput: () -> Unit,
) = LeftToRight {
    val colorScheme = MaterialTheme.colorScheme
    val startCap = RoundedCornerShape(topStart = 24.dp, topEnd = 6.dp, bottomEnd = 6.dp, bottomStart = 24.dp)
    val endCap = RoundedCornerShape(topStart = 6.dp, topEnd = 24.dp, bottomEnd = 24.dp, bottomStart = 6.dp)
    val middle = RoundedCornerShape(6.dp)
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(48.dp),
    ) {
        ExpressiveConnectedSlot(
            shape = startCap,
            onClick = { actions.onShowInfo() },
        ) {
            Icon(
                imageVector = SimpIcons.Info,
                contentDescription = "",
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
        ExpressiveConnectedSlot(
            shape = middle,
            onClick = onOpenOutput,
        ) {
            Icon(
                imageVector = SimpIcons.Headphones,
                contentDescription = stringResource(Res.string.audio_output),
                tint = if (state.castState.isRemote) colorScheme.primary else colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
        ExpressiveConnectedSlot(
            shape = middle,
            active = state.controllerState.isShuffle,
            onClick = { actions.onUIEvent(UIEvent.Shuffle) },
        ) {
            Crossfade(targetState = state.controllerState.isShuffle, label = "expressiveShuffle") { isShuffle ->
                Icon(
                    imageVector = SimpIcons.Shuffle,
                    contentDescription = "",
                    tint = if (isShuffle) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        ExpressiveConnectedSlot(
            shape = middle,
            active = state.controllerState.repeatState !is RepeatState.None,
            onClick = { actions.onUIEvent(UIEvent.Repeat) },
        ) {
            Crossfade(targetState = state.controllerState.repeatState, label = "expressiveRepeat") { rs ->
                when (rs) {
                    is RepeatState.None -> {
                        Icon(
                            imageVector = SimpIcons.Repeat,
                            contentDescription = "",
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    RepeatState.All -> {
                        Icon(
                            imageVector = SimpIcons.Repeat,
                            contentDescription = "",
                            tint = colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    RepeatState.One -> {
                        Icon(
                            imageVector = SimpIcons.RepeatOne,
                            contentDescription = "",
                            tint = colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
        ExpressiveConnectedSlot(
            shape = middle,
            onClick = { actions.onShowAddToPlaylist() },
        ) {
            Icon(
                imageVector = SimpIcons.PlaylistAdd,
                contentDescription = "Add to Playlist",
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
        ExpressiveConnectedSlot(
            shape = endCap,
            onClick = { actions.onShowComments() },
        ) {
            Icon(
                imageVector = SimpIcons.CommentOutline,
                contentDescription = stringResource(Res.string.comments),
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/**
 * Single connected slot: a 48dp Surface with an icon, optional active tint.
 */
@Composable
private fun RowScope.ExpressiveConnectedSlot(
    shape: Shape,
    onClick: (() -> Unit)?,
    active: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val container = if (active) colorScheme.primaryContainer else colorScheme.surfaceContainerHigh
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = container,
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxHeight(),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                content()
            }
        }
    } else {
        Surface(
            shape = shape,
            color = container,
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxHeight(),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                content()
            }
        }
    }
}