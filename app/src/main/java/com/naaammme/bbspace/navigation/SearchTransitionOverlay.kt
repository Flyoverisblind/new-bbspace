package com.naaammme.bbspace.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.naaammme.bbspace.core.designsystem.seamless.SearchTransitionOrigin
import com.naaammme.bbspace.playback.colorOsMorphRect
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

internal enum class SearchTransitionPhase {
    Opening,
    Open,
    Closing
}

internal data class SearchTransitionState(
    val source: Rect,
    val origin: SearchTransitionOrigin = SearchTransitionOrigin.SEARCH_BAR,
    val phase: SearchTransitionPhase,
    val fadeOut: Boolean = false
)

/**
 * 搜索页打开 / 关闭的无缝过渡遮罩：
 * 与视频打开 / 关闭保持一致，使用 ColorOS 风格的圆角矩形形变（入口位置 ⇄ 全屏）+ 淡出揭示目标页。
 * 形变与预览内容透明度都在绘制阶段读取动画进度，不会逐帧触发布局或重组，保证展开流畅不卡顿。
 */
@Composable
internal fun SearchTransitionOverlay(
    state: SearchTransitionState?,
    durationMs: Int,
    onOpened: () -> Unit,
    onFaded: () -> Unit,
    onClosed: () -> Unit
) {
    if (state == null) return
    val progress = remember(state) {
        Animatable(if (state.phase == SearchTransitionPhase.Opening) 0f else 1f)
    }
    val fadeAlpha = remember(state) { Animatable(1f) }
    LaunchedEffect(state.phase, state.fadeOut) {
        when (state.phase) {
            SearchTransitionPhase.Opening -> {
                progress.snapTo(0f)
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = durationMs.coerceAtLeast(1),
                        easing = FastOutSlowInEasing
                    )
                )
                onOpened()
            }

            SearchTransitionPhase.Closing -> {
                progress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = durationMs.coerceAtLeast(1),
                        easing = FastOutSlowInEasing
                    )
                )
                onClosed()
            }

            SearchTransitionPhase.Open -> {
                if (state.fadeOut) {
                    // 等待目标页完成首帧布局再淡出遮罩，避免出现空白帧
                    delay(48)
                    fadeAlpha.animateTo(0f, tween(durationMillis = 180, easing = FastOutSlowInEasing))
                    onFaded()
                } else {
                    delay(2000)
                    fadeAlpha.animateTo(0f, tween(durationMillis = 180, easing = FastOutSlowInEasing))
                    onFaded()
                }
            }
        }
    }

    val surfaceColor = MaterialTheme.colorScheme.surface
    val backgroundColor = MaterialTheme.colorScheme.background
    val startColor = if (state.origin == SearchTransitionOrigin.SEARCH_FAB) {
        backgroundColor
    } else {
        surfaceColor
    }
    val interactionSource = remember { MutableInteractionSource() }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(101f)
            .graphicsLayer { this.alpha = fadeAlpha.value }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {}
            )
    ) {
        val density = LocalDensity.current
        val target = Rect(
            left = 0f,
            top = 0f,
            right = constraints.maxWidth.toFloat(),
            bottom = constraints.maxHeight.toFloat()
        )
        val startRadiusPx = if (state.origin == SearchTransitionOrigin.SEARCH_FAB) {
            state.source.height / 2f
        } else {
            with(density) { 12.dp.toPx() }
        }

        // 背景形变：在绘制阶段读取进度，只触发重绘不触发重组与重新布局
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val fraction = progress.value.coerceIn(0f, 1f)
                    val rect = colorOsMorphRect(state.source, target, fraction)
                    val radius = (startRadiusPx * (1f - fraction)).coerceAtLeast(0f)
                    drawRoundRect(
                        color = lerpColor(startColor, backgroundColor, fraction),
                        topLeft = Offset(rect.left, rect.top),
                        size = Size(rect.width, rect.height),
                        cornerRadius = CornerRadius(radius, radius)
                    )
                }
        )

        // 与入口视觉一致的预览内容：展开起始时淡出、收起结尾时淡入，消除文字瞬间消失的跳变
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(state.source.left.roundToInt(), state.source.top.roundToInt())
                }
                .size(
                    width = with(density) { state.source.width.toDp() },
                    height = with(density) { state.source.height.toDp() }
                )
                .graphicsLayer {
                    val fraction = progress.value.coerceIn(0f, 1f)
                    alpha = (1f - fraction / PREVIEW_FADE_FRACTION).coerceIn(0f, 1f)
                },
            contentAlignment = Alignment.CenterStart
        ) {
            when (state.origin) {
                SearchTransitionOrigin.SEARCH_BAR -> Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "搜索",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                SearchTransitionOrigin.SEARCH_FAB -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

private const val PREVIEW_FADE_FRACTION = 0.2f
