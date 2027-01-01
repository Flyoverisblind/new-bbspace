package com.naaammme.bbspace.feature.settings

import com.naaammme.bbspace.feature.settings.navigation.ABOUT_ROUTE
import com.naaammme.bbspace.feature.settings.navigation.APPEARANCE_ROUTE
import com.naaammme.bbspace.feature.settings.navigation.ERROR_LOG_ROUTE
import com.naaammme.bbspace.feature.settings.navigation.FEED_SETTINGS_ROUTE
import com.naaammme.bbspace.feature.settings.navigation.PERFORMANCE_ROUTE
import com.naaammme.bbspace.feature.settings.navigation.AUDIO_VIDEO_ROUTE
import com.naaammme.bbspace.feature.settings.navigation.PRIVACY_ROUTE

data class SettingEntry(val title: String, val subtitle: String, val route: String)

val appearanceEntries = listOf(
    SettingEntry("主题模式", "浅色 深色 或跟随系统", APPEARANCE_ROUTE),
    SettingEntry("动态取色", "Android 12 以上从壁纸提取颜色", APPEARANCE_ROUTE),
    SettingEntry("反转颜色", "交换页面背景和低饱和容器色", APPEARANCE_ROUTE),
    SettingEntry("主题色", "选择应用主题颜色", APPEARANCE_ROUTE),
    SettingEntry("纯色背景", "深色纯黑 浅色纯白", APPEARANCE_ROUTE),
    SettingEntry("字体大小", "调整应用字体大小", APPEARANCE_ROUTE),
    SettingEntry("动画速度", "调整界面动画速度", APPEARANCE_ROUTE),
    SettingEntry("过渡动画", "调整页面切换动画样式", APPEARANCE_ROUTE),
    SettingEntry("圆角风格", "调整界面圆角风格", APPEARANCE_ROUTE),
    SettingEntry("界面缩放", "调整应用整体界面缩放比例", APPEARANCE_ROUTE),
    SettingEntry("圆屏安全边距", "调整圆角屏幕的安全边距比例", APPEARANCE_ROUTE),
    SettingEntry("下拉刷新距离", "调整下拉刷新触发距离", APPEARANCE_ROUTE),
    SettingEntry("固定底栏", "主页底栏不再随滚动自动收起", APPEARANCE_ROUTE),
    SettingEntry("ColorOS 风格无缝动画", "封面从卡片无缝展开到播放器，返回时平滑缩回", APPEARANCE_ROUTE),
    SettingEntry("过渡圆角", "调整无缝过渡动画的圆角大小", APPEARANCE_ROUTE),
    SettingEntry("液态玻璃", "调整底栏模糊半径、透明度、描边与噪点", APPEARANCE_ROUTE),
)

val performanceEntries = listOf(
    SettingEntry("使用系统 DNS", "重启后生效 关闭后使用 HTTPDNS", PERFORMANCE_ROUTE),
    SettingEntry("屏幕刷新率", "设置应用渲染帧率上限", PERFORMANCE_ROUTE),
)

val audioVideoEntries = listOf(
    SettingEntry("HDR 和 8K", "允许请求 HDR 和 8K 视频流", AUDIO_VIDEO_ROUTE),
    SettingEntry("默认画质", "设置默认视频和音频质量", AUDIO_VIDEO_ROUTE),
    SettingEntry("默认视频画质", "设置默认视频清晰度", AUDIO_VIDEO_ROUTE),
    SettingEntry("默认音频质量", "设置默认音频码率与音质", AUDIO_VIDEO_ROUTE),
    SettingEntry("编码格式", "选择优先的编码格式（H.264 / H.265 / AV1）", AUDIO_VIDEO_ROUTE),
    SettingEntry("强制 HTTPS", "使用 HTTPS 播放地址", AUDIO_VIDEO_ROUTE),
    SettingEntry("需要 4K", "请求需要试用的 4K 清晰度", AUDIO_VIDEO_ROUTE),
    SettingEntry("免登录看 1080P", "未登录时尝试使用网页播放获取 1080P", AUDIO_VIDEO_ROUTE),
)

val feedEntries = listOf(
    SettingEntry("HD 推荐模式", "切换 HD 推荐接口", FEED_SETTINGS_ROUTE),
    SettingEntry("个性化推荐", "基于历史记录推荐内容", FEED_SETTINGS_ROUTE),
    SettingEntry("课堂推荐模式", "只推荐学习相关视频", FEED_SETTINGS_ROUTE),
    SettingEntry("未成年推荐", "按指定年龄请求未成年推荐内容", FEED_SETTINGS_ROUTE),
    SettingEntry("内容偏好调节", "查看和调整你的内容兴趣标签", FEED_SETTINGS_ROUTE),
)

val privacyEntries = listOf(
    SettingEntry("禁止 Gaia 上报", "阻止应用列表风控数据上报", PRIVACY_ROUTE),
    SettingEntry("缓存管理", "清除图片缓存或全部缓存", PRIVACY_ROUTE),
    SettingEntry("导出导入账号", "在剪切板中导出或导入已保存账号", PRIVACY_ROUTE),
)

val otherEntries = listOf(
    SettingEntry("关于", "版本信息、检查更新与开源许可", ABOUT_ROUTE),
    SettingEntry("错误日志", "查看和导出应用错误记录", ERROR_LOG_ROUTE),
)

val allSettingEntries =
    appearanceEntries + performanceEntries + audioVideoEntries + feedEntries + privacyEntries + otherEntries
