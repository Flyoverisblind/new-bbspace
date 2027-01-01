package com.naaammme.bbspace.feature.search.result

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.naaammme.bbspace.core.designsystem.component.CoverImage
import com.naaammme.bbspace.core.designsystem.component.rememberHighlightedTitle
import com.naaammme.bbspace.core.designsystem.theme.LocalAnimations
import com.naaammme.bbspace.core.designsystem.theme.animationsEnabled
import com.naaammme.bbspace.core.designsystem.theme.emphasizedEase
import com.naaammme.bbspace.core.designsystem.theme.standardEase
import com.naaammme.bbspace.core.model.LiveUserStatus
import com.naaammme.bbspace.core.model.SearchAuthor
import com.naaammme.bbspace.core.model.SearchFeedbackSec
import com.naaammme.bbspace.core.designsystem.seamless.prepareVideoTransition
import com.naaammme.bbspace.core.designsystem.seamless.trackVideoTransitionSource
import com.naaammme.bbspace.core.model.SearchVideo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchAuthorCard(
    author: SearchAuthor,
    onClick: () -> Unit,
    liveStatus: LiveUserStatus? = null,
    onOpenLive: (() -> Unit)? = null
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiveAuthorAvatar(
                author = author,
                liveStatus = liveStatus,
                onOpenLive = onOpenLive
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = author.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                author.sign?.let { sign ->
                    Text(
                        text = sign,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "粉丝 ${author.fansText} · 稿件 ${author.archivesText} · Lv${author.level}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LiveAuthorAvatar(
    author: SearchAuthor,
    liveStatus: LiveUserStatus?,
    onOpenLive: (() -> Unit)?
) {
    val isLive = liveStatus?.isLive == true
    val liveColor = MaterialTheme.colorScheme.primary
    val onLiveColor = MaterialTheme.colorScheme.onPrimary
    val ringShape = MaterialTheme.shapes.large
    val animations = LocalAnimations.current

    // 仅直播中才创建无限动画，非直播状态下没有额外动画开销
    val pulse = if (isLive && animations.animationsEnabled) {
        val transition = rememberInfiniteTransition(label = "live_avatar_pulse")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = (animations.long * 3).coerceAtLeast(240),
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "live_avatar_pulse_value"
        )
        value
    } else {
        0f
    }
    val ringProgress by animateFloatAsState(
        targetValue = if (isLive) 1f else 0f,
        animationSpec = animations.emphasizedEase(animations.medium),
        label = "live_ring_progress"
    )
    val avatarInset by animateDpAsState(
        targetValue = if (isLive) 3.dp else 0.dp,
        animationSpec = animations.emphasizedEase(animations.medium),
        label = "live_avatar_inset"
    )

    Box(
        modifier = Modifier
            .size(64.dp)
            .then(
                if (isLive && onOpenLive != null) {
                    Modifier.clickable(onClick = onOpenLive)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (ringProgress > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val scale = 1f + 0.035f * pulse * ringProgress
                        scaleX = scale
                        scaleY = scale
                        alpha = ringProgress
                    }
                    .border(
                        width = 2.dp,
                        color = liveColor.copy(alpha = 0.55f + 0.45f * pulse),
                        shape = ringShape
                    )
            )
        }
        CoverImage(
            url = author.avatar,
            contentDescription = author.name,
            modifier = Modifier
                .fillMaxSize()
                .padding(avatarInset),
            shape = ringShape
        )
        AnimatedVisibility(
            visible = isLive,
            enter = fadeIn(animations.standardEase(animations.medium)) +
                    scaleIn(
                        initialScale = 0.82f,
                        animationSpec = animations.emphasizedEase(animations.medium)
                    ),
            exit = fadeOut(animations.standardEase(animations.short)) +
                    scaleOut(
                        targetScale = 0.85f,
                        animationSpec = animations.emphasizedEase(animations.short + animations.short)
                    ),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = 4.dp)
                .wrapContentWidth(align = Alignment.CenterHorizontally, unbounded = true)
        ) {
            LiveBadgePill(
                color = liveColor,
                contentColor = onLiveColor,
                pulse = pulse
            )
        }
    }
}

@Composable
private fun LiveBadgePill(
    color: Color,
    contentColor: Color,
    pulse: Float
) {
    Surface(
        color = color,
        contentColor = contentColor,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surfaceContainerLow),
        shadowElevation = 1.dp,
        modifier = Modifier.clearAndSetSemantics { contentDescription = "当前在直播" }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .graphicsLayer {
                        alpha = 0.45f + 0.55f * pulse
                        val dotScale = 0.8f + 0.35f * pulse
                        scaleX = dotScale
                        scaleY = dotScale
                    }
                    .background(contentColor, CircleShape)
            )
            Text(
                text = "当前在直播",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    lineHeight = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.sp
                ),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchCard(
    video: SearchVideo,
    onClick: () -> Unit
) {
    val titleText = rememberHighlightedTitle(
        text = video.title,
        highlightColor = MaterialTheme.colorScheme.primary
    )
    val metaText = remember(video.danmakuText, video.publishTimeText) {
        listOfNotNull("${video.danmakuText} 弹幕", video.publishTimeText).joinToString(" · ")
    }
    Card(
        onClick = {
            prepareVideoTransition(video.target, video.cover)
            onClick()
        },
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CoverImage(
                url = video.cover,
                contentDescription = video.title,
                modifier = Modifier
                    .weight(0.38f)
                    .aspectRatio(16f / 10f)
                    .trackVideoTransitionSource(video.target, video.cover)
            ) {
                Text(
                    text = video.viewText,
                    modifier = Modifier.align(Alignment.BottomStart).padding(6.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
                Text(
                    text = video.duration,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }
            Column(
                modifier = Modifier.weight(0.62f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(text = titleText, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)

                Text(
                    text = video.author,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = metaText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (video.feedbacks.isNotEmpty()) {
                        SearchFeedbackMenu(video.feedbacks)
                    }
                }

                video.reason?.let { reason ->
                    Text(
                        text = reason,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier
                            .background(
                                MaterialTheme.colorScheme.secondaryContainer,
                                MaterialTheme.shapes.extraSmall
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchFeedbackMenu(feedbacks: List<SearchFeedbackSec>) {
    var show by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .size(24.dp)
            .clickable { show = true },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.MoreVert,
            contentDescription = "反馈"
        )
    }

    if (show) {
        AlertDialog(
            onDismissRequest = { show = false },
            confirmButton = {
                TextButton(onClick = { show = false }) {
                    Text("关闭")
                }
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    feedbacks.forEachIndexed { secIndex, sec ->
                        Text(
                            text = sec.title.ifBlank { sec.type.ifBlank { "反馈" } },
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        sec.items.forEachIndexed { itemIndex, item ->
                            Text(
                                text = item.text,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                            if (itemIndex != sec.items.lastIndex) {
                                HorizontalDivider()
                            }
                        }
                        if (secIndex != feedbacks.lastIndex) {
                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider()
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }
            }
        )
    }
}
