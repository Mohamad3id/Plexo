package com.example

import android.app.Application
import android.content.Context
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.util.DeviceMemoryProfile

/**
 * Custom Application entry point ensuring:
 * 1. Coil's ImageLoader (and its single-process DiskCache lock) is created strictly once
 *    via [ImageLoaderFactory], avoiding races across Activity recreation, DreamService,
 *    and Google TV launcher relaunches.
 * 2. Uncaught exceptions are recorded briefly to SharedPreferences for diagnostics
 *    before forwarding immediately to the system default handler.
 */
class PlexoApplication : Application(), ImageLoaderFactory {

    @Volatile
    private var cachedImageLoader: ImageLoader? = null

    override fun onCreate() {
        super.onCreate()
        installCrashRecorder()
    }

    override fun newImageLoader(): ImageLoader {
        cachedImageLoader?.let { return it }
        synchronized(this) {
            cachedImageLoader?.let { return it }
            val loader = buildSafeImageLoader(this)
            cachedImageLoader = loader
            return loader
        }
    }

    private fun installCrashRecorder() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            recordCrashReport(this, thread.name, throwable)
            previous?.uncaughtException(thread, throwable)
        }
    }

    companion object {
        internal const val CRASH_PREFS_NAME = "plexo_crash_diag"
        internal const val KEY_LAST_CRASH_TIME_MS = "last_crash_time_ms"
        internal const val KEY_LAST_CRASH_THREAD = "last_crash_thread"
        internal const val KEY_LAST_CRASH_MESSAGE = "last_crash_message"
        internal const val KEY_LAST_CRASH_TRACE = "last_crash_trace"

        fun recordCrashReport(context: Context, threadName: String, throwable: Throwable) {
            runCatching {
                val ctx = context.applicationContext ?: context
                val trace = android.util.Log.getStackTraceString(throwable).take(4_000)
                ctx.getSharedPreferences(CRASH_PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putLong(KEY_LAST_CRASH_TIME_MS, System.currentTimeMillis())
                    .putString(KEY_LAST_CRASH_THREAD, threadName)
                    .putString(KEY_LAST_CRASH_MESSAGE, throwable.message ?: throwable.javaClass.name)
                    .putString(KEY_LAST_CRASH_TRACE, trace)
                    .commit()
            }
        }

        data class CrashReport(
            val timeMs: Long,
            val threadName: String,
            val message: String,
            val stackTrace: String,
        ) {
            fun toCopyableText(): String = buildString {
                appendLine("Plexo crash diagnostic")
                appendLine("Time: $timeMs")
                appendLine("Thread: $threadName")
                appendLine("Error: $message")
                if (stackTrace.isNotBlank()) {
                    appendLine()
                    append(stackTrace)
                }
            }
        }

        fun readLastCrashReport(context: Context): CrashReport? {
            return runCatching {
                val ctx = context.applicationContext ?: context
                val prefs = ctx.getSharedPreferences(CRASH_PREFS_NAME, Context.MODE_PRIVATE)
                val timeMs = prefs.getLong(KEY_LAST_CRASH_TIME_MS, 0L)
                if (timeMs <= 0L) return null
                val message = prefs.getString(KEY_LAST_CRASH_MESSAGE, null).orEmpty()
                val trace = prefs.getString(KEY_LAST_CRASH_TRACE, null).orEmpty()
                if (message.isBlank() && trace.isBlank()) return null
                CrashReport(
                    timeMs = timeMs,
                    threadName = prefs.getString(KEY_LAST_CRASH_THREAD, "unknown").orEmpty().ifBlank { "unknown" },
                    message = message.ifBlank { "Unexpected error" },
                    stackTrace = trace,
                )
            }.getOrNull()
        }

        fun clearLastCrashReport(context: Context) {
            runCatching {
                val ctx = context.applicationContext ?: context
                ctx.getSharedPreferences(CRASH_PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .remove(KEY_LAST_CRASH_TIME_MS)
                    .remove(KEY_LAST_CRASH_THREAD)
                    .remove(KEY_LAST_CRASH_MESSAGE)
                    .remove(KEY_LAST_CRASH_TRACE)
                    .commit()
            }
        }

        @Volatile
        private var sharedCoilHttpClient: okhttp3.OkHttpClient? = null

        private fun getOrCreateCoilHttpClient(context: Context): okhttp3.OkHttpClient {
            sharedCoilHttpClient?.let { return it }
            return synchronized(this) {
                sharedCoilHttpClient?.let { return it }
                val memCfg = DeviceMemoryProfile.of(context)
                val maxReqs = if (memCfg.preferRgb565) 12 else 20
                val client = okhttp3.OkHttpClient.Builder()
                    .dispatcher(okhttp3.Dispatcher().apply {
                        maxRequests = maxReqs
                        maxRequestsPerHost = 6
                    })
                    .connectionPool(okhttp3.ConnectionPool(8, 3, java.util.concurrent.TimeUnit.MINUTES))
                    .connectTimeout(8, java.util.concurrent.TimeUnit.SECONDS)
                    .readTimeout(12, java.util.concurrent.TimeUnit.SECONDS)
                    .followRedirects(true)
                    .followSslRedirects(true)
                    .retryOnConnectionFailure(true)
                    .build()
                sharedCoilHttpClient = client
                client
            }
        }

        internal fun buildSafeImageLoader(context: Context): ImageLoader {
            val ctx = context.applicationContext ?: context
            val memCfg = DeviceMemoryProfile.of(ctx)
            val coilClient = runCatching { getOrCreateCoilHttpClient(ctx) }.getOrNull()
            val diskCache = runCatching {
                DiskCache.Builder()
                    .directory(ctx.cacheDir.resolve("plexo_image_cache"))
                    .maxSizeBytes(memCfg.coilDiskCacheBytes)
                    .build()
            }.getOrNull()

            return runCatching {
                ImageLoader.Builder(ctx)
                    .apply {
                        if (coilClient != null) okHttpClient(coilClient)
                    }
                    .memoryCache {
                        MemoryCache.Builder(ctx)
                            .maxSizePercent(memCfg.coilMemoryPercent)
                            .build()
                    }
                    .apply {
                        if (diskCache != null) diskCache(diskCache)
                    }
                    .allowRgb565(memCfg.preferRgb565)
                    .crossfade(false)
                    .respectCacheHeaders(false)
                    .build()
            }.getOrElse {
                ImageLoader.Builder(ctx)
                    .apply {
                        if (coilClient != null) okHttpClient(coilClient)
                    }
                    .memoryCache {
                        MemoryCache.Builder(ctx)
                            .maxSizePercent(memCfg.coilMemoryPercent)
                            .build()
                    }
                    .allowRgb565(memCfg.preferRgb565)
                    .crossfade(false)
                    .respectCacheHeaders(false)
                    .build()
            }
        }
    }
}
