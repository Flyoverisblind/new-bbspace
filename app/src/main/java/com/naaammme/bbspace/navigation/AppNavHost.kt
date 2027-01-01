package com.naaammme.bbspace.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.naaammme.bbspace.core.designsystem.component.roundScreenSafePadding
import com.naaammme.bbspace.core.designsystem.seamless.SearchTransitionCoordinator
import com.naaammme.bbspace.core.designsystem.seamless.SearchTransitionOrigin
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import com.naaammme.bbspace.core.designsystem.theme.LocalAnimations
import com.naaammme.bbspace.core.designsystem.theme.ThemeConfig
import com.naaammme.bbspace.core.designsystem.theme.TransitionStyle
import com.naaammme.bbspace.core.designsystem.theme.buildNavTransitions
import com.naaammme.bbspace.core.designsystem.theme.emphasizedEase
import com.naaammme.bbspace.core.designsystem.theme.standardEase
import com.naaammme.bbspace.core.model.FavoriteContentTarget
import com.naaammme.bbspace.core.model.HistoryTarget
import com.naaammme.bbspace.core.model.ImSessionItem
import com.naaammme.bbspace.core.model.LiveRecordItem
import com.naaammme.bbspace.core.model.LiveRoute
import com.naaammme.bbspace.core.model.SpaceRoute
import com.naaammme.bbspace.core.model.StreamPlaybackTarget
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import com.naaammme.bbspace.core.model.VideoSrc
import com.naaammme.bbspace.core.model.VideoQueueItem
import com.naaammme.bbspace.core.model.VideoTransitionCoordinator
import com.naaammme.bbspace.core.model.VideoTransitionSource
import com.naaammme.bbspace.core.model.isSameEntry
import com.naaammme.bbspace.core.model.VideoTarget

import com.naaammme.bbspace.core.model.VideoTargetTool
import com.naaammme.bbspace.core.model.WebLinkTarget
import com.naaammme.bbspace.feature.dynamic.DynamicScreen
import com.naaammme.bbspace.feature.dynamic.navigation.dynamicDetailScreen
import com.naaammme.bbspace.feature.dynamic.navigation.navigateToDynamicDetail
import com.naaammme.bbspace.feature.auth.navigation.ACCOUNT_ROUTE
import com.naaammme.bbspace.feature.auth.navigation.LOGIN_ROUTE
import com.naaammme.bbspace.feature.auth.navigation.SMS_LOGIN_ROUTE
import com.naaammme.bbspace.feature.auth.navigation.accountScreen
import com.naaammme.bbspace.feature.auth.navigation.loginScreen
import com.naaammme.bbspace.feature.auth.navigation.smsLoginScreen
import com.naaammme.bbspace.feature.bbspace.navigation.bbSpaceScreen
import com.naaammme.bbspace.feature.bbspace.navigation.navigateToBbSpace
import com.naaammme.bbspace.feature.download.navigation.downloadScreen
import com.naaammme.bbspace.feature.download.navigation.navigateToDownload
import com.naaammme.bbspace.feature.favorite.navigation.favoriteScreen
import com.naaammme.bbspace.feature.favorite.navigation.navigateToFavorite
import com.naaammme.bbspace.feature.favorite.navigation.navigateToFavoriteFolder
import com.naaammme.bbspace.feature.history.navigation.historyScreen
import com.naaammme.bbspace.feature.history.navigation.historySearchScreen
import com.naaammme.bbspace.feature.history.navigation.navigateToHistory
import com.naaammme.bbspace.feature.history.navigation.navigateToHistorySearch
import com.naaammme.bbspace.feature.history.navigation.navigateToWatchLater
import com.naaammme.bbspace.feature.history.navigation.watchLaterScreen
import com.naaammme.bbspace.feature.home.HomeScreen
import com.naaammme.bbspace.feature.im.ImScreen
import com.naaammme.bbspace.feature.im.navigation.imConversationScreen
import com.naaammme.bbspace.feature.im.navigation.imMsgFeedScreen
import com.naaammme.bbspace.feature.im.navigation.navigateToImConversation
import com.naaammme.bbspace.feature.im.navigation.navigateToMsgFeed
import com.naaammme.bbspace.feature.listen.navigation.listenDetailScreen
import com.naaammme.bbspace.feature.listen.navigation.navigateToListenDetail
import com.naaammme.bbspace.feature.live.LiveViewModel
import com.naaammme.bbspace.feature.search.navigation.navigateToSearch
import com.naaammme.bbspace.feature.search.navigation.searchScreen
import com.naaammme.bbspace.feature.space.navigation.navigateToSpace
import com.naaammme.bbspace.feature.space.navigation.spaceScreen
import com.naaammme.bbspace.feature.space.navigation.spaceRelationScreen
import com.naaammme.bbspace.feature.space.navigation.navigateToSpaceRelation
import com.naaammme.bbspace.feature.home.interest.InterestScreen
import com.naaammme.bbspace.feature.settings.SettingsViewModel
import com.naaammme.bbspace.feature.settings.navigation.HOME_INTEREST_ROUTE
import com.naaammme.bbspace.feature.settings.navigation.SETTINGS_ROUTE
import com.naaammme.bbspace.feature.settings.navigation.settingsScreen
import com.naaammme.bbspace.feature.download.DownloadViewModel
import com.naaammme.bbspace.feature.user.UserScreen
import com.naaammme.bbspace.feature.user.UserDest
import com.naaammme.bbspace.feature.user.UserViewModel
import com.naaammme.bbspace.feature.video.VideoViewModel
import com.naaammme.bbspace.feature.webview.navigation.navigateToWebView
import com.naaammme.bbspace.feature.webview.navigation.webViewScreen
import com.naaammme.bbspace.playback.PlaybackHost
import com.naaammme.bbspace.playback.VideoTransitionOverlay
import com.naaammme.bbspace.playback.VideoTransitionPhase
import com.naaammme.bbspace.playback.VideoTransitionState
import kotlin.math.roundToInt
import com.naaammme.bbspace.playback.PlaybackHostMode
import com.naaammme.bbspace.playback.PlaybackHostViewModel

private const val MAIN_ROUTE = "main"
private val topLevelNavEdgePadding = 16.dp
private val topLevelNavGap = 8.dp
private val topLevelNavScrollThreshold = 72.dp
private const val topLevelNavAnimationDurationMillis = 220
@Composable
fun AppNavHost(
    themeConfig: ThemeConfig = ThemeConfig(),
    appLink: WebLinkTarget? = null,
    onAppLinkConsumed: () -> Unit = {}
) {
    val rootNavController = rememberNavController()
    val roundSafePadding = roundScreenSafePadding(themeConfig.roundScreenSafePaddingScale)
    var currentTab by rememberSaveable { mutableStateOf(TopLevelRoute.HOME) }
    val downloadViewModel: DownloadViewModel = hiltViewModel()
    val playbackHostViewModel: PlaybackHostViewModel = hiltViewModel()
    val videoViewModel: VideoViewModel = hiltViewModel()
    val liveViewModel: LiveViewModel = hiltViewModel()
    val hostMode = playbackHostViewModel.hostMode
    val videoPlaybackState by videoViewModel.videoState.collectAsStateWithLifecycle()
    var forcedDismissMode by remember { mutableStateOf<PlaybackHostMode?>(null) }
    var videoTransition by remember { mutableStateOf<VideoTransitionState?>(null) }
    var videoTransitionSource by remember { mutableStateOf<VideoTransitionSource?>(null) }
    var videoDetailsVisible by remember { mutableStateOf(true) }
    var videoHostSuppressed by remember { mutableStateOf(false) }
    var searchTransition by remember { mutableStateOf<SearchTransitionState?>(null) }
    var searchTransitionSource by remember { mutableStateOf<Rect?>(null) }
    var searchTransitionOrigin by remember { mutableStateOf(SearchTransitionOrigin.SEARCH_BAR) }
    var seamlessSearchActive by remember { mutableStateOf(false) }
    var videoDetailSuspended by remember { mutableStateOf(false) }
    var videoSuspendReturnRoute by remember { mutableStateOf<String?>(null) }
    val videoSpaceVisibleState = remember { mutableStateOf(false) }
    var videoSpaceVisible by videoSpaceVisibleState
    var videoSpaceRoute by remember { mutableStateOf<SpaceRoute?>(null) }
    val backStackEntryState = rootNavController.currentBackStackEntryAsState()
    val currentRoute = backStackEntryState.value?.destination?.route
    val glassActive = remember(rootNavController) {
        derivedStateOf {
            backStackEntryState.value?.destination?.route == MAIN_ROUTE &&
                    playbackHostViewModel.hostMode != PlaybackHostMode.Expanded &&
                    !videoSpaceVisibleState.value
        }
    }
    val animations = LocalAnimations.current
    val spaceOverlayAmount by animateFloatAsState(
        targetValue = if (videoSpaceVisible) 1f else 0f,
        animationSpec = animations.emphasizedEase(animations.long),
        label = "video space overlay"
    )
    val density = LocalDensity.current
    val statusBarsTopPx = with(density) {
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding().toPx()
    }
    val screenWidthPx = LocalConfiguration.current.screenWidthDp * density.density
    val fallbackSearchRect = remember(density, statusBarsTopPx, screenWidthPx) {
        val left = with(density) { 16.dp.toPx() }
        val top = statusBarsTopPx + with(density) { 8.dp.toPx() }
        val height = with(density) { 44.dp.toPx() }
        Rect(left, top, (screenWidthPx - left).coerceAtLeast(left + 1f), top + height)
    }
    val videoTransitionDurationMs = (320f * themeConfig.animationSpeed.multiplier)
        .roundToInt()
        .coerceAtLeast(1)
    val videoHostAlpha by animateFloatAsState(
        targetValue = if (videoHostSuppressed || videoTransition?.phase == VideoTransitionPhase.Closing) 0f else 1f,
        animationSpec = tween(durationMillis = 160),
        label = "video host alpha"
    )
    LaunchedEffect(hostMode) {
        if (hostMode != PlaybackHostMode.Expanded) {
            videoHostSuppressed = false
        }
    }
    val playbackMode = when {
        hostMode != PlaybackHostMode.Expanded -> hostMode
        forcedDismissMode != null -> forcedDismissMode!!
        else -> hostMode
    }
    LaunchedEffect(videoPlaybackState.hasRenderedFirstFrame, videoTransition?.phase) {
        if (
            videoPlaybackState.hasRenderedFirstFrame &&
            videoTransition != null &&
            videoTransition?.phase != VideoTransitionPhase.Closing &&
            videoTransition?.fadeOut != true
        ) {
            videoTransition = videoTransition?.copy(fadeOut = true)
        }
    }
    val closeVideoHost: () -> Unit = {
        videoDetailSuspended = false
        videoSuspendReturnRoute = null
        playbackHostViewModel.close()
    }
    val performDismissPlaybackHost: () -> Unit = {
        if (playbackHostViewModel.miniPlayerAvailable.value) {
            playbackHostViewModel.minimize()
        } else {
            when (playbackHostViewModel.currentTarget.value) {
                is StreamPlaybackTarget.Video -> closeVideoHost()
                is StreamPlaybackTarget.Live, null -> playbackHostViewModel.close()
            }
        }
    }
    val dismissPlaybackHost: () -> Unit = {
        val source = videoTransitionSource
        if (
            themeConfig.videoTransitionEnabled &&
            source != null &&
            hostMode == PlaybackHostMode.Expanded &&
            videoTransition?.phase != VideoTransitionPhase.Closing
        ) {
            videoHostSuppressed = true
            videoTransition = VideoTransitionState(source, VideoTransitionPhase.Closing)
        } else {
            performDismissPlaybackHost()
        }
    }
    val collapseExpandedPlayback = {
        if (hostMode == PlaybackHostMode.Expanded) {
            forcedDismissMode = if (
                playbackHostViewModel.miniPlayerAvailable.value &&
                playbackHostViewModel.currentTarget.value != null
            ) {
                PlaybackHostMode.Mini
            } else {
                PlaybackHostMode.Hidden
            }
        }
    }
    val openSpaceFromVideo: (SpaceRoute) -> Unit = { route ->
        val target = playbackHostViewModel.currentTarget.value
        if (hostMode == PlaybackHostMode.Expanded && target is StreamPlaybackTarget.Video) {
            // 保留视频详情页在底层，UP 主页以单独的页面栈覆盖在其上，返回时可回到视频详情
            videoSpaceRoute = route
            videoSpaceVisible = true
        } else {
            collapseExpandedPlayback()
            dismissPlaybackHost()
            rootNavController.navigateToSpace(route)
        }
    }
    val openDownloadFromVideo: () -> Unit = {
        val target = playbackHostViewModel.currentTarget.value
        if (hostMode == PlaybackHostMode.Expanded && target is StreamPlaybackTarget.Video) {
            // 暂时收起全屏播放页并保留会话，返回原页面时恢复视频详情页
            videoSuspendReturnRoute = currentRoute
            playbackHostViewModel.suspendHost()
            videoDetailSuspended = true
        } else {
            collapseExpandedPlayback()
            dismissPlaybackHost()
        }
        rootNavController.navigateToDownload()
    }
    val goHomeFromVideo: () -> Unit = {
        videoDetailSuspended = false
        videoSuspendReturnRoute = null
        collapseExpandedPlayback()
        dismissPlaybackHost()
        rootNavController.popBackStack(MAIN_ROUTE, false)
        currentTab = TopLevelRoute.HOME
    }
    val startCompatVideoTransition: (VideoTarget) -> Unit = { target ->
        val source = if (themeConfig.videoTransitionEnabled) {
            VideoTransitionCoordinator.source?.takeIf { it.target.isSameEntry(target) }
        } else {
            null
        }
        VideoTransitionCoordinator.source = null
        videoHostSuppressed = false
        if (source != null) {
            videoDetailsVisible = false
            videoTransitionSource = source
            videoTransition = VideoTransitionState(source, VideoTransitionPhase.Opening)
        } else {
            videoDetailsVisible = true
            videoTransition = null
            videoTransitionSource = null
        }
    }
    val openVideo: (VideoTarget) -> Unit = { target ->
        videoDetailSuspended = false
        videoSuspendReturnRoute = null
        startCompatVideoTransition(target)
        playbackHostViewModel.expand()
        videoViewModel.openRoot(target)
    }
    val openSearch: () -> Unit = {
        if (themeConfig.videoTransitionEnabled) {
            val source = SearchTransitionCoordinator.bounds ?: fallbackSearchRect
            val origin = SearchTransitionCoordinator.origin
            searchTransitionSource = source
            searchTransitionOrigin = origin
            seamlessSearchActive = true
            searchTransition = SearchTransitionState(
                source = source,
                origin = origin,
                phase = SearchTransitionPhase.Opening
            )
        } else {
            rootNavController.navigateToSearch()
        }
    }
    val closeSearch: () -> Unit = {
        val source = searchTransitionSource ?: SearchTransitionCoordinator.bounds
        if (
            themeConfig.videoTransitionEnabled &&
            source != null &&
            searchTransition?.phase != SearchTransitionPhase.Closing
        ) {
            seamlessSearchActive = true
            searchTransition = SearchTransitionState(
                source = source,
                origin = searchTransitionOrigin,
                phase = SearchTransitionPhase.Closing
            )
            rootNavController.popBackStack()
        } else {
            rootNavController.popBackStack()
        }
    }
    LaunchedEffect(currentRoute, hostMode) {
        if (
            videoDetailSuspended &&
            currentRoute != null &&
            currentRoute == videoSuspendReturnRoute &&
            hostMode == PlaybackHostMode.Hidden &&
            !videoSpaceVisible
        ) {
            videoDetailSuspended = false
            videoSuspendReturnRoute = null
            if (playbackHostViewModel.currentTarget.value is StreamPlaybackTarget.Video) {
                playbackHostViewModel.expand()
            }
        }
    }
    val openVideoPlaylist: (List<VideoQueueItem>, Int) -> Unit = { items, startIndex ->
        if (items.isNotEmpty()) {
            startCompatVideoTransition(items[startIndex.coerceIn(0, items.lastIndex)].target)
            playbackHostViewModel.expand()
            videoViewModel.openPlaylist(
                title = "收藏夹列表",
                items = items,
                startIndex = startIndex
            )
        }
    }
    val openLive: (LiveRoute) -> Unit = { route ->
        liveViewModel.openRoute(route)
        playbackHostViewModel.openLive(route)
        playbackHostViewModel.expand()
    }
    val openLiveRecordPlaylist: (List<LiveRecordItem>, Int) -> Unit = { records, startIndex ->
        val playable = records.mapNotNull { item ->
            val start = item.startTimeSec ?: return@mapNotNull null
            val end = item.endTimeSec ?: return@mapNotNull null
            if (item.liveKey.isNullOrBlank() || item.uid <= 0L) return@mapNotNull null
            VideoQueueItem(
                target = VideoTarget.LiveRecord(
                    recordId = item.recordId,
                    liveKey = item.liveKey,
                    uid = item.uid,
                    roomId = item.roomId,
                    startTimeSec = start,
                    endTimeSec = end,
                    title = item.title,
                    cover = item.cover,
                    ownerName = item.ownerName,
                    ownerFace = item.ownerFace,
                    avid = item.avid,
                    cid = item.cid,
                    viewCount = item.viewCount,
                    danmakuCount = item.danmakuCount
                ),
                title = item.title,
                cover = item.cover,
                ownerName = item.ownerName,
                durationText = item.durationSec?.let { seconds ->
                    val m = seconds / 60
                    val s = seconds % 60
                    "%d:%02d".format(m, s)
                }
            )
        }
        if (playable.isNotEmpty()) {
            playbackHostViewModel.expand()
            videoViewModel.openPlaylist(
                title = "直播回放列表",
                items = playable,
                startIndex = startIndex.coerceIn(0, playable.lastIndex)
            )
        }
    }
    val openHistoryTarget: (HistoryTarget?) -> Unit = { target ->
        when (target) {
            is HistoryTarget.Video -> openVideo(target.target)
            is HistoryTarget.Live -> openLive(target.route)
            is HistoryTarget.Article -> rootNavController.navigateToDynamicDetail(target.opusId,1)
            null -> Unit
        }
    }
    val openListenDetail: (Long, Int, Long, String, String, String) -> Unit = {
        oid,
        itemType,
        subId,
        title,
        author,
        cover ->
        playbackHostViewModel.close()
        rootNavController.navigateToListenDetail(oid, itemType, subId, title, author, cover)
    }
    val openArticle: (String, Int) -> Unit = { opusId, opusType ->
        playbackHostViewModel.minimize()
        rootNavController.navigateToDynamicDetail(opusId, opusType)
    }
    val transitions = remember(
        themeConfig.transitionStyle,
        themeConfig.animationSpeed,
        seamlessSearchActive
    ) {
        buildNavTransitions<NavBackStackEntry>(
            if (seamlessSearchActive) TransitionStyle.NONE else themeConfig.transitionStyle,
            themeConfig.animationSpeed
        )
    }

    LaunchedEffect(hostMode, forcedDismissMode) {
        if (forcedDismissMode != null && hostMode != PlaybackHostMode.Expanded) {
            forcedDismissMode = null
        }
    }

    LaunchedEffect(appLink) {
        when (val target = appLink ?: return@LaunchedEffect) {
            is WebLinkTarget.ToVideo -> openVideo(target.target)
            is WebLinkTarget.ToSpace -> rootNavController.navigateToSpace(
                SpaceRoute(mid = target.mid)
            )
            is WebLinkTarget.ToLive -> openLive(
                LiveRoute(roomId = target.roomId)
            )
            is WebLinkTarget.External,
            is WebLinkTarget.Stay -> Unit
        }
        onAppLinkConsumed()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            modifier = Modifier
                .fillMaxSize()
                .padding(roundSafePadding),
            navController = rootNavController,
            startDestination = MAIN_ROUTE,
            enterTransition = { transitions.enter(this) },
            exitTransition = { transitions.exit(this) },
            popEnterTransition = { transitions.popEnter(this) },
            popExitTransition = { transitions.popExit(this) }
        ) {
            composable(MAIN_ROUTE) {
                MainTabsScaffold(
                    currentTab = currentTab,
                    onTabChange = { currentTab = it },
                    onNavigateToSearch = openSearch,
                    onNavigateToSettings = { rootNavController.navigate(SETTINGS_ROUTE) },
                    onNavigateToAccount = { rootNavController.navigate(ACCOUNT_ROUTE) },
                    onNavigateToBbSpace = { rootNavController.navigateToBbSpace() },
                    onNavigateFromUser = { dest ->
                        when (dest) {
                            UserDest.History -> rootNavController.navigateToHistory()
                            UserDest.Favorite -> rootNavController.navigateToFavorite()
                            UserDest.WatchLater -> rootNavController.navigateToWatchLater()
                        }
                    },
                    onNavigateToDownload = { rootNavController.navigateToDownload() },
                    onNavigateToVideo = openVideo,
                    glassBlurDp = themeConfig.glassBlurDp,
                    glassAlpha = themeConfig.glassAlpha,
                    glassBorderAlpha = themeConfig.glassBorderAlpha,
                    glassNoise = themeConfig.glassNoise,
                    videoTransitionRadiusDp = themeConfig.videoTransitionRadiusDp,
                    onNavigateToSpace = rootNavController::navigateToSpace,
                    onNavigateToSpaceRelation = rootNavController::navigateToSpaceRelation,
                    onNavigateToLive = openLive,
                    onNavigateToArticle = openArticle,
                    onNavigateToDynamicDetail = rootNavController::navigateToDynamicDetail,
                    onNavigateToListenDetail = openListenDetail,
                    onNavigateToMsgFeed = { rootNavController.navigateToMsgFeed() },
                    onNavigateToImConversation = { item ->
                        rootNavController.navigateToImConversation(item)
                    },
                    glassActive = glassActive
                )
            }

            loginScreen(
                onLoginSuccess = { rootNavController.popBackStack() },
                onBack = { rootNavController.popBackStack() },
                onSwitchToSms = {
                    rootNavController.navigate(SMS_LOGIN_ROUTE) {
                        popUpTo(LOGIN_ROUTE) { inclusive = true }
                    }
                }
            )

            smsLoginScreen(
                onLoginSuccess = { rootNavController.popBackStack() },
                onBack = { rootNavController.popBackStack() },
                onSwitchToQr = {
                    rootNavController.navigate(LOGIN_ROUTE) {
                        popUpTo(SMS_LOGIN_ROUTE) { inclusive = true }
                    }
                }
            )

            accountScreen(
                onBack = { rootNavController.popBackStack() },
                onAddAccount = { rootNavController.navigate(SMS_LOGIN_ROUTE) },
                onSwitched = { rootNavController.popBackStack() }
            )

            bbSpaceScreen(
                navController = rootNavController,
                onOpenSpace = rootNavController::navigateToSpace,
                onOpenVideoDetail = openVideo,
                onOpenDynamicDetail = rootNavController::navigateToDynamicDetail,
                onOpenLiveDetail = openLive
            )
            settingsScreen(rootNavController)
            searchScreen(
                onBack = closeSearch,
                onOpenSpace = rootNavController::navigateToSpace,
                onOpenVideo = openVideo,
                onOpenLive = openLive
            )
            historyScreen(
                onBack = { rootNavController.popBackStack() },
                onSearch = { tab -> rootNavController.navigateToHistorySearch(tab) },
                onOpenHistoryTarget = openHistoryTarget
            )
            historySearchScreen(
                onBack = { rootNavController.popBackStack() },
                onOpenHistoryTarget = openHistoryTarget
            )
            watchLaterScreen(
                onBack = { rootNavController.popBackStack() },
                onOpenVideo = openVideo
            )
            favoriteScreen(
                onBack = { rootNavController.popBackStack() },
                onOpenContent = { target ->
                    when (target) {
                        is FavoriteContentTarget.Video -> openVideo(target.target)
                        is FavoriteContentTarget.DynamicDetail -> {
                            rootNavController.navigateToDynamicDetail(target.opusId)
                        }
                    }
                },
                onOpenFolder = { fid ->
                    rootNavController.navigateToFavoriteFolder(fid)
                },
                onPlayAll = { videos -> openVideoPlaylist(videos, 0) },
                onOpenVideoWithQueue = openVideoPlaylist
            )
            composable(HOME_INTEREST_ROUTE) {
                InterestScreen(onBack = { rootNavController.popBackStack() })
            }
            spaceScreen(
                onBack = { rootNavController.popBackStack() },
                onOpenVideo = openVideo,
                onOpenDynamic = { opusId ->
                    rootNavController.navigateToDynamicDetail(opusId)
                },
                onOpenLive = openLive,
                onOpenLiveRecord = openLiveRecordPlaylist,
                onOpenIm = { mid, name, avatar ->
                    rootNavController.navigateToImConversation(
                        ImSessionItem(
                            key = "space:$mid",
                            talkerId = mid,
                            sessionType = 1,
                            name = name,
                            avatar = avatar
                        )
                    )
                },
                onOpenRelation = { vmid, initialTab ->
                    rootNavController.navigateToSpaceRelation(vmid, initialTab)
                }
            )
            spaceRelationScreen(
                onBack = { rootNavController.popBackStack() },
                onOpenSpace = rootNavController::navigateToSpace
            )
            webViewScreen(
                onBack = { rootNavController.popBackStack() },
                onOpenVideo = { target -> openVideo(target.target) },
                onOpenSpace = rootNavController::navigateToSpace,
                onOpenLive = { route -> openLive(route) },
                onOpenExternal = {}
            )
            downloadScreen(
                navController = rootNavController,
                onBack = { rootNavController.popBackStack() },
                viewModel = downloadViewModel,
                closePlaybackHost = closeVideoHost
            )

            dynamicDetailScreen(
                onBack = { rootNavController.popBackStack() },
                onOpenSpace = { route ->
                    rootNavController.navigateToSpace(route)
                }
            )

            listenDetailScreen(
                onBack = { rootNavController.popBackStack() }
            )

            imConversationScreen(
                onBack = { rootNavController.popBackStack() },
                onOpenSpace = rootNavController::navigateToSpace,
                onOpenVideo = openVideo
            )

            imMsgFeedScreen(
                onBack = { rootNavController.popBackStack() },
                onOpenSpace = rootNavController::navigateToSpace,
                onOpenVideoDetail = openVideo,
                onOpenDynamicDetail = rootNavController::navigateToDynamicDetail,
                onOpenLiveDetail = openLive
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = videoHostAlpha
                    val scale = 1f - 0.06f * spaceOverlayAmount
                    scaleX = scale
                    scaleY = scale
                }
        ) {
        PlaybackHost(
            mode = playbackMode,
            playbackHostViewModel = playbackHostViewModel,
            onExpand = {
                playbackHostViewModel.expand()
            },
            onTogglePlay = playbackHostViewModel::togglePlayPause,
            onClose = {
                when (playbackHostViewModel.currentTarget.value) {
                    is StreamPlaybackTarget.Video -> closeVideoHost()
                    is StreamPlaybackTarget.Live -> playbackHostViewModel.close()
                    null -> Unit
                }
            },
            onDismissExpanded = dismissPlaybackHost,
            onGoHome = goHomeFromVideo,
            onOpenSpace = openSpaceFromVideo,
            onOpenDownloadCache = openDownloadFromVideo,
            onStartDownload = downloadViewModel::enqueueDownload,
            detailsVisible = videoDetailsVisible,
            videoViewModel = videoViewModel,
            liveViewModel = liveViewModel
        )
        }

        AnimatedVisibility(
            visible = videoSpaceVisible,
            enter = slideInHorizontally(
                animationSpec = animations.emphasizedEase(animations.long)
            ) { fullWidth -> fullWidth } + fadeIn(animations.standardEase(animations.medium)),
            exit = slideOutHorizontally(
                animationSpec = animations.emphasizedEase(animations.medium)
            ) { fullWidth -> fullWidth } + fadeOut(animations.standardEase(animations.short)),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(90f)
        ) {
            videoSpaceRoute?.let { spaceRoute ->
                VideoSpaceHost(
                    route = spaceRoute,
                    onDismiss = { videoSpaceVisible = false },
                    onOpenVideo = { target ->
                        videoSpaceVisible = false
                        openVideo(target)
                    },
                    onOpenLive = { liveRoute ->
                        videoSpaceVisible = false
                        openLive(liveRoute)
                    },
                    onOpenLiveRecord = { records, startIndex ->
                        videoSpaceVisible = false
                        openLiveRecordPlaylist(records, startIndex)
                    }
                )
            }
        }

        if (themeConfig.videoTransitionEnabled) {
            VideoTransitionOverlay(
                state = videoTransition,
                durationMs = (320f * themeConfig.animationSpeed.multiplier)
                    .roundToInt()
                    .coerceAtLeast(1),
                startRadiusDp = themeConfig.videoTransitionRadiusDp,
                onOpened = {
                    if (videoTransition?.phase == VideoTransitionPhase.Opening) {
                        videoTransition = videoTransition?.copy(phase = VideoTransitionPhase.Open)
                    }
                },
                onFaded = {
                    videoTransition = null
                    videoDetailsVisible = true
                },
                onClosed = {
                    performDismissPlaybackHost()
                    videoTransition = null
                    videoTransitionSource = null
                    videoDetailsVisible = true
                }
            )

            SearchTransitionOverlay(
                state = searchTransition,
                durationMs = videoTransitionDurationMs,
                onOpened = {
                    if (searchTransition?.phase == SearchTransitionPhase.Opening) {
                        rootNavController.navigateToSearch()
                        searchTransition = searchTransition?.copy(
                            phase = SearchTransitionPhase.Open,
                            fadeOut = true
                        )
                    }
                },
                onFaded = {
                    searchTransition = null
                    seamlessSearchActive = false
                },
                onClosed = {
                    searchTransition = null
                    seamlessSearchActive = false
                }
            )
        }
    }
}

@Composable
private fun MainTabsScaffold(
    currentTab: TopLevelRoute,
    onTabChange: (TopLevelRoute) -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToAccount: () -> Unit,
    onNavigateToBbSpace: () -> Unit,
    onNavigateFromUser: (UserDest) -> Unit,
    onNavigateToDownload: () -> Unit,
    onNavigateToVideo: (VideoTarget) -> Unit,
    glassBlurDp: Int,
    glassAlpha: Float,
    glassBorderAlpha: Float,
    glassNoise: Float,
    videoTransitionRadiusDp: Int,
    onNavigateToSpace: (SpaceRoute) -> Unit,
    onNavigateToSpaceRelation: (Long, Int) -> Unit,
    onNavigateToLive: (LiveRoute) -> Unit,
    onNavigateToArticle: (String, Int) -> Unit,
    onNavigateToDynamicDetail: (String) -> Unit,
    onNavigateToListenDetail: (Long, Int, Long, String, String, String) -> Unit,
    onNavigateToMsgFeed: () -> Unit,
    onNavigateToImConversation: (ImSessionItem) -> Unit,
    glassActive: State<Boolean>
) {
    // 页面处于转场动画中（生命周期未到 RESUMED）时暂停毛玻璃模糊，
    // 避免 RenderEffect 与缩放/淡入转场同时作用出现花屏；转场结束后自动恢复。
    val lifecycleOwner = LocalLifecycleOwner.current
    var hostResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> hostResumed = true
                Lifecycle.Event.ON_PAUSE -> hostResumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        hostResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    val blurEnabled = glassActive.value && hostResumed
    val saveableStateHolder = rememberSaveableStateHolder()
    val userViewModel: UserViewModel = hiltViewModel()
    val userState by userViewModel.uiState.collectAsStateWithLifecycle()
    val windowSizeClass = currentWindowAdaptiveInfo().windowSizeClass
    val useStartAlignedBottomToolbar = windowSizeClass.isWidthAtLeastBreakpoint(600)
    val settingsViewModel: SettingsViewModel = hiltViewModel()
    val fixBottomBar by settingsViewModel.fixBottomBar.collectAsStateWithLifecycle()
    val navVisibilityController = rememberTopLevelNavVisibilityController(fixBottomBar)
    val hazeState = rememberHazeState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .nestedScroll(navVisibilityController.connection)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (blurEnabled) Modifier.hazeSource(hazeState) else Modifier)
        ) {
        TopLevelRoute.entries.forEach { tab ->
            if (currentTab == tab) {
                saveableStateHolder.SaveableStateProvider(tab.route) {
                    when (tab) {
                        TopLevelRoute.HOME -> HomeScreen(
                            onNavigateToSearch = onNavigateToSearch,
                            onNavigateToProfile = { onTabChange(TopLevelRoute.PROFILE) },
                            profileAvatar = userState.user?.avatar,
                            onOpenVideo = onNavigateToVideo,
                            videoTransitionRadiusDp = videoTransitionRadiusDp,
                            onOpenSpace = onNavigateToSpace,
                            onOpenLive = onNavigateToLive,
                            onOpenDynamic = onNavigateToDynamicDetail,
                            onOpenArticle = onNavigateToArticle,
                            onOpenListenItem = onNavigateToListenDetail
                        )
                        TopLevelRoute.DYNAMIC -> DynamicScreen(
                            onOpenVideo = onNavigateToVideo,
                            onOpenSpace = onNavigateToSpace,
                            onOpenLive = onNavigateToLive,
                            onOpenDynamic = onNavigateToDynamicDetail
                        )
                        TopLevelRoute.MESSAGE -> ImScreen(
                            onOpenConversation = onNavigateToImConversation,
                            onOpenMsgFeed = onNavigateToMsgFeed
                        )
                        TopLevelRoute.PROFILE -> UserScreen(
                            onNavigateToAccount = onNavigateToAccount,
                            onNavigateToSettings = onNavigateToSettings,
                            onNavigateToBbSpace = onNavigateToBbSpace,
                            onNavigate = onNavigateFromUser,
                            onNavigateToDownload = onNavigateToDownload,
                            onOpenSpace = onNavigateToSpace,
                            onOpenRelation = onNavigateToSpaceRelation
                        )
                    }
                }
            }
        }

        }
        TopLevelFloatingNavigation(
            modifier = Modifier
                .align(
                    if (useStartAlignedBottomToolbar) Alignment.BottomStart else Alignment.BottomCenter
                )
                .padding(
                    start = if (useStartAlignedBottomToolbar) topLevelNavEdgePadding else 0.dp,
                    bottom = topLevelNavEdgePadding
                )
                .zIndex(1f),
            currentTab = currentTab,
            visibilityController = navVisibilityController,
            glassBlurDp = glassBlurDp,
            glassAlpha = glassAlpha,
            glassBorderAlpha = glassBorderAlpha,
            glassNoise = glassNoise,
            hazeState = hazeState,
            onTabChange = onTabChange,
            onNavigateToSearch = onNavigateToSearch,
            glassEnabled = blurEnabled
        )
    }
}

@Composable
private fun TopLevelFloatingNavigation(
    modifier: Modifier = Modifier,
    currentTab: TopLevelRoute,
    visibilityController: TopLevelNavVisibilityController,
    glassBlurDp: Int,
    glassAlpha: Float,
    glassBorderAlpha: Float,
    glassNoise: Float,
    hazeState: HazeState,
    onTabChange: (TopLevelRoute) -> Unit,
    onNavigateToSearch: () -> Unit,
    glassEnabled: Boolean = true
) {
    val toolbarShape = MaterialTheme.shapes.extraLarge
    val edgePaddingPx = with(LocalDensity.current) { topLevelNavEdgePadding.toPx() }
    var hiddenDistancePx by remember { mutableFloatStateOf(0f) }
    val animatedOffsetPx by animateFloatAsState(
        targetValue = if (visibilityController.hidden) hiddenDistancePx + edgePaddingPx else 0f,
        animationSpec = tween(durationMillis = topLevelNavAnimationDurationMillis),
        label = "top level nav offset"
    )
    val animatedModifier = modifier
        .onSizeChanged { size ->
            hiddenDistancePx = size.height.toFloat()
        }
        .graphicsLayer {
            translationY = animatedOffsetPx
        }
    val tabs: @Composable () -> Unit = {
        TopLevelRoute.entries.forEach { tab ->
            TopLevelFloatingNavigationItem(
                tab = tab,
                selected = currentTab == tab,
                onClick = { onTabChange(tab) }
            )
        }
    }
    var searchFabBounds by remember { mutableStateOf<Rect?>(null) }
    val searchFab: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .size(56.dp)
                .onGloballyPositioned { coordinates ->
                    searchFabBounds = coordinates.boundsInRoot()
                }
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(CircleShape)
                    .then(
                        if (glassEnabled) {
                            Modifier.hazeEffect(
                                state = hazeState,
                                style = HazeStyle(
                                    backgroundColor = Color.Transparent,
                                    tint = HazeTint(Color.White.copy(alpha = glassAlpha)),
                                    blurRadius = (glassBlurDp + 4).dp,
                                    noiseFactor = glassNoise,
                                    fallbackTint = HazeTint(
                                        Color.White.copy(alpha = glassAlpha * 0.9f)
                                    )
                                )
                            )
                        } else {
                            Modifier
                        }
                    )
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = glassAlpha + 0.10f),
                                Color.White.copy(alpha = glassAlpha * 0.30f),
                                Color.White.copy(alpha = glassAlpha * 0.08f)
                            )
                        )
                    )
                    .border(
                        width = 0.8.dp,
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = glassBorderAlpha),
                                Color.White.copy(alpha = glassBorderAlpha * 0.25f)
                            )
                        ),
                        shape = CircleShape
                    )
            )
            FloatingActionButton(
                onClick = {
                    SearchTransitionCoordinator.record(searchFabBounds, SearchTransitionOrigin.SEARCH_FAB)
                    onNavigateToSearch()
                },
                modifier = Modifier.align(Alignment.Center),
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onSurface,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 0.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "搜索"
                )
            }
        }
    }

    Row(
        modifier = animatedModifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(toolbarShape)
                    .then(
                        if (glassEnabled) {
                            Modifier.hazeEffect(
                                state = hazeState,
                                style = HazeStyle(
                                    backgroundColor = Color.Transparent,
                                    tint = HazeTint(Color.White.copy(alpha = glassAlpha)),
                                    blurRadius = glassBlurDp.dp,
                                    noiseFactor = glassNoise,
                                    fallbackTint = HazeTint(
                                        Color.White.copy(alpha = glassAlpha * 0.9f)
                                    )
                                )
                            )
                        } else {
                            Modifier
                        }
                    )
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = glassAlpha + 0.06f),
                                Color.White.copy(alpha = glassAlpha * 0.28f),
                                Color.White.copy(alpha = glassAlpha * 0.08f)
                            )
                        )
                    )
                    .border(
                        width = 0.8.dp,
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = glassBorderAlpha),
                                Color.White.copy(alpha = glassBorderAlpha * 0.22f)
                            )
                        ),
                        shape = toolbarShape
                    )
            )
            Surface(
                shape = toolbarShape,
                color = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ) {
                Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp), content = { tabs() })
            }
        }
        Spacer(modifier = Modifier.width(topLevelNavGap))
        searchFab()
    }
}

@Composable
private fun TopLevelFloatingNavigationItem(
    tab: TopLevelRoute,
    selected: Boolean,
    onClick: () -> Unit
) {
    if (selected) {
        FilledIconButton(onClick = onClick) {
            Icon(
                imageVector = tab.icon,
                contentDescription = tab.label
            )
        }
    } else {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = tab.icon,
                contentDescription = tab.label,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Stable
private class TopLevelNavVisibilityController(
    thresholdPx: Float,
    initialHidden: Boolean = false,
    private val fixBottomBar: Boolean = false
) {
    private val triggerThresholdPx = thresholdPx
    private var accumulatedScroll = 0f

    var hidden by mutableStateOf(initialHidden)
        private set

    val connection = object : NestedScrollConnection {
        @Suppress("SameReturnValue")
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (fixBottomBar) return Offset.Zero
            if (source != NestedScrollSource.UserInput) return Offset.Zero
            if (available.y == 0f) return Offset.Zero
            if (kotlin.math.abs(available.y) < kotlin.math.abs(available.x)) return Offset.Zero
            updateVisibility(available.y)
            return Offset.Zero
        }
    }

    private fun updateVisibility(deltaY: Float) {
        if (deltaY == 0f) return
        if ((deltaY < 0f && accumulatedScroll > 0f) || (deltaY > 0f && accumulatedScroll < 0f)) {
            accumulatedScroll = 0f
        }
        accumulatedScroll += deltaY
        when {
            accumulatedScroll <= -triggerThresholdPx -> {
                if (!hidden) {
                    hidden = true
                }
                accumulatedScroll = 0f
            }
            accumulatedScroll >= triggerThresholdPx -> {
                if (hidden) {
                    hidden = false
                }
                accumulatedScroll = 0f
            }
        }
    }
}

@Composable
private fun rememberTopLevelNavVisibilityController(
    fixBottomBar: Boolean = false
): TopLevelNavVisibilityController {
    val thresholdPx = with(LocalDensity.current) { topLevelNavScrollThreshold.toPx() }
    return remember(thresholdPx, fixBottomBar) {
        TopLevelNavVisibilityController(thresholdPx = thresholdPx, fixBottomBar = fixBottomBar)
    }
}
