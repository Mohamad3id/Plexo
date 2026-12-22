package com.example.util

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap

enum class MemoryTier {
    LOW,
    MID,
    HIGH,
}

data class DeviceMemoryConfig(
    val tier: MemoryTier,
    val isLowRamDevice: Boolean,
    val memoryClassMb: Int,
    val coilMemoryPercent: Double,
    val coilDiskCacheBytes: Long,
    val posterDecodeWidthPx: Int,
    val posterDecodeHeightPx: Int,
    val heroDecodeWidthPx: Int,
    val heroDecodeHeightPx: Int,
    val maxModeCatalogCacheEntries: Int,
    val maxMetadataCacheEntries: Int,
    val maxEpgEntries: Int,
    val preferRgb565: Boolean,
    val preferInexactPrecision: Boolean,
)

object DeviceMemoryProfile {
    @Volatile
    private var cachedConfig: DeviceMemoryConfig? = null

    fun tierFor(isLowRamDevice: Boolean, memoryClassMb: Int): MemoryTier = when {
        isLowRamDevice || memoryClassMb <= 192 -> MemoryTier.LOW
        memoryClassMb <= 320 -> MemoryTier.MID
        else -> MemoryTier.HIGH
    }

    fun configFor(isLowRamDevice: Boolean, memoryClassMb: Int): DeviceMemoryConfig {
        val tier = tierFor(isLowRamDevice, memoryClassMb)
        return when (tier) {
            MemoryTier.LOW -> DeviceMemoryConfig(
                tier = tier,
                isLowRamDevice = isLowRamDevice,
                memoryClassMb = memoryClassMb,
                coilMemoryPercent = 0.06,
                coilDiskCacheBytes = 24L * 1024L * 1024L,
                posterDecodeWidthPx = 220,
                posterDecodeHeightPx = 320,
                heroDecodeWidthPx = 720,
                heroDecodeHeightPx = 405,
                maxModeCatalogCacheEntries = 1,
                maxMetadataCacheEntries = 80,
                maxEpgEntries = 150,
                preferRgb565 = true,
                preferInexactPrecision = true,
            )
            MemoryTier.MID -> DeviceMemoryConfig(
                tier = tier,
                isLowRamDevice = isLowRamDevice,
                memoryClassMb = memoryClassMb,
                coilMemoryPercent = 0.10,
                coilDiskCacheBytes = 48L * 1024L * 1024L,
                posterDecodeWidthPx = 300,
                posterDecodeHeightPx = 440,
                heroDecodeWidthPx = 960,
                heroDecodeHeightPx = 540,
                maxModeCatalogCacheEntries = 2,
                maxMetadataCacheEntries = 200,
                maxEpgEntries = 350,
                preferRgb565 = true,
                preferInexactPrecision = true,
            )
            MemoryTier.HIGH -> DeviceMemoryConfig(
                tier = tier,
                isLowRamDevice = isLowRamDevice,
                memoryClassMb = memoryClassMb,
                coilMemoryPercent = 0.14,
                coilDiskCacheBytes = 64L * 1024L * 1024L,
                posterDecodeWidthPx = 380,
                posterDecodeHeightPx = 560,
                heroDecodeWidthPx = 1280,
                heroDecodeHeightPx = 720,
                maxModeCatalogCacheEntries = 3,
                maxMetadataCacheEntries = 400,
                maxEpgEntries = 700,
                preferRgb565 = true,
                preferInexactPrecision = false,
            )
        }
    }

    fun of(context: Context): DeviceMemoryConfig {
        cachedConfig?.let { return it }
        val appCtx = context.applicationContext ?: context
        val am = runCatching {
            appCtx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        }.getOrNull()
        val isLowRam = am?.isLowRamDevice == true
        val memoryClassMb = am?.memoryClass ?: 256
        return configFor(isLowRam, memoryClassMb).also { cachedConfig = it }
    }

    fun isLowRam(context: Context): Boolean = of(context).tier == MemoryTier.LOW

    fun bitmapConfig(context: Context): Bitmap.Config =
        if (of(context).preferRgb565) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
}
