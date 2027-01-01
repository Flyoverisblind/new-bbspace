package com.naaammme.bbspace.core.model

import androidx.compose.runtime.Immutable

const val VOD_DANMAKU_SEGMENT_DURATION_MS = 360_000L

fun Long.toDanmakuWindowId(): Long {
    return (coerceAtLeast(0L) / VOD_DANMAKU_SEGMENT_DURATION_MS) + 1L
}

fun danmakuWindowStartMs(windowId: Long): Long {
    return (windowId.coerceAtLeast(1L) - 1L) * VOD_DANMAKU_SEGMENT_DURATION_MS
}

@Immutable
data class DanmakuItem(
    val id: Long,
    val idStr: String,
    val progressMs: Int,
    val mode: Int,
    val fontSize: Int,
    val color: Int,
    val midHash: String,
    val content: String,
    val createdAtEpochSecond: Long,
    val weight: Int,
    val action: String,
    val pool: Int,
    val attr: Int,
    val likeCount: Long,
    val animation: String,
    val extra: String,
    val colorfulType: Int,
    val type: Int,
    val oid: Long,
    val dmFromType: Int,
    /** 弹幕中的表情（触发词 -> 图片），渲染时替换为表情图片 */
    val emojis: List<DanmakuEmote> = emptyList()
)

/**
 * 弹幕内的表情定义
 *
 * @param token 文案中的触发词，如 "[滑稽]"
 * @param url 表情图片地址
 * @param width 表情原始宽度，0 表示未知
 * @param height 表情原始高度，0 表示未知
 * @param wholeMessage true 表示整条弹幕就是这张表情图片
 */
@Immutable
data class DanmakuEmote(
    val token: String,
    val url: String,
    val width: Int = 0,
    val height: Int = 0,
    val wholeMessage: Boolean = false
)

@Immutable
data class VodDanmakuRequest(
    val ids: ResolvedVideoIds,
    val positionMs: Long,
    val durationMs: Long
) {
    val segmentIndex: Long
        get() = positionMs.toDanmakuWindowId()

    @Suppress("unused")
    val segmentStartMs: Long
        get() = danmakuWindowStartMs(segmentIndex)
}

@Immutable
data class VodDanmakuSegment(
    val request: VodDanmakuRequest,
    val items: List<DanmakuItem>,
    val state: Int,
    val segmentRules: List<Long>,
    val colorfulSources: Map<Int, String>,
    val contextSrc: String
)
