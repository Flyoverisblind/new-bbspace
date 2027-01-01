package com.naaammme.bbspace.infra.player.danmaku

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.util.LruCache
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt

/**
 * 弹幕表情图片缓存。
 *
 * 弹幕渲染线程无法等待网络请求，因此在弹幕加入播放器前先预加载表情图片，
 * 渲染时同步从内存缓存中取 Bitmap 并构建 ImageSpan。
 */
object DanmakuEmojiStore {
    private const val MAX_CACHE_BYTES = 8 * 1024 * 1024
    private const val CONNECT_TIMEOUT_MS = 3_000
    private const val READ_TIMEOUT_MS = 3_000
    private const val PRELOAD_TIMEOUT_MS = 1_200L
    private const val FAILED_RETRY_MS = 60_000L

    private val cache = object : LruCache<String, Bitmap>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }
    private val failedAt = ConcurrentHashMap<String, Long>()

    fun peek(url: String): Bitmap? = cache.get(url)

    fun isRecentFailure(url: String): Boolean {
        val at = failedAt[url] ?: return false
        if (System.currentTimeMillis() - at > FAILED_RETRY_MS) {
            failedAt.remove(url, at)
            return false
        }
        return true
    }

    private fun markFailed(url: String) {
        failedAt[url] = System.currentTimeMillis()
    }

    private fun markLoaded(url: String, bitmap: Bitmap) {
        cache.put(url, bitmap)
        failedAt.remove(url)
    }

    /**
     * 预加载一批表情图片；单个 / 整体超时不阻塞弹幕播放，失败项在短时间内不再重试
     */
    suspend fun preload(urls: Collection<String>) {
        val pending = urls.asSequence()
            .filter { it.isNotBlank() }
            .distinct()
            .filter { peek(it) == null && !isRecentFailure(it) }
            .toList()
        if (pending.isEmpty()) return
        withTimeoutOrNull(PRELOAD_TIMEOUT_MS) {
            coroutineScope {
                pending.map { url ->
                    async { load(url) }
                }.awaitAll()
            }
        }
    }

    private suspend fun load(url: String) {
        if (peek(url) != null) return
        val bitmap = try {
            withContext(Dispatchers.IO) { download(url) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            null
        }
        if (bitmap != null) {
            markLoaded(url, bitmap)
        } else if (!isRecentFailure(url)) {
            markFailed(url)
        }
    }

    private fun download(url: String): Bitmap? {
        val conn = (URL(url).openConnection() as? HttpURLConnection) ?: return null
        return try {
            conn.connectTimeout = CONNECT_TIMEOUT_MS
            conn.readTimeout = READ_TIMEOUT_MS
            conn.instanceFollowRedirects = true
            conn.setRequestProperty("User-Agent", "Mozilla/5.0")
            if (conn.responseCode !in 200..299) return null
            conn.inputStream.use { BitmapFactory.decodeStream(it) }
        } finally {
            conn.disconnect()
        }
    }
}

/**
 * 把缓存的 Bitmap 按弹幕字号绘制到行内占位区域
 */
internal class DanmakuEmojiDrawable(
    private val bitmap: Bitmap,
    sourceWidth: Int,
    sourceHeight: Int,
    sidePx: Float
) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    init {
        val aspect = if (sourceWidth > 0 && sourceHeight > 0) {
            (sourceWidth.toFloat() / sourceHeight).coerceIn(MIN_ASPECT, MAX_ASPECT)
        } else {
            1f
        }
        val height = sidePx.roundToInt().coerceAtLeast(1)
        val width = (sidePx * aspect).roundToInt().coerceAtLeast(1)
        setBounds(0, 0, width, height)
    }

    override fun draw(canvas: Canvas) {
        canvas.drawBitmap(bitmap, null, bounds, paint)
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    private companion object {
        const val MIN_ASPECT = 0.5f
        const val MAX_ASPECT = 2.5f
    }
}
