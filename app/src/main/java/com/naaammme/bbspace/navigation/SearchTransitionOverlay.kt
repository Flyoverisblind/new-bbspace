package com.naaammme.bbspace.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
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
    val phase: SearchTransitionPhase,
    val fadeOut: Boolean = false
)

/**
 * 搜索页打开 / 关闭的无缝过渡遮罩：
 * 与视频打开 / 关闭保持一致，使用 ColorOS 风格的圆角矩形形变（源位置 ⇄ 全屏）+ 淡出揭示目标页，
 * 全程使用不透明遮罩覆盖避免页面重叠造成花屏 / 残影。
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
    val alpha = remember(state) { Animatable(1f) }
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
                    alpha.animateTo(0f, tween(durationMillis = 180, easing = FastOutSlowInEasing))
                    onFaded()
                } else {
                    delay(2000)
                    alpha.animateTo(0f, tween(durationMillis = 180, easing = FastOutSlowInEasing))
                    onFaded()
                }
            }
        }
    }

    val surfaceColor = MaterialTheme.colorScheme.surface
    val backgroundColor = MaterialTheme.colorScheme.background
    val interactionSource = remember { MutableInteractionSource() }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(101f)
            .graphicsLayer { this.alpha = alpha.value }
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
        val fraction = progress.value.coerceIn(0f, 1f)
        val current = colorOsMorphRect(state.source, target, fraction)
        val radiusPx = with(density) { 12.dp.toPx() } * (1f - fraction)
        val fill = lerpColor(surfaceColor, backgroundColor, fraction)
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = current.left.roundToInt(),
                        y = current.top.roundToInt()
                    )
                }
                .size(
                    width = with(density) { current.width.toDp() },
                    height = with(density) { current.height.toDp() }
                )
                .clip(RoundedCornerShape(with(density) { radiusPx.toDp() }))
                .background(fill)
        )
    }
}
