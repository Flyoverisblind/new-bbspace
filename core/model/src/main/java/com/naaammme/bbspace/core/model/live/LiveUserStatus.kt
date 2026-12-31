package com.naaammme.bbspace.core.model

import androidx.compose.runtime.Immutable

/**
 * UP 主当前的直播状态（来自直播状态批量接口）
 */
@Immutable
data class LiveUserStatus(
    val uid: Long = 0L,
    val roomId: Long = 0L,
    val status: LiveStatus = LiveStatus.Offline,
    val title: String? = null,
    val online: Long = 0L
) {
    val isLive: Boolean
        get() = status == LiveStatus.Living
}
