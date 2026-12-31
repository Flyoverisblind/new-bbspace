package com.naaammme.bbspace.feature.live

import android.content.pm.ActivityInfo
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naaammme.bbspace.core.designsystem.component.AvatarImage
import com.naaammme.bbspace.core.model.LiveRoute
import com.naaammme.bbspace.core.model.PlayerSettingsState
import com.naaammme.bbspace.feature.live.component.LivePlaybackBody
import com.naaammme.bbspace.feature.live.player.LivePlayerPane
import java.util.Locale
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveScreen(
    onBack: () -> Unit,
    viewModel: LiveViewModel = hiltViewModel(),
    hostExpanded: Boolean = true,
    onMinimize: (() -> Unit)? = null,
    onSwitchRoom: (LiveRoute) -> Unit = {}
) {
    val route by viewModel.route.collectAsStateWithLifecycle()
    val roomBrief by viewModel.roomBrief.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val popularCount by viewModel.popularCount.collectAsStateWithLifecycle()
    val roomPanel by viewModel.roomPanel.collectAsStateWithLifecycle()
    val player by viewModel.player.collectAsStateWithLifecycle()
    val settingsState by viewModel.settingsState.collectAsStateWithLifecycle(initialValue = PlayerSettingsState())
    val isFollowing by viewModel.isFollowing.collectAsStateWithLifecycle()
    val followBusy by viewModel.followBusy.collectAsStateWithLifecycle()
    val notice by viewModel.notice.collectAsStateWithLifecycle()
    val emotePackages by viewModel.emotePackages.collectAsStateWithLifecycle()
    val emoteLoading by viewModel.emoteLoading.collectAsStateWithLifecycle()
    val emoteError by viewModel.emoteError.collectAsStateWithLifecycle()
    val owner = LocalLifecycleOwner.current
    val act = LocalActivity.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val windowSizeClass = currentWindowAdaptiveInfo().windowSizeClass
    var isFull by rememberSaveable { mutableStateOf(false) }
    var switchingRoom by remember { mutableStateOf(false) }
    val fullOn = hostExpanded && isFull
    val isExpanded = hostExpanded && windowSizeClass.isWidthAtLeastBreakpoint(840) && !fullOn

    val toggleFull = { isFull = !isFull }
    val handleBack = {
        if (fullOn) {
            isFull = false
        } else {
            onBack()
        }
    }
    val switchRoom: (Boolean) -> Unit = { forward ->
        if (!switchingRoom) {
            switchingRoom = true
            scope.launch {
                try {
                    val next = viewModel.pickAdjacentRoom(forward)
                    if (next != null) {
                        onSwitchRoom(next)
                    } else {
                        Toast.makeText(context, "暂时没有更多直播间", Toast.LENGTH_SHORT).show()
                    }
                } finally {
                    switchingRoom = false
                }
            }
        }
    }

    LaunchedEffect(notice) {
        val message = notice ?: return@LaunchedEffect
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        viewModel.consumeNotice()
    }

    if (hostExpanded) {
        BackHandler(onBack = handleBack)
    }

    LaunchedEffect(hostExpanded) {
        if (!hostExpanded) {
            isFull = false
        }
    }

    DisposableEffect(owner, viewModel) {
        val lifecycle = owner.lifecycle
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) {
                viewModel.ensureStarted()
            }
        }
        lifecycle.addObserver(observer)
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            viewModel.ensureStarted()
        }
        onDispose {
            lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(act, fullOn) {
        if (act == null) {
            onDispose { }
        } else {
            val win = act.window
            val ctrl = WindowInsetsControllerCompat(win, win.decorView)
            if (fullOn) {
                ctrl.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                ctrl.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                ctrl.show(WindowInsetsCompat.Type.systemBars())
            }
            onDispose {
                ctrl.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    DisposableEffect(act, fullOn, settingsState.playback.autoRotateFullscreen) {
        act?.requestedOrientation = if (fullOn && settingsState.playback.autoRotateFullscreen) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        onDispose { }
    }

    val anchorName = roomBrief?.anchorName?.takeIf { it.isNotBlank() }
        ?: route?.ownerName?.takeIf { it.isNotBlank() }
        ?: "直播间 ${route?.roomId ?: 0L}"
    val anchorAvatar = roomBrief?.anchorAvatar ?: route?.cover
    val subtitleText = roomPanel.watchedText?.takeIf { it.isNotBlank() }
        ?: popularCount.takeIf { it > 0L }?.let { "${formatCompactCount(it)} 人看过" }
        ?: route?.onlineText?.takeIf { it.isNotBlank() }
        ?: "直播间 ${route?.roomId ?: 0L}"

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (fullOn) {
            LivePlayerPane(
                route = route,
                player = player,
                playbackState = playbackState,
                roomSessionState = viewModel.roomSession,
                isFull = true,
                onToggleFull = toggleFull,
                onTogglePlay = viewModel::togglePlayPause,
                onDanmakuConfigChange = viewModel::updateDanmaku,
                onRetry = viewModel::retry,
                onSwitchQuality = viewModel::switchQuality,
                settingsState = settingsState,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AvatarImage(
                                url = anchorAvatar,
                                contentDescription = anchorName,
                                modifier = Modifier.size(36.dp),
                                fallbackContent = {
                                    Text(
                                        text = anchorName.take(1),
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = anchorName,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = subtitleText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = handleBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "返回"
                            )
                        }
                    },
                    actions = {
                        if (roomBrief?.uid?.let { it > 0L } == true) {
                            if (isFollowing) {
                                FilledTonalButton(
                                    onClick = viewModel::toggleFollow,
                                    enabled = !followBusy,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Text("已关注", style = MaterialTheme.typography.labelMedium)
                                }
                            } else {
                                Button(
                                    onClick = viewModel::toggleFollow,
                                    enabled = !followBusy,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Text("+ 关注", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                        if (onMinimize != null) {
                            IconButton(onClick = onMinimize) {
                                LiveMiniWindowIcon(contentDescription = "小窗播放")
                            }
                        }
                    }
                )

                LivePlaybackBody(
                    route = route,
                    brief = roomBrief,
                    playbackState = playbackState,
                    roomSessionState = viewModel.roomSession,
                    player = player,
                    popularCount = popularCount,
                    roomPanel = roomPanel,
                    isExpanded = isExpanded,
                    emotePackages = emotePackages,
                    emoteLoading = emoteLoading,
                    emoteError = emoteError,
                    onLoadEmotes = viewModel::loadEmotes,
                    onSendEmote = viewModel::sendEmote,
                    onNextRoom = { switchRoom(true) },
                    onPreviousRoom = { switchRoom(false) },
                    onMinimize = onMinimize,
                    onToggleFull = toggleFull,
                    onTogglePlay = viewModel::togglePlayPause,
                    onToggleDanmaku = viewModel::setDanmakuEnabled,
                    onDanmakuConfigChange = viewModel::updateDanmaku,
                    onRetry = viewModel::retry,
                    onSwitchQuality = viewModel::switchQuality,
                    onSendDanmaku = viewModel::sendDanmaku,
                    onLike = viewModel::sendLike,
                    settingsState = settingsState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        }
    }
}

@Composable
private fun LiveMiniWindowIcon(contentDescription: String) {
    val color = MaterialTheme.colorScheme.onSurface
    Canvas(
        modifier = Modifier
            .size(24.dp)
            .semantics { this.contentDescription = contentDescription }
    ) {
        val stroke = 1.7.dp.toPx()
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.1f, h * 0.18f),
            size = Size(w * 0.8f, h * 0.64f),
            cornerRadius = CornerRadius(w * 0.12f),
            style = Stroke(width = stroke)
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.5f, h * 0.48f),
            size = Size(w * 0.32f, h * 0.22f),
            cornerRadius = CornerRadius(w * 0.05f)
        )
    }
}

internal fun formatCompactCount(count: Long): String {
    return when {
        count >= 100_000_000L -> trimDecimal(count / 100_000_000.0) + "亿"
        count >= 10_000L -> trimDecimal(count / 10_000.0) + "万"
        else -> count.toString()
    }
}

private fun trimDecimal(value: Double): String {
    return String.format(Locale.US, "%.1f", value).removeSuffix(".0")
}
