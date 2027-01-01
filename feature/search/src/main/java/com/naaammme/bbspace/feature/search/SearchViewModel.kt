package com.naaammme.bbspace.feature.search

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.naaammme.bbspace.core.common.log.Logger
import com.naaammme.bbspace.core.live.LiveUserStatusRepository
import com.naaammme.bbspace.core.live.LiveUserStatusResult
import com.naaammme.bbspace.core.search.SearchRepository
import com.naaammme.bbspace.core.model.LiveStatus
import com.naaammme.bbspace.core.model.LiveUserStatus
import com.naaammme.bbspace.core.model.SearchFilter
import com.naaammme.bbspace.core.model.SearchAuthor
import com.naaammme.bbspace.core.model.SearchHistoryOrder
import com.naaammme.bbspace.core.model.SearchOrder
import com.naaammme.bbspace.core.model.SearchReq
import com.naaammme.bbspace.core.model.SearchSuggestion
import com.naaammme.bbspace.core.model.SearchTime
import com.naaammme.bbspace.core.model.SearchVideo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val repo: SearchRepository,
    private val liveUserStatusRepository: LiveUserStatusRepository
) : ViewModel() {

    var input by mutableStateOf("")
        private set

    var keyword by mutableStateOf("")
        private set

    var order by mutableStateOf(SearchOrder.DEFAULT)
        private set

    var filters by mutableStateOf<List<SearchFilter>>(emptyList())
        private set

    var time by mutableStateOf(SearchTime())
        private set

    var isLoading by mutableStateOf(false)
        private set

    var isLoadingMore by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    /** 输入框当前关键词对应的搜索联想词 */
    var suggestions by mutableStateOf<List<SearchSuggestion>>(emptyList())
        private set

    /** 是否正在拉取搜索联想词 */
    var isLoadingSuggestions by mutableStateOf(false)
        private set

    val canLoadMore: Boolean
        get() = next.isNotBlank()

    private val _authors = MutableStateFlow<List<SearchAuthor>>(emptyList())
    val authors = _authors.asStateFlow()

    private val _videos = MutableStateFlow<List<SearchVideo>>(emptyList())
    val videos = _videos.asStateFlow()

    /** 当前正在直播的 UP 主：mid -> 直播状态（含房间号与标题） */
    private val _liveAuthors = MutableStateFlow<Map<Long, LiveUserStatus>>(emptyMap())
    val liveAuthors = _liveAuthors.asStateFlow()

    private val authorIds = hashSetOf<Long>()
    private val videoIds = hashSetOf<Pair<Long, Long>>()

    private val historyOrder = MutableStateFlow(SearchHistoryOrder.TIME)
    val currentHistoryOrder = historyOrder.asStateFlow()
    val histories = historyOrder
        .flatMapLatest { order ->
            repo.observeHistory(order)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private var next = ""
    private var sel by mutableStateOf<Map<String, Set<String>>>(emptyMap())

    private var liveStatusEpoch = 0L
    private var liveRefreshJob: Job? = null
    private var livePollingJob: Job? = null
    private val liveStatusMutex = Mutex()
    private var screenActive = false

    /** 搜索请求版本号：递增后旧请求的结果会被丢弃，避免覆盖最新输入的结果 */
    private var searchEpoch = 0L
    private var suggestionJob: Job? = null
    private var suggestionEpoch = 0L

    fun selectedOf(key: String): Set<String> {
        return sel[key].orEmpty()
    }

    fun updateInput(value: String) {
        if (value == input) return
        input = value
        val query = value.trim()
        suggestionJob?.cancel()
        suggestionJob = null
        suggestionEpoch += 1
        if (query.isEmpty()) {
            suggestions = emptyList()
            isLoadingSuggestions = false
            return
        }
        scheduleSuggestion(query)
    }

    /**
     * 输入关键词时的联想词请求：防抖后发起，保留上一批建议直到新结果返回，避免列表闪烁
     */
    private fun scheduleSuggestion(query: String) {
        val epoch = ++suggestionEpoch
        suggestionJob = viewModelScope.launch {
            delay(SUGGEST_DEBOUNCE_MS)
            isLoadingSuggestions = true
            try {
                val result = repo.fetchSuggestions(query)
                if (epoch != suggestionEpoch) return@launch
                suggestions = result
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                if (epoch == suggestionEpoch) {
                    Logger.w(TAG) { "获取搜索建议失败: ${e.message}" }
                }
            } finally {
                if (epoch == suggestionEpoch) {
                    isLoadingSuggestions = false
                }
            }
        }
    }

    private fun cancelSuggestions(clear: Boolean = true) {
        suggestionJob?.cancel()
        suggestionJob = null
        suggestionEpoch += 1
        isLoadingSuggestions = false
        if (clear) suggestions = emptyList()
    }

    /**
     * 搜索页前后台状态，仅在前台时轮询直播状态，回到前台立即刷新一次
     */
    fun setSearchScreenActive(active: Boolean) {
        if (screenActive == active) return
        screenActive = active
        if (active) {
            val currentAuthors = _authors.value
            if (currentAuthors.isNotEmpty()) {
                launchLiveStatusRefresh(currentAuthors, liveStatusEpoch)
            }
            startLiveStatusPolling()
        } else {
            liveRefreshJob?.cancel()
            liveRefreshJob = null
            stopLiveStatusPolling()
        }
    }

    /**
     * 提交搜索：点击搜索按钮 / 键盘搜索 / 点击联想词或历史记录时调用，进入视频结果页
     */
    fun submitSearch(
        value: String = input,
        recordHistory: Boolean = true
    ) {
        val query = value.trim()
        if (query.isEmpty()) return
        input = query
        cancelSuggestions()
        val fresh = query != keyword
        if (fresh) {
            order = SearchOrder.DEFAULT
            filters = emptyList()
            time = SearchTime()
            sel = emptyMap()
        }
        keyword = query
        next = ""
        errorMessage = null
        authorIds.clear()
        videoIds.clear()
        resetLiveTracking()
        _authors.value = emptyList()
        _videos.value = emptyList()
        searchEpoch += 1
        isLoading = true
        viewModelScope.launch {
            runSearch(query = query, recordHistory = recordHistory)
        }
    }

    fun toggleHistoryOrder() {
        historyOrder.value = when (historyOrder.value) {
            SearchHistoryOrder.TIME -> SearchHistoryOrder.HOT
            SearchHistoryOrder.HOT -> SearchHistoryOrder.TIME
        }
    }

    fun deleteHistory(keyword: String) {
        viewModelScope.launch {
            repo.deleteHistory(keyword)
        }
    }

    fun applyFilter(key: String, params: Set<String>, nextTime: SearchTime = time) {
        if (filters.none { it.key == key }) return
        val nextSel = sel.toMutableMap().apply {
            if (params.isEmpty()) remove(key) else put(key, params)
        }
        val timeValue = if (key == SINCE_KEY) nextTime else time
        applyFilters(nextSel, timeValue)
    }

    fun applyFilters(nextSel: Map<String, Set<String>>, nextTime: SearchTime = time) {
        val normalizedSel = buildMap {
            filters.forEach { filter ->
                val picked = nextSel[filter.key].orEmpty()
                val valid = filter.ops
                    .asSequence()
                    .filter { !it.isDefault }
                    .map { it.param }
                    .filter { it in picked }
                    .toList()
                if (valid.isEmpty()) return@forEach
                put(filter.key, if (filter.single) setOf(valid.first()) else valid.toSet())
            }
        }
        val timeValue = if (normalizedSel[SINCE_KEY]?.singleOrNull() == CUSTOM_TIME) {
            nextTime
        } else {
            SearchTime()
        }
        val nextOrder = SearchOrder.fromParam(normalizedSel[SORT_KEY]?.firstOrNull())
        if (sel == normalizedSel && time == timeValue && order == nextOrder) return
        sel = normalizedSel
        time = timeValue
        order = nextOrder
        if (keyword.isBlank()) return
        cancelSuggestions(clear = false)
        searchEpoch += 1
        isLoading = true
        viewModelScope.launch {
            runSearch(keyword, recordHistory = false)
        }
    }

    fun consumeBack(): Boolean {
        // 输入框为空时页面展示的是搜索历史，此时返回直接退出搜索页
        val hasState = input.isNotBlank() ||
                suggestions.isNotEmpty() ||
                isLoading ||
                isLoadingSuggestions
        if (!hasState) return false
        clearSearchState()
        return true
    }

    fun loadMore() {
        if (keyword.isBlank() || next.isBlank() || isLoading || isLoadingMore) return
        viewModelScope.launch {
            try {
                isLoadingMore = true
                errorMessage = null
                val page = repo.search(buildReq(keyword, next))
                next = page.next
                val newAuthors = page.authors.filter { authorIds.add(it.mid) }
                val newVideos = page.videos.filter { videoIds.add(it.aid to it.cid) }
                _authors.value += newAuthors
                _videos.value += newVideos
                if (newAuthors.isNotEmpty()) {
                    onLiveAuthorsAdded(newAuthors)
                }
                if (page.filters.isNotEmpty()) {
                    syncFilters(page.filters)
                }
            } catch (e: Exception) {
                Logger.e(TAG, e) { "搜索翻页失败" }
                errorMessage = e.message
            } finally {
                isLoadingMore = false
            }
        }
    }

    private suspend fun runSearch(
        query: String,
        recordHistory: Boolean
    ) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        val epoch = ++searchEpoch
        if (recordHistory) {
            viewModelScope.launch {
                runCatching { repo.recordHistory(trimmed) }
            }
        }
        isLoading = true
        errorMessage = null
        try {
            val page = repo.search(buildReq(trimmed, ""))
            if (epoch != searchEpoch) return
            keyword = trimmed
            next = page.next
            syncFilters(page.filters)
            val authors = page.authors.distinctBy { it.mid }
            val videos = page.videos.distinctBy { it.aid to it.cid }
            authorIds.clear()
            authorIds += authors.map { it.mid }
            videoIds.clear()
            videoIds += videos.map { it.aid to it.cid }
            resetLiveTracking()
            _authors.value = authors
            _videos.value = videos
            onLiveAuthorsReplaced(authors)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (epoch != searchEpoch) return
            Logger.e(TAG, e) { "搜索失败" }
            errorMessage = e.message
        } finally {
            if (epoch == searchEpoch) {
                isLoading = false
            }
        }
    }

    private fun resetLiveTracking() {
        liveStatusEpoch += 1
        liveRefreshJob?.cancel()
        liveRefreshJob = null
        stopLiveStatusPolling()
        _liveAuthors.value = emptyMap()
    }

    private fun onLiveAuthorsReplaced(authors: List<SearchAuthor>) {
        val epoch = liveStatusEpoch
        _liveAuthors.value = authors
            .mapNotNull { author -> author.liveHintState()?.let { author.mid to it } }
            .toMap()
        if (authors.isNotEmpty()) {
            launchLiveStatusRefresh(authors, epoch)
        }
        startLiveStatusPolling()
    }

    private fun onLiveAuthorsAdded(newAuthors: List<SearchAuthor>) {
        val epoch = liveStatusEpoch
        val hints = newAuthors
            .mapNotNull { author -> author.liveHintState()?.let { author.mid to it } }
            .toMap()
        if (hints.isNotEmpty()) {
            _liveAuthors.update { it + hints }
        }
        launchLiveStatusRefresh(newAuthors, epoch)
    }

    private fun SearchAuthor.liveHintState(): LiveUserStatus? {
        if (liveStatus != LiveStatus.Living) return null
        return LiveUserStatus(
            uid = mid,
            roomId = roomId,
            status = LiveStatus.Living
        )
    }

    private fun launchLiveStatusRefresh(targets: List<SearchAuthor>, epoch: Long) {
        if (targets.isEmpty()) return
        liveRefreshJob?.cancel()
        liveRefreshJob = viewModelScope.launch {
            refreshLiveStatuses(targets, epoch)
        }
        startLiveStatusPolling()
    }

    /**
     * 批量刷新给定 UP 主的直播状态
     *
     * - 请求失败的批次保留上一次已知状态，避免网络抖动导致直播标识闪烁或误清除
     * - 接口成功但未返回的 uid 视为没有直播间（未开播）
     * - 每次搜索/清空都会递增 epoch，旧的请求结果不会写回新搜索结果
     */
    private suspend fun refreshLiveStatuses(targets: List<SearchAuthor>, epoch: Long) {
        val requested = targets.filter { it.mid > 0L }
        if (requested.isEmpty()) return
        val mids = requested.map { it.mid }.distinct()
        val result: LiveUserStatusResult? = liveStatusMutex.withLock {
            if (epoch != liveStatusEpoch) return@withLock null
            try {
                liveUserStatusRepository.fetchStatuses(mids)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Logger.w(TAG) { "获取 UP 主直播状态失败: ${e.message}" }
                null
            }
        }
        if (result == null || epoch != liveStatusEpoch) return
        val authorByMid = requested.associateBy { it.mid }
        _liveAuthors.update { current ->
            val next = current.toMutableMap()
            mids.forEach { mid ->
                if (mid in result.failedUids) return@forEach
                val status = result.statuses[mid]
                val author = authorByMid[mid]
                if (status != null && status.isLive) {
                    val resolvedRoomId = status.roomId.takeIf { it > 0L }
                        ?: author?.roomId?.takeIf { it > 0L }
                        ?: 0L
                    next[mid] = LiveUserStatus(
                        uid = mid,
                        roomId = resolvedRoomId,
                        status = LiveStatus.Living,
                        title = status.title,
                        online = status.online
                    )
                } else {
                    next.remove(mid)
                }
            }
            next
        }
    }

    private fun startLiveStatusPolling() {
        if (!screenActive) return
        if (livePollingJob?.isActive == true) return
        livePollingJob = viewModelScope.launch {
            while (isActive && screenActive) {
                delay(LIVE_STATUS_POLL_INTERVAL_MS)
                if (isLoading || isLoadingMore) continue
                val currentAuthors = _authors.value
                if (currentAuthors.isEmpty()) continue
                refreshLiveStatuses(currentAuthors, liveStatusEpoch)
            }
        }
    }

    private fun stopLiveStatusPolling() {
        livePollingJob?.cancel()
        livePollingJob = null
    }

    private fun buildReq(query: String, next: String): SearchReq {
        val filterMap = buildMap {
            filters.forEach { filter ->
                val picked = sel[filter.key].orEmpty()
                if (picked.isEmpty()) return@forEach
                val value = filter.ops
                    .asSequence()
                    .map { it.param }
                    .filter { it in picked }
                    .joinToString(",")
                if (value.isNotBlank()) {
                    put(filter.key, value)
                }
            }
        }
        val timeValue = if (sel[SINCE_KEY]?.singleOrNull() == CUSTOM_TIME && time.isActive) {
            time
        } else {
            SearchTime()
        }
        return SearchReq(
            keyword = query,
            next = next,
            order = order,
            filterMap = filterMap,
            time = timeValue
        )
    }

    private fun syncFilters(nextFilters: List<SearchFilter>) {
        filters = nextFilters
        val nextSel = buildMap {
            nextFilters.forEach { filter ->
                val picked = sel[filter.key].orEmpty()
                val valid = filter.ops
                    .asSequence()
                    .map { it.param }
                    .filter { it in picked }
                    .toCollection(linkedSetOf())
                if (valid.isEmpty()) return@forEach
                if (filter.single) {
                    put(filter.key, setOf(valid.first()))
                } else {
                    put(filter.key, valid)
                }
            }
        }
        sel = nextSel
        if (sel[SINCE_KEY]?.singleOrNull() != CUSTOM_TIME) {
            time = SearchTime()
        }
        order = SearchOrder.fromParam(sel[SORT_KEY]?.firstOrNull())
    }

    private fun clearSearchState() {
        searchEpoch += 1
        cancelSuggestions()
        isLoading = false
        isLoadingMore = false
        resetLiveTracking()
        input = ""
        keyword = ""
        next = ""
        order = SearchOrder.DEFAULT
        filters = emptyList()
        time = SearchTime()
        sel = emptyMap()
        errorMessage = null
        authorIds.clear()
        videoIds.clear()
        _authors.value = emptyList()
        _videos.value = emptyList()
    }

    private companion object {
        const val TAG = "SearchViewModel"
        const val SORT_KEY = "sort"
        const val SINCE_KEY = "since"
        const val CUSTOM_TIME = "custom"
        const val LIVE_STATUS_POLL_INTERVAL_MS = 30_000L
        const val SUGGEST_DEBOUNCE_MS = 180L
    }
}
