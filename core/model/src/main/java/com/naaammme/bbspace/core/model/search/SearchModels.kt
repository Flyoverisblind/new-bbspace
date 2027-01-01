package com.naaammme.bbspace.core.model

import androidx.compose.runtime.Immutable

enum class SearchOrder {
    DEFAULT,
    VIEW,
    PUBDATE,
    DANMAKU;

    companion object {
        fun fromParam(param: String?): SearchOrder {
            return when (param) {
                "click" -> VIEW
                "pubdate" -> PUBDATE
                "dm" -> DANMAKU
                else -> DEFAULT
            }
        }
    }
}

enum class SearchHistoryOrder {
    TIME,
    HOT
}

@Immutable
data class SearchVideo(
    val aid: Long,
    val cid: Long,
    val target: VideoTarget.Ugc,
    val title: String,
    val cover: String,
    val author: String,
    val duration: String,
    val viewText: String,
    val danmakuText: String,
    val publishTimeText: String?,
    val reason: String?,
    val feedbacks: List<SearchFeedbackSec>
) 

@Immutable
data class SearchAuthor(
    val mid: Long,
    val name: String,
    val avatar: String?,
    val sign: String?,
    val fansText: String,
    val archivesText: String,
    val level: Int,
    /** 搜索接口返回的直播状态，仅作为首屏快速展示的提示，后续以直播状态接口结果为准 */
    val liveStatus: LiveStatus = LiveStatus.Offline,
    /** UP 主直播间房间号，0 表示未知 */
    val roomId: Long = 0L
) {
    val isLive: Boolean
        get() = liveStatus == LiveStatus.Living
}

@Immutable
data class SearchFeedbackSec(
    val title: String,
    val type: String,
    val items: List<SearchFeedbackItem>
)

@Immutable
data class SearchFeedbackItem(
    val id: Int,
    val text: String
)

@Immutable
data class SearchOp(
    val label: String,
    val param: String,
    val isDefault: Boolean
)

@Immutable
data class SearchFilter(
    val key: String,
    val title: String,
    val ops: List<SearchOp>,
    val single: Boolean
)

@Immutable
data class SearchTime(
    val beginS: Long = 0L,
    val endS: Long = 0L
) {
    val isActive: Boolean
        get() = beginS > 0L && endS >= beginS
}

data class SearchReq(
    val keyword: String,
    val next: String = "",
    val order: SearchOrder = SearchOrder.DEFAULT,
    val filterMap: Map<String, String> = emptyMap(),
    val time: SearchTime = SearchTime()
)

@Immutable
data class SearchPage(
    val keyword: String,
    val authors: List<SearchAuthor>,
    val videos: List<SearchVideo>,
    val next: String,
    val filters: List<SearchFilter>
)

/**
 * 搜索建议（输入关键词时展示的联想词）
 *
 * @param value 点击后用于搜索的关键词
 * @param display 展示文案（已去除高亮标签）
 * @param highlights 需要高亮显示的字符区间（对应 [display] 的下标）
 */
@Immutable
data class SearchSuggestion(
    val value: String,
    val display: String = value,
    val highlights: List<IntRange> = emptyList()
)
