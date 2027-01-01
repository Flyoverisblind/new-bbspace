package com.naaammme.bbspace.feature.im.conversation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import coil3.compose.AsyncImage
import com.naaammme.bbspace.core.designsystem.component.BiliImageVariant
import com.naaammme.bbspace.core.designsystem.component.copyTextOnLongPress
import com.naaammme.bbspace.core.designsystem.component.rememberBiliImageRequest
import com.naaammme.bbspace.core.model.ImEmote

private val IM_EMOTE_REGEX = Regex("\\[[^\\[\\]]+\\]")

private data class ParsedImText(
    val text: AnnotatedString,
    val inlineEmotes: List<Pair<String, ImEmote>>
)

/**
 * 会话列表摘要等单段文本：把 "[表情]" 触发词渲染为行内表情图片，未命中映射的 token 保留原文本。
 */
@Composable
internal fun ImEmojiText(
    text: String,
    emotes: List<ImEmote>,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip
) {
    val parsed = remember(text, emotes) { parseImEmotes(text, emotes) }
    val inlineContent = rememberEmoteInlineContent(parsed, style, color)
    if (inlineContent == null) {
        Text(
            text = text,
            modifier = modifier,
            style = style,
            color = color,
            maxLines = maxLines,
            overflow = overflow
        )
        return
    }
    Text(
        text = parsed.text,
        inlineContent = inlineContent,
        modifier = modifier,
        style = style,
        color = color,
        maxLines = maxLines,
        overflow = overflow
    )
}

/**
 * 私信文本气泡：把 "[表情]" 触发词渲染为行内表情图片，并在结尾保留时间戳。
 */
@Composable
internal fun ImMessageText(
    text: String,
    emotes: List<ImEmote>,
    timeText: String,
    timeColor: Color,
    timeFontSize: TextUnit,
    color: Color,
    style: TextStyle,
    copyText: String,
    modifier: Modifier = Modifier
) {
    val parsed = remember(text, emotes) { parseImEmotes(text, emotes) }
    val annotated = remember(parsed.text, timeText, timeColor, timeFontSize) {
        buildAnnotatedString {
            append(parsed.text)
            append(" ")
            withStyle(SpanStyle(color = timeColor, fontSize = timeFontSize)) {
                append(timeText)
            }
        }
    }
    val longPressModifier = modifier.copyTextOnLongPress(copyText, "消息")
    val inlineContent = rememberEmoteInlineContent(parsed, style, color)
    if (inlineContent == null) {
        Text(
            text = annotated,
            modifier = longPressModifier,
            style = style,
            color = color
        )
        return
    }
    Text(
        text = annotated,
        inlineContent = inlineContent,
        modifier = longPressModifier,
        style = style,
        color = color
    )
}

@Composable
private fun rememberEmoteInlineContent(
    parsed: ParsedImText,
    style: TextStyle,
    color: Color
): Map<String, InlineTextContent>? {
    if (parsed.inlineEmotes.isEmpty()) return null
    val baseSize = style.lineHeight.takeIf { it.isSpecified && it.value > 0f }
        ?: style.fontSize.takeIf { it.isSpecified && it.value > 0f }
        ?: MaterialTheme.typography.bodyMedium.fontSize
    return remember(parsed.inlineEmotes, baseSize, color) {
        parsed.inlineEmotes.associate { (id, emote) ->
            val size = if (emote.size > 1) baseSize * 1.5f else baseSize
            id to InlineTextContent(
                placeholder = Placeholder(
                    width = size,
                    height = size,
                    placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter
                )
            ) {
                ImEmoteImage(emote = emote, color = color)
            }
        }
    }
}

@Composable
private fun ImEmoteImage(emote: ImEmote, color: Color) {
    var failed by remember(emote.url) { mutableStateOf(false) }
    val request = rememberBiliImageRequest(url = emote.url, variant = BiliImageVariant.Original)
    if (request == null || failed) {
        Text(
            text = emote.text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
            modifier = Modifier.fillMaxSize()
        )
        return
    }
    AsyncImage(
        model = request,
        contentDescription = emote.text,
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Fit,
        onError = { failed = true }
    )
}

private fun parseImEmotes(
    text: String,
    emotes: List<ImEmote>
): ParsedImText {
    val emoteByToken = emotes
        .asSequence()
        .filter { it.text.isNotBlank() && it.url.isNotBlank() }
        .associateBy { it.text }
    if (text.isBlank() || emoteByToken.isEmpty()) {
        return ParsedImText(AnnotatedString(text), emptyList())
    }
    val builder = AnnotatedString.Builder()
    val inlineEmotes = mutableListOf<Pair<String, ImEmote>>()
    val seenIds = mutableSetOf<String>()
    var lastIndex = 0
    IM_EMOTE_REGEX.findAll(text).forEach { match ->
        val emote = emoteByToken[match.value] ?: return@forEach
        if (match.range.first > lastIndex) {
            builder.append(text.substring(lastIndex, match.range.first))
        }
        val id = "im_emote_${emote.text}"
        builder.appendInlineContent(id, emote.text)
        if (seenIds.add(id)) {
            inlineEmotes += id to emote
        }
        lastIndex = match.range.last + 1
    }
    if (inlineEmotes.isEmpty()) {
        return ParsedImText(AnnotatedString(text), emptyList())
    }
    if (lastIndex < text.length) {
        builder.append(text.substring(lastIndex))
    }
    return ParsedImText(builder.toAnnotatedString(), inlineEmotes)
}
