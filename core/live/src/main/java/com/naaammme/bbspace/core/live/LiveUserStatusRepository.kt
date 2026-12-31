package com.naaammme.bbspace.core.live

import com.naaammme.bbspace.core.auth.AuthStore
import com.naaammme.bbspace.core.common.BiliConstants
import com.naaammme.bbspace.core.common.log.Logger
import com.naaammme.bbspace.core.model.LiveStatus
import com.naaammme.bbspace.core.model.LiveUserStatus
import com.naaammme.bbspace.infra.network.BiliRestClient
import com.naaammme.bbspace.infra.network.BiliRestParamBuilder
import com.naaammme.bbspace.infra.network.BiliRestProfile
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException

/**
 * 批量查询结果
 *
 * - [statuses] 仅包含接口明确返回的 UP 主；缺失的 uid 视为没有直播间（未开播）
 * - [failedUids] 为请求失败的批次，调用方应保留这些 UP 主上一次已知状态，避免误判为未开播
 */
data class LiveUserStatusResult(
    val statuses: Map<Long, LiveUserStatus> = emptyMap(),
    val failedUids: Set<Long> = emptySet()
)

@Singleton
class LiveUserStatusRepository @Inject constructor(
    private val restClient: BiliRestClient,
    private val restParamBuilder: BiliRestParamBuilder,
    private val authStore: AuthStore
) {

    suspend fun fetchStatuses(uids: List<Long>): LiveUserStatusResult {
        val unique = uids.filter { it > 0L }.distinct()
        if (unique.isEmpty()) return LiveUserStatusResult()
        val statuses = mutableMapOf<Long, LiveUserStatus>()
        val failed = mutableSetOf<Long>()
        var succeededBatches = 0
        var lastError: Throwable? = null

        unique.chunked(BATCH_SIZE).forEach { batch ->
            try {
                statuses += fetchStatusBatch(batch)
                succeededBatches += 1
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Logger.w(TAG) { "批量获取直播状态失败 size=${batch.size} msg=${e.message}" }
                failed += batch
                lastError = e
            }
        }
        if (succeededBatches == 0 && lastError != null) {
            throw lastError
        }
        return LiveUserStatusResult(statuses = statuses, failedUids = failed)
    }

    private suspend fun fetchStatusBatch(uids: List<Long>): Map<Long, LiveUserStatus> {
        val ts = System.currentTimeMillis() / 1000L
        // 该接口使用 uids[] 数组参数，用 uids[0]、uids[1] 形式既满足接口解析也能正常参与签名
        val params = restParamBuilder.app(BiliRestProfile.APP, ts, authStore.accessToken) + buildMap {
            uids.forEachIndexed { index, uid ->
                put("uids[$index]", uid.toString())
            }
        }
        val json = restClient.postSigned(
            url = "${BiliConstants.BASE_URL_LIVE_API}$LIVE_STATUS_ENDPOINT",
            params = params,
            profile = BiliRestProfile.APP
        )
        val data = json.optJSONObject("data")
            ?: throw IllegalStateException("直播状态数据格式异常")
        return buildMap {
            uids.forEach { uid ->
                val item = data.optJSONObject(uid.toString()) ?: return@forEach
                val status = LiveStatus.from(item.optInt("live_status", 0))
                put(
                    uid,
                    LiveUserStatus(
                        uid = uid,
                        roomId = item.optLong("room_id", 0L).coerceAtLeast(0L),
                        status = status,
                        title = item.optString("title").takeIf(String::isNotBlank),
                        online = item.optLong("online", 0L).coerceAtLeast(0L)
                    )
                )
            }
        }
    }

    private companion object {
        const val TAG = "LiveUserStatus"
        const val LIVE_STATUS_ENDPOINT = "/room/v1/Room/get_status_info_by_uids"
        const val BATCH_SIZE = 50
    }
}
