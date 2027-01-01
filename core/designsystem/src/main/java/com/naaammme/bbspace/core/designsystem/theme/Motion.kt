package com.naaammme.bbspace.core.designsystem.theme

import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween

/**
 * 全局动效节奏辅助：
 * 所有自定义 AnimatedVisibility / AnimatedContent / 数值动画都通过 [LocalAnimations] 取时长与缓动，
 * 与页面转场 [NavTransitions] 共用同一组速度倍率（标准 / 快速 / 慢速 / 关闭）和 Emphasized / Standard 曲线，
 * 保证页面切换、状态变化、弹层与列表更新的节奏一致。
 */
fun <T> BiliAnimations.standardEase(durationMillis: Int): TweenSpec<T> =
    tween(durationMillis = durationMillis.coerceAtLeast(1), easing = standard)

fun <T> BiliAnimations.emphasizedEase(durationMillis: Int): TweenSpec<T> =
    tween(durationMillis = durationMillis.coerceAtLeast(1), easing = emphasized)

/** 动画速度设为关闭时，系统会给出极短时长，此时不启动循环动画 */
val BiliAnimations.animationsEnabled: Boolean
    get() = medium > 4
