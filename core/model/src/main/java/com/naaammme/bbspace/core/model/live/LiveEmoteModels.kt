package com.naaammme.bbspace.core.model

import androidx.compose.runtime.Immutable

/**
 * 直播间表情包中的单个表情（来自直播间表情面板接口）
 */
@Immutable
data class LiveEmoteItem(
    /** 表情名称或输入框插入文本，如“懂”“[打call]” */
    val emoji: String = "",
    /** 表情图片地址，已统一为 HTTPS */
    val url: String = "",
    val width: Int = 0,
    val height: Int = 0,
    /** 发送表情弹幕时使用的唯一标识 */
    val unique: String = "",
    /** 是否已解锁（有权限发送） */
    val unlocked: Boolean = true,
    /** 未解锁时展示的角标文案，如“粉丝团”“舰长” */
    val unlockText: String? = null,
    /** 角标底色（ARGB），为空时使用主题色 */
    val unlockColor: Int? = null
)

/**
 * 直播间表情包（一组表情）
 */
@Immutable
data class LiveEmotePackage(
    val pkgType: Int = 0,
    val coverUrl: String? = null,
    val emotes: List<LiveEmoteItem> = emptyList()
)
