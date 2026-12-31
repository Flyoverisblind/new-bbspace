package com.naaammme.bbspace.core.model

import androidx.compose.runtime.Immutable

@Immutable
data class LiveRoomUser(
    val uid: Long,
    val name: String,
    val avatar: String? = null,
    val nameColor: String? = null
)

@Immutable
data class LiveRoomMedal(
    val name: String,
    val level: Int,
    val colorStart: String? = null,
    val colorEnd: String? = null,
    val colorBorder: String? = null
)

@Immutable
data class LiveRoomEmote(
    val url: String,
    /** 行内表情的触发词，如 "[吃瓜]"；整条表情弹幕为空 */
    val token: String = "",
    /** 表情唯一标识，如 room_xxx / official_xxx / upower_[xxx] */
    val unique: String = "",
    /** 接口下发的原始宽度，不同前缀语义不同，渲染时需要分类处理 */
    val width: Int = 0,
    val height: Int = 0,
    val isDynamic: Boolean = false
) {
    val isOfficial: Boolean
        get() = unique.startsWith("official_")

    val isUpower: Boolean
        get() = unique.startsWith("upower_")

    val isRoom: Boolean
        get() = unique.startsWith("room_")
}

@Immutable
data class LiveRoomGift(
    val giftName: String,
    val num: Int = 1,
    val price: Int = 0,
    val coinType: String? = null,
    val iconUrl: String? = null,
    val isGuard: Boolean = false
)

@Immutable
data class LiveRoomSuperChat(
    val id: Long,
    val price: Int,
    val message: String,
    val user: LiveRoomUser? = null,
    val medal: LiveRoomMedal? = null,
    val backgroundColor: Int? = null,
    val backgroundBottomColor: Int? = null,
    val expireAtMs: Long = 0L
)

@Immutable
data class LiveRoomMessage(
    val localId: Long,
    val msgId: String? = null,
    val cmd: String,
    val title: String? = null,
    val content: String,
    val user: LiveRoomUser? = null,
    val medal: LiveRoomMedal? = null,
    val mode: Int = 1,
    val fontSize: Int = 25,
    val color: Int = 0xFFFFFF,
    val sendTimeMs: Long = 0L,
    val isMirror: Boolean = false,
    val isAck: Boolean = false,
    val msgType: Int? = null,
    val extra: String? = null,
    /** 整条弹幕就是一张表情图片（DANMU_MSG info[0][12/13]） */
    val emote: LiveRoomEmote? = null,
    /** 文案中可替换为图片的行内表情（extra.emots） */
    val emotes: List<LiveRoomEmote> = emptyList(),
    /** 礼物 / 上舰消息附带的信息，普通弹幕为空 */
    val gift: LiveRoomGift? = null
)

@Immutable
data class LiveRoomPanelState(
    val watchedText: String? = null,
    val onlineRankText: String? = null,
    val rankChangedText: String? = null
)

fun LiveRoomPanelState.merge(
    next: LiveRoomPanelState
): LiveRoomPanelState {
    return copy(
        watchedText = next.watchedText ?: watchedText,
        onlineRankText = next.onlineRankText ?: onlineRankText,
        rankChangedText = next.rankChangedText ?: rankChangedText
    )
}

@Immutable
data class LiveRoomSessionState(
    val roomId: Long = 0L,
    val popularCount: Long = 0L,
    val panel: LiveRoomPanelState = LiveRoomPanelState(),
    val messages: List<LiveRoomMessage> = emptyList(),
    val superChats: List<LiveRoomSuperChat> = emptyList(),
    val lastError: String? = null
)
