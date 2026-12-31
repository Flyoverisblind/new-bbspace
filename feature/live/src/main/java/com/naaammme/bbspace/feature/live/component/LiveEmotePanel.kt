package com.naaammme.bbspace.feature.live.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.naaammme.bbspace.core.designsystem.component.BiliAsyncImage
import com.naaammme.bbspace.core.designsystem.component.BiliImageVariant
import com.naaammme.bbspace.core.model.LiveEmoteItem
import com.naaammme.bbspace.core.model.LiveEmotePackage

/**
 * 直播间表情面板（Material 3 风格）：
 * 顶部为表情包分类标签，“常用”页为内置快捷表情，其余页为对应表情包网格。
 * 每个表情展示名称，未解锁的表情置灰并显示粉丝团 / 舰长等角标与锁图标。
 */
@Composable
internal fun LiveEmotePanel(
    packages: List<LiveEmotePackage>,
    loading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onPickToken: (String) -> Unit,
    onPickEmote: (LiveEmoteItem) -> Unit,
    modifier: Modifier = Modifier
) {
    // 0 = 常用，1..N = 对应表情包
    var selectedTab by remember { mutableIntStateOf(0) }
    LaunchedEffect(packages.size) {
        if (selectedTab > packages.size) selectedTab = 0
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item(key = "quick") {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        label = { Text("常用") }
                    )
                }
                itemsIndexed(
                    items = packages,
                    key = { index, pkg -> "pkg_${index}_${pkg.pkgType}_${pkg.coverUrl.orEmpty()}" }
                ) { index, pkg ->
                    FilterChip(
                        selected = selectedTab == index + 1,
                        onClick = { selectedTab = index + 1 },
                        label = { Text("表情 ${index + 1}") },
                        leadingIcon = pkg.coverUrl?.takeIf(String::isNotBlank)?.let { cover ->
                            {
                                BiliAsyncImage(
                                    url = cover,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    variant = BiliImageVariant.Original,
                                    contentScale = ContentScale.Fit
                                )
                            }
                        }
                    )
                }
                if (loading) {
                    item(key = "loading") {
                        Row(
                            modifier = Modifier.padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = "加载中",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            val pkg = packages.getOrNull(selectedTab - 1)
            if (selectedTab == 0 || pkg == null) {
                QuickEmoteContent(
                    error = error,
                    loading = loading,
                    onRetry = onRetry,
                    onPickToken = onPickToken
                )
            } else {
                RoomEmoteGrid(
                    packageEmotes = pkg.emotes,
                    onPickEmote = onPickEmote
                )
            }
        }
    }
}

@Composable
private fun QuickEmoteContent(
    error: String?,
    loading: Boolean,
    onRetry: () -> Unit,
    onPickToken: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        error?.takeIf(String::isNotBlank)?.let { message ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!loading) {
                        TextButton(onClick = onRetry) {
                            Text("重试")
                        }
                    }
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 104.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 208.dp),
            contentPadding = PaddingValues(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(items = QUICK_EMOTE_TOKENS, key = { it }) { token ->
                Surface(
                    onClick = { onPickToken(token) },
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    Text(
                        text = token,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RoomEmoteGrid(
    packageEmotes: List<LiveEmoteItem>,
    onPickEmote: (LiveEmoteItem) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(5),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 232.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        itemsIndexed(items = packageEmotes) { index, emote ->
            RoomEmoteCell(
                emote = emote,
                onClick = { onPickEmote(emote) }
            )
        }
    }
}

@Composable
private fun RoomEmoteCell(
    emote: LiveEmoteItem,
    onClick: () -> Unit
) {
    val locked = !emote.unlocked
    Column(
        modifier = Modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(
                enabled = !locked,
                role = Role.Button,
                onClick = onClick
            )
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier.size(52.dp),
            contentAlignment = Alignment.Center
        ) {
            BiliAsyncImage(
                url = emote.url.takeIf(String::isNotBlank),
                contentDescription = emote.emoji.ifBlank { "表情" },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = if (locked) 0.35f else 1f },
                variant = BiliImageVariant.Original,
                contentScale = ContentScale.Fit
            )
            if (locked) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = "未解锁",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            val badgeText = emote.unlockText
            if (!badgeText.isNullOrBlank()) {
                val badgeBg = emote.unlockColor?.let(::Color) ?: MaterialTheme.colorScheme.primary
                val badgeFg = if (badgeBg.luminance() > 0.55f) {
                    Color(0xFF1C1B1F)
                } else {
                    Color.White
                }
                Surface(
                    color = badgeBg,
                    contentColor = badgeFg,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.align(Alignment.TopStart)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                    )
                }
            }
        }
        Text(
            text = emote.emoji.ifBlank { "表情" },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                alpha = if (locked) 0.55f else 1f
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

internal val QUICK_EMOTE_TOKENS = listOf(
    "[打call]",
    "[吃瓜]",
    "[捂脸]",
    "[妙啊]",
    "[赞]",
    "[星星眼]",
    "[热词系列_好活]",
    "[doge]"
)
