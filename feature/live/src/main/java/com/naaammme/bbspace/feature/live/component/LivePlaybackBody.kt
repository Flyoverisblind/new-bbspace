package com.naaammme.bbspace.feature.live.component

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.naaammme.bbspace.core.model.LivePlaybackViewState
import com.naaammme.bbspace.core.model.LiveRoomBrief
import com.naaammme.bbspace.core.model.LiveRoomPanelState
import com.naaammme.bbspace.core.model.LiveRoomSessionState
import com.naaammme.bbspace.core.model.LiveRoute
import com.naaammme.bbspace.core.model.LiveStatus
import com.naaammme.bbspace.core.model.PlayerSettingsState
import com.naaammme.bbspace.feature.live.formatCompactCount
import com.naaammme.bbspace.feature.live.player.LivePlayerPane
import kotlinx.coroutines.flow.StateFlow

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
    onNextRoom: () -> Unit,
    onPreviousRoom: () -> Unit,
    onMinimize: (() -> Unit)?,
    onToggleFull: () -> Unit,
    onTogglePlay: () -> Unit,
    onToggleDanmaku: (Boolean) -> Unit,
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
    val swipeModifier = Modifier.pointerInput(route?.roomId) {
        var totalDrag = 0f
        detectVerticalDragGestures(
            onDragStart = { totalDrag = 0f },
            onDragCancel = { totalDrag = 0f },
            onDragEnd = {
                val threshold = 72.dp.toPx()
                if (totalDrag <= -threshold) {
                    swipeUp()
                } else if (totalDrag >= threshold) {
                    swipeDown()
                }
                totalDrag = 0f
            },
            onVerticalDrag = { change, dragAmount ->
                totalDrag += dragAmount
                change.consume()
            }
        )
    }

    if (isExpanded) {
        Column(modifier = modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
            LiveRoomInfoHeader(
                route = route,
                brief = brief,
                popularCount = popularCount,
                roomPanel = roomPanel,
                onNextRoom = onNextRoom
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
                        onToggleDanmaku = onToggleDanmaku,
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
                    onLike = onLike,
                    onRetry = onRetry,
                    onToggleFull = onToggleFull,
                    onMinimize = onMinimize,
                    onNextRoom = onNextRoom,
                    modifier = Modifier
                        .weight(0.44f)
                        .fillMaxHeight(),
                    horizontalPad = 0.dp
                )
            }
        }
    } else {
        Column(modifier = modifier) {
            LiveRoomInfoHeader(
                route = route,
                brief = brief,
                popularCount = popularCount,
                roomPanel = roomPanel,
                onNextRoom = onNextRoom,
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
                    onToggleDanmaku = onToggleDanmaku,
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
                onLike = onLike,
                onRetry = onRetry,
                onToggleFull = onToggleFull,
                onMinimize = onMinimize,
                onNextRoom = onNextRoom,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalPad = 16.dp
            )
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
            .padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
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
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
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
