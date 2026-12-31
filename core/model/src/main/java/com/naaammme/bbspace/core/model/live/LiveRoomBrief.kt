package com.naaammme.bbspace.core.model

import androidx.compose.runtime.Immutable

/**
 * 直播间基础信息（主播、分区、开播时间等）
 */
@Immutable
data class LiveRoomBrief(
    val roomId: Long = 0L,
    val uid: Long = 0L,
    val title: String? = null,
    val areaName: String? = null,
    val parentAreaName: String? = null,
    val anchorName: String? = null,
    val anchorAvatar: String? = null,
    val liveStatus: LiveStatus = LiveStatus.Offline,
    val liveStartTimeSec: Long = 0L,
    val attention: Long = 0L,
    val online: Long = 0L
)
