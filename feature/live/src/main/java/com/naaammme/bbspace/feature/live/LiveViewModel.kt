package com.naaammme.bbspace.feature.live

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.naaammme.bbspace.core.common.log.Logger
import com.naaammme.bbspace.core.live.LiveRecommendRepository
import com.naaammme.bbspace.core.live.LiveRepository
import com.naaammme.bbspace.core.live.LiveRoomMessageRepository
import com.naaammme.bbspace.core.model.LivePlaybackError
import com.naaammme.bbspace.core.model.LivePlaybackViewState
import com.naaammme.bbspace.core.model.LiveRoomBrief
import com.naaammme.bbspace.core.model.LiveRoomPanelState
import com.naaammme.bbspace.core.model.LiveRoomSessionState
import com.naaammme.bbspace.core.model.LiveRoute
import com.naaammme.bbspace.core.model.LiveRouteTool
import com.naaammme.bbspace.core.playback.LivePlaybackController
import com.naaammme.bbspace.core.settings.AppSettings
import com.naaammme.bbspace.core.space.SpaceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class LiveViewModel @Inject constructor(
    private val playbackController: LivePlaybackController,
    private val liveRoomMessageRepository: LiveRoomMessageRepository,
    private val playerSettings: AppSettings,
    private val liveRepository: LiveRepository,
    private val spaceRepository: SpaceRepository,
    private val liveRecommendRepository: LiveRecommendRepository
) : ViewModel() {
    val player = playbackController.player
    private val _route = MutableStateFlow<LiveRoute?>(null)
    val route: StateFlow<LiveRoute?> = _route
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = null
        )
    val playbackState: StateFlow<LivePlaybackViewState> = playbackController.liveState
    val settingsState = playerSettings.state
    private val emptyRoomSession = MutableStateFlow(LiveRoomSessionState())
    val roomSession: StateFlow<LiveRoomSessionState> = route
        .flatMapLatest { curRoute ->
            val roomId = curRoute?.roomId ?: 0L
            if (roomId > 0L) {
                liveRoomMessageRepository.observeRoomSession(roomId)
            } else {
                emptyRoomSession
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(
                stopTimeoutMillis = 5_000,
                replayExpirationMillis = 0
            ),
            initialValue = LiveRoomSessionState()
        )
    val popularCount: StateFlow<Long> = roomSession
        .map { it.popularCount }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(
                stopTimeoutMillis = 5_000,
                replayExpirationMillis = 0
            ),
            initialValue = 0L
        )
    val roomPanel: StateFlow<LiveRoomPanelState> = roomSession
        .map { it.panel }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(
                stopTimeoutMillis = 5_000,
                replayExpirationMillis = 0
            ),
            initialValue = LiveRoomPanelState()
        )

    private val _roomBrief = MutableStateFlow<LiveRoomBrief?>(null)
    val roomBrief: StateFlow<LiveRoomBrief?> = _roomBrief.asStateFlow()

    private val _isFollowing = MutableStateFlow(false)
    val isFollowing: StateFlow<Boolean> = _isFollowing.asStateFlow()

    private val _followBusy = MutableStateFlow(false)
    val followBusy: StateFlow<Boolean> = _followBusy.asStateFlow()

    private val _notice = MutableStateFlow<String?>(null)
    val notice: StateFlow<String?> = _notice.asStateFlow()

    private var startJob: Job? = null
    private var briefJob: Job? = null
    private var lastLikeAtMs = 0L

    private var candidateRooms: List<LiveRoute> = emptyList()
    private var candidateRoomKey: Long = 0L
    private var candidateIndex: Int = -1

    fun openRoute(route: LiveRoute) {
        val changed = _route.value?.roomId != route.roomId
        _route.value = route
        if (changed || _roomBrief.value?.roomId != route.roomId) {
            refreshRoomBrief(route)
        }
    }

    fun ensureStarted() {
        val target = route.value ?: return
        if (_roomBrief.value?.roomId != target.roomId && briefJob?.isActive != true) {
            refreshRoomBrief(target)
        }
        val state = playbackState.value
        if (
            state.playbackSource?.roomId == target.roomId ||
            (state.isPreparing && route.value?.roomId == target.roomId)
        ) {
            return
        }
        if (startJob?.isActive == true) return
        startJob = viewModelScope.launch {
            playbackController.openLive(
                route = target,
                preferredQuality = state.playbackSource?.currentQn ?: 0
            )
        }
    }

    fun togglePlayPause() {
        if (playbackState.value.isPlaying) {
            playbackController.pause()
        } else {
            playbackController.play()
        }
    }

    fun switchQuality(qn: Int) {
        playbackController.switchLiveQuality(qn)
    }

    private var danmakuUpdateJob: Job? = null

    fun setDanmakuEnabled(enabled: Boolean) {
        danmakuUpdateJob?.cancel()
        danmakuUpdateJob = viewModelScope.launch {
            val cur = playerSettings.state.first().danmaku
            if (cur.enabled == enabled) return@launch
            playerSettings.setDanmaku(cur.copy(enabled = enabled))
        }
    }

    fun retry() {
        val target = route.value ?: return
        startJob?.cancel()
        startJob = viewModelScope.launch {
            playbackController.openLive(
                route = target,
                preferredQuality = playbackState.value.playbackSource?.currentQn ?: 0,
                reportEntry = false
            )
        }
    }

    suspend fun sendDanmaku(content: String) {
        val curRoute = route.value
        val roomId = curRoute?.roomId ?: 0L
        val jumpFrom = curRoute?.jumpFrom ?: LiveRouteTool.JUMP_FROM_UNKNOWN
        liveRoomMessageRepository.sendDanmaku(
            roomId = roomId,
            content = content,
            jumpFrom = jumpFrom
        )
    }

    fun toggleFollow() {
        val uid = _roomBrief.value?.uid?.takeIf { it > 0L } ?: return
        if (_followBusy.value) return
        val target = !_isFollowing.value
        _followBusy.value = true
        viewModelScope.launch {
            try {
                spaceRepository.modifyRelation(uid, target)
                if (_roomBrief.value?.uid == uid) {
                    _isFollowing.value = target
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Logger.w(TAG) { "关注操作失败: ${e.message}" }
                val action = if (target) "关注" else "取消关注"
                _notice.value = "$action 失败：${e.message?.takeIf(String::isNotBlank) ?: "请稍后重试"}"
            } finally {
                _followBusy.value = false
            }
        }
    }

    fun sendLike() {
        val roomId = route.value?.roomId ?: return
        if (roomId <= 0L) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastLikeAtMs < LIKE_THROTTLE_MS) return
        lastLikeAtMs = now
        val anchorUid = _roomBrief.value?.uid ?: 0L
        viewModelScope.launch {
            try {
                liveRepository.sendLike(roomId, anchorUid)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Logger.w(TAG) { "点赞失败: ${e.message}" }
                _notice.value = "点赞失败：${e.message?.takeIf(String::isNotBlank) ?: "请稍后重试"}"
            }
        }
    }

    /**
     * 获取相邻的推荐直播间，用于上下滑动 / 换一间
     *
     * @param forward true 为下一个直播间，false 为上一个直播间
     */
    suspend fun pickAdjacentRoom(forward: Boolean): LiveRoute? {
        val current = _route.value ?: return null
        if (candidateRooms.isEmpty() || candidateRoomKey != current.roomId) {
            val loaded = loadCandidateRooms(current.roomId)
            if (loaded.isEmpty()) return null
            candidateRooms = loaded
            candidateRoomKey = current.roomId
            candidateIndex = -1
        }
        val size = candidateRooms.size
        if (size == 0) return null
        candidateIndex = if (candidateIndex < 0) {
            if (forward) 0 else size - 1
        } else {
            if (forward) (candidateIndex + 1) % size else (candidateIndex - 1 + size) % size
        }
        val picked = candidateRooms[candidateIndex]
        if (picked.roomId != current.roomId) {
            candidateRoomKey = picked.roomId
        }
        return picked.takeIf { it.roomId != current.roomId }
    }

    fun consumeNotice() {
        _notice.value = null
    }

    private suspend fun loadCandidateRooms(excludeRoomId: Long): List<LiveRoute> {
        return try {
            val page = liveRecommendRepository.fetchRecommendPage(
                page = 1,
                relationPage = 1,
                isRefresh = false,
                loginEvent = 0
            )
            page.items
                .map { it.route }
                .filter { it.roomId > 0L && it.roomId != excludeRoomId }
                .distinctBy { it.roomId }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Logger.w(TAG) { "获取直播推荐列表失败: ${e.message}" }
            emptyList()
        }
    }

    private fun refreshRoomBrief(route: LiveRoute) {
        briefJob?.cancel()
        _roomBrief.value = null
        _isFollowing.value = false
        _followBusy.value = false
        if (route.roomId <= 0L) return
        briefJob = viewModelScope.launch {
            val brief = try {
                liveRepository.fetchRoomBrief(route.roomId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Logger.w(TAG) { "获取直播间信息失败: ${e.message}" }
                null
            }
            if (brief == null || _route.value?.roomId != route.roomId) return@launch
            _roomBrief.value = brief
            if (brief.uid > 0L) {
                val followed = try {
                    liveRepository.fetchRelationFollowed(brief.uid)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    null
                }
                if (followed != null && _roomBrief.value?.uid == brief.uid) {
                    _isFollowing.value = followed
                }
            }
        }
    }

    override fun onCleared() {
        startJob?.cancel()
        startJob = null
        briefJob?.cancel()
        briefJob = null
        super.onCleared()
    }

    private companion object {
        const val TAG = "LiveViewModel"
        const val LIKE_THROTTLE_MS = 350L
    }
}

internal fun LivePlaybackError.toUiMessage(): String {
    return when (this) {
        is LivePlaybackError.NoPlayableStream -> message
        is LivePlaybackError.RequestFailed -> message
    }
}
