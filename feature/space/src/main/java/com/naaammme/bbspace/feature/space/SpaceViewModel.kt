package com.naaammme.bbspace.feature.space

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.naaammme.bbspace.core.common.log.Logger
import com.naaammme.bbspace.core.dynamic.DynamicRepository
import com.naaammme.bbspace.core.live.LiveRepository
import com.naaammme.bbspace.core.live.LiveUserStatusRepository
import com.naaammme.bbspace.core.model.LiveRecordItem
import com.naaammme.bbspace.core.model.SpaceProfile
import com.naaammme.bbspace.core.model.SpaceTab2Item
import com.naaammme.bbspace.core.model.SpaceRoute
import com.naaammme.bbspace.core.model.SpaceRouteTool
import com.naaammme.bbspace.core.auth.AuthStore
import com.naaammme.bbspace.core.space.SpaceRepository
import com.naaammme.bbspace.feature.space.navigation.SPACE_FROM_ARG
import com.naaammme.bbspace.feature.space.navigation.SPACE_FROM_VIEW_AID_ARG
import com.naaammme.bbspace.feature.space.navigation.SPACE_MID_ARG
import com.naaammme.bbspace.feature.space.navigation.SPACE_NAME_ARG
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@HiltViewModel
class SpaceViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repo: SpaceRepository,
    private val dynamicRepo: DynamicRepository,
    private val liveRepo: LiveRepository,
    private val liveUserStatusRepository: LiveUserStatusRepository,
    private val authStore: AuthStore
) : ViewModel() {

    private val route = savedStateHandle.toSpaceRoute()
    private val isValidRoute = route.mid > 0L || !route.name.isNullOrBlank()

    private val _uiState = MutableStateFlow(
        SpaceUiState(header = route.toInitialHeaderState())
    )
    val uiState: StateFlow<SpaceUiState> = _uiState.asStateFlow()

    private var liveStatusJob: Job? = null
    private var livePollingJob: Job? = null
    private var liveStatusEpoch = 0L
    private var screenActive = false

    init {
        if (!isValidRoute) {
            _uiState.update {
                it.copy(archive = it.archive.copy(message = "个人空间参数无效"))
            }
        } else {
            refresh()
        }
    }

    /**
     * 空间页前后台状态：回到前台立即刷新开播状态，并开启定时轮询
     */
    fun setScreenActive(active: Boolean) {
        if (screenActive == active) return
        screenActive = active
        if (active) {
            if (isValidRoute) {
                val live = _uiState.value.live
                // 首次进入且查询仍在进行时不重复请求，避免同一次进入触发两次查询
                if (live.loaded || !live.checking) {
                    refreshLiveStatus()
                }
                startLivePolling()
            }
        } else {
            stopLivePolling()
        }
    }

    /**
     * 查询 UP 主当前是否开播
     *
     * - 请求失败时保留上一次已知状态，避免把“查询失败”误判为“未开播”
     * - 明确返回未开播 / 轮播时清除直播状态，界面平滑过渡到未开播态
     * - 每次刷新递增 epoch，旧请求结果不会覆盖新状态
     */
    private fun refreshLiveStatus() {
        val mid = route.mid
        if (mid <= 0L) return
        val epoch = ++liveStatusEpoch
        liveStatusJob?.cancel()
        liveStatusJob = viewModelScope.launch {
            _uiState.update { current ->
                if (current.live.checking) current
                else current.copy(live = current.live.copy(checking = true))
            }
            try {
                val result = liveUserStatusRepository.fetchStatuses(listOf(mid))
                if (epoch != liveStatusEpoch) return@launch
                if (mid in result.failedUids) {
                    _uiState.update { current ->
                        current.copy(live = current.live.copy(checking = false))
                    }
                    return@launch
                }
                val liveStatus = result.statuses[mid]?.takeIf { it.isLive }
                _uiState.update { current ->
                    current.copy(
                        live = SpaceLiveUiState(
                            status = liveStatus,
                            loaded = true,
                            checking = false
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Logger.w(TAG) { "获取开播状态失败: ${e.message}" }
                if (epoch == liveStatusEpoch) {
                    _uiState.update { current ->
                        current.copy(live = current.live.copy(checking = false))
                    }
                }
            }
        }
    }

    private fun startLivePolling() {
        if (!screenActive) return
        if (livePollingJob?.isActive == true) return
        livePollingJob = viewModelScope.launch {
            while (isActive && screenActive) {
                delay(LIVE_STATUS_POLL_INTERVAL_MS)
                if (screenActive) {
                    refreshLiveStatus()
                }
            }
        }
    }

    private fun stopLivePolling() {
        livePollingJob?.cancel()
        livePollingJob = null
    }

    override fun onCleared() {
        liveStatusEpoch += 1
        liveStatusJob?.cancel()
        liveStatusJob = null
        stopLivePolling()
        super.onCleared()
    }

    fun refresh() {
        if (!isValidRoute) return
        refreshLiveStatus()
        val state = _uiState.value
        if (
            state.archive.isRefreshing ||
            state.archive.isLoadingMore ||
            state.dynamics.isRefreshing ||
            state.dynamics.isLoadingMore
        ) {
            return
        }
        _uiState.update {
            it.copy(
                archive = it.archive.copy(
                    isRefreshing = true,
                    message = null,
                    loadMoreError = null
                ),
                dynamics = it.dynamics.copy(
                    isRefreshing = true,
                    isLoadingMore = false,
                    message = null,
                    loadMoreError = null
                )
            )
        }
        viewModelScope.launch {
            try {
                val home = repo.fetchHome(route)
                val preferredOrder = state.archive.selectedOrder
                    .takeIf { selected -> home.orders.any { it.value == selected } }
                    ?: home.defaultOrder
                val homeOrderState = resolveSpaceOrderState(home.orders, preferredOrder)
                val headerState = SpaceHeaderUiState(
                    profile = home.profile,
                    bannerUrl = home.bannerUrl,
                    isLogin = authStore.mid > 0L,
                    isSelf = authStore.mid > 0L && authStore.mid == home.profile.mid
                )
                val contributeTabs = home.tabs
                    .firstOrNull { it.param == "contribute" }
                    ?.items
                    .orEmpty()
                if (route.mid > 0L && homeOrderState.selectedOrder != home.defaultOrder) {
                    val page = repo.fetchArchive(
                        mid = route.mid,
                        order = homeOrderState.selectedOrder,
                        fromViewAid = route.fromViewAid
                    )
                    val archiveOrderState = resolveSpaceOrderState(
                        nextOrders = page.orders,
                        preferred = homeOrderState.selectedOrder
                    )
                    _uiState.update {
                        it.copy(
                            header = headerState,
                            contributeTabs = contributeTabs,
                            selectedContributeIndex = 0,
                            contributeVideos = emptyList(),
                            contributeLoading = false,
                            contributeMessage = null,
                            archive = it.archive.copy(
                                videos = page.videos,
                                orders = archiveOrderState.orders,
                                selectedOrder = archiveOrderState.selectedOrder,
                                hasMore = page.hasMore,
                                isRefreshing = false,
                                message = null,
                                loadMoreError = null
                            )
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            header = headerState,
                            contributeTabs = contributeTabs,
                            selectedContributeIndex = 0,
                            contributeVideos = emptyList(),
                            contributeLoading = false,
                            contributeMessage = null,
                            archive = it.archive.copy(
                                videos = home.videos,
                                orders = homeOrderState.orders,
                                selectedOrder = homeOrderState.selectedOrder,
                                hasMore = route.mid > 0L && home.hasMore,
                                isRefreshing = false,
                                message = null,
                                loadMoreError = null
                            )
                        )
                    }
                }
                loadDynamics()
            } catch (e: Exception) {
                Logger.e(TAG, e) { "加载个人空间失败" }
                val message = e.message ?: "加载个人空间失败"
                _uiState.update {
                    it.copy(
                        archive = it.archive.copy(
                            isRefreshing = false,
                            message = message
                        ),
                        dynamics = it.dynamics.copy(
                            isRefreshing = false,
                            isLoadingMore = false,
                            message = message
                        )
                    )
                }
            }
        }
    }

    fun selectOrder(order: String) {
        val state = _uiState.value
        if (route.mid <= 0L || order == state.archive.selectedOrder) return
        if (state.archive.isRefreshing || state.archive.isLoadingMore) return
        val prevArchive = state.archive
        _uiState.update {
            it.copy(
                archive = prevArchive.copy(
                    selectedOrder = order,
                    isRefreshing = true,
                    message = null,
                    loadMoreError = null
                ),
                selectedSection = SpaceSection.VIDEO
            )
        }
        viewModelScope.launch {
            try {
                val page = repo.fetchArchive(
                    mid = route.mid,
                    order = order,
                    fromViewAid = route.fromViewAid
                )
                val orderState = resolveSpaceOrderState(page.orders, order)
                _uiState.update {
                    it.copy(
                        archive = it.archive.copy(
                            videos = page.videos,
                            orders = orderState.orders,
                            selectedOrder = orderState.selectedOrder,
                            hasMore = page.hasMore,
                            isRefreshing = false,
                            message = null,
                            loadMoreError = null
                        )
                    )
                }
            } catch (e: Exception) {
                Logger.e(TAG, e) { "切换空间排序失败" }
                _uiState.update {
                    it.copy(
                        archive = prevArchive.copy(
                            isRefreshing = false,
                            message = e.message ?: "切换排序失败"
                        )
                    )
                }
            }
        }
    }

    fun selectSection(section: SpaceSection) {
        _uiState.update { it.copy(selectedSection = section) }
        if (section == SpaceSection.LIVE_RECORD && _uiState.value.liveRecords.items.isEmpty()) {
            loadLiveRecords(refresh = true)
        }
    }

    fun selectContribute(index: Int) {
        val tabs = _uiState.value.contributeTabs
        if (index !in tabs.indices) return
        val item = tabs[index]
        _uiState.update {
            it.copy(
                selectedContributeIndex = index,
                contributeVideos = emptyList(),
                contributeMessage = null
            )
        }
        when (item.param) {
            "live_playback" -> loadLiveRecords(refresh = true)
            "season_video" -> item.seasonId?.let { loadCollectionVideos(item, seasonId = it) }
            "series" -> item.seriesId?.let { loadCollectionVideos(item, seriesId = it) }
            else -> Unit
        }
    }

    private fun loadCollectionVideos(
        item: SpaceTab2Item,
        seasonId: Long? = null,
        seriesId: Long? = null
    ) {
        if (route.mid <= 0L) return
        _uiState.update {
            it.copy(contributeLoading = true, contributeMessage = null, contributeVideos = emptyList())
        }
        viewModelScope.launch {
            try {
                val page = when {
                    seasonId != null -> repo.fetchSeasonVideos(mid = route.mid, seasonId = seasonId)
                    seriesId != null -> repo.fetchSeriesVideos(mid = route.mid, seriesId = seriesId)
                    else -> null
                }
                _uiState.update {
                    it.copy(
                        contributeVideos = page?.videos.orEmpty(),
                        contributeLoading = false,
                        contributeMessage = if (page == null || page.videos.isEmpty()) "暂无内容" else null
                    )
                }
            } catch (e: Exception) {
                Logger.e(TAG, e) { "加载投稿分类失败" }
                _uiState.update {
                    it.copy(
                        contributeLoading = false,
                        contributeVideos = emptyList(),
                        contributeMessage = e.message ?: "加载分类失败"
                    )
                }
            }
        }
    }

    fun loadMore() {
        when (_uiState.value.selectedSection) {
            SpaceSection.VIDEO -> loadMoreVideos()
            SpaceSection.DYNAMIC -> loadMoreDynamics()
            SpaceSection.LIVE_RECORD -> loadMoreLiveRecords()
        }
    }

    fun toggleFollow() {
        val profile = _uiState.value.header?.profile ?: return
        if (profile.mid <= 0L) return
        val isFollow = profile.relation != 1

        viewModelScope.launch {
            try {
                repo.modifyRelation(profile.mid, isFollow)
                updateProfileRelationState(if (isFollow) 1 else -999)
            } catch (e: Exception) {
                Logger.e(TAG, e) { "修改关注状态失败" }
                // TODO: 可以在这里增加发送 Toast 或 Snackbar 的 SideEffect
            }
        }
    }

    fun toggleBlock() {
        val profile = _uiState.value.header?.profile ?: return
        if (profile.mid <= 0L) return
        val isBlack = profile.relation != -1

        viewModelScope.launch {
            try {
                repo.modifyBlacklist(profile.mid, isBlack)
                updateProfileRelationState(if (isBlack) -1 else -999)
            } catch (e: Exception) {
                Logger.e(TAG, e) { "修改拉黑状态失败" }
                // TODO: 可以在这里增加发送 Toast 或 Snackbar 的 SideEffect
            }
        }
    }

    private fun updateProfileRelationState(newRelation: Int) {
        _uiState.update { current ->
            val curProfile = current.header?.profile ?: return@update current
            current.copy(
                header = current.header.copy(
                    profile = curProfile.copy(relation = newRelation)
                )
            )
        }
    }

    private fun loadMoreVideos() {
        val archive = _uiState.value.archive
        if (route.mid <= 0L || !archive.canLoadMore) return
        val cursorAid = archive.videos.lastOrNull()?.aid ?: return
        _uiState.update { it.copy(archive = it.archive.copy(isLoadingMore = true, loadMoreError = null)) }
        viewModelScope.launch {
            try {
                val page = repo.fetchArchive(
                    mid = route.mid,
                    order = archive.selectedOrder,
                    cursorAid = cursorAid,
                    fromViewAid = route.fromViewAid
                )
                val orderState = resolveSpaceOrderState(page.orders, archive.selectedOrder)
                _uiState.update {
                    it.copy(
                        archive = it.archive.copy(
                            videos = mergeVideos(it.archive.videos, page.videos),
                            orders = orderState.orders,
                            selectedOrder = orderState.selectedOrder,
                            hasMore = page.hasMore,
                            isLoadingMore = false,
                            loadMoreError = null
                        )
                    )
                }
            } catch (e: Exception) {
                Logger.e(TAG, e) { "加载空间视频更多失败" }
                _uiState.update {
                    it.copy(
                        archive = it.archive.copy(
                            isLoadingMore = false,
                            loadMoreError = e.message ?: "加载更多失败"
                        )
                    )
                }
            }
        }
    }

    private fun loadMoreDynamics() {
        val dynamics = _uiState.value.dynamics
        if (route.mid <= 0L || !dynamics.canLoadMore) return
        _uiState.update {
            it.copy(
                dynamics = it.dynamics.copy(
                    isLoadingMore = true,
                    loadMoreError = null
                )
            )
        }
        viewModelScope.launch {
            try {
                val page = dynamicRepo.fetchSpace(
                    hostUid = route.mid,
                    page = dynamics.page,
                    historyOffset = dynamics.historyOffset,
                    from = "space"
                )
                _uiState.update {
                    it.copy(
                        dynamics = it.dynamics.copy(
                            items = mergeDynamics(it.dynamics.items, page.items),
                            historyOffset = page.cursor.historyOffset,
                            page = page.cursor.page,
                            hasMore = page.hasMore,
                            isRefreshing = false,
                            isLoadingMore = false,
                            message = null,
                            loadMoreError = null
                        )
                    )
                }
            } catch (e: Exception) {
                Logger.e(TAG, e) { "加载空间动态更多失败" }
                _uiState.update {
                    it.copy(
                        dynamics = it.dynamics.copy(
                            isLoadingMore = false,
                            loadMoreError = e.message ?: "加载更多失败"
                        )
                    )
                }
            }
        }
    }

    private fun loadDynamics() {
        val current = _uiState.value.dynamics
        if (route.mid <= 0L) return
        viewModelScope.launch {
            try {
                val page = dynamicRepo.fetchSpace(
                    hostUid = route.mid,
                    page = 1,
                    historyOffset = "",
                    from = "space"
                )
                _uiState.update {
                    it.copy(
                        dynamics = it.dynamics.copy(
                            items = page.items,
                            historyOffset = page.cursor.historyOffset,
                            page = page.cursor.page,
                            hasMore = page.hasMore,
                            isRefreshing = false,
                            isLoadingMore = false,
                            message = null,
                            loadMoreError = null
                        )
                    )
                }
            } catch (e: Exception) {
                Logger.e(TAG, e) { "加载空间动态失败" }
                _uiState.update {
                    it.copy(
                        dynamics = current.copy(
                            isRefreshing = false,
                            isLoadingMore = false,
                            message = e.message ?: "加载动态失败"
                        )
                    )
                }
            }
        }
    }

    private fun loadMoreLiveRecords() {
        loadLiveRecords(refresh = false)
    }

    private fun loadLiveRecords(refresh: Boolean) {
        val state = _uiState.value.liveRecords
        if (route.mid <= 0L) return
        if (refresh && state.isRefreshing) return
        if (!refresh && (state.isLoadingMore || !state.hasMore)) return
        val nextPage = if (refresh) 1 else state.page + 1
        _uiState.update {
            it.copy(
                liveRecords = it.liveRecords.copy(
                    isRefreshing = refresh,
                    isLoadingMore = !refresh,
                    message = if (refresh) null else it.liveRecords.message,
                    loadMoreError = null
                )
            )
        }
        viewModelScope.launch {
            try {
                var cursorAid = if (refresh) null else state.cursorAid
                var hasMore = true
                var scanned = 0
                val profile = _uiState.value.header?.profile
                val collected = mutableListOf<LiveRecordItem>()
                if (refresh) {
                    collected += _uiState.value.archive.videos
                        .filter { it.isLivePlayback }
                        .map { video ->
                            LiveRecordItem(
                                recordId = video.aid,
                                liveKey = null,
                                roomId = 0L,
                                uid = route.mid,
                                title = video.title,
                                cover = video.cover,
                                startTimeSec = null,
                                endTimeSec = null,
                                durationSec = video.durationSec,
                                online = null,
                                playUrl = null,
                                ownerName = profile?.name?.takeIf(String::isNotBlank) ?: video.author,
                                ownerFace = profile?.face?.takeIf(String::isNotBlank),
                                avid = video.aid,
                                cid = video.cid,
                                viewCount = video.viewText.toLongOrNull(),
                                danmakuCount = video.danmakuText?.toLongOrNull()
                            )
                        }
                }
                while (scanned < LOAD_LIVE_RECORD_SCAN_PAGES && hasMore && collected.size < LOAD_LIVE_RECORD_BATCH) {
                    val pageData = repo.fetchArchive(
                        mid = route.mid,
                        order = SPACE_DEFAULT_ORDER,
                        cursorAid = cursorAid,
                        fromViewAid = route.fromViewAid
                    )
                    collected += pageData.videos
                        .filter { it.isLivePlayback }
                        .map { video ->
                            LiveRecordItem(
                                recordId = video.aid,
                                liveKey = null,
                                roomId = 0L,
                                uid = route.mid,
                                title = video.title,
                                cover = video.cover,
                                startTimeSec = null,
                                endTimeSec = null,
                                durationSec = video.durationSec,
                                online = null,
                                playUrl = null,
                                ownerName = profile?.name?.takeIf(String::isNotBlank) ?: video.author,
                                ownerFace = profile?.face?.takeIf(String::isNotBlank),
                                avid = video.aid,
                                cid = video.cid,
                                viewCount = video.viewText.toLongOrNull(),
                                danmakuCount = video.danmakuText?.toLongOrNull()
                            )
                        }
                    cursorAid = pageData.videos.lastOrNull()?.aid
                    hasMore = pageData.hasMore
                    scanned++
                }
                _uiState.update {
                    it.copy(
                        liveRecords = it.liveRecords.copy(
                            items = if (refresh) {
                                collected
                            } else {
                                mergeLiveRecords(it.liveRecords.items, collected)
                            },
                            page = nextPage,
                            cursorAid = cursorAid,
                            hasMore = hasMore,
                            isRefreshing = false,
                            isLoadingMore = false,
                            message = null,
                            loadMoreError = null
                        )
                    )
                }
            } catch (e: Exception) {
                Logger.e(TAG, e) { "加载直播回放失败" }
                _uiState.update {
                    it.copy(
                        liveRecords = it.liveRecords.copy(
                            isRefreshing = false,
                            isLoadingMore = false,
                            message = if (refresh) e.message ?: "加载直播回放失败" else it.liveRecords.message,
                            loadMoreError = if (refresh) null else e.message ?: "加载更多失败"
                        )
                    )
                }
            }
        }
    }

    private fun mergeLiveRecords(
        current: List<LiveRecordItem>,
        next: List<LiveRecordItem>
    ): List<LiveRecordItem> {
        if (next.isEmpty()) return current
        val merged = current.toMutableList()
        val seen = current.mapTo(HashSet(current.size + next.size)) { it.recordId }
        next.forEach { item ->
            if (seen.add(item.recordId)) {
                merged += item
            }
        }
        return merged
    }

    private fun mergeVideos(
        current: List<com.naaammme.bbspace.core.model.SpaceVideo>,
        next: List<com.naaammme.bbspace.core.model.SpaceVideo>
    ): List<com.naaammme.bbspace.core.model.SpaceVideo> {
        if (next.isEmpty()) return current
        val merged = current.toMutableList()
        val seen = current.asSequence().map { it.aid to it.cid }.toMutableSet()
        next.forEach { video ->
            if (seen.add(video.aid to video.cid)) {
                merged += video
            }
        }
        return merged
    }

    private fun mergeDynamics(
        current: List<com.naaammme.bbspace.core.model.DynamicItem>,
        next: List<com.naaammme.bbspace.core.model.DynamicItem>
    ): List<com.naaammme.bbspace.core.model.DynamicItem> {
        if (next.isEmpty()) return current
        val merged = current.toMutableList()
        val seen = current.mapTo(HashSet(current.size + next.size)) { it.id }
        next.forEach { item ->
            if (seen.add(item.id)) {
                merged += item
            }
        }
        return merged
    }

    private fun SpaceRoute.toInitialHeaderState(): SpaceHeaderUiState? {
        if (mid <= 0L && name.isNullOrBlank()) return null
        return SpaceHeaderUiState(
            profile = SpaceProfile(
                mid = mid,
                name = name?.takeIf(String::isNotBlank) ?: "个人空间",
                face = null,
                sign = "",
                level = 0,
                vipLabel = null,
                fansCount = 0L,
                followingCount = 0L,
                likeCount = 0L,
                videoCount = 0,
                articleCount = 0,
                seasonCount = 0,
                seriesCount = 0,
                tags = emptyList()
            ),
            bannerUrl = null,
            isLogin = authStore.mid > 0L,
            isSelf = authStore.mid > 0L && authStore.mid == mid
        )
    }

    private fun SavedStateHandle.toSpaceRoute(): SpaceRoute {
        return SpaceRoute(
            mid = get<Long>(SPACE_MID_ARG) ?: 0L,
            name = get<String>(SPACE_NAME_ARG)?.takeIf(String::isNotBlank),
            from = get<Int>(SPACE_FROM_ARG) ?: SpaceRouteTool.FROM_DEFAULT,
            fromViewAid = get<Long>(SPACE_FROM_VIEW_AID_ARG)?.takeIf { it > 0L }
        )
    }

    private companion object {
        const val TAG = "SpaceViewModel"
        const val LOAD_LIVE_RECORD_BATCH = 12
        const val LOAD_LIVE_RECORD_SCAN_PAGES = 5
        const val LIVE_STATUS_POLL_INTERVAL_MS = 30_000L
    }
}
