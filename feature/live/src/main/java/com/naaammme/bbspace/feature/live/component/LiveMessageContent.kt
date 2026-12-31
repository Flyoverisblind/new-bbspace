package com.naaammme.bbspace.feature.live.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import coil3.compose.AsyncImage
import com.naaammme.bbspace.core.designsystem.component.BiliImageVariant
import com.naaammme.bbspace.core.designsystem.component.rememberBiliImageRequest
import com.naaammme.bbspace.core.model.LiveRoomEmote
import com.naaammme.bbspace.core.model.LiveRoomMessage
import kotlin.math.min

/**
 * 直播间消息正文：
 * 1. 整条表情弹幕（DANMU_MSG info[0][12/13]）优先渲染为表情图片
 * 2. 普通文案按 extra.emots 的 token 映射混排渲染行内表情图片
 * 3. 没有表情或图片加载失败时回退为可读文本
 */
@Composable
internal fun LiveMessageContent(
    message: LiveRoomMessage,
    style: TextStyle,
    modifier: Modifier = Modifier
) {
    val emote = message.emote
    if (emote != null && emote.url.isNotBlank()) {
        LiveMessageEmote(
            emote = emote,
            fallbackText = message.content,
            contentDescription = message.content.ifBlank { "表情" },
            style = style,
            modifier = modifier
        )
        return
    }
    if (message.emotes.isNotEmpty() && message.content.isNotBlank()) {
        LiveInlineEmoteText(
            text = message.content,
            emotes = message.emotes,
            style = style,
            modifier = modifier
        )
        return
    }
    Text(
        text = message.content,
        style = style,
        modifier = modifier
    )
}

@Composable
private fun LiveMessageEmote(
    emote: LiveRoomEmote,
    fallbackText: String,
    contentDescription: String,
    style: TextStyle,
    modifier: Modifier = Modifier
) {
    var failed by remember(emote.url) { mutableStateOf(false) }
    val request = rememberBiliImageRequest(url = emote.url, variant = BiliImageVariant.Original)
    val size = rememberLiveEmoteSize(emote)
    if (request == null || failed) {
        Text(
            text = formatEmoteFallback(fallbackText),
            style = style,
            modifier = modifier
        )
        return
    }
    Box(modifier = modifier, contentAlignment = Alignment.CenterStart) {
        AsyncImage(
            model = request,
            contentDescription = contentDescription,
            modifier = Modifier.size(size),
            contentScale = ContentScale.Fit,
            onError = { failed = true }
        )
    }
}

@Composable
private fun rememberLiveEmoteSize(emote: LiveRoomEmote): DpSize {
    val density = LocalDensity.current.density.coerceAtLeast(1f)
    return remember(emote, density) {
        val rawWidth: Float
        val rawHeight: Float
        when {
            emote.isOfficial -> {
                val width = emote.width.takeIf { it > 0 }?.toFloat() ?: OFFICIAL_DEFAULT_WIDTH_PX
                val height = emote.height.takeIf { it > 0 }?.toFloat() ?: OFFICIAL_DEFAULT_HEIGHT_PX
                // official_* 宽高接近物理像素，换算为 dp 后略微放大，避免在消息卡片里显得太小
                rawWidth = width / density * OFFICIAL_EMOTE_SCALE
                rawHeight = height / density * OFFICIAL_EMOTE_SCALE
            }
            emote.isRoom && emote.width > 0 && emote.height > 0 -> {
                // room_* 的宽高语义基本可靠，同样按物理像素换算
                rawWidth = emote.width / density
                rawHeight = emote.height / density
            }
            else -> {
                // upower_* 等付费表情接口宽高常与官方展示不一致，统一按大表情尺寸展示
                val side = FALLBACK_EMOTE_SIDE_PX / density
                rawWidth = side
                rawHeight = side
            }
        }
        val scale = min(
            1f,
            min(
                MAX_EMOTE_SIDE_DP / rawWidth.coerceAtLeast(1f),
                MAX_EMOTE_SIDE_DP / rawHeight.coerceAtLeast(1f)
            )
        )
        val width = (rawWidth * scale).coerceAtLeast(MIN_EMOTE_SIDE_DP)
        val height = (rawHeight * scale).coerceAtLeast(MIN_EMOTE_SIDE_DP)
        DpSize(width.dp, height.dp)
    }
}

private fun formatEmoteFallback(text: String): String {
    val trimmed = text.trim()
    return when {
        trimmed.isEmpty() -> "[表情]"
        trimmed.startsWith("[") && trimmed.endsWith("]") -> trimmed
        else -> "[$trimmed]"
    }
}

private data class ParsedLiveInlineText(
    val text: AnnotatedString,
    val inlineEmotes: List<Pair<String, LiveRoomEmote>>
)

@Composable
private fun LiveInlineEmoteText(
    text: String,
    emotes: List<LiveRoomEmote>,
    style: TextStyle,
    modifier: Modifier = Modifier
) {
    val parsed = remember(text, emotes) { parseInlineEmoteText(text, emotes) }
    if (parsed.inlineEmotes.isEmpty()) {
        Text(
            text = text,
            style = style,
            modifier = modifier
        )
        return
    }
    val density = LocalDensity.current
    val lineHeightSp = style.lineHeight
        .takeIf { it.isSpecified && it.value > 0f }
        ?.value
        ?: MaterialTheme.typography.bodyMedium.lineHeight
            .takeIf { it.isSpecified && it.value > 0f }
            ?.value
        ?: DEFAULT_LINE_HEIGHT_SP
    val inlineContent = remember(parsed.inlineEmotes, lineHeightSp, density) {
        parsed.inlineEmotes.associate { (id, emote) ->
            val size = inlineEmoteSize(emote, lineHeightSp)
            val widthSp = with(density) { size.width.toSp() }
            val heightSp = with(density) { size.height.toSp() }
            id to InlineTextContent(
                placeholder = Placeholder(
                    width = widthSp,
                    height = heightSp,
                    placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter
                )
            ) {
                LiveInlineEmoteImage(emote = emote)
            }
        }
    }
    Text(
        text = parsed.text,
        inlineContent = inlineContent,
        style = style,
        modifier = modifier
    )
}

@Composable
private fun LiveInlineEmoteImage(emote: LiveRoomEmote) {
    var failed by remember(emote.url) { mutableStateOf(false) }
    val request = rememberBiliImageRequest(url = emote.url, variant = BiliImageVariant.Original)
    if (request == null || failed) {
        Text(
            text = emote.token.ifBlank { "表情" },
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            modifier = Modifier.fillMaxSize()
        )
        return
    }
    AsyncImage(
        model = request,
        contentDescription = emote.token,
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Fit,
        onError = { failed = true }
    )
}

private fun parseInlineEmoteText(
    text: String,
    emotes: List<LiveRoomEmote>
): ParsedLiveInlineText {
    val emoteByToken = emotes
        .asSequence()
        .filter { it.token.isNotBlank() && it.url.isNotBlank() }
        .associateBy { it.token }
    if (text.isBlank() || emoteByToken.isEmpty()) {
        return ParsedLiveInlineText(AnnotatedString(text), emptyList())
    }
    val regex = emoteByToken.keys
        .sortedByDescending { it.length }
        .joinToString("|") { Regex.escape(it) }
        .toRegex()
    val builder = AnnotatedString.Builder()
    val inlineEmotes = mutableListOf<Pair<String, LiveRoomEmote>>()
    val seenIds = mutableSetOf<String>()
    var lastIndex = 0
    regex.findAll(text).forEach { match ->
        val emote = emoteByToken[match.value] ?: return@forEach
        if (match.range.first > lastIndex) {
            builder.append(text.substring(lastIndex, match.range.first))
        }
        val id = "live_inline_emote_${match.value}"
        builder.appendInlineContent(id, match.value)
        if (seenIds.add(id)) {
            inlineEmotes += id to emote
        }
        lastIndex = match.range.last + 1
    }
    if (inlineEmotes.isEmpty()) {
        return ParsedLiveInlineText(AnnotatedString(text), emptyList())
    }
    if (lastIndex < text.length) {
        builder.append(text.substring(lastIndex))
    }
    return ParsedLiveInlineText(builder.toAnnotatedString(), inlineEmotes)
}

private fun inlineEmoteSize(emote: LiveRoomEmote, lineHeightSp: Float): DpSize {
    val defaultSide = lineHeightSp.coerceIn(MIN_INLINE_EMOTE_DP, MAX_INLINE_EMOTE_HEIGHT_DP)
    val rawWidth = emote.width.takeIf { it > 0 }?.toFloat() ?: defaultSide
    val rawHeight = emote.height.takeIf { it > 0 }?.toFloat() ?: rawWidth
    val height = rawHeight.coerceIn(MIN_INLINE_EMOTE_DP, MAX_INLINE_EMOTE_HEIGHT_DP)
    val aspect = if (rawHeight > 0f) rawWidth / rawHeight else 1f
    val width = (height * aspect).coerceIn(MIN_INLINE_EMOTE_DP, MAX_INLINE_EMOTE_WIDTH_DP)
    return DpSize(width.dp, height.dp)
}

private const val OFFICIAL_EMOTE_SCALE = 1.2f
private const val OFFICIAL_DEFAULT_WIDTH_PX = 200f
private const val OFFICIAL_DEFAULT_HEIGHT_PX = 60f
private const val FALLBACK_EMOTE_SIDE_PX = 162f
private const val MIN_EMOTE_SIDE_DP = 20f
private const val MAX_EMOTE_SIDE_DP = 180f
private const val MIN_INLINE_EMOTE_DP = 16f
private const val MAX_INLINE_EMOTE_HEIGHT_DP = 48f
private const val MAX_INLINE_EMOTE_WIDTH_DP = 120f
private const val DEFAULT_LINE_HEIGHT_SP = 20f
