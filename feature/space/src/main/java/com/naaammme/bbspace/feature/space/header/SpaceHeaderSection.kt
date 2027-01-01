package com.naaammme.bbspace.feature.space.header

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.naaammme.bbspace.core.designsystem.component.AvatarImage
import com.naaammme.bbspace.core.designsystem.component.BiliAsyncImage
import com.naaammme.bbspace.core.designsystem.component.PreviewImage
import com.naaammme.bbspace.core.designsystem.component.PreviewImageDialog
import com.naaammme.bbspace.core.designsystem.component.SelectableText
import com.naaammme.bbspace.core.designsystem.theme.LocalAnimations
import com.naaammme.bbspace.core.designsystem.theme.animationsEnabled
import com.naaammme.bbspace.core.designsystem.theme.emphasizedEase
import com.naaammme.bbspace.core.designsystem.theme.standardEase
import com.naaammme.bbspace.core.model.LiveRoute
import com.naaammme.bbspace.feature.space.SpaceHeaderUiState
import com.naaammme.bbspace.feature.space.SpaceLiveUiState
import java.util.Locale

internal fun LazyListScope.spaceHeaderSection(
    state: SpaceHeaderUiState,
    live: SpaceLiveUiState,
    onOpenLive: (LiveRoute) -> Unit,
    onOpenFollowings: () -> Unit,
    onOpenFollowers: () -> Unit,
    onToggleFollow: () -> Unit,
    onToggleBlock: () -> Unit
) {
    state.bannerUrl?.let { banner ->
        item(
            key = "header_banner",
            contentType = "banner"
        ) {
            BannerCard(imageUrl = banner)
        }
    }

    if (live.loaded || live.isLive) {
        item(
            key = "header_live_status",
            contentType = "live_status"
        ) {
            SpaceLiveStatusBanner(
                live = live,
                anchorName = state.profile.name,
                anchorCover = state.profile.face,
                onOpenLive = onOpenLive
            )
        }
    }

    item(
        key = "header_profile",
        contentType = "profile"
    ) {
        ProfileCard(
            state = state,
            onOpenFollowings = onOpenFollowings,
            onOpenFollowers = onOpenFollowers,
            onToggleFollow = onToggleFollow,
            onToggleBlock = onToggleBlock
        )
    }
}

/**
 * UP 主开播状态提醒：
 * - 进入页面首次拿到状态时展开动画出现
 * - 直播中展示醒目的“正在直播”横幅（脉冲指示点 + 标题 + 人气 + 进入直播间）
 * - 未开播展示轻量“当前未开播”条，两种状态切换时淡入淡出并平滑过渡高度
 */
@Composable
private fun SpaceLiveStatusBanner(
    live: SpaceLiveUiState,
    anchorName: String,
    anchorCover: String?,
    onOpenLive: (LiveRoute) -> Unit
) {
    val animations = LocalAnimations.current
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        appeared = true
    }
    AnimatedVisibility(
        visible = appeared,
        enter = fadeIn(animations.standardEase(animations.medium)) +
                expandVertically(animations.emphasizedEase(animations.long)),
        exit = fadeOut(animations.standardEase(animations.short)) +
                shrinkVertically(animations.emphasizedEase(animations.medium))
    ) {
        AnimatedContent(
            targetState = live.status,
            contentKey = { status -> status != null && status.isLive },
            transitionSpec = {
                (
                        fadeIn(animations.standardEase(animations.medium)) +
                                scaleIn(
                                    initialScale = 0.97f,
                                    animationSpec = animations.emphasizedEase(animations.medium)
                                )
                        ).togetherWith(
                        fadeOut(animations.standardEase(animations.short))
                    )
            },
            label = "space_live_state"
        ) { status ->
            if (status != null && status.isLive) {
                SpaceLiveBanner(
                    title = status.title,
                    online = status.online,
                    onClick = {
                        val roomId = status.roomId
                        if (roomId > 0L) {
                            onOpenLive(
                                LiveRoute(
                                    roomId = roomId,
                                    title = status.title,
                                    cover = anchorCover,
                                    ownerName = anchorName
                                )
                            )
                        }
                    }
                )
            } else {
                SpaceOfflineStrip()
            }
        }
    }
}

@Composable
private fun SpaceLiveBanner(
    title: String?,
    online: Long,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LivePulseDot(
                color = MaterialTheme.colorScheme.primary,
                dotColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "正在直播",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (online > 0L) {
                        Text(
                            text = "${formatSpaceCount(online)} 人看过",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                            maxLines = 1
                        )
                    }
                }
                title?.takeIf(String::isNotBlank)?.let { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Text(
                    text = "去看看",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun SpaceOfflineStrip() {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f), CircleShape)
            )
            Text(
                text = "当前未开播",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LivePulseDot(
    color: androidx.compose.ui.graphics.Color,
    dotColor: androidx.compose.ui.graphics.Color
) {
    val animations = LocalAnimations.current
    val pulse = if (animations.animationsEnabled) {
        val transition = rememberInfiniteTransition(label = "space_live_dot")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "space_live_dot_value"
        )
        value
    } else {
        0f
    }
    Box(
        modifier = Modifier.size(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .graphicsLayer {
                    val scale = 0.65f + 0.45f * pulse
                    scaleX = scale
                    scaleY = scale
                    alpha = 0.32f * (1f - pulse)
                }
                .background(color, CircleShape)
        )
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(dotColor, CircleShape)
        )
    }
}

private fun formatSpaceCount(count: Long): String {
    return when {
        count >= 100_000_000L -> trimSpaceDecimal(count / 100_000_000.0) + "亿"
        count >= 10_000L -> trimSpaceDecimal(count / 10_000.0) + "万"
        else -> count.toString()
    }
}

private fun trimSpaceDecimal(value: Double): String {
    return String.format(Locale.US, "%.1f", value).removeSuffix(".0")
}

@Composable
private fun BannerCard(imageUrl: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        BiliAsyncImage(
            url = imageUrl,
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 6f),
            contentScale = ContentScale.Crop
        )
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun ProfileCard(
    state: SpaceHeaderUiState,
    onOpenFollowings: () -> Unit,
    onOpenFollowers: () -> Unit,
    onToggleFollow: () -> Unit,
    onToggleBlock: () -> Unit
) {
    val profile = state.profile
    val faceUrl = profile.face
    var showAvatarPreview by remember { mutableStateOf(false) }
    var pendingRelationAction by remember { mutableStateOf<RelationConfirmAction?>(null) }

    if (showAvatarPreview && !faceUrl.isNullOrBlank()) {
        PreviewImageDialog(
            images = listOf(PreviewImage(url = faceUrl)),
            startIdx = 0,
            onDismiss = { showAvatarPreview = false }
        )
    }

    pendingRelationAction?.let { action ->
        AlertDialog(
            onDismissRequest = { pendingRelationAction = null },
            title = { Text(if (action == RelationConfirmAction.BLOCK) "拉黑用户" else "取消关注") },
            text = { Text(if (action == RelationConfirmAction.BLOCK) "确定要拉黑TA吗？" else "确定要取消关注TA吗？") },
            dismissButton = {
                TextButton(onClick = { pendingRelationAction = null }) {
                    Text("取消")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRelationAction = null
                        when (action) {
                            RelationConfirmAction.UNFOLLOW -> onToggleFollow()
                            RelationConfirmAction.BLOCK -> onToggleBlock()
                        }
                    }
                ) {
                    Text(if (action == RelationConfirmAction.BLOCK) "拉黑" else "取消关注")
                }
            }
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AvatarImage(
                    url = faceUrl,
                    contentDescription = profile.name,
                    modifier = Modifier
                        .size(72.dp)
                        .clickable(enabled = !faceUrl.isNullOrBlank()) {
                            showAvatarPreview = true
                        },
                    fallbackContent = {
                        Text(
                            text = profile.name.take(1),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SelectableText(
                        text = profile.name,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    SelectableText(
                        text = "UID ${profile.mid}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SelectableText(
                            text = "Lv${profile.level}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        profile.vipLabel?.let { vipLabel ->
                            Surface(
                                color = MaterialTheme.colorScheme.secondary,
                                shape = MaterialTheme.shapes.extraSmall
                            ) {
                                Text(
                                    text = vipLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (profile.sign.isNotBlank()) {
                SelectableText(
                    text = profile.sign,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SpaceStatChip("粉丝", profile.fansCount.toString(), onClick = onOpenFollowers)
                SpaceStatChip("关注", profile.followingCount.toString(), onClick = onOpenFollowings)
                if (profile.likeCount > 0L) {
                    SpaceStatChip("获赞", profile.likeCount.toString())
                }
                SpaceStatChip("视频", profile.videoCount.toString())
                if (profile.articleCount > 0) {
                    SpaceStatChip("图文", profile.articleCount.toString())
                }
                if (profile.seasonCount > 0) {
                    SpaceStatChip("合集", profile.seasonCount.toString())
                }
                if (profile.seriesCount > 0) {
                    SpaceStatChip("系列", profile.seriesCount.toString())
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                profile.tags.forEach { tag ->
                    TagChip(text = tag)
                }
                
                val isFollowed = profile.relation == 1
                val followText = when {
                    isFollowed && profile.guestRelation == 1 -> "互相关注"
                    isFollowed -> "已关注"
                    profile.guestRelation == 1 -> "已被关注,回关"
                    else -> "关注"
                }
                if (!state.isSelf) {
                    val isBlocked = profile.relation == -1

                    if (!isBlocked) {
                        val buttonColors = if (!isFollowed) {
                            androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        } else {
                            androidx.compose.material3.ButtonDefaults.buttonColors()
                        }
                        androidx.compose.material3.Button(
                            onClick = {
                                if (isFollowed) {
                                    pendingRelationAction = RelationConfirmAction.UNFOLLOW
                                } else {
                                    onToggleFollow()
                                }
                            },
                            enabled = state.isLogin,
                            colors = buttonColors,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text(text = followText, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    val blockText = when {
                        isBlocked && profile.guestRelation == -1 -> "互相拉黑"
                        isBlocked -> "取消拉黑"
                        profile.guestRelation == -1 -> "已被拉黑,回拉"
                        else -> "拉黑"
                    }
                    val blockButtonColors = if (!isBlocked) {
                        androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    } else {
                        androidx.compose.material3.ButtonDefaults.buttonColors()
                    }

                    androidx.compose.material3.Button(
                        onClick = {
                            if (isBlocked) {
                                onToggleBlock()
                            } else {
                                pendingRelationAction = RelationConfirmAction.BLOCK
                            }
                        },
                        enabled = state.isLogin,
                        colors = blockButtonColors,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(text = blockText, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

private enum class RelationConfirmAction { UNFOLLOW, BLOCK }

@Composable
private fun SpaceStatChip(
    label: String,
    value: String,
    onClick: (() -> Unit)? = null
) {
    val shape = MaterialTheme.shapes.small
    Surface(
        modifier = if (onClick != null) {
            Modifier
                .clip(shape)
                .clickable(onClick = onClick)
        } else {
            Modifier
        },
        color = MaterialTheme.colorScheme.surface,
        shape = shape
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SelectableText(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SelectableText(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun TagChip(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = MaterialTheme.shapes.small
    ) {
        SelectableText(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}
