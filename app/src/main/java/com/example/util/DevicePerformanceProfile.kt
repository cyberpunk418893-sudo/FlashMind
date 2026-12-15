package com.example.util

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import java.io.File

/**
 * Lightweight hardware capability & memory-safe bitmap decoding helpers tailored for 4 GB RAM devices.
 */
object DevicePerformanceProfile {

    @Volatile
    private var cachedIsLowRamTier: Boolean? = null

    fun isLowRamTier(context: Context): Boolean {
        cachedIsLowRamTier?.let { return it }
        val result = runCatching {
            val am = context.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                ?: return@runCatching false
            if (am.isLowRamDevice || am.memoryClass <= 256) {
                return@runCatching true
            }
            val memInfo = ActivityManager.MemoryInfo()
            am.getMemoryInfo(memInfo)
            // Treat <= 4.5 GB physical RAM devices as low-RAM tier for lean shaders & caches
            memInfo.totalMem in 1L..4_800_000_000L
        }.getOrDefault(false)
        cachedIsLowRamTier = result
        return result
    }

    fun calculateInSampleSize(
        outWidth: Int,
        outHeight: Int,
        reqMaxDim: Int
    ): Int {
        if (outWidth <= 0 || outHeight <= 0 || reqMaxDim <= 0) return 1
        var inSampleSize = 1
        val maxDim = maxOf(outWidth, outHeight)
        while ((maxDim / inSampleSize) > reqMaxDim * 1.5f) {
            inSampleSize *= 2
        }
        return inSampleSize.coerceAtLeast(1)
    }

    fun decodeSampledBitmapFromFile(
        file: File?,
        reqMaxDim: Int,
        useRgb565: Boolean = true
    ): Bitmap? {
        if (file == null || !file.exists() || file.length() <= 0L) return null
        return decodeSampledBitmapFromPath(file.absolutePath, reqMaxDim, useRgb565)
    }

    fun decodeSampledBitmapFromPath(
        path: String,
        reqMaxDim: Int,
        useRgb565: Boolean = true
    ): Bitmap? {
        if (path.isBlank()) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            val opts = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, reqMaxDim)
                inPreferredConfig = if (useRgb565) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
                inMutable = false
            }
            BitmapFactory.decodeFile(path, opts)
        }.getOrNull()
    }

    fun decodeSampledBitmapFromResource(
        resources: Resources,
        resId: Int,
        reqMaxDim: Int,
        useRgb565: Boolean = false
    ): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(resources, resId, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            val opts = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, reqMaxDim)
                inPreferredConfig = if (useRgb565) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeResource(resources, resId, opts)
        }.getOrNull()
    }

    fun decodeSampledBitmapFromUri(
        context: Context,
        uri: Uri,
        reqMaxDim: Int
    ): Bitmap? {
        return runCatching {
            val resolver = context.applicationContext.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            val opts = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, reqMaxDim)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            }
        }.getOrNull()
    }

    fun isAndroid13OrAbove(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
