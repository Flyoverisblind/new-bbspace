package com.naaammme.bbspace.feature.live.component

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naaammme.bbspace.core.designsystem.component.AvatarImage
import com.naaammme.bbspace.core.designsystem.component.BiliAsyncImage
import com.naaammme.bbspace.core.designsystem.component.BiliImageVariant
import com.naaammme.bbspace.core.designsystem.component.StateMessageCard
import com.naaammme.bbspace.core.designsystem.theme.LocalAnimations
import com.naaammme.bbspace.core.designsystem.theme.standardEase
import com.naaammme.bbspace.core.model.LiveEmoteItem
import com.naaammme.bbspace.core.model.LiveEmotePackage
import com.naaammme.bbspace.core.model.LivePlaybackViewState
import com.naaammme.bbspace.core.model.LiveRoomMessage
import com.naaammme.bbspace.core.model.LiveRoomSessionState
import com.naaammme.bbspace.core.model.LiveRoomSuperChat
import com.naaammme.bbspace.core.model.LiveRoute
import com.naaammme.bbspace.feature.live.toUiMessage
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.launch

@Composable
internal fun LiveDetailPane(
    route: LiveRoute?,
    playbackState: LivePlaybackViewState,
    roomSessionState: StateFlow<LiveRoomSessionState>,
    danmakuOn: Boolean,
    onToggleDanmaku: (Boolean) -> Unit,
    onSendDanmaku: suspend (String) -> Unit,
    onSendEmote: suspend (LiveEmoteItem) -> Unit,
    emotePackages: List<LiveEmotePackage>,
    emoteLoading: Boolean,
    emoteError: String?,
    onLoadEmotes: (Boolean) -> Unit,
    onLike: () -> Unit,
    onRetry: () -> Unit,
    onToggleFull: () -> Unit,
    onMinimize: (() -> Unit)?,
    onNextRoom: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPad: Dp = 16.dp
) {
    Column(
        modifier = modifier
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = horizontalPad, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LiveDetailMessageList(
            playbackState = playbackState,
            roomSessionState = roomSessionState,
            modifier = Modifier.weight(1f)
        )

        key(route?.roomId) {
            LiveDanmakuInputBar(
                enabled = route?.roomId?.let { it > 0L } == true,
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
                onNextRoom = onNextRoom
            )
        }
    }
}

@Composable
private fun LiveDetailMessageList(
    playbackState: LivePlaybackViewState,
    roomSessionState: StateFlow<LiveRoomSessionState>,
    modifier: Modifier = Modifier
) {
    val roomSession by roomSessionState.collectAsStateWithLifecycle()
    val messages = roomSession.messages
    val superChats = roomSession.superChats
    val timeFmt = remember {
        DateFormat.getTimeInstance(DateFormat.SHORT)
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var followNew by remember { mutableStateOf(true) }
    val currentMessages by rememberUpdatedState(messages)
    var lastSeenId by remember { mutableLongStateOf(0L) }

    val nowMs by produceState(
        initialValue = SystemClock.elapsedRealtime(),
        key1 = superChats
    ) {
        if (superChats.isEmpty()) return@produceState
        while (true) {
            value = SystemClock.elapsedRealtime()
            delay(1_000L)
        }
    }
    val activeSuperChats = remember(superChats, nowMs) {
        superChats.filter { it.expireAtMs > nowMs }
    }
    val errorMessages = remember(playbackState.error, playbackState.playerError, roomSession.lastError) {
        listOfNotNull(
            playbackState.error?.toUiMessage(),
            playbackState.playerError?.takeIf(String::isNotBlank),
            roomSession.lastError?.takeIf(String::isNotBlank)
        )
    }

    val latestMessageId = messages.lastOrNull()?.localId ?: 0L
    LaunchedEffect(latestMessageId, followNew) {
        if (followNew) {
            lastSeenId = latestMessageId
        }
    }
    val unreadCount = if (followNew) {
        0
    } else {
        messages.count { it.localId > lastSeenId }
    }

    LaunchedEffect(listState) {
        snapshotFlow { currentMessages.lastOrNull()?.localId }
            .conflate()
            .collect { id ->
                if (id != null && followNew) {
                    delay(AUTO_SCROLL_COALESCE_MS)
                    if (!followNew || listState.isScrollInProgress) return@collect
                    val total = listState.layoutInfo.totalItemsCount
                    if (total > 0) {
                        listState.scrollToItem(total - 1)
                    }
                }
            }
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }
            .collect { scrolling ->
                if (!scrolling) {
                    val layout = listState.layoutInfo
                    val lastVisibleIdx = layout.visibleItemsInfo.lastOrNull()?.index ?: -1
                    followNew = lastVisibleIdx >= layout.totalItemsCount - 1
                }
            }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LiveSuperChatStrip(superChats = activeSuperChats)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (
                messages.isEmpty() &&
                errorMessages.isEmpty() &&
                playbackState.playbackSource != null &&
                playbackState.error == null
            ) {
                StateMessageCard(
                    text = "暂时还没有收到弹幕",
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (errorMessages.isNotEmpty()) {
                        item(key = "errors", contentType = "errors") {
                            LiveErrorSection(messages = errorMessages)
                        }
                    }
                    items(
                        items = messages,
                        key = { it.msgId ?: "live_msg_${it.localId}" },
                        contentType = { msg -> if (msg.gift != null) "live_gift" else "live_message" }
                    ) { msg ->
                        val timeText = remember(msg.sendTimeMs) {
                            if (msg.sendTimeMs <= 0L) {
                                "--:--"
                            } else {
                                timeFmt.format(Date(msg.sendTimeMs))
                            }
                        }
                        if (msg.gift != null) {
                            LiveGiftCard(message = msg, timeText = timeText)
                        } else {
                            LiveMessageCard(message = msg, timeText = timeText)
                        }
                    }
                }
            }

            if (unreadCount > 0) {
                LiveUnreadBadge(
                    count = unreadCount,
                    onClick = {
                        followNew = true
                        scope.launch {
                            val total = listState.layoutInfo.totalItemsCount
                            if (total > 0) {
                                listState.scrollToItem(total - 1)
                            }
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun LiveSuperChatStrip(
    superChats: List<LiveRoomSuperChat>,
    modifier: Modifier = Modifier
) {
    if (superChats.isEmpty()) return
    var expandedId by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(superChats.map { it.id }) {
        if (expandedId == null || superChats.none { it.id == expandedId }) {
            expandedId = superChats.maxByOrNull { it.price }?.id
        }
    }
    val expandedItem = expandedId?.let { id -> superChats.firstOrNull { it.id == id } }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(items = superChats, key = { it.id }) { item ->
                LiveSuperChatChip(
                    item = item,
                    selected = item.id == expandedId,
                    onClick = {
                        expandedId = if (expandedId == item.id) null else item.id
                    }
                )
            }
        }
        expandedItem?.let { item ->
            key(item.id) {
                LiveSuperChatCard(superChat = item)
            }
        }
    }
}

@Composable
private fun LiveSuperChatChip(
    item: LiveRoomSuperChat,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bgColor = item.backgroundBottomColor?.let(::Color) ?: MaterialTheme.colorScheme.primaryContainer
    val contentColor = if (item.backgroundBottomColor != null) {
        if (bgColor.luminance() > 0.55f) Color(0xFF1C1B1F) else Color.White
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }
    val userName = item.user?.name?.ifBlank { null } ?: "匿名用户"
    val shape = CircleShape
    Row(
        modifier = Modifier
            .clip(shape)
            .background(bgColor)
            .then(
                if (selected) {
                    Modifier.border(1.5.dp, MaterialTheme.colorScheme.onSurface, shape)
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(start = 4.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AvatarImage(
            url = item.user?.avatar,
            contentDescription = userName,
            modifier = Modifier.size(24.dp),
            fallbackContent = {
                Text(
                    text = userName.take(1),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        )
        Text(
            text = "¥${item.price}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = contentColor
        )
        Text(
            text = userName,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor.copy(alpha = 0.85f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 96.dp)
        )
    }
}

@Composable
private fun LiveSuperChatCard(superChat: LiveRoomSuperChat) {
    val headerBg = superChat.backgroundColor?.let(::Color) ?: MaterialTheme.colorScheme.surfaceContainerHigh
    val headerContent = if (superChat.backgroundColor != null) {
        if (headerBg.luminance() > 0.55f) Color(0xFF1C1B1F) else Color.White
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val bodyBg = superChat.backgroundBottomColor?.let(::Color) ?: MaterialTheme.colorScheme.primaryContainer
    val bodyContent = if (superChat.backgroundBottomColor != null) {
        if (bodyBg.luminance() > 0.55f) Color(0xFF1C1B1F) else Color.White
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }
    val userName = superChat.user?.name?.ifBlank { null } ?: "匿名用户"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerBg)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AvatarImage(
                url = superChat.user?.avatar,
                contentDescription = userName,
                modifier = Modifier.size(28.dp),
                fallbackContent = {
                    Text(
                        text = userName.take(1),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    superChat.medal?.let { medal ->
                        Text(
                            text = "[${medal.name} ${medal.level}]",
                            style = MaterialTheme.typography.labelSmall,
                            color = headerContent.copy(alpha = 0.78f),
                            maxLines = 1
                        )
                    }
                    Text(
                        text = userName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = headerContent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "醒目留言 · ¥${superChat.price}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = headerContent.copy(alpha = 0.85f)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(bodyBg)
                .heightIn(max = 120.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(
                text = superChat.message,
                style = MaterialTheme.typography.bodyMedium,
                color = bodyContent
            )
        }
    }
}

@Composable
private fun LiveMessageCard(
    message: LiveRoomMessage,
    timeText: String
) {
    val user = message.user
    val headText = remember(
        message.title,
        user?.name,
        message.medal?.name,
        message.medal?.level
    ) {
        listOfNotNull(
            message.title,
            user?.name?.takeIf(String::isNotBlank),
            message.medal?.let { "${it.name} ${it.level}" }
        ).joinToString(" · ").ifBlank { "匿名用户" }
    }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = headText,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            LiveMessageContent(
                message = message,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun LiveGiftCard(
    message: LiveRoomMessage,
    timeText: String
) {
    val gift = message.gift ?: return
    val userName = message.user?.name?.takeIf(String::isNotBlank) ?: "匿名用户"
    val container = if (gift.isGuard) {
        MaterialTheme.colorScheme.tertiaryContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val contentColor = if (gift.isGuard) {
        MaterialTheme.colorScheme.onTertiaryContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }
    Surface(
        color = container,
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                if (!gift.iconUrl.isNullOrBlank()) {
                    BiliAsyncImage(
                        url = gift.iconUrl,
                        contentDescription = gift.giftName,
                        modifier = Modifier.size(28.dp),
                        variant = BiliImageVariant.Original,
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Text(
                        text = if (gift.isGuard) "舰" else "礼",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = contentColor
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (gift.isGuard) "大航海" else "礼物",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = contentColor.copy(alpha = 0.75f)
                    )
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor.copy(alpha = 0.65f)
                    )
                }
                Text(
                    text = "$userName ${message.content}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = contentColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LiveErrorSection(messages: List<String>) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            messages.forEach { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    }
}

@Composable
private fun LiveUnreadBadge(
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shadowElevation = 2.dp
    ) {
        Text(
            text = if (count >= 99) "99+ 条新弹幕" else "$count 条新弹幕",
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun LiveDanmakuInputBar(
    enabled: Boolean,
    danmakuOn: Boolean,
    onToggleDanmaku: (Boolean) -> Unit,
    onSendDanmaku: suspend (String) -> Unit,
    onSendEmote: suspend (LiveEmoteItem) -> Unit,
    emotePackages: List<LiveEmotePackage>,
    emoteLoading: Boolean,
    emoteError: String?,
    onLoadEmotes: (Boolean) -> Unit,
    onLike: () -> Unit,
    onRetry: () -> Unit,
    onToggleFull: () -> Unit,
    onMinimize: (() -> Unit)?,
    onNextRoom: () -> Unit
) {
    val maxLen = 40
    val animations = LocalAnimations.current
    val keyboard = LocalSoftwareKeyboardController.current
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val imeVisible = WindowInsets.ime.getBottom(density) > 0
    var input by rememberSaveable { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var emojiPanel by remember { mutableStateOf(false) }
    var liked by remember { mutableStateOf(false) }
    var moreOpen by remember { mutableStateOf(false) }
    val likeScale = remember { Animatable(1f) }

    LaunchedEffect(imeVisible) {
        if (!imeVisible) {
            focusManager.clearFocus(force = true)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            focusManager.clearFocus(force = true)
            keyboard?.hide()
        }
    }

    fun send() {
        val draft = input.trim()
        if (!enabled || sending || draft.isEmpty()) return
        scope.launch {
            sending = true
            error = null
            try {
                onSendDanmaku(draft)
                input = ""
                emojiPanel = false
                focusManager.clearFocus(force = true)
                keyboard?.hide()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                error = e.message ?: "发送弹幕失败"
            } finally {
                sending = false
            }
        }
    }

    fun appendEmoji(token: String) {
        if (input.length >= maxLen) return
        input = (input + token).take(maxLen)
        if (error != null) error = null
    }

    fun sendEmote(item: LiveEmoteItem) {
        if (!enabled || sending) return
        scope.launch {
            sending = true
            error = null
            try {
                onSendEmote(item)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                error = e.message?.takeIf(String::isNotBlank) ?: "发送表情失败"
            } finally {
                sending = false
            }
        }
    }

    LaunchedEffect(emojiPanel, enabled) {
        if (emojiPanel) {
            keyboard?.hide()
            focusManager.clearFocus(force = true)
            if (enabled) {
                onLoadEmotes(false)
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        AnimatedVisibility(
            visible = emojiPanel,
            enter = fadeIn(animations.standardEase(animations.medium)),
            exit = fadeOut(animations.standardEase(animations.short))
        ) {
            LiveEmotePanel(
                packages = emotePackages,
                loading = emoteLoading,
                error = emoteError,
                onRetry = { onLoadEmotes(true) },
                onPickToken = ::appendEmoji,
                onPickEmote = ::sendEmote
            )
        }

        error?.takeIf(String::isNotBlank)?.let { err ->
            Text(
                text = err,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledIconToggleButton(
                checked = danmakuOn,
                onCheckedChange = onToggleDanmaku,
                modifier = Modifier.size(44.dp)
            ) {
                Text(
                    text = "弹",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 16.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (input.isEmpty()) {
                            Text(
                                text = "发个弹幕",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        BasicTextField(
                            value = input,
                            onValueChange = {
                                input = it.take(maxLen)
                                if (error != null) error = null
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { send() }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    IconButton(
                        onClick = { emojiPanel = !emojiPanel },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Face,
                            contentDescription = "表情",
                            tint = if (emojiPanel) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    FilledIconButton(
                        onClick = ::send,
                        enabled = enabled && !sending && input.isNotBlank(),
                        modifier = Modifier.size(36.dp)
                    ) {
                        if (sending) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "发送弹幕",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            FilledTonalIconButton(
                onClick = {
                    liked = true
                    onLike()
                    scope.launch {
                        likeScale.snapTo(1f)
                        likeScale.animateTo(1.22f, animations.standardEase(animations.short))
                        likeScale.animateTo(1f, animations.standardEase(animations.medium))
                    }
                },
                modifier = Modifier
                    .size(44.dp)
                    .graphicsLayer {
                        scaleX = likeScale.value
                        scaleY = likeScale.value
                    }
            ) {
                Icon(
                    imageVector = if (liked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                    contentDescription = "点赞",
                    tint = if (liked) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            Box {
                FilledTonalIconButton(
                    onClick = { moreOpen = true },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "更多"
                    )
                }
                DropdownMenu(
                    expanded = moreOpen,
                    onDismissRequest = { moreOpen = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("换一间") },
                        onClick = {
                            moreOpen = false
                            onNextRoom()
                        }
                    )
                    if (onMinimize != null) {
                        DropdownMenuItem(
                            text = { Text("小窗播放") },
                            onClick = {
                                moreOpen = false
                                onMinimize()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("全屏观看") },
                        onClick = {
                            moreOpen = false
                            onToggleFull()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("刷新直播") },
                        onClick = {
                            moreOpen = false
                            onRetry()
                        }
                    )
                }
            }
        }
    }
}

private const val AUTO_SCROLL_COALESCE_MS = 80L
