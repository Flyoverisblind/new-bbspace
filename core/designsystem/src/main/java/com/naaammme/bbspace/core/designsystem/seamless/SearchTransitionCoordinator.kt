package com.naaammme.bbspace.core.designsystem.seamless

import androidx.compose.ui.geometry.Rect

/** 搜索入口来源，用于匹配展开动画的起始形状与预览内容 */
enum class SearchTransitionOrigin {
    SEARCH_BAR,
    SEARCH_FAB
}

/**
 * 记录最近一次点击的搜索入口在根布局中的位置与来源，
 * 供打开 / 关闭搜索页时执行与视频一致的 ColorOS 无缝过渡动画。
 */
object SearchTransitionCoordinator {
    var bounds: Rect? = null
    var origin: SearchTransitionOrigin = SearchTransitionOrigin.SEARCH_BAR

    fun record(bounds: Rect?, origin: SearchTransitionOrigin) {
        this.bounds = bounds
        this.origin = origin
    }
}
