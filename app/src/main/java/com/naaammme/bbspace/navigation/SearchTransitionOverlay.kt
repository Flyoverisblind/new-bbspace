package com.naaammme.bbspace.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import com.naaammme.bbspace.core.designsystem.seamless.SearchTransitionOrigin
import com.naaammme.bbspace.core.designsystem.theme.LocalAnimations
import com.naaammme.bbspace.core.designsystem.theme.emphasizedEase
import com.naaammme.bbspace.core.designsystem.theme.standardEase
import kotlinx.coroutines.delay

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
 * 搜索页打开 / 关闭的过渡遮罩：
 * 采用 M3 风格的「自下而上滑入 + 淡入」过渡（关闭时反向滑出并淡出），
 * 不再使用入口位置的圆角矩形形变。动画进度在绘制阶段读取，不会逐帧触发布局或重组。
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
    val animations = LocalAnimations.current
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
                    animationSpec = animations.emphasizedEase(durationMs.coerceAtLeast(1))
                )
                onOpened()
            }

            SearchTransitionPhase.Closing -> {
                progress.snapTo(1f)
                progress.animateTo(
                    targetValue = 0f,
                    animationSpec = animations.emphasizedEase(durationMs.coerceAtLeast(1))
                )
                onClosed()
            }

            SearchTransitionPhase.Open -> {
                if (state.fadeOut) {
                    // 等待目标页完成首帧布局再淡出遮罩，避免出现空白帧
                    delay(48)
                    fadeAlpha.animateTo(
                        targetValue = 0f,
                        animationSpec = animations.standardEase(REVEAL_FADE_MS)
                    )
                    onFaded()
                } else {
                    delay(2000)
                    fadeAlpha.animateTo(
                        targetValue = 0f,
                        animationSpec = animations.standardEase(REVEAL_FADE_MS)
                    )
                    onFaded()
                }
            }
        }
    }

    val backgroundColor = MaterialTheme.colorScheme.background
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
        // 整页背景自下而上滑入并淡入：起始位于屏幕下方并透明，结束时铺满全屏
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val fraction = progress.value.coerceIn(0f, 1f)
                    translationY = (1f - fraction) * size.height * SLIDE_DISTANCE_FRACTION
                    alpha = fraction
                }
                .background(backgroundColor)
        )
    }
}

private const val REVEAL_FADE_MS = 180
private const val SLIDE_DISTANCE_FRACTION = 0.16f
