package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.model.DeckExamNotesResult
import com.example.model.PresentationDeck
import com.example.model.SlideItem
import com.example.model.SlideLayoutType
import com.example.model.SlideThemeId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Renders a widescreen (16:9, 1280x720) multi-page PDF presentation using Android's native
 * PdfDocument API, matching the deck's color theme, student Name & Roll Number, realistic photos,
 * structured bullets, and footer watermark.
 */
object PdfExporter {

    private const val PAGE_WIDTH = 1280
    private const val PAGE_HEIGHT = 720

    suspend fun downloadDeckToPdf(
        context: Context,
        deck: PresentationDeck,
        watermarkFooter: String,
        onProgress: (currentStep: Int, totalSteps: Int, statusMessage: String) -> Unit = { _, _, _ -> }
    ): PptxExporter.ExportResult {
        val slidesCount = deck.slides.size.coerceAtLeast(1)
        val totalSteps = slidesCount + 2
        val (outFile, _) = exportDeckToPdf(
            context = context,
            deck = deck,
            watermarkFooter = watermarkFooter,
            totalStepsOverride = totalSteps,
            onProgress = onProgress
        )
        onProgress(slidesCount + 2, totalSteps, "Saving .pdf file to Downloads/AYZENIX...")
        return PptxExporter.saveFileToDownloadsOrFallback(context, outFile, PptxExporter.MIME_PDF)
    }

    suspend fun exportDeckToPdf(
        context: Context,
        deck: PresentationDeck,
        watermarkFooter: String,
        totalStepsOverride: Int? = null,
        onProgress: (currentStep: Int, totalSteps: Int, statusMessage: String) -> Unit = { _, _, _ -> }
    ): Pair<File, Uri> = withContext(Dispatchers.IO) {
        val exportDir = File(context.filesDir, "exports")
        if (!exportDir.exists()) exportDir.mkdirs()

        val outFile = File(exportDir, PptxExporter.buildSafeFileName(deck, "pdf"))
        val theme = deck.resolvedTheme()
        val slides = deck.slides.ifEmpty {
            listOf(
                SlideItem(
                    slideNumber = 1L,
                    title = deck.topic,
                    subtitle = "Presented by ${deck.studentName}",
                    layoutType = SlideLayoutType.COVER.name
                )
            )
        }
        val totalSteps = totalStepsOverride ?: (slides.size + 1)

        val crestBitmap = BrandingWatermarkStore.loadActiveCrestBitmap(context)
        val resolvedWatermark = BrandingWatermarkStore.resolveFooterWatermark(watermarkFooter)
        val pdf = PdfDocument()
        try {
            slides.forEachIndexed { idx, slide ->
                val shortTitle = slide.title.ifBlank { "Slide ${idx + 1}" }.take(34)
                onProgress(idx + 1, totalSteps, "Rendering PDF page ${idx + 1} of ${slides.size}: $shortTitle")
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, idx + 1).create()
                val page = pdf.startPage(pageInfo)
                val photoBitmap = AiPresentationGenerator
                    .getSlideImageFile(context, deck.id, slide.imageFileName)
                    ?.let { file ->
                        com.example.util.DevicePerformanceProfile.decodeSampledBitmapFromFile(
                            file = file,
                            reqMaxDim = 1024,
                            useRgb565 = true
                        )
                    }

                try {
                    drawSlidePage(
                        canvas = page.canvas,
                        deck = deck,
                        slide = slide,
                        slideIdx = idx + 1,
                        totalSlides = slides.size,
                        theme = theme,
                        photo = photoBitmap,
                        crestBitmap = crestBitmap,
                        watermarkFooter = resolvedWatermark
                    )
                } finally {
                    photoBitmap?.recycle()
                    pdf.finishPage(page)
                }
            }

            onProgress(slides.size + 1, totalSteps, "Writing PDF document...")
            FileOutputStream(outFile).use { fos ->
                pdf.writeTo(fos)
            }
        } finally {
            pdf.close()
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
        Pair(outFile, uri)
    }

    private fun parseHex(hex: String, fallback: Int = Color.BLACK): Int =
        runCatching { Color.parseColor("#$hex") }.getOrDefault(fallback)

    private fun drawSlidePage(
        canvas: Canvas,
        deck: PresentationDeck,
        slide: SlideItem,
        slideIdx: Int,
        totalSlides: Int,
        theme: SlideThemeId,
        photo: Bitmap?,
        crestBitmap: Bitmap?,
        watermarkFooter: String
    ) {
        val bgColor = parseHex(theme.bgHex)
        val surfaceColor = parseHex(theme.surfaceHex)
        val accentColor = parseHex(theme.accentHex)
        val titleColor = parseHex(theme.titleHex)
        val bodyColor = parseHex(theme.bodyHex)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        fillPaint.color = bgColor
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), fillPaint)

        when (slide.resolvedLayout()) {
            SlideLayoutType.COVER -> {
                // Right photo or placeholder card
                val photoRect = RectF(670f, 48f, 1230f, 620f)
                drawPhotoOrSurface(canvas, photo, photoRect, surfaceColor, 22f)

                // Accent pill
                fillPaint.color = accentColor
                canvas.drawRoundRect(RectF(72f, 88f, 198f, 98f), 5f, 5f, fillPaint)

                // Institution / Course badge
                val topLabel = listOf(deck.institution, deck.course)
                    .filter { it.isNotBlank() }
                    .joinToString("  •  ")
                    .ifBlank { watermarkFooter.ifBlank { "Academic Presentation" } }
                    .uppercase()
                drawWrappedText(
                    canvas = canvas,
                    text = topLabel,
                    x = 72f,
                    y = 114f,
                    width = 560,
                    textSize = 16f,
                    color = accentColor,
                    bold = true,
                    maxLines = 2
                )

                // Cover title
                drawWrappedText(
                    canvas = canvas,
                    text = slide.title.ifBlank { deck.topic },
                    x = 72f,
                    y = 174f,
                    width = 560,
                    textSize = 40f,
                    color = titleColor,
                    bold = true,
                    maxLines = 4
                )

                if (slide.subtitle.isNotBlank()) {
                    drawWrappedText(
                        canvas = canvas,
                        text = slide.subtitle,
                        x = 72f,
                        y = 384f,
                        width = 560,
                        textSize = 19f,
                        color = bodyColor,
                        bold = false,
                        maxLines = 3
                    )
                }

                // Presenter Name & Roll card
                fillPaint.color = surfaceColor
                canvas.drawRoundRect(RectF(72f, 504f, 628f, 620f), 16f, 16f, fillPaint)
                fillPaint.color = accentColor
                canvas.drawRoundRect(RectF(72f, 504f, 84f, 620f), 6f, 6f, fillPaint)

                drawWrappedText(
                    canvas = canvas,
                    text = "Presented by: ${deck.studentName}\nRoll Number: ${deck.rollNumber}",
                    x = 104f,
                    y = 528f,
                    width = 500,
                    textSize = 20f,
                    color = titleColor,
                    bold = true,
                    maxLines = 3
                )
            }

            SlideLayoutType.CLOSING -> {
                if (photo != null) {
                    drawPhotoOrSurface(canvas, photo, RectF(72f, 118f, 568f, 588f), surfaceColor, 20f)
                } else {
                    drawPhotoOrSurface(canvas, null, RectF(72f, 118f, 568f, 588f), surfaceColor, 20f)
                }

                fillPaint.color = surfaceColor
                canvas.drawRoundRect(RectF(604f, 118f, 1208f, 588f), 20f, 20f, fillPaint)
                fillPaint.color = accentColor
                canvas.drawRoundRect(RectF(604f, 118f, 730f, 128f), 5f, 5f, fillPaint)

                drawWrappedText(
                    canvas = canvas,
                    text = slide.title.ifBlank { "Thank You" },
                    x = 636f,
                    y = 152f,
                    width = 540,
                    textSize = 38f,
                    color = titleColor,
                    bold = true,
                    maxLines = 2
                )

                val closingLines = (slide.bullets.take(3) + listOf(
                    "",
                    "Presenter: ${deck.studentName}  |  Roll No: ${deck.rollNumber}",
                    listOf(deck.course, deck.institution).filter { it.isNotBlank() }.joinToString(" • ")
                )).filter { it.isNotBlank() }.joinToString("\n\n")

                drawWrappedText(
                    canvas = canvas,
                    text = closingLines,
                    x = 636f,
                    y = 250f,
                    width = 540,
                    textSize = 18f,
                    color = bodyColor,
                    bold = false,
                    maxLines = 10
                )
            }

            SlideLayoutType.SPLIT_PHOTO_LEFT -> {
                fillPaint.color = accentColor
                canvas.drawRoundRect(RectF(72f, 48f, 168f, 56f), 4f, 4f, fillPaint)
                drawWrappedText(
                    canvas = canvas,
                    text = slide.title,
                    x = 72f,
                    y = 66f,
                    width = 1136,
                    textSize = 30f,
                    color = titleColor,
                    bold = true,
                    maxLines = 2
                )

                drawPhotoOrSurface(canvas, photo, RectF(72f, 160f, 624f, 610f), surfaceColor, 20f)

                fillPaint.color = surfaceColor
                canvas.drawRoundRect(RectF(656f, 160f, 1208f, 610f), 20f, 20f, fillPaint)

                val bodyContent = buildString {
                    if (slide.subtitle.isNotBlank()) {
                        append(slide.subtitle)
                        append("\n\n")
                    }
                    slide.bullets.forEach { bullet ->
                        append("•  ").append(bullet).append("\n\n")
                    }
                }.trim()
                drawWrappedText(
                    canvas = canvas,
                    text = bodyContent,
                    x = 684f,
                    y = 190f,
                    width = 496,
                    textSize = 19f,
                    color = bodyColor,
                    bold = false,
                    maxLines = 14
                )
            }

            SlideLayoutType.METRICS_HIGHLIGHT -> {
                fillPaint.color = accentColor
                canvas.drawRoundRect(RectF(72f, 48f, 168f, 56f), 4f, 4f, fillPaint)
                drawWrappedText(
                    canvas = canvas,
                    text = slide.title,
                    x = 72f,
                    y = 66f,
                    width = 1136,
                    textSize = 30f,
                    color = titleColor,
                    bold = true,
                    maxLines = 2
                )

                // Metric highlight card
                fillPaint.color = surfaceColor
                canvas.drawRoundRect(RectF(72f, 158f, 620f, 336f), 18f, 18f, fillPaint)
                fillPaint.color = accentColor
                canvas.drawRoundRect(RectF(72f, 158f, 84f, 336f), 6f, 6f, fillPaint)

                drawWrappedText(
                    canvas = canvas,
                    text = slide.highlightMetric.ifBlank { "100%" },
                    x = 104f,
                    y = 176f,
                    width = 490,
                    textSize = 46f,
                    color = accentColor,
                    bold = true,
                    maxLines = 1
                )
                drawWrappedText(
                    canvas = canvas,
                    text = slide.highlightLabel.ifBlank { slide.subtitle },
                    x = 104f,
                    y = 258f,
                    width = 490,
                    textSize = 18f,
                    color = titleColor,
                    bold = true,
                    maxLines = 2
                )

                val bullets = slide.bullets.joinToString("\n\n") { "•  $it" }
                drawWrappedText(
                    canvas = canvas,
                    text = bullets,
                    x = 72f,
                    y = 362f,
                    width = 548,
                    textSize = 18f,
                    color = bodyColor,
                    bold = false,
                    maxLines = 10
                )

                drawPhotoOrSurface(canvas, photo, RectF(652f, 158f, 1208f, 610f), surfaceColor, 20f)
            }

            SlideLayoutType.COMPARISON -> {
                fillPaint.color = accentColor
                canvas.drawRoundRect(RectF(72f, 48f, 168f, 56f), 4f, 4f, fillPaint)
                drawWrappedText(
                    canvas = canvas,
                    text = slide.title,
                    x = 72f,
                    y = 66f,
                    width = 1136,
                    textSize = 30f,
                    color = titleColor,
                    bold = true,
                    maxLines = 2
                )

                val leftBullets = slide.bullets.take(2)
                val rightBullets = slide.bullets.drop(2).take(2).ifEmpty { leftBullets }

                fillPaint.color = surfaceColor
                canvas.drawRoundRect(RectF(72f, 160f, 392f, 610f), 18f, 18f, fillPaint)
                drawWrappedText(
                    canvas = canvas,
                    text = "KEY ASPECTS",
                    x = 96f,
                    y = 186f,
                    width = 272,
                    textSize = 15f,
                    color = accentColor,
                    bold = true,
                    maxLines = 1
                )
                drawWrappedText(
                    canvas = canvas,
                    text = leftBullets.joinToString("\n\n") { "•  $it" },
                    x = 96f,
                    y = 224f,
                    width = 272,
                    textSize = 17f,
                    color = bodyColor,
                    bold = false,
                    maxLines = 12
                )

                fillPaint.color = surfaceColor
                canvas.drawRoundRect(RectF(416f, 160f, 736f, 610f), 18f, 18f, fillPaint)
                drawWrappedText(
                    canvas = canvas,
                    text = "IMPACT & OUTLOOK",
                    x = 440f,
                    y = 186f,
                    width = 272,
                    textSize = 15f,
                    color = accentColor,
                    bold = true,
                    maxLines = 1
                )
                drawWrappedText(
                    canvas = canvas,
                    text = rightBullets.joinToString("\n\n") { "•  $it" },
                    x = 440f,
                    y = 224f,
                    width = 272,
                    textSize = 17f,
                    color = bodyColor,
                    bold = false,
                    maxLines = 12
                )

                drawPhotoOrSurface(canvas, photo, RectF(760f, 160f, 1208f, 610f), surfaceColor, 20f)
            }

            SlideLayoutType.FULL_HERO_PHOTO -> {
                drawPhotoOrSurface(canvas, photo, RectF(48f, 48f, 1232f, 622f), surfaceColor, 24f)

                val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.argb(
                        220,
                        android.graphics.Color.red(bgColor),
                        android.graphics.Color.green(bgColor),
                        android.graphics.Color.blue(bgColor)
                    )
                }
                canvas.drawRoundRect(RectF(48f, 48f, 790f, 622f), 24f, 24f, scrimPaint)

                fillPaint.color = accentColor
                canvas.drawRoundRect(RectF(84f, 92f, 184f, 100f), 4f, 4f, fillPaint)
                drawWrappedText(
                    canvas = canvas,
                    text = slide.title,
                    x = 84f,
                    y = 114f,
                    width = 660,
                    textSize = 36f,
                    color = titleColor,
                    bold = true,
                    maxLines = 2
                )
                if (slide.subtitle.isNotBlank()) {
                    drawWrappedText(
                        canvas = canvas,
                        text = slide.subtitle,
                        x = 84f,
                        y = 220f,
                        width = 660,
                        textSize = 18f,
                        color = accentColor,
                        bold = true,
                        maxLines = 1
                    )
                }
                drawWrappedText(
                    canvas = canvas,
                    text = slide.bullets.take(3).joinToString("\n\n") { "•  $it" },
                    x = 84f,
                    y = 272f,
                    width = 660,
                    textSize = 19f,
                    color = bodyColor,
                    bold = false,
                    maxLines = 10
                )
            }

            else -> {
                fillPaint.color = accentColor
                canvas.drawRoundRect(RectF(72f, 48f, 168f, 56f), 4f, 4f, fillPaint)
                drawWrappedText(
                    canvas = canvas,
                    text = slide.title,
                    x = 72f,
                    y = 66f,
                    width = 1136,
                    textSize = 30f,
                    color = titleColor,
                    bold = true,
                    maxLines = 2
                )

                fillPaint.color = surfaceColor
                canvas.drawRoundRect(RectF(72f, 160f, 624f, 610f), 20f, 20f, fillPaint)

                val bodyContent = buildString {
                    if (slide.subtitle.isNotBlank()) {
                        append(slide.subtitle)
                        append("\n\n")
                    }
                    slide.bullets.forEach { bullet ->
                        append("•  ").append(bullet).append("\n\n")
                    }
                }.trim()
                drawWrappedText(
                    canvas = canvas,
                    text = bodyContent,
                    x = 100f,
                    y = 190f,
                    width = 496,
                    textSize = 19f,
                    color = bodyColor,
                    bold = false,
                    maxLines = 14
                )

                drawPhotoOrSurface(canvas, photo, RectF(656f, 160f, 1208f, 610f), surfaceColor, 20f)
            }
        }

        // Footer bar across every page + optional Institution Crest watermark
        val textStartX = if (crestBitmap != null && !crestBitmap.isRecycled) {
            val crestRect = RectF(72f, 650f, 114f, 692f)
            drawPhotoOrSurface(canvas, crestBitmap, crestRect, surfaceColor, 8f)
            126f
        } else {
            72f
        }
        val footerText = "${deck.studentName}  •  Roll No: ${deck.rollNumber}  •  $watermarkFooter    |    $slideIdx / $totalSlides"
        drawWrappedText(
            canvas = canvas,
            text = footerText,
            x = textStartX,
            y = 664f,
            width = (1208 - textStartX.toInt()).coerceAtLeast(400),
            textSize = 13f,
            color = bodyColor,
            bold = false,
            maxLines = 1
        )
    }

    private fun drawPhotoOrSurface(
        canvas: Canvas,
        bitmap: Bitmap?,
        dest: RectF,
        fallbackColor: Int,
        cornerRadius: Float
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        if (bitmap == null || bitmap.width <= 0 || bitmap.height <= 0) {
            paint.color = fallbackColor
            canvas.drawRoundRect(dest, cornerRadius, cornerRadius, paint)
            return
        }

        val path = Path().apply {
            addRoundRect(dest, cornerRadius, cornerRadius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(path)

        // Center-crop source bitmap into dest rect
        val srcRatio = bitmap.width.toFloat() / bitmap.height.toFloat()
        val dstRatio = dest.width() / dest.height()
        val srcRect = if (srcRatio > dstRatio) {
            val cropW = (bitmap.height * dstRatio).toInt().coerceAtLeast(1)
            val left = ((bitmap.width - cropW) / 2).coerceAtLeast(0)
            Rect(left, 0, (left + cropW).coerceAtMost(bitmap.width), bitmap.height)
        } else {
            val cropH = (bitmap.width / dstRatio).toInt().coerceAtLeast(1)
            val top = ((bitmap.height - cropH) / 2).coerceAtLeast(0)
            Rect(0, top, bitmap.width, (top + cropH).coerceAtMost(bitmap.height))
        }
        canvas.drawBitmap(bitmap, srcRect, dest, paint)
        canvas.restore()
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        width: Int,
        textSize: Float,
        color: Int,
        bold: Boolean,
        maxLines: Int
    ) {
        if (text.isBlank()) return
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.textSize = textSize
            this.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, textPaint, width.coerceAtLeast(40))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(4f, 1.12f)
            .setMaxLines(maxLines)
            .build()

        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    suspend fun downloadExamNotesPdf(
        context: Context,
        deck: PresentationDeck,
        examNotes: DeckExamNotesResult,
        watermarkFooter: String
    ): PptxExporter.ExportResult {
        val (outFile, _) = exportExamNotesPdf(context, deck, examNotes, watermarkFooter)
        return PptxExporter.saveFileToDownloadsOrFallback(context, outFile, PptxExporter.MIME_PDF)
    }

    suspend fun exportExamNotesPdf(
        context: Context,
        deck: PresentationDeck,
        examNotes: DeckExamNotesResult,
        watermarkFooter: String
    ): Pair<File, Uri> = withContext(Dispatchers.IO) {
        val exportDir = File(context.filesDir, "exports")
        if (!exportDir.exists()) exportDir.mkdirs()

        val baseName = PptxExporter.buildSafeFileName(deck, "pdf").removeSuffix(".pdf")
        val outFile = File(exportDir, "${baseName}_ExamNotes.pdf")
        val pageW = 595
        val pageH = 842
        val margin = 42f
        val contentWidth = (pageW - margin * 2).toInt()
        val resolvedWatermark = BrandingWatermarkStore.resolveFooterWatermark(watermarkFooter)

        val pdf = PdfDocument()
        try {
            var pageNum = 1
            var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
            var canvas = page.canvas
            var cursorY = 44f

            fun drawPageBackgroundAndFooter(c: Canvas, num: Int) {
                val bg = Paint().apply { color = Color.parseColor("#F8FAFC"); style = Paint.Style.FILL }
                c.drawRect(0f, 0f, pageW.toFloat(), pageH.toFloat(), bg)
                val footPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#64748B")
                    textSize = 10f
                }
                c.drawText("$resolvedWatermark • Page $num", margin, pageH - 22f, footPaint)
            }

            fun ensureSpace(neededHeight: Float) {
                if (cursorY + neededHeight > pageH - 48f) {
                    pdf.finishPage(page)
                    pageNum += 1
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
                    canvas = page.canvas
                    drawPageBackgroundAndFooter(canvas, pageNum)
                    cursorY = 44f
                }
            }

            drawPageBackgroundAndFooter(canvas, pageNum)

            // Futuristic Header Banner
            val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0A1328")
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(RectF(margin, cursorY, pageW - margin, cursorY + 86f), 14f, 14f, bannerPaint)
            drawWrappedText(
                canvas = canvas,
                text = examNotes.examTitle.ifBlank { deck.topic },
                x = margin + 16f,
                y = cursorY + 14f,
                width = contentWidth - 32,
                textSize = 17f,
                color = Color.WHITE,
                bold = true,
                maxLines = 2
            )
            drawWrappedText(
                canvas = canvas,
                text = "EXAM REVISION NOTES • ${deck.studentName} (Roll: ${deck.rollNumber.ifBlank { "N/A" }})",
                x = margin + 16f,
                y = cursorY + 58f,
                width = contentWidth - 32,
                textSize = 10.5f,
                color = Color.parseColor("#38BDF8"),
                bold = true,
                maxLines = 1
            )
            cursorY += 102f

            fun drawMeasuredBlock(text: String, textSize: Float, color: Int, bold: Boolean, indent: Float = 0f, gap: Float = 6f) {
                if (text.isBlank()) return
                val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = color
                    this.textSize = textSize
                    this.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                }
                val layout = StaticLayout.Builder
                    .obtain(text, 0, text.length, tp, (contentWidth - indent.toInt()).coerceAtLeast(80))
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(3f, 1.15f)
                    .build()
                ensureSpace(layout.height + gap)
                canvas.save()
                canvas.translate(margin + indent, cursorY)
                layout.draw(canvas)
                canvas.restore()
                cursorY += layout.height + gap
            }

            if (examNotes.cheatSheetSummary.isNotBlank()) {
                drawMeasuredBlock("QUICK OVERVIEW", 11f, Color.parseColor("#0284C7"), true, gap = 4f)
                drawMeasuredBlock(examNotes.cheatSheetSummary, 11.5f, Color.parseColor("#1E293B"), false, gap = 12f)
            }

            examNotes.topicSections.forEachIndexed { idx, sec ->
                drawMeasuredBlock("${idx + 1}. ${sec.heading}", 13f, Color.parseColor("#0F172A"), true, gap = 5f)
                sec.keyBullets.forEach { b ->
                    drawMeasuredBlock("• $b", 11f, Color.parseColor("#334155"), false, indent = 12f, gap = 4f)
                }
                cursorY += 6f
            }

            if (examNotes.probableQuestions.isNotEmpty()) {
                drawMeasuredBlock("PROBABLE EXAM & VIVA QUESTIONS", 12f, Color.parseColor("#7C3AED"), true, gap = 6f)
                examNotes.probableQuestions.forEachIndexed { qIdx, q ->
                    drawMeasuredBlock("Q${qIdx + 1}: $q", 11f, Color.parseColor("#1E293B"), false, indent = 8f, gap = 5f)
                }
            }

            pdf.finishPage(page)
            FileOutputStream(outFile).use { fos -> pdf.writeTo(fos) }
        } finally {
            pdf.close()
        }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        outFile to uri
    }
}
