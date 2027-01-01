package com.naaammme.bbspace.core.search

import android.content.Context
import androidx.room.Room
import com.bapis.bilibili.pagination.Pagination
import com.bapis.bilibili.polymer.app.search.v1.FilterEntries
import com.bapis.bilibili.polymer.app.search.v1.FeedbackItem
import com.bapis.bilibili.polymer.app.search.v1.FeedbackSection
import com.bapis.bilibili.polymer.app.search.v1.FilterValue
import com.bapis.bilibili.polymer.app.search.v1.Item
import com.bapis.bilibili.polymer.app.search.v1.SearchAllRequest
import com.bapis.bilibili.polymer.app.search.v1.SearchAllResponse
import com.bapis.bilibili.polymer.app.search.v1.Sort
import com.naaammme.bbspace.core.common.log.Logger
import com.naaammme.bbspace.core.common.media.httpsImageUrl
import com.naaammme.bbspace.core.model.LiveStatus
import com.naaammme.bbspace.core.model.SearchFeedbackItem as SearchFdItem
import com.naaammme.bbspace.core.model.SearchFeedbackSec
import com.naaammme.bbspace.core.model.SearchFilter
import com.naaammme.bbspace.core.model.SearchHistoryOrder
import com.naaammme.bbspace.core.model.SearchOp
import com.naaammme.bbspace.core.model.SearchOrder
import com.naaammme.bbspace.core.model.SearchPage
import com.naaammme.bbspace.core.model.SearchReq
import com.naaammme.bbspace.core.model.SearchAuthor
import com.naaammme.bbspace.core.model.SearchSuggestion
import com.naaammme.bbspace.core.model.SearchVideo
import com.naaammme.bbspace.core.model.VideoTarget
import com.naaammme.bbspace.core.model.VideoTargetTool
import com.naaammme.bbspace.infra.grpc.BiliGrpcClient
import com.naaammme.bbspace.infra.network.BiliRestClient
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class SearchRepository @Inject constructor(
    private val grpcClient: BiliGrpcClient,
    private val restClient: BiliRestClient,
    private val searchHistoryDao: SearchHistoryDao
) {

    suspend fun search(req: SearchReq): SearchPage {
        val reqBody = SearchAllRequest.newBuilder()
            .setKeyword(req.keyword)
            .setOrder(req.order.toProto())
            .setTidList(req.filterMap[CATEGORY_KEY].orEmpty())
            .setDurationList(req.filterMap[DURATION_KEY].orEmpty())
            .setFromSource(FROM_SOURCE)
            .setLocalTime(localTime())
            .setPagination(
                Pagination.newBuilder()
                    .setPageSize(PAGE_SIZE)
                    .setNext(req.next)
                    .build()
            )
            .setUserAct(USER_ACT)
            .setPubTimeBeginS(req.time.beginS)
            .setPubTimeEndS(req.time.endS)
            .build()
            .toBuilder()

        if (req.filterMap.isNotEmpty()) {
            reqBody.putAllFilterMap(req.filterMap)
        }

        val resp = grpcClient.call(
            endpoint = ENDPOINT,
            requestBytes = reqBody.build().toByteArray(),
            parser = SearchAllResponse.parser()
        )

        val authors = mutableListOf<SearchAuthor>()
        val videos = mutableListOf<SearchVideo>()
        for (item in resp.itemList) {
            mapAuthor(item)?.let(authors::add)
            mapVideo(item, resp.trackid)?.let(videos::add)
        }

        return SearchPage(
            keyword = resp.keyword.ifBlank { req.keyword },
            authors = authors,
            videos = videos,
            next = resp.pagination.next,
            filters = resp.searchFilter.filterEntriesList.mapNotNull(::mapFilter)
        )
    }

    /**
     * 获取搜索联想词（官方搜索建议接口），输入框输入时展示候选列表
     */
    suspend fun fetchSuggestions(query: String): List<SearchSuggestion> {
        val term = query.trim()
        if (term.isEmpty()) return emptyList()
        val json = try {
            restClient.getPublicJson(
                url = SUGGEST_ENDPOINT,
                params = mapOf(
                    "term" to term,
                    "main_ver" to "v1",
                    "highlight" to ""
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Logger.w(TAG) { "获取搜索建议失败: ${e.message}" }
            return emptyList()
        }
        if (json.optInt("code", 0) != 0) return emptyList()
        val tags = json.optJSONObject("result")?.optJSONArray("tag") ?: return emptyList()
        return buildList {
            for (i in 0 until tags.length()) {
                val item = tags.optJSONObject(i) ?: continue
                val value = item.optString("value").trim()
                    .ifBlank { item.optString("term").trim() }
                if (value.isEmpty()) continue
                val (display, highlights) = parseSuggestionName(item.optString("name"), value)
                add(
                    SearchSuggestion(
                        value = value,
                        display = display,
                        highlights = highlights
                    )
                )
                if (size >= MAX_SUGGESTIONS) break
            }
        }.distinctBy { it.value }
    }

    private fun parseSuggestionName(rawName: String, fallback: String): Pair<String, List<IntRange>> {
        if (rawName.isBlank()) return fallback to emptyList()
        val sb = StringBuilder()
        val ranges = mutableListOf<IntRange>()
        var highlightStart = -1
        var i = 0
        while (i < rawName.length) {
            val c = rawName[i]
            when {
                rawName.regionMatches(i, "<em", 0, 3, ignoreCase = true) -> {
                    val end = rawName.indexOf('>', i)
                    if (end > 0) {
                        highlightStart = sb.length
                        i = end + 1
                    } else {
                        sb.append(c)
                        i += 1
                    }
                }

                rawName.regionMatches(i, "</em>", 0, 5, ignoreCase = true) -> {
                    if (highlightStart in 0 until sb.length) {
                        ranges += highlightStart until sb.length
                    }
                    highlightStart = -1
                    i += 5
                }

                c == '<' -> {
                    val end = rawName.indexOf('>', i)
                    if (end > 0) {
                        i = end + 1
                    } else {
                        sb.append(c)
                        i += 1
                    }
                }

                c == '&' -> {
                    val entity = decodeHtmlEntityAt(rawName, i)
                    if (entity != null) {
                        sb.append(entity.first)
                        i += entity.second
                    } else {
                        sb.append(c)
                        i += 1
                    }
                }

                else -> {
                    sb.append(c)
                    i += 1
                }
            }
        }
        if (highlightStart in 0 until sb.length) {
            ranges += highlightStart until sb.length
        }
        val rawDisplay = sb.toString()
        val display = rawDisplay.trim().ifEmpty { fallback }
        // 首尾空白被裁剪后下标会错位，此时交由界面按输入关键词匹配高亮
        val adjusted = if (display == rawDisplay) ranges else emptyList()
        return display to adjusted
    }

    private fun decodeHtmlEntityAt(text: String, index: Int): Pair<String, Int>? {
        val semi = text.indexOf(';', index)
        if (semi < 0 || semi - index > 9) return null
        val entity = text.substring(index + 1, semi)
        val decoded = when (entity) {
            "amp" -> "&"
            "lt" -> "<"
            "gt" -> ">"
            "quot" -> "\""
            "apos" -> "'"
            "nbsp" -> " "
            else -> when {
                entity.startsWith("#x", ignoreCase = true) -> {
                    entity.substring(2).toIntOrNull(16)
                        ?.takeIf { it in 0..0xFFFF }
                        ?.toChar()
                        ?.toString()
                }
                entity.startsWith("#") -> {
                    entity.substring(1).toIntOrNull()
                        ?.takeIf { it in 0..0xFFFF }
                        ?.toChar()
                        ?.toString()
                }
                else -> null
            }
        } ?: return null
        return decoded to (semi - index + 1)
    }

    suspend fun recordHistory(keyword: String) {
        val query = keyword.trim()
        if (query.isBlank()) return
        searchHistoryDao.record(
            keyword = query,
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun deleteHistory(keyword: String) {
        val query = keyword.trim()
        if (query.isBlank()) return
        searchHistoryDao.deleteByKeyword(query)
    }

    fun observeHistory(
        order: SearchHistoryOrder
    ): Flow<List<String>> {
        val source = when (order) {
            SearchHistoryOrder.TIME -> searchHistoryDao.observeTopKeywordsByTime()
            SearchHistoryOrder.HOT -> searchHistoryDao.observeTopKeywordsByHot()
        }
        return source.map { list -> list.filter { it.isNotBlank() } }
    }

    private fun mapVideo(
        item: Item,
        pageTrackId: String
    ): SearchVideo? {
        if (item.cardItemCase != Item.CardItemCase.AV) return null
        val av = item.av
        val aid = item.param.toLongOrNull() ?: VideoTargetTool.aid(item.uri) ?: return null
        val cid = VideoTargetTool.cid(item.uri)
            ?: av.share.video.cid.takeIf { it > 0L }
            ?: return null
        val target = VideoTarget.Ugc(
            aid = aid,
            cid = cid,
            bvid = VideoTargetTool.bvid(item.uri),
            src = VideoTargetTool.search(
                uri = item.uri,
                fallbackTrackId = pageTrackId
            )
        )
        return SearchVideo(
            aid = aid,
            cid = cid,
            target = target,
            title = av.title,
            cover = av.cover.httpsImageUrl(),
            author = av.author,
            duration = av.duration,
            viewText = av.viewContent.ifBlank { av.play.toString() },
            danmakuText = av.danmaku.toString(),
            publishTimeText = av.showCardDesc2.removePrefix("· ").takeIf(String::isNotBlank),
            reason = av.takeIf { it.hasRcmdReason() }?.rcmdReason?.content?.takeIf(String::isNotBlank),
            feedbacks = av.feedback.sectionsList.mapNotNull(::mapFeedbackSec)
        )
    }

    private fun mapAuthor(item: Item): SearchAuthor? {
        return when (item.cardItemCase) {
            Item.CardItemCase.AUTHOR_NEW -> mapAuthorNew(item)
            Item.CardItemCase.AUTHOR -> mapUpper(item)
            else -> null
        }
    }

    private fun mapAuthorNew(item: Item): SearchAuthor? {
        val author = item.authorNew
        val mid = resolveAuthorMid(item, author.mid) ?: return null
        val name = cleanAuthorName(author.title).ifBlank { return null }
        val liveStatus = when {
            author.liveStatus == 1 || author.isInlineLive == 1 -> LiveStatus.Living
            else -> LiveStatus.from(author.liveStatus)
        }
        val roomId = author.roomid.takeIf { it > 0L }
            ?: parseRoomIdFromLink(author.liveLink)
        return SearchAuthor(
            mid = mid,
            name = name,
            avatar = author.cover.httpsImageUrl().takeIf(String::isNotBlank),
            sign = author.sign.takeIf(String::isNotBlank),
            fansText = author.fans.toString(),
            archivesText = author.archives.toString(),
            level = author.level,
            liveStatus = liveStatus,
            roomId = roomId
        )
    }

    private fun mapUpper(item: Item): SearchAuthor? {
        val author = item.author
        val mid = resolveAuthorMid(item, 0L) ?: return null
        val name = cleanAuthorName(author.title).ifBlank { return null }
        val roomId = author.roomid.toLong().takeIf { it > 0L }
            ?: parseRoomIdFromLink(author.liveLink)
        return SearchAuthor(
            mid = mid,
            name = name,
            avatar = author.cover.httpsImageUrl().takeIf(String::isNotBlank),
            sign = author.sign.takeIf(String::isNotBlank),
            fansText = author.fans.toString(),
            archivesText = author.archives.toString(),
            level = author.level,
            liveStatus = LiveStatus.from(author.liveStatus),
            roomId = roomId
        )
    }

    private fun resolveAuthorMid(item: Item, protoMid: Long): Long? {
        return protoMid.takeIf { it > 0L }
            ?: item.param.trim().toLongOrNull()?.takeIf { it > 0L }
            ?: AUTHOR_URI_REGEX.find(item.uri)
                ?.groupValues
                ?.getOrNull(1)
                ?.toLongOrNull()
                ?.takeIf { it > 0L }
    }

    private fun cleanAuthorName(raw: String): String {
        return raw.replace(HTML_TAG_REGEX, "").trim()
    }

    private fun parseRoomIdFromLink(link: String): Long {
        if (link.isBlank()) return 0L
        return LIVE_LINK_ROOM_REGEX.find(link)
            ?.groupValues
            ?.getOrNull(1)
            ?.toLongOrNull()
            ?.takeIf { it > 0L }
            ?: ROOM_QUERY_REGEX.find(link)
                ?.groupValues
                ?.getOrNull(1)
                ?.toLongOrNull()
                ?.takeIf { it > 0L }
            ?: 0L
    }

    private fun mapFeedbackSec(sec: FeedbackSection): SearchFeedbackSec? {
        val items = sec.itemsList.mapNotNull(::mapFeedbackItem)
        if (items.isEmpty()) return null
        return SearchFeedbackSec(
            title = sec.title,
            type = sec.type,
            items = items
        )
    }

    private fun mapFeedbackItem(item: FeedbackItem): SearchFdItem? {
        val text = item.text.ifBlank { return null }
        return SearchFdItem(
            id = item.id,
            text = text
        )
    }

    private fun mapFilter(entry: FilterEntries): SearchFilter? {
        val key = entry.filterType.ifBlank { return null }
        val ops = entry.valuesList.mapNotNull(::mapOp)
        if (ops.isEmpty()) return null
        return SearchFilter(
            key = key,
            title = entry.title.ifBlank { key },
            ops = ops,
            single = entry.singleSelect
        )
    }

    private fun mapOp(value: FilterValue): SearchOp? {
        val param = when (value.filterParamCase) {
            FilterValue.FilterParamCase.PARAM -> value.param
            FilterValue.FilterParamCase.SORT -> value.sort.toString()
            FilterValue.FilterParamCase.USER_SORT -> value.userSort.toString()
            FilterValue.FilterParamCase.CATEGORY_SORT -> value.categorySort.toString()
            else -> ""
        }
        if (param.isBlank()) return null
        return SearchOp(
            label = value.value.ifBlank { param },
            param = param,
            isDefault = value.subModuleForNeuron.equals(DEFAULT_SUB, ignoreCase = true)
        )
    }

    private fun SearchOrder.toProto(): Sort {
        return when (this) {
            SearchOrder.DEFAULT -> Sort.SORT_DEFAULT
            SearchOrder.VIEW -> Sort.SORT_VIEW_COUNT
            SearchOrder.PUBDATE -> Sort.SORT_PUBLISH_TIME
            SearchOrder.DANMAKU -> Sort.SORT_DANMAKU_COUNT
        }
    }

    private fun localTime(): Int {
        return TimeZone.getDefault().rawOffset / 3_600_000
    }

    private companion object {
        const val ENDPOINT = "bilibili.polymer.app.search.v1.Search/SearchAll"
        const val FROM_SOURCE = "app_search"
        const val PAGE_SIZE = 20
        const val USER_ACT = "{\"act_seq\":[]}"
        const val DEFAULT_SUB = "default"
        const val TAG = "SearchRepository"
        const val SUGGEST_ENDPOINT = "https://s.search.bilibili.com/main/suggest"
        const val MAX_SUGGESTIONS = 10
        const val CATEGORY_KEY = "category"
        const val DURATION_KEY = "duration"
        val HTML_TAG_REGEX = Regex("""<[^>]+>""")
        val AUTHOR_URI_REGEX = Regex("""/author/(\d+)""")
        val LIVE_LINK_ROOM_REGEX = Regex("""live\.bilibili\.com/(\d+)""")
        val ROOM_QUERY_REGEX = Regex("""[?&]room_id=(\d+)""")
    }
}

@Module
@InstallIn(SingletonComponent::class)
object SearchModule {
    @Provides
    @Singleton
    fun provideSearchHistoryDb(
        @ApplicationContext context: Context
    ): SearchHistoryDb {
        return Room.databaseBuilder(
            context,
            SearchHistoryDb::class.java,
            "search_history.db"
        ).build()
    }

    @Provides
    fun provideSearchHistoryDao(db: SearchHistoryDb): SearchHistoryDao {
        return db.dao()
    }
}
