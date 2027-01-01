package com.naaammme.bbspace.feature.search.result

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.naaammme.bbspace.core.model.SearchSuggestion

/**
 * 官方风格的搜索联想词列表：
 * 匹配到的关键词片段使用主题色高亮，列表变化时通过条目动画平滑过渡。
 */
@Composable
internal fun SearchSuggestionList(
    suggestions: List<SearchSuggestion>,
    query: String,
    isLoading: Boolean,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val highlightColor = MaterialTheme.colorScheme.primary
    if (suggestions.isEmpty()) {
        if (isLoading) {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .padding(top = 32.dp)
                        .size(20.dp),
                    strokeWidth = 2.dp
                )
            }
            return
        }
        LazyColumn(
            modifier = modifier.fillMaxSize()
        ) {
            item(key = "direct_search") {
                SuggestionRow(
                    text = remember(query, highlightColor) {
                        buildAnnotatedString {
                            append("搜索 “")
                            withStyle(SpanStyle(color = highlightColor)) { append(query) }
                            append("”")
                        }
                    },
                    onClick = { onPick(query) },
                    modifier = Modifier.animateItem()
                )
            }
        }
        return
    }

    val displayItems = remember(suggestions, query, highlightColor) {
        suggestions.map { item ->
            buildSuggestionText(item, query, highlightColor)
        }
    }
    LazyColumn(
        modifier = modifier.fillMaxSize()
    ) {
        itemsIndexed(
            items = suggestions,
            key = { index, item -> "${item.value}_$index" }
        ) { index, item ->
            SuggestionRow(
                text = displayItems[index],
                onClick = { onPick(item.value) },
                modifier = Modifier.animateItem()
            )
        }
    }
}

@Composable
private fun SuggestionRow(
    text: AnnotatedString,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
            modifier = Modifier.padding(horizontal = 20.dp)
        )
    }
}

private fun buildSuggestionText(
    item: SearchSuggestion,
    query: String,
    highlightColor: Color
): AnnotatedString {
    val display = item.display.ifBlank { item.value }
    val fromApi = item.highlights
        .filter { it.first >= 0 && it.last < display.length && it.first <= it.last }
        .sortedBy { it.first }
    val ranges = if (fromApi.isNotEmpty()) fromApi else findQueryRanges(display, query)
    if (ranges.isEmpty()) return AnnotatedString(display)
    return buildAnnotatedString {
        var cursor = 0
        ranges.forEach { range ->
            if (range.first < cursor) return@forEach
            if (range.first > cursor) {
                append(display.substring(cursor, range.first))
            }
            withStyle(
                SpanStyle(
                    color = highlightColor,
                    fontWeight = FontWeight.Medium
                )
            ) {
                append(display.substring(range.first, range.last + 1))
            }
            cursor = range.last + 1
        }
        if (cursor < display.length) {
            append(display.substring(cursor))
        }
    }
}

private fun findQueryRanges(display: String, query: String): List<IntRange> {
    val needle = query.trim()
    if (needle.isEmpty()) return emptyList()
    val ranges = mutableListOf<IntRange>()
    var start = 0
    while (start <= display.length - needle.length) {
        val index = display.indexOf(needle, start, ignoreCase = true)
        if (index < 0) break
        ranges += index until (index + needle.length)
        start = index + needle.length
    }
    return ranges
}
