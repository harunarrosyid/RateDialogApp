package com.harunarrosyid.smartratedialog

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import android.widget.ImageView
import java.io.ByteArrayOutputStream
import java.lang.ref.WeakReference
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import java.util.concurrent.ThreadFactory

/**
 * Pluggable image loader for [PromoItem] icons.
 * Host apps can supply a custom implementation (for example backed by Coil or Glide)
 * or use [DefaultPromoImageLoader], which requires zero external dependencies.
 */
fun interface PromoImageLoader {
    fun load(imageView: ImageView, item: PromoItem)
}

/**
 * Lightweight built-in [PromoImageLoader] using local drawable resources or
 * [HttpURLConnection] + bounded [LruCache] + daemon executor threads.
 */
object DefaultPromoImageLoader : PromoImageLoader {

    private const val MAX_CACHE_KB = 2 * 1024 // 2 MiB
    private const val MAX_DOWNLOAD_BYTES = 2 * 1024 * 1024 // 2 MiB safety cap
    private const val TARGET_ICON_SIZE_PX = 192
    private const val CONNECT_TIMEOUT_MS = 5_000
    private const val READ_TIMEOUT_MS = 5_000

    private val mainHandler by lazy(LazyThreadSafetyMode.NONE) {
        Handler(Looper.getMainLooper())
    }

    private val executor by lazy {
        Executors.newFixedThreadPool(
            2,
            ThreadFactory { runnable ->
                Thread(runnable, "SmartRate-ImageLoader").apply { isDaemon = true }
            }
        )
    }

    private val bitmapCache by lazy {
        object : LruCache<String, Bitmap>(MAX_CACHE_KB) {
            override fun sizeOf(key: String, value: Bitmap): Int =
                (value.byteCount / 1024).coerceAtLeast(1)
        }
    }

    override fun load(imageView: ImageView, item: PromoItem) {
        imageView.tag = null

        val localRes = item.iconRes
        if (localRes != null) {
            imageView.setImageResource(localRes)
            return
        }

        val url = item.iconUrl?.trim()
        if (url.isNullOrEmpty() || (!url.startsWith("https://") && !url.startsWith("http://"))) {
            imageView.setImageResource(R.drawable.srd_ic_app_placeholder)
            return
        }

        val cached = bitmapCache.get(url)
        if (cached != null && !cached.isRecycled) {
            imageView.setImageBitmap(cached)
            return
        }

        imageView.setImageResource(R.drawable.srd_ic_app_placeholder)
        imageView.tag = url
        val viewRef = WeakReference(imageView)

        executor.execute {
            val decoded = fetchAndDecode(url) ?: return@execute
            bitmapCache.put(url, decoded)
            mainHandler.post {
                val target = viewRef.get() ?: return@post
                if (target.tag == url) {
                    target.setImageBitmap(decoded)
                }
            }
        }
    }

    private fun fetchAndDecode(urlString: String): Bitmap? {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(urlString)
            connection = (url.openConnection() as? HttpURLConnection)?.apply {
                instanceFollowRedirects = true
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "GET"
            } ?: return null

            if (connection.responseCode !in 200..299) return null

            val bytes = connection.inputStream.use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(8 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    total += read
                    if (total > MAX_DOWNLOAD_BYTES) return null
                    out.write(buffer, 0, read)
                }
                out.toByteArray()
            }

            decodeSampledBitmap(bytes, TARGET_ICON_SIZE_PX, TARGET_ICON_SIZE_PX)
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun decodeSampledBitmap(bytes: ByteArray, reqWidth: Int, reqHeight: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, reqWidth, reqHeight)
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
    }

    private fun calculateInSampleSize(
        width: Int,
        height: Int,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}
