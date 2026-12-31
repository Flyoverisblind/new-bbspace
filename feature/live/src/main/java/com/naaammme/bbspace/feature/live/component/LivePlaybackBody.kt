package com.naaammme.bbspace.feature.live.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.naaammme.bbspace.core.model.DanmakuConfig
import com.naaammme.bbspace.core.model.LiveEmoteItem
import com.naaammme.bbspace.core.model.LiveEmotePackage
import com.naaammme.bbspace.core.model.LivePlaybackViewState
import com.naaammme.bbspace.core.model.LiveRoomBrief
import com.naaammme.bbspace.core.model.LiveRoomPanelState
import com.naaammme.bbspace.core.model.LiveRoomSessionState
import com.naaammme.bbspace.core.model.LiveRoute
import com.naaammme.bbspace.core.model.LiveStatus
import com.naaammme.bbspace.core.model.PlayerSettingsState
import com.naaammme.bbspace.feature.live.formatCompactCount
import com.naaammme.bbspace.feature.live.player.LivePlayerPane
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@Composable
internal fun LivePlaybackBody(
    route: LiveRoute?,
    brief: LiveRoomBrief?,
    playbackState: LivePlaybackViewState,
    roomSessionState: StateFlow<LiveRoomSessionState>,
    player: Player?,
    popularCount: Long,
    roomPanel: LiveRoomPanelState,
    isExpanded: Boolean,
    emotePackages: List<LiveEmotePackage>,
    emoteLoading: Boolean,
    emoteError: String?,
    onLoadEmotes: (Boolean) -> Unit,
    onSendEmote: suspend (LiveEmoteItem) -> Unit,
    onNextRoom: () -> Unit,
    onPreviousRoom: () -> Unit,
    onMinimize: (() -> Unit)?,
    onToggleFull: () -> Unit,
    onTogglePlay: () -> Unit,
    onToggleDanmaku: (Boolean) -> Unit,
    onDanmakuConfigChange: (DanmakuConfig) -> Unit,
    onRetry: () -> Unit,
    onSwitchQuality: (Int) -> Unit,
    onSendDanmaku: suspend (String) -> Unit,
    onLike: () -> Unit,
    settingsState: PlayerSettingsState,
    modifier: Modifier = Modifier
) {
    val danmakuOn = settingsState.danmaku.enabled
    val swipeUp by rememberUpdatedState(onNextRoom)
    val swipeDown by rememberUpdatedState(onPreviousRoom)
    val offsetY = remember { Animatable(0f) }
    var containerHeightPx by remember { mutableIntStateOf(0) }
    // 切换成功后新房间进入的方向：+1 从下往上（下一个房间），-1 从上往下（上一个房间）
    var enterDir by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    val swipeModifier = Modifier.pointerInput(route?.roomId) {
        val threshold = SWIPE_THRESHOLD_DP.dp.toPx()
        var totalDrag = 0f
        detectVerticalDragGestures(
            onDragStart = { totalDrag = 0f },
            onDragCancel = {
                totalDrag = 0f
                scope.launch {
                    offsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                }
            },
            onDragEnd = {
                val height = containerHeightPx.toFloat()
                val drag = totalDrag
                totalDrag = 0f
                if (height <= 0f) return@detectVerticalDragGestures
                when {
                    drag <= -threshold -> {
                        scope.launch {
                            offsetY.animateTo(
                                targetValue = -height,
                                animationSpec = tween(SLIDE_OUT_MS, easing = FastOutLinearInEasing)
                            )
                            enterDir = 1
                            swipeUp()
                            delay(SWITCH_FALLBACK_RESTORE_MS)
                            if (offsetY.value <= -height + 1f) {
                                offsetY.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(SLIDE_RESTORE_MS, easing = FastOutSlowInEasing)
                                )
                            }
                        }
                    }
                    drag >= threshold -> {
                        scope.launch {
                            offsetY.animateTo(
                                targetValue = height,
                                animationSpec = tween(SLIDE_OUT_MS, easing = FastOutLinearInEasing)
                            )
                            enterDir = -1
                            swipeDown()
                            delay(SWITCH_FALLBACK_RESTORE_MS)
                            if (offsetY.value >= height - 1f) {
                                offsetY.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(SLIDE_RESTORE_MS, easing = FastOutSlowInEasing)
                                )
                            }
                        }
                    }
                    else -> {
                        scope.launch {
                            offsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                        }
                    }
                }
            },
            onVerticalDrag = { change, dragAmount ->
                change.consume()
                totalDrag += dragAmount
                val limit = containerHeightPx.toFloat().takeIf { it > 0f } ?: Float.MAX_VALUE
                scope.launch {
                    offsetY.snapTo((offsetY.value + dragAmount).coerceIn(-limit, limit))
                }
            }
        )
    }

    LaunchedEffect(route?.roomId) {
        val height = containerHeightPx.toFloat()
        val dir = enterDir
        enterDir = 0
        if (dir != 0 && height > 0f) {
            offsetY.snapTo(dir * height * ENTER_OFFSET_FRACTION)
            offsetY.animateTo(
                targetValue = 0f,
                animationSpec = tween(SLIDE_IN_MS, easing = FastOutSlowInEasing)
            )
        } else if (offsetY.value != 0f) {
            offsetY.animateTo(0f, tween(SLIDE_RESTORE_MS))
        }
    }

    // 通过标签 / 菜单换一间时也让新内容带进入动画
    val currentRoomId by rememberUpdatedState(route?.roomId)
    val animatedNextRoom: () -> Unit = {
        if (enterDir == 0) {
            enterDir = 1
            val origin = currentRoomId
            onNextRoom()
            scope.launch {
                delay(1_200L)
                if (enterDir == 1 && currentRoomId == origin) {
                    enterDir = 0
                }
            }
        } else {
            onNextRoom()
        }
    }

    if (isExpanded) {
        Column(modifier = modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
            LiveRoomInfoHeader(
                route = route,
                brief = brief,
                popularCount = popularCount,
                roomPanel = roomPanel,
                onNextRoom = animatedNextRoom
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(0.56f)
                        .fillMaxHeight()
                        .clip(MaterialTheme.shapes.extraLarge)
                        .background(Color.Black)
                        .then(swipeModifier)
                ) {
                    LivePlayerPane(
                        route = route,
                        player = player,
                        playbackState = playbackState,
                        roomSessionState = roomSessionState,
                        isFull = false,
                        onToggleFull = onToggleFull,
                        onTogglePlay = onTogglePlay,
                        onDanmakuConfigChange = onDanmakuConfigChange,
                        onRetry = onRetry,
                        onSwitchQuality = onSwitchQuality,
                        settingsState = settingsState,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                LiveDetailPane(
                    route = route,
                    playbackState = playbackState,
                    roomSessionState = roomSessionState,
                    danmakuOn = danmakuOn,
                    onToggleDanmaku = onToggleDanmaku,
                    onSendDanmaku = onSendDanmaku,
                    onSendEmote = onSendEmote,
                    emotePackages = emotePackages,
                    emoteLoading = emoteLoading,
                    emoteError = emoteError,
                    onLoadEmotes = onLoadEmotes,
                    onLike = onLike,
                    onRetry = onRetry,
                    onToggleFull = onToggleFull,
                    onMinimize = onMinimize,
                    onNextRoom = animatedNextRoom,
                    modifier = Modifier
                        .weight(0.44f)
                        .fillMaxHeight(),
                    horizontalPad = 0.dp
                )
            }
        }
    } else {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .onSizeChanged { containerHeightPx = it.height }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { translationY = offsetY.value }
            ) {
                LiveRoomInfoHeader(
                    route = route,
                    brief = brief,
                    popularCount = popularCount,
                    roomPanel = roomPanel,
                    onNextRoom = animatedNextRoom,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .background(Color.Black)
                        .then(swipeModifier)
                ) {
                    LivePlayerPane(
                        route = route,
                        player = player,
                        playbackState = playbackState,
                        roomSessionState = roomSessionState,
                        isFull = false,
                        onToggleFull = onToggleFull,
                        onTogglePlay = onTogglePlay,
                        onDanmakuConfigChange = onDanmakuConfigChange,
                        onRetry = onRetry,
                        onSwitchQuality = onSwitchQuality,
                        settingsState = settingsState,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                LiveDetailPane(
                    route = route,
                    playbackState = playbackState,
                    roomSessionState = roomSessionState,
                    danmakuOn = danmakuOn,
                    onToggleDanmaku = onToggleDanmaku,
                    onSendDanmaku = onSendDanmaku,
                    onSendEmote = onSendEmote,
                    emotePackages = emotePackages,
                    emoteLoading = emoteLoading,
                    emoteError = emoteError,
                    onLoadEmotes = onLoadEmotes,
                    onLike = onLike,
                    onRetry = onRetry,
                    onToggleFull = onToggleFull,
                    onMinimize = onMinimize,
                    onNextRoom = animatedNextRoom,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalPad = 16.dp
                )
            }
        }
    }
}

@Composable
private fun LiveRoomInfoHeader(
    route: LiveRoute?,
    brief: LiveRoomBrief?,
    popularCount: Long,
    roomPanel: LiveRoomPanelState,
    onNextRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    val title = brief?.title?.takeIf { it.isNotBlank() }
        ?: route?.title?.takeIf { it.isNotBlank() }
        ?: "直播间 ${route?.roomId ?: 0L}"
    val areaText = brief?.areaName?.takeIf { it.isNotBlank() }
        ?: brief?.parentAreaName?.takeIf { it.isNotBlank() }
    val durationText = remember(brief?.liveStartTimeSec, brief?.liveStatus) {
        formatLiveDurationText(brief)
    }
    val tags = buildList {
        areaText?.let(::add)
        durationText?.let(::add)
        popularCount.takeIf { it > 0L }?.let { add("人气 ${formatCompactCount(it)}") }
        roomPanel.onlineRankText?.takeIf { it.isNotBlank() }?.let(::add)
        roomPanel.rankChangedText?.takeIf { it.isNotBlank() }?.let(::add)
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tags.forEach { tag ->
                LiveInfoTag(text = tag)
            }
            LiveInfoTag(text = "上滑换一间", onClick = onNextRoom)
        }
    }
}

@Composable
private fun LiveInfoTag(
    text: String,
    onClick: (() -> Unit)? = null
) {
    val shape = MaterialTheme.shapes.small
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = if (onClick != null) {
            Modifier
                .clip(shape)
                .clickable(onClick = onClick)
        } else {
            Modifier
        }
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

private fun formatLiveDurationText(brief: LiveRoomBrief?): String? {
    if (brief == null) return null
    val start = brief.liveStartTimeSec
    if (start > 0L) {
        val elapsedMin = ((System.currentTimeMillis() / 1000L - start).coerceAtLeast(0L)) / 60L
        val hours = elapsedMin / 60L
        val minutes = elapsedMin % 60L
        return if (hours > 0L) "已播 $hours 小时 $minutes 分" else "已播 $minutes 分"
    }
    return when (brief.liveStatus) {
        LiveStatus.Living -> "直播中"
        LiveStatus.Round -> "轮播中"
        LiveStatus.Offline -> null
    }
}

private const val SWIPE_THRESHOLD_DP = 64
private const val SLIDE_OUT_MS = 190
private const val SLIDE_IN_MS = 260
private const val SLIDE_RESTORE_MS = 220
private const val SWITCH_FALLBACK_RESTORE_MS = 1_500L
private const val ENTER_OFFSET_FRACTION = 0.55f
