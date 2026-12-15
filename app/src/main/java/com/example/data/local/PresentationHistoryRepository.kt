package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.graphics.toArgb
import com.example.model.PresentationDeck
import com.example.model.PresentationLayoutTemplate
import com.example.model.SlideItem
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Date

class PresentationHistoryRepository(
    private val historyDao: PresentationHistoryDao,
    private val appContext: Context? = null
) {
    fun observeHistory(userId: String): Flow<List<PresentationHistoryEntity>> =
        historyDao.observeHistoryByUser(userId)

    suspend fun getOfflineDeck(deckId: String): PresentationDeck? {
        if (deckId.isBlank()) return null
        val entity = historyDao.getByDeckId(deckId) ?: return null
        return toPresentationDeck(entity)
    }

    suspend fun recordDeck(deck: PresentationDeck) {
        if (deck.id.isBlank() || deck.userId.isBlank()) return
        val existing = historyDao.getByDeckId(deck.id)
        val createdMillis = deck.createdAt?.toDate()?.time
            ?: existing?.createdAtMillis
            ?: System.currentTimeMillis()
        val updatedMillis = deck.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
        val serializedSlides = if (deck.slides.isNotEmpty()) {
            serializeSlides(deck.slides)
        } else {
            existing?.slidesJson.orEmpty()
        }
        val thumbFileName = renderAndSaveCoverThumbnail(deck)
            ?: existing?.thumbnailFileName.orEmpty()

        historyDao.upsertHistory(
            PresentationHistoryEntity(
                id = existing?.id ?: 0L,
                deckId = deck.id,
                userId = deck.userId,
                title = deck.topic.trim(),
                studentName = deck.studentName.trim(),
                rollNumber = deck.rollNumber.trim(),
                themeName = deck.resolvedTheme().displayName,
                slideCount = deck.slides.size.coerceAtLeast(deck.slideCount.toInt()),
                createdAtMillis = createdMillis,
                course = deck.course.trim(),
                institution = deck.institution.trim(),
                themeId = deck.resolvedTheme().name,
                photoStyle = deck.resolvedPhotoStyle().name,
                status = deck.resolvedStatus().name,
                joinCode = deck.joinCode.trim(),
                slidesJson = serializedSlides,
                updatedAtMillis = updatedMillis,
                layoutTemplateId = deck.resolvedLayoutTemplate().name,
                thumbnailFileName = thumbFileName,
                lastExportFormat = existing?.lastExportFormat.orEmpty(),
                lastExportedAtMillis = existing?.lastExportedAtMillis ?: 0L
            )
        )
    }

    suspend fun markExported(deckId: String, format: String) {
        if (deckId.isBlank()) return
        historyDao.markExported(
            deckId = deckId,
            format = format.trim().uppercase(),
            exportedAtMillis = System.currentTimeMillis()
        )
    }

    suspend fun syncExistingDecks(decks: List<PresentationDeck>) = withContext(Dispatchers.IO) {
        if (decks.isEmpty()) return@withContext
        for (deck in decks.take(30)) {
            kotlinx.coroutines.yield()
            if (deck.id.isBlank() || deck.userId.isBlank()) continue
            val existing = historyDao.getByDeckId(deck.id)
            if (existing == null) {
                recordDeck(deck)
            } else {
                val updatedMillis = deck.updatedAt?.toDate()?.time ?: existing.updatedAtMillis
                val hasThumbnailFile = existing.thumbnailFileName.isNotBlank() &&
                    appContext?.let { getThumbnailFile(it, existing.thumbnailFileName)?.exists() } == true
                val needsRefresh = existing.title != deck.topic.trim() ||
                    existing.themeId != deck.resolvedTheme().name ||
                    existing.layoutTemplateId != deck.resolvedLayoutTemplate().name ||
                    existing.status != deck.resolvedStatus().name ||
                    existing.joinCode != deck.joinCode.trim() ||
                    existing.slidesJson.isBlank() ||
                    !hasThumbnailFile ||
                    updatedMillis > existing.updatedAtMillis
                if (needsRefresh) {
                    recordDeck(deck)
                }
            }
        }
    }

    suspend fun deleteEntry(id: Long, thumbnailFileName: String = "") {
        historyDao.deleteById(id)
        deleteThumbnailIfPresent(thumbnailFileName)
    }

    suspend fun clearHistory(userId: String) {
        historyDao.clearByUser(userId)
        val ctx = appContext ?: return
        withContext(Dispatchers.IO) {
            runCatching {
                File(ctx.filesDir, THUMBNAIL_DIR).listFiles()?.forEach { it.delete() }
            }
        }
    }

    fun toPresentationDeck(entity: PresentationHistoryEntity): PresentationDeck {
        val slides = deserializeSlides(entity.slidesJson)
        return PresentationDeck(
            id = entity.deckId,
            userId = entity.userId,
            topic = entity.title,
            studentName = entity.studentName,
            rollNumber = entity.rollNumber,
            course = entity.course,
            institution = entity.institution,
            themeId = entity.themeId,
            layoutTemplateId = entity.layoutTemplateId.ifBlank { PresentationLayoutTemplate.AUTO_BALANCED.name },
            photoStyle = entity.photoStyle,
            status = entity.status,
            slideCount = slides.size.coerceAtLeast(entity.slideCount).toLong(),
            slides = slides,
            joinCode = entity.joinCode,
            createdAt = Timestamp(Date(entity.createdAtMillis)),
            updatedAt = Timestamp(Date(entity.updatedAtMillis))
        )
    }

    private suspend fun deleteThumbnailIfPresent(fileName: String) {
        val ctx = appContext ?: return
        if (fileName.isBlank()) return
        withContext(Dispatchers.IO) {
            runCatching { getThumbnailFile(ctx, fileName)?.delete() }
        }
    }

    private suspend fun renderAndSaveCoverThumbnail(deck: PresentationDeck): String? {
        val ctx = appContext ?: return null
        return withContext(Dispatchers.IO) {
            runCatching {
                val width = 480
                val height = 270
                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
                try {
                val canvas = Canvas(bitmap)
                val theme = deck.resolvedTheme()
                val layoutTemplate = deck.resolvedLayoutTemplate()

                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, width.toFloat(), height.toFloat(),
                        theme.backgroundColor.toArgb(),
                        theme.surfaceColor.toArgb(),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

                // Accent left bar & subtle glow geometry
                val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = theme.accentColor.toArgb()
                }
                canvas.drawRect(0f, 0f, 10f, height.toFloat(), accentPaint)

                // Draw Slide 1 photo thumbnail on right third if available
                val coverSlide = deck.slides.firstOrNull()
                val photoName = deck.slides.firstOrNull { it.imageFileName.isNotBlank() }?.imageFileName.orEmpty()
                val photoFile = if (photoName.isNotBlank()) {
                    com.example.data.AiPresentationGenerator.getSlideImageFile(ctx, deck.id, photoName)
                        ?: File(File(ctx.filesDir, "slide_photos"), photoName).takeIf { it.exists() }
                } else null

                val hasPhoto = photoFile != null && photoFile.exists()
                val contentRight = if (hasPhoto) width * 0.60f else width - 26f

                if (hasPhoto && photoFile != null) {
                    val photoBmp = com.example.util.DevicePerformanceProfile.decodeSampledBitmapFromFile(
                        file = photoFile,
                        reqMaxDim = 240,
                        useRgb565 = true
                    )
                    if (photoBmp != null) {
                        try {
                            val targetRect = RectF(width * 0.63f, 22f, width - 18f, height - 22f)
                            val clipPath = android.graphics.Path().apply {
                                addRoundRect(targetRect, 14f, 14f, android.graphics.Path.Direction.CW)
                            }
                            canvas.save()
                            canvas.clipPath(clipPath)
                            canvas.drawBitmap(photoBmp, null, targetRect, Paint(Paint.FILTER_BITMAP_FLAG))
                            canvas.restore()
                        } finally {
                            photoBmp.recycle()
                        }

                        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = theme.accentColor.toArgb()
                            alpha = 140
                            style = Paint.Style.STROKE
                            strokeWidth = 2f
                        }
                        val targetRect = RectF(width * 0.63f, 22f, width - 18f, height - 22f)
                        canvas.drawRoundRect(targetRect, 14f, 14f, borderPaint)
                    }
                } else {
                    // Decorative wireframe card preview on right
                    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = theme.surfaceColor.toArgb()
                    }
                    val cardBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = theme.accentColor.toArgb()
                        alpha = 120
                        style = Paint.Style.STROKE
                        strokeWidth = 2f
                    }
                    val previewCard = RectF(width * 0.66f, 28f, width - 22f, height - 28f)
                    canvas.drawRoundRect(previewCard, 14f, 14f, cardPaint)
                    canvas.drawRoundRect(previewCard, 14f, 14f, cardBorder)
                    val innerBar = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = theme.accentColor.toArgb()
                        alpha = 190
                    }
                    canvas.drawRoundRect(RectF(previewCard.left + 14f, previewCard.top + 18f, previewCard.right - 26f, previewCard.top + 32f), 6f, 6f, innerBar)
                    innerBar.alpha = 85
                    canvas.drawRoundRect(RectF(previewCard.left + 14f, previewCard.top + 48f, previewCard.right - 16f, previewCard.top + 58f), 4f, 4f, innerBar)
                    canvas.drawRoundRect(RectF(previewCard.left + 14f, previewCard.top + 68f, previewCard.right - 34f, previewCard.top + 78f), 4f, 4f, innerBar)
                    canvas.drawRoundRect(RectF(previewCard.left + 14f, previewCard.top + 88f, previewCard.right - 22f, previewCard.top + 98f), 4f, 4f, innerBar)
                }

                // Header badge
                val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = theme.accentColor.toArgb()
                    textSize = 14f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                canvas.drawText(
                    "AYZENIX • ${theme.displayName.uppercase()}",
                    26f,
                    36f,
                    badgePaint
                )

                // Deck title
                val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = theme.titleColor.toArgb()
                    textSize = 24f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                val titleText = coverSlide?.title?.ifBlank { deck.topic } ?: deck.topic.ifBlank { "Untitled Presentation" }
                val maxTextWidth = (contentRight - 26f).coerceAtLeast(160f)
                val lines = wrapText(titleText, titlePaint, maxTextWidth, maxLines = 3)
                var textY = 74f
                lines.forEach { line ->
                    canvas.drawText(line, 26f, textY, titlePaint)
                    textY += 30f
                }

                // Subtitle / first bullet
                val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = theme.bodyColor.toArgb()
                    textSize = 14f
                }
                val subText = coverSlide?.subtitle?.takeIf { it.isNotBlank() }
                    ?: "${deck.slides.size.coerceAtLeast(deck.slideCount.toInt())} Slides • ${layoutTemplate.displayName}"
                val ellipsizedSub = TextUtils.ellipsize(subText, bodyPaint, maxTextWidth, TextUtils.TruncateAt.END).toString()
                canvas.drawText(ellipsizedSub, 26f, (textY + 8f).coerceAtMost(height - 54f), bodyPaint)

                // Footer presenter & template tag
                val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = theme.accentColor.toArgb()
                    textSize = 12f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                val footerText = "${deck.studentName.ifBlank { "Presenter" }} • ${layoutTemplate.displayName}"
                canvas.drawText(
                    TextUtils.ellipsize(footerText, footerPaint, maxTextWidth, TextUtils.TruncateAt.END).toString(),
                    26f,
                    height - 24f,
                    footerPaint
                )

                val thumbDir = File(ctx.filesDir, THUMBNAIL_DIR).apply { mkdirs() }
                val safeDeckId = deck.id.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                val fileName = "thumb_${safeDeckId}.jpg"
                val outFile = File(thumbDir, fileName)
                FileOutputStream(outFile).use { fos ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 84, fos)
                }
                fileName
                } finally {
                    bitmap.recycle()
                }
            }.getOrNull()
        }
    }

    private fun wrapText(text: String, paint: TextPaint, maxWidth: Float, maxLines: Int): List<String> {
        val words = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return listOf("")
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "${current} $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) {
                    lines += current.toString()
                    if (lines.size >= maxLines) break
                }
                current = StringBuilder(word)
            }
        }
        if (lines.size < maxLines && current.isNotEmpty()) {
            lines += current.toString()
        }
        return lines.take(maxLines).mapIndexed { idx, line ->
            if (idx == maxLines - 1 && lines.size == maxLines) {
                TextUtils.ellipsize(line, paint, maxWidth, TextUtils.TruncateAt.END).toString()
            } else {
                line
            }
        }
    }

    companion object {
        private const val THUMBNAIL_DIR = "deck_thumbnails"

        fun getThumbnailFile(context: Context, fileName: String): File? {
            if (fileName.isBlank()) return null
            return File(File(context.filesDir, THUMBNAIL_DIR), fileName)
        }

        fun serializeSlides(slides: List<SlideItem>): String {
            val array = JSONArray()
            slides.forEach { slide ->
                val obj = JSONObject().apply {
                    put("slideNumber", slide.slideNumber)
                    put("title", slide.title)
                    put("subtitle", slide.subtitle)
                    put("layoutType", slide.layoutType)
                    put("highlightMetric", slide.highlightMetric)
                    put("highlightLabel", slide.highlightLabel)
                    put("imagePrompt", slide.imagePrompt)
                    put("imageFileName", slide.imageFileName)
                    put("speakerNotes", slide.speakerNotes)
                    put("bullets", JSONArray(slide.bullets))
                    put("voiceOverFileName", slide.voiceOverFileName)
                    put("aiSyncedAudioFileName", slide.aiSyncedAudioFileName)
                    put("voiceOverDurationMs", slide.voiceOverDurationMs)
                    put("aiSyncedDurationMs", slide.aiSyncedDurationMs)
                    put("syncedTranscript", slide.syncedTranscript)
                    put("syncedCuesJson", slide.syncedCuesJson)
                }
                array.put(obj)
            }
            return array.toString()
        }

        fun deserializeSlides(json: String): List<SlideItem> {
            if (json.isBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(json)
                (0 until arr.length()).map { idx ->
                    val obj = arr.getJSONObject(idx)
                    val bulletsJson = obj.optJSONArray("bullets")
                    val bullets = if (bulletsJson != null) {
                        (0 until bulletsJson.length()).mapNotNull { bIdx ->
                            bulletsJson.optString(bIdx).takeIf { it.isNotBlank() }
                        }
                    } else emptyList()
                    SlideItem(
                        slideNumber = obj.optLong("slideNumber", (idx + 1).toLong()),
                        title = obj.optString("title", ""),
                        subtitle = obj.optString("subtitle", ""),
                        layoutType = obj.optString("layoutType", "SPLIT_PHOTO_RIGHT"),
                        bullets = bullets,
                        highlightMetric = obj.optString("highlightMetric", ""),
                        highlightLabel = obj.optString("highlightLabel", ""),
                        imagePrompt = obj.optString("imagePrompt", ""),
                        imageFileName = obj.optString("imageFileName", ""),
                        speakerNotes = obj.optString("speakerNotes", ""),
                        voiceOverFileName = obj.optString("voiceOverFileName", ""),
                        aiSyncedAudioFileName = obj.optString("aiSyncedAudioFileName", ""),
                        voiceOverDurationMs = obj.optLong("voiceOverDurationMs", 0L),
                        aiSyncedDurationMs = obj.optLong("aiSyncedDurationMs", 0L),
                        syncedTranscript = obj.optString("syncedTranscript", ""),
                        syncedCuesJson = obj.optString("syncedCuesJson", "")
                    )
                }
            }.getOrDefault(emptyList())
        }
    }
}
