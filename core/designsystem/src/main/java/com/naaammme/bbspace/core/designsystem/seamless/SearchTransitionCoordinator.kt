package com.naaammme.bbspace.core.designsystem.seamless

import androidx.compose.ui.geometry.Rect

/**
 * 记录首页搜索入口在根布局中的位置，
 * 供打开 / 关闭搜索页时执行与视频一致的 ColorOS 无缝过渡动画。
 */
object SearchTransitionCoordinator {
    var searchBarBounds: Rect? = null
}
