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
            runCatching {
                val trace = android.util.Log.getStackTraceString(throwable).take(4_000)
                getSharedPreferences(CRASH_PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putLong(KEY_LAST_CRASH_TIME_MS, System.currentTimeMillis())
                    .putString(KEY_LAST_CRASH_THREAD, thread.name)
                    .putString(KEY_LAST_CRASH_MESSAGE, throwable.message ?: throwable.javaClass.name)
                    .putString(KEY_LAST_CRASH_TRACE, trace)
                    .commit()
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    companion object {
        private const val CRASH_PREFS_NAME = "plexo_crash_diag"
        private const val KEY_LAST_CRASH_TIME_MS = "last_crash_time_ms"
        private const val KEY_LAST_CRASH_THREAD = "last_crash_thread"
        private const val KEY_LAST_CRASH_MESSAGE = "last_crash_message"
        private const val KEY_LAST_CRASH_TRACE = "last_crash_trace"

        internal fun buildSafeImageLoader(context: Context): ImageLoader {
            val ctx = context.applicationContext ?: context
            val memCfg = DeviceMemoryProfile.of(ctx)
            val diskCache = runCatching {
                DiskCache.Builder()
                    .directory(ctx.cacheDir.resolve("plexo_image_cache"))
                    .maxSizeBytes(memCfg.coilDiskCacheBytes)
                    .build()
            }.getOrNull()

            return runCatching {
                ImageLoader.Builder(ctx)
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
