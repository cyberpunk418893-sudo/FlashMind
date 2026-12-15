package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class WatermarkConfig(
    val hasCustomCrest: Boolean = false,
    val stampEnabled: Boolean = true,
    val customFooterLabel: String = "",
    val updatedAtMillis: Long = 0L
)

/**
 * Stores and manages a college/department Institution Crest badge picked via the zero-permission
 * Android Photo Picker (PickVisualMedia), plus footer watermark label preferences.
 */
object BrandingWatermarkStore {

    private const val PREFS_NAME = "ayzenix_branding_prefs"
    private const val KEY_STAMP_ENABLED = "stamp_enabled"
    private const val KEY_FOOTER_LABEL = "custom_footer_label"
    private const val KEY_UPDATED_AT = "crest_updated_at"
    private const val CREST_DIR = "branding"
    private const val CREST_FILE = "institution_crest.png"

    private val _config = MutableStateFlow(WatermarkConfig())
    val config: StateFlow<WatermarkConfig> = _config.asStateFlow()

    @Volatile
    private var cachedBitmap: Bitmap? = null

    fun init(context: Context) {
        runCatching {
            val appCtx = context.applicationContext
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val crestFile = getCrestFile(appCtx)
            _config.value = WatermarkConfig(
                hasCustomCrest = crestFile.exists() && crestFile.length() > 0L,
                stampEnabled = prefs.getBoolean(KEY_STAMP_ENABLED, true),
                customFooterLabel = prefs.getString(KEY_FOOTER_LABEL, "").orEmpty(),
                updatedAtMillis = prefs.getLong(KEY_UPDATED_AT, 0L)
            )
        }
    }

    fun getCrestFile(context: Context): File =
        File(File(context.applicationContext.filesDir, CREST_DIR), CREST_FILE)

    fun loadActiveCrestBitmap(context: Context): Bitmap? {
        val cfg = _config.value
        if (!cfg.stampEnabled) return null
        cachedBitmap?.let { if (!it.isRecycled) return it }
        val file = getCrestFile(context)
        if (!file.exists() || file.length() <= 0L) return null
        val decoded = com.example.util.DevicePerformanceProfile.decodeSampledBitmapFromFile(
            file = file,
            reqMaxDim = 280,
            useRgb565 = false
        )
        cachedBitmap = decoded
        return decoded
    }

    fun getActiveCrestPngBytes(context: Context): ByteArray? {
        val cfg = _config.value
        if (!cfg.stampEnabled) return null
        val file = getCrestFile(context)
        if (!file.exists() || file.length() <= 0L) return null
        return runCatching { file.readBytes() }.getOrNull()
    }

    fun resolveFooterWatermark(defaultWatermark: String): String {
        val cfg = _config.value
        return if (cfg.stampEnabled && cfg.customFooterLabel.isNotBlank()) {
            cfg.customFooterLabel.trim()
        } else {
            defaultWatermark
        }
    }

    suspend fun saveCrestFromUri(context: Context, uri: Uri): Result<WatermarkConfig> =
        withContext(Dispatchers.IO) {
            try {
                val appCtx = context.applicationContext
                val decoded = com.example.util.DevicePerformanceProfile.decodeSampledBitmapFromUri(
                    context = appCtx,
                    uri = uri,
                    reqMaxDim = 512
                ) ?: return@withContext Result.failure(IllegalStateException("Could not open selected crest image."))

                val maxDim = 280
                val ratio = minOf(maxDim.toFloat() / decoded.width, maxDim.toFloat() / decoded.height, 1f)
                val targetW = (decoded.width * ratio).toInt().coerceAtLeast(1)
                val targetH = (decoded.height * ratio).toInt().coerceAtLeast(1)
                val scaled = if (targetW != decoded.width || targetH != decoded.height) {
                    Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                        decoded.recycle()
                    }
                } else {
                    decoded
                }

                val dir = File(appCtx.filesDir, CREST_DIR).apply { mkdirs() }
                val outFile = File(dir, CREST_FILE)
                FileOutputStream(outFile).use { fos ->
                    scaled.compress(Bitmap.CompressFormat.PNG, 100, fos)
                }
                cachedBitmap = scaled

                val now = System.currentTimeMillis()
                appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                    .putBoolean(KEY_STAMP_ENABLED, true)
                    .putLong(KEY_UPDATED_AT, now)
                    .apply()

                val updated = _config.value.copy(
                    hasCustomCrest = true,
                    stampEnabled = true,
                    updatedAtMillis = now
                )
                _config.value = updated
                Result.success(updated)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    fun setStampEnabled(context: Context, enabled: Boolean) {
        val appCtx = context.applicationContext
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_STAMP_ENABLED, enabled)
            .apply()
        _config.value = _config.value.copy(stampEnabled = enabled)
    }

    fun setCustomFooterLabel(context: Context, label: String) {
        val clean = label.trim().take(80)
        val appCtx = context.applicationContext
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_FOOTER_LABEL, clean)
            .apply()
        _config.value = _config.value.copy(customFooterLabel = clean)
    }

    fun clearCrest(context: Context) {
        val appCtx = context.applicationContext
        runCatching { getCrestFile(appCtx).delete() }
        cachedBitmap = null
        val now = System.currentTimeMillis()
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putLong(KEY_UPDATED_AT, now)
            .apply()
        _config.value = _config.value.copy(hasCustomCrest = false, updatedAtMillis = now)
    }
}
