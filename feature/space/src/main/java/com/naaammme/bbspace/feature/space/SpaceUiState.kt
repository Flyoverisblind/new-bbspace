package com.naaammme.bbspace.feature.space

import androidx.compose.runtime.Immutable
import com.naaammme.bbspace.core.model.DynamicItem
import com.naaammme.bbspace.core.model.LiveRecordItem
import com.naaammme.bbspace.core.model.LiveUserStatus
import com.naaammme.bbspace.core.model.SpaceOrderOption
import com.naaammme.bbspace.core.model.SpaceProfile
import com.naaammme.bbspace.core.model.SpaceTab2Item
import com.naaammme.bbspace.core.model.SpaceVideo

internal const val SPACE_DEFAULT_ORDER = "pubdate"

private val DEFAULT_ORDERS = listOf(
    SpaceOrderOption(title = "最新发布", value = SPACE_DEFAULT_ORDER),
    SpaceOrderOption(title = "最多播放", value = "click")
)

@Immutable
data class SpaceUiState(
    val header: SpaceHeaderUiState? = null,
    val archive: SpaceArchiveUiState = SpaceArchiveUiState(),
    val dynamics: SpaceDynamicUiState = SpaceDynamicUiState(),
    val liveRecords: SpaceLiveRecordUiState = SpaceLiveRecordUiState(),
    val contributeTabs: List<SpaceTab2Item> = emptyList(),
    val selectedContributeIndex: Int = 0,
    val contributeVideos: List<SpaceVideo> = emptyList(),
    val contributeLoading: Boolean = false,
    val contributeMessage: String? = null,
    val selectedSection: SpaceSection = SpaceSection.VIDEO,
    val live: SpaceLiveUiState = SpaceLiveUiState()
) {
    val title: String
        get() = header?.profile?.name ?: "个人空间"
}

/**
 * UP 主当前开播状态
 *
 * - [status] 仅保存当前正在直播的信息，未开播 / 轮播时为 null
 * - [loaded] 表示已完成过一次明确的状态查询（失败不会置为 true，界面不会误报未开播）
 * - [checking] 表示正在后台刷新，刷新期间保留上一次已知状态，避免界面闪烁
 */
@Immutable
data class SpaceLiveUiState(
    val status: LiveUserStatus? = null,
    val loaded: Boolean = false,
    val checking: Boolean = false
) {
    val isLive: Boolean
        get() = status?.isLive == true
}

enum class SpaceSection {
    VIDEO,
    DYNAMIC,
    LIVE_RECORD
}

@Immutable
data class SpaceHeaderUiState(
    val profile: SpaceProfile,
    val bannerUrl: String?,
    val isLogin: Boolean = false,
    val isSelf: Boolean = false
)

@Immutable
data class SpaceArchiveUiState(
    val videos: List<SpaceVideo> = emptyList(),
    val orders: List<SpaceOrderOption> = DEFAULT_ORDERS,
    val selectedOrder: String = SPACE_DEFAULT_ORDER,
    val hasMore: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val message: String? = null,
    val loadMoreError: String? = null
) {
    val canLoadMore: Boolean
        get() = hasMore &&
                !isRefreshing &&
                !isLoadingMore &&
                loadMoreError.isNullOrBlank() &&
                videos.isNotEmpty()

    val showEmpty: Boolean
        get() = videos.isEmpty() &&
                !isRefreshing &&
                message.isNullOrBlank()
}

@Immutable
data class SpaceDynamicUiState(
    val items: List<DynamicItem> = emptyList(),
    val historyOffset: String = "",
    val page: Int = 1,
    val hasMore: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val message: String? = null,
    val loadMoreError: String? = null
) {
    val canLoadMore: Boolean
        get() = hasMore &&
                !isRefreshing &&
                !isLoadingMore &&
                loadMoreError.isNullOrBlank() &&
                items.isNotEmpty()

    val showEmpty: Boolean
        get() = items.isEmpty() &&
                !isRefreshing &&
                message.isNullOrBlank()
}

@Immutable
data class SpaceLiveRecordUiState(
    val items: List<LiveRecordItem> = emptyList(),
    val page: Int = 0,
    val cursorAid: Long? = null,
    val hasMore: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val message: String? = null,
    val loadMoreError: String? = null
) {
    val canLoadMore: Boolean
        get() = hasMore &&
                !isRefreshing &&
                !isLoadingMore &&
                loadMoreError.isNullOrBlank() &&
                items.isNotEmpty()

    val showEmpty: Boolean
        get() = items.isEmpty() &&
                !isRefreshing &&
                message.isNullOrBlank()
}

internal data class SpaceOrderState(
    val orders: List<SpaceOrderOption>,
    val selectedOrder: String
)

internal fun resolveSpaceOrderState(
    nextOrders: List<SpaceOrderOption>,
    preferred: String
): SpaceOrderState {
    val orders = nextOrders.ifEmpty { DEFAULT_ORDERS }
    return SpaceOrderState(
        orders = orders,
        selectedOrder = orders.firstOrNull { it.value == preferred }?.value
            ?: orders.first().value
    )
}
