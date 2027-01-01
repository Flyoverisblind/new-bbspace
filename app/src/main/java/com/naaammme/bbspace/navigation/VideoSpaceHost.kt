package com.naaammme.bbspace.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.naaammme.bbspace.core.designsystem.theme.LocalAnimations
import com.naaammme.bbspace.core.designsystem.theme.emphasizedEase
import com.naaammme.bbspace.core.designsystem.theme.standardEase
import com.naaammme.bbspace.core.model.ImSessionItem
import com.naaammme.bbspace.core.model.LiveRecordItem
import com.naaammme.bbspace.core.model.LiveRoute
import com.naaammme.bbspace.core.model.SpaceRoute
import com.naaammme.bbspace.core.model.VideoTarget
import com.naaammme.bbspace.feature.dynamic.navigation.dynamicDetailScreen
import com.naaammme.bbspace.feature.dynamic.navigation.navigateToDynamicDetail
import com.naaammme.bbspace.feature.im.navigation.imConversationScreen
import com.naaammme.bbspace.feature.im.navigation.navigateToImConversation
import com.naaammme.bbspace.feature.space.navigation.navigateToSpace
import com.naaammme.bbspace.feature.space.navigation.navigateToSpaceRelation
import com.naaammme.bbspace.feature.space.navigation.spaceRelationScreen
import com.naaammme.bbspace.feature.space.navigation.spaceRouteOf
import com.naaammme.bbspace.feature.space.navigation.spaceScreen

/**
 * 从视频详情页点击头像进入 UP 主主页时使用的独立页面栈：
 * - 覆盖在视频详情页之上，带符合层级的横向推入转场，视频详情页在底层保留
 * - 返回时先在当前栈内回退（动态详情 / 私信 / 关注列表），栈空后关闭本层回到视频详情页
 */
@Composable
internal fun VideoSpaceHost(
    route: SpaceRoute,
    onDismiss: () -> Unit,
    onOpenVideo: (VideoTarget) -> Unit,
    onOpenLive: (LiveRoute) -> Unit,
    onOpenLiveRecord: (List<LiveRecordItem>, Int) -> Unit
) {
    val navController = rememberNavController()
    val animations = LocalAnimations.current
    val pushEnter = slideInHorizontally(
        animationSpec = animations.emphasizedEase(animations.long)
    ) { fullWidth -> fullWidth } + fadeIn(animations.standardEase(animations.medium))
    val pushExit = fadeOut(animations.standardEase(animations.short)) +
            slideOutHorizontally(
                animationSpec = animations.emphasizedEase(animations.medium)
            ) { fullWidth -> -fullWidth / 4 }
    val popEnter = slideInHorizontally(
        animationSpec = animations.emphasizedEase(animations.long)
    ) { fullWidth -> -fullWidth / 4 } + fadeIn(animations.standardEase(animations.medium))
    val popExit = slideOutHorizontally(
        animationSpec = animations.emphasizedEase(animations.medium)
    ) { fullWidth -> fullWidth } + fadeOut(animations.standardEase(animations.short))

    NavHost(
        navController = navController,
        startDestination = spaceRouteOf(route),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        enterTransition = { pushEnter },
        exitTransition = { pushExit },
        popEnterTransition = { popEnter },
        popExitTransition = { popExit }
    ) {
        spaceScreen(
            onBack = onDismiss,
            onOpenVideo = onOpenVideo,
            onOpenDynamic = { opusId ->
                navController.navigateToDynamicDetail(opusId)
            },
            onOpenLive = onOpenLive,
            onOpenLiveRecord = onOpenLiveRecord,
            onOpenIm = { mid, name, avatar ->
                navController.navigateToImConversation(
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
                navController.navigateToSpaceRelation(vmid, initialTab)
            }
        )

        dynamicDetailScreen(
            onBack = { navController.popBackStack() },
            onOpenSpace = { next -> navController.navigateToSpace(next) }
        )

        imConversationScreen(
            onBack = { navController.popBackStack() },
            onOpenSpace = { next -> navController.navigateToSpace(next) },
            onOpenVideo = onOpenVideo
        )

        spaceRelationScreen(
            onBack = { navController.popBackStack() },
            onOpenSpace = { next -> navController.navigateToSpace(next) }
        )
    }

    BackHandler {
        if (!navController.popBackStack()) {
            onDismiss()
        }
    }
}
