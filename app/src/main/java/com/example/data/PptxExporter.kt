package com.example.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.model.PresentationDeck
import com.example.model.SlideItem
import com.example.model.SlideLayoutType
import com.example.model.SlideThemeId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Generates an authentic widescreen (16:9) PowerPoint .pptx (Office Open XML) archive
 * embedding the deck's theme colors, student Name & Roll Number cover/footer, structured
 * typography, and realistic JPEG photos.
 */
object PptxExporter {

    const val MIME_PPTX = "application/vnd.openxmlformats-officedocument.presentationml.presentation"
    const val MIME_PDF = "application/pdf"

    private const val SLIDE_WIDTH_EMU = 12192000L  // 13.333 inches (16:9)
    private const val SLIDE_HEIGHT_EMU = 6858000L  // 7.5 inches

    data class ExportResult(
        val fileName: String,
        val uri: Uri,
        val savedToDownloads: Boolean,
        val localFile: File
    )

    fun buildSafeFileName(deck: PresentationDeck, extension: String): String {
        val safeTopic = deck.topic
            .replace(Regex("[^a-zA-Z0-9]+"), "_")
            .trim('_')
            .take(32)
            .ifBlank { "Presentation" }
        val safeRoll = deck.rollNumber
            .replace(Regex("[^a-zA-Z0-9]+"), "_")
            .trim('_')
            .take(16)
            .ifBlank { "Deck" }
        return "${safeTopic}_${safeRoll}.$extension"
    }

    suspend fun downloadDeckToPptx(
        context: Context,
        deck: PresentationDeck,
        watermarkFooter: String,
        onProgress: (currentStep: Int, totalSteps: Int, statusMessage: String) -> Unit = { _, _, _ -> }
    ): ExportResult {
        val slidesCount = deck.slides.size.coerceAtLeast(1)
        val totalSteps = slidesCount + 3
        val (outFile, _) = exportDeckToPptx(
            context = context,
            deck = deck,
            watermarkFooter = watermarkFooter,
            totalStepsOverride = totalSteps,
            onProgress = onProgress
        )
        onProgress(slidesCount + 3, totalSteps, "Saving .pptx file to Downloads/AYZENIX...")
        return saveFileToDownloadsOrFallback(context, outFile, MIME_PPTX)
    }

    suspend fun saveFileToDownloadsOrFallback(
        context: Context,
        sourceFile: File,
        mimeType: String
    ): ExportResult = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, sourceFile.name)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/AYZENIX")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val insertedUri = resolver.insert(collection, values)
            if (insertedUri != null) {
                try {
                    resolver.openOutputStream(insertedUri)?.use { out ->
                        sourceFile.inputStream().use { input ->
                            input.copyTo(out)
                        }
                    } ?: error("Unable to open Downloads stream.")
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(insertedUri, values, null, null)
                    return@withContext ExportResult(
                        fileName = sourceFile.name,
                        uri = insertedUri,
                        savedToDownloads = true,
                        localFile = sourceFile
                    )
                } catch (e: Exception) {
                    runCatching { resolver.delete(insertedUri, null, null) }
                    throw e
                }
            }
        }

        val fallbackUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            sourceFile
        )
        ExportResult(
            fileName = sourceFile.name,
            uri = fallbackUri,
            savedToDownloads = false,
            localFile = sourceFile
        )
    }

    suspend fun copyFileToSafUri(
        context: Context,
        sourceFile: File,
        destUri: Uri
    ) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(destUri)?.use { out ->
            sourceFile.inputStream().use { input ->
                input.copyTo(out)
            }
        } ?: error("Could not open destination file for writing.")
    }

    suspend fun exportDeckToPptx(
        context: Context,
        deck: PresentationDeck,
        watermarkFooter: String,
        totalStepsOverride: Int? = null,
        onProgress: (currentStep: Int, totalSteps: Int, statusMessage: String) -> Unit = { _, _, _ -> }
    ): Pair<File, Uri> = withContext(Dispatchers.IO) {
        val exportDir = File(context.filesDir, "exports")
        if (!exportDir.exists()) exportDir.mkdirs()

        val outFile = File(exportDir, buildSafeFileName(deck, "pptx"))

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
        val totalSteps = totalStepsOverride ?: (slides.size + 2)
        onProgress(1, totalSteps, "Preparing 16:9 PowerPoint theme & master slides...")

        // Collect valid local image files per slide index (1-based)
        val slideImageFiles = mutableMapOf<Int, File>()
        slides.forEachIndexed { idx, slide ->
            val file = AiPresentationGenerator.getSlideImageFile(context, deck.id, slide.imageFileName)
            if (file != null) {
                slideImageFiles[idx + 1] = file
            }
        }

        val crestPngBytes = BrandingWatermarkStore.getActiveCrestPngBytes(context)
        val hasCrest = crestPngBytes != null && crestPngBytes.isNotEmpty()
        val resolvedWatermark = BrandingWatermarkStore.resolveFooterWatermark(watermarkFooter)

        ZipOutputStream(FileOutputStream(outFile)).use { zip ->
            writeEntry(
                zip,
                "[Content_Types].xml",
                buildContentTypes(slides.size, slideImageFiles.isNotEmpty(), hasCrest)
            )
            writeEntry(zip, "_rels/.rels", buildRootRels())
            writeEntry(zip, "ppt/presentation.xml", buildPresentationXml(slides.size))
            writeEntry(zip, "ppt/_rels/presentation.xml.rels", buildPresentationRels(slides.size))
            writeEntry(zip, "ppt/theme/theme1.xml", buildThemeXml(theme))
            writeEntry(zip, "ppt/slideMasters/slideMaster1.xml", buildSlideMasterXml(theme))
            writeEntry(zip, "ppt/slideMasters/_rels/slideMaster1.xml.rels", buildSlideMasterRels())
            writeEntry(zip, "ppt/slideLayouts/slideLayout1.xml", buildSlideLayoutXml())
            writeEntry(zip, "ppt/slideLayouts/_rels/slideLayout1.xml.rels", buildSlideLayoutRels())

            if (hasCrest && crestPngBytes != null) {
                zip.putNextEntry(ZipEntry("ppt/media/crest.png"))
                zip.write(crestPngBytes)
                zip.closeEntry()
            }

            // Embed JPEG photo & write XML per slide with live step reporting
            slides.forEachIndexed { idx, slide ->
                val slideIdx = idx + 1
                val shortTitle = slide.title.ifBlank { "Slide $slideIdx" }.take(34)
                onProgress(
                    slideIdx + 1,
                    totalSteps,
                    "Packaging Slide $slideIdx of ${slides.size}: $shortTitle"
                )
                val imgFile = slideImageFiles[slideIdx]
                val hasImg = imgFile != null
                if (imgFile != null) {
                    zip.putNextEntry(ZipEntry("ppt/media/image$slideIdx.jpg"))
                    imgFile.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
                writeEntry(
                    zip,
                    "ppt/slides/_rels/slide$slideIdx.xml.rels",
                    buildSlideRels(slideIdx, hasImg, hasCrest)
                )
                writeEntry(
                    zip,
                    "ppt/slides/slide$slideIdx.xml",
                    buildSlideXml(
                        deck = deck,
                        slide = slide,
                        slideIdx = slideIdx,
                        totalSlides = slides.size,
                        theme = theme,
                        hasImage = hasImg,
                        hasCrest = hasCrest,
                        watermarkFooter = resolvedWatermark
                    )
                )
            }

            onProgress(slides.size + 2, totalSteps, "Finalizing Office Open XML (.pptx) package...")
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
        Pair(outFile, uri)
    }

    private fun writeEntry(zip: ZipOutputStream, path: String, content: String) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun esc(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun buildContentTypes(slideCount: Int, hasImages: Boolean, hasCrest: Boolean): String = buildString {
        appendLine("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        appendLine("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        appendLine("""  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        appendLine("""  <Default Extension="xml" ContentType="application/xml"/>""")
        if (hasImages) {
            appendLine("""  <Default Extension="jpg" ContentType="image/jpeg"/>""")
        }
        if (hasCrest) {
            appendLine("""  <Default Extension="png" ContentType="image/png"/>""")
        }
        appendLine("""  <Override PartName="/ppt/presentation.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.presentation.main+xml"/>""")
        appendLine("""  <Override PartName="/ppt/slideMasters/slideMaster1.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slideMaster+xml"/>""")
        appendLine("""  <Override PartName="/ppt/slideLayouts/slideLayout1.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slideLayout+xml"/>""")
        appendLine("""  <Override PartName="/ppt/theme/theme1.xml" ContentType="application/vnd.openxmlformats-officedocument.theme+xml"/>""")
        for (i in 1..slideCount) {
            appendLine("""  <Override PartName="/ppt/slides/slide$i.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slide+xml"/>""")
        }
        appendLine("""</Types>""")
    }

    private fun buildRootRels(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="ppt/presentation.xml"/>
</Relationships>"""

    private fun buildPresentationXml(slideCount: Int): String = buildString {
        appendLine("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        appendLine("""<p:presentation xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" saveSubsetFonts="1">""")
        appendLine("""  <p:sldMasterIdLst><p:sldMasterId id="2147483648" r:id="rId1"/></p:sldMasterIdLst>""")
        appendLine("""  <p:sldIdLst>""")
        for (i in 1..slideCount) {
            val sldId = 255 + i
            val rId = i + 1
            appendLine("""    <p:sldId id="$sldId" r:id="rId$rId"/>""")
        }
        appendLine("""  </p:sldIdLst>""")
        appendLine("""  <p:sldSz cx="$SLIDE_WIDTH_EMU" cy="$SLIDE_HEIGHT_EMU"/>""")
        appendLine("""  <p:notesSz cx="6858000" cy="9144000"/>""")
        appendLine("""</p:presentation>""")
    }

    private fun buildPresentationRels(slideCount: Int): String = buildString {
        appendLine("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        appendLine("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        appendLine("""  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideMaster" Target="slideMasters/slideMaster1.xml"/>""")
        for (i in 1..slideCount) {
            val rId = i + 1
            appendLine("""  <Relationship Id="rId$rId" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slide" Target="slides/slide$i.xml"/>""")
        }
        val themeRId = slideCount + 2
        appendLine("""  <Relationship Id="rId$themeRId" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/theme" Target="theme/theme1.xml"/>""")
        appendLine("""</Relationships>""")
    }

    private fun buildThemeXml(theme: SlideThemeId): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<a:theme xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" name="SlideCraftTheme">
  <a:themeElements>
    <a:clrScheme name="SlideCraftColors">
      <a:dk1><a:srgbClr val="${theme.titleHex}"/></a:dk1>
      <a:lt1><a:srgbClr val="${theme.bgHex}"/></a:lt1>
      <a:dk2><a:srgbClr val="${theme.bodyHex}"/></a:dk2>
      <a:lt2><a:srgbClr val="${theme.surfaceHex}"/></a:lt2>
      <a:accent1><a:srgbClr val="${theme.accentHex}"/></a:accent1>
      <a:accent2><a:srgbClr val="38BDF8"/></a:accent2>
      <a:accent3><a:srgbClr val="10B981"/></a:accent3>
      <a:accent4><a:srgbClr val="F59E0B"/></a:accent4>
      <a:accent5><a:srgbClr val="818CF8"/></a:accent5>
      <a:accent6><a:srgbClr val="F43F5E"/></a:accent6>
      <a:hlink><a:srgbClr val="${theme.accentHex}"/></a:hlink>
      <a:folHlink><a:srgbClr val="${theme.accentHex}"/></a:folHlink>
    </a:clrScheme>
    <a:fontScheme name="SlideCraftFonts">
      <a:majorFont><a:latin typeface="Calibri"/><a:ea typeface=""/><a:cs typeface=""/></a:majorFont>
      <a:minorFont><a:latin typeface="Calibri"/><a:ea typeface=""/><a:cs typeface=""/></a:minorFont>
    </a:fontScheme>
    <a:fmtScheme name="Office">
      <a:fillStyleLst><a:solidFill><a:schemeClr val="phClr"/></a:solidFill><a:solidFill><a:schemeClr val="phClr"/></a:solidFill><a:solidFill><a:schemeClr val="phClr"/></a:solidFill></a:fillStyleLst>
      <a:lnStyleLst><a:ln w="9525"><a:solidFill><a:schemeClr val="phClr"/></a:solidFill></a:ln><a:ln w="12700"><a:solidFill><a:schemeClr val="phClr"/></a:solidFill></a:ln><a:ln w="19050"><a:solidFill><a:schemeClr val="phClr"/></a:solidFill></a:ln></a:lnStyleLst>
      <a:effectStyleLst><a:effectStyle><a:effectLst/></a:effectStyle><a:effectStyle><a:effectLst/></a:effectStyle><a:effectStyle><a:effectLst/></a:effectStyle></a:effectStyleLst>
      <a:bgFillStyleLst><a:solidFill><a:schemeClr val="phClr"/></a:solidFill><a:solidFill><a:schemeClr val="phClr"/></a:solidFill><a:solidFill><a:schemeClr val="phClr"/></a:solidFill></a:bgFillStyleLst>
    </a:fmtScheme>
  </a:themeElements>
</a:theme>"""

    private fun buildSlideMasterXml(theme: SlideThemeId): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sldMaster xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
  <p:cSld>
    <p:bg><p:bgPr><a:solidFill><a:srgbClr val="${theme.bgHex}"/></a:solidFill><a:effectLst/></p:bgPr></p:bg>
    <p:spTree>
      <p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>
      <p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/><a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr>
    </p:spTree>
  </p:cSld>
  <p:clrMap bg1="lt1" tx1="dk1" bg2="lt2" tx2="dk2" accent1="accent1" accent2="accent2" accent3="accent3" accent4="accent4" accent5="accent5" accent6="accent6" hlink="hlink" folHlink="folHlink"/>
  <p:sldLayoutIdLst><p:sldLayoutId id="2147483649" r:id="rId1"/></p:sldLayoutIdLst>
</p:sldMaster>"""

    private fun buildSlideMasterRels(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideLayout" Target="../slideLayouts/slideLayout1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/theme" Target="../theme/theme1.xml"/>
</Relationships>"""

    private fun buildSlideLayoutXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sldLayout xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" type="blank" preserve="1">
  <p:cSld name="Blank">
    <p:spTree>
      <p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>
      <p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/><a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr>
    </p:spTree>
  </p:cSld>
</p:sldLayout>"""

    private fun buildSlideLayoutRels(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideMaster" Target="../slideMasters/slideMaster1.xml"/>
</Relationships>"""

    private fun buildSlideRels(slideIdx: Int, hasImage: Boolean, hasCrest: Boolean): String = buildString {
        appendLine("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        appendLine("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        appendLine("""  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideLayout" Target="../slideLayouts/slideLayout1.xml"/>""")
        if (hasImage) {
            appendLine("""  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="../media/image$slideIdx.jpg"/>""")
        }
        if (hasCrest) {
            appendLine("""  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="../media/crest.png"/>""")
        }
        appendLine("""</Relationships>""")
    }

    private fun buildSlideXml(
        deck: PresentationDeck,
        slide: SlideItem,
        slideIdx: Int,
        totalSlides: Int,
        theme: SlideThemeId,
        hasImage: Boolean,
        hasCrest: Boolean,
        watermarkFooter: String
    ): String {
        val layout = slide.resolvedLayout()
        val shapes = StringBuilder()
        var nextId = 2

        // Background color shape
        shapes.append(
            rectShape(
                id = nextId++,
                x = 0L, y = 0L, cx = SLIDE_WIDTH_EMU, cy = SLIDE_HEIGHT_EMU,
                fillHex = theme.bgHex
            )
        )

        when (layout) {
            SlideLayoutType.COVER -> {
                // Left editorial content + Right full-height photo panel
                if (hasImage) {
                    shapes.append(
                        pictureShape(
                            id = nextId++,
                            rId = "rId2",
                            x = 6400000L, y = 457200L, cx = 5334000L, cy = 5943600L
                        )
                    )
                } else {
                    shapes.append(
                        rectShape(
                            id = nextId++,
                            x = 6400000L, y = 457200L, cx = 5334000L, cy = 5943600L,
                            fillHex = theme.surfaceHex
                        )
                    )
                }

                // Accent bar
                shapes.append(rectShape(nextId++, 685800L, 914400L, 1200000L, 91440L, theme.accentHex))

                // Institution / Course badge
                val topLabel = listOf(deck.institution, deck.course)
                    .filter { it.isNotBlank() }
                    .joinToString("  •  ")
                    .ifBlank { watermarkFooter.ifBlank { "Academic Presentation" } }
                shapes.append(
                    textBox(
                        id = nextId++,
                        x = 685800L, y = 1150000L, cx = 5400000L, cy = 420000L,
                        lines = listOf(topLabel.uppercase()),
                        fontSizePt = 13, bold = true, colorHex = theme.accentHex
                    )
                )

                // Topic / Slide Title
                shapes.append(
                    textBox(
                        id = nextId++,
                        x = 685800L, y = 1650000L, cx = 5450000L, cy = 2200000L,
                        lines = listOf(slide.title.ifBlank { deck.topic }),
                        fontSizePt = 36, bold = true, colorHex = theme.titleHex
                    )
                )

                // Subtitle
                if (slide.subtitle.isNotBlank()) {
                    shapes.append(
                        textBox(
                            id = nextId++,
                            x = 685800L, y = 3750000L, cx = 5400000L, cy = 900000L,
                            lines = listOf(slide.subtitle),
                            fontSizePt = 16, bold = false, colorHex = theme.bodyHex
                        )
                    )
                }

                // Presenter Identity Card (Name & Roll Number)
                shapes.append(rectShape(nextId++, 685800L, 4950000L, 5350000L, 1300000L, theme.surfaceHex))
                shapes.append(rectShape(nextId++, 685800L, 4950000L, 90000L, 1300000L, theme.accentHex))
                shapes.append(
                    textBox(
                        id = nextId++,
                        x = 900000L, y = 5080000L, cx = 4900000L, cy = 1050000L,
                        lines = listOf(
                            "Presented by: ${deck.studentName}",
                            "Roll Number: ${deck.rollNumber}"
                        ),
                        fontSizePt = 16, bold = true, colorHex = theme.titleHex
                    )
                )
            }

            SlideLayoutType.CLOSING -> {
                if (hasImage) {
                    shapes.append(pictureShape(nextId++, "rId2", 685800L, 1200000L, 4800000L, 4400000L))
                }
                shapes.append(rectShape(nextId++, 5850000L, 1200000L, 5650000L, 4400000L, theme.surfaceHex))
                shapes.append(rectShape(nextId++, 5850000L, 1200000L, 1200000L, 80000L, theme.accentHex))
                shapes.append(
                    textBox(
                        id = nextId++,
                        x = 6150000L, y = 1480000L, cx = 5000000L, cy = 900000L,
                        lines = listOf(slide.title.ifBlank { "Thank You" }),
                        fontSizePt = 34, bold = true, colorHex = theme.titleHex
                    )
                )
                val closingLines = (slide.bullets.take(3) + listOf(
                    "",
                    "Presenter: ${deck.studentName}  |  Roll No: ${deck.rollNumber}",
                    listOf(deck.course, deck.institution).filter { it.isNotBlank() }.joinToString(" • ")
                )).filter { it.isNotBlank() }
                shapes.append(
                    textBox(
                        id = nextId++,
                        x = 6150000L, y = 2450000L, cx = 5000000L, cy = 2850000L,
                        lines = closingLines,
                        fontSizePt = 15, bold = false, colorHex = theme.bodyHex
                    )
                )
            }

            SlideLayoutType.SPLIT_PHOTO_LEFT -> {
                // Top accent strip
                shapes.append(rectShape(nextId++, 685800L, 457200L, 900000L, 70000L, theme.accentHex))
                shapes.append(
                    textBox(
                        id = nextId++,
                        x = 685800L, y = 620000L, cx = 10800000L, cy = 700000L,
                        lines = listOf(slide.title),
                        fontSizePt = 28, bold = true, colorHex = theme.titleHex
                    )
                )
                if (hasImage) {
                    shapes.append(pictureShape(nextId++, "rId2", 685800L, 1550000L, 5300000L, 4300000L))
                } else {
                    shapes.append(rectShape(nextId++, 685800L, 1550000L, 5300000L, 4300000L, theme.surfaceHex))
                }
                shapes.append(rectShape(nextId++, 6300000L, 1550000L, 5200000L, 4300000L, theme.surfaceHex))
                val contentLines = buildList {
                    if (slide.subtitle.isNotBlank()) add(slide.subtitle)
                    slide.bullets.forEach { add("•  $it") }
                }
                shapes.append(
                    textBox(
                        id = nextId++,
                        x = 6550000L, y = 1780000L, cx = 4700000L, cy = 3850000L,
                        lines = contentLines,
                        fontSizePt = 16, bold = false, colorHex = theme.bodyHex
                    )
                )
            }

            SlideLayoutType.METRICS_HIGHLIGHT -> {
                shapes.append(rectShape(nextId++, 685800L, 457200L, 900000L, 70000L, theme.accentHex))
                shapes.append(
                    textBox(
                        id = nextId++,
                        x = 685800L, y = 620000L, cx = 10800000L, cy = 700000L,
                        lines = listOf(slide.title),
                        fontSizePt = 28, bold = true, colorHex = theme.titleHex
                    )
                )
                // Metric callout card
                shapes.append(rectShape(nextId++, 685800L, 1500000L, 5200000L, 1650000L, theme.surfaceHex))
                shapes.append(rectShape(nextId++, 685800L, 1500000L, 100000L, 1650000L, theme.accentHex))
                shapes.append(
                    textBox(
                        id = nextId++,
                        x = 920000L, y = 1650000L, cx = 4700000L, cy = 780000L,
                        lines = listOf(slide.highlightMetric.ifBlank { "100%" }),
                        fontSizePt = 40, bold = true, colorHex = theme.accentHex
                    )
                )
                shapes.append(
                    textBox(
                        id = nextId++,
                        x = 920000L, y = 2450000L, cx = 4700000L, cy = 550000L,
                        lines = listOf(slide.highlightLabel.ifBlank { slide.subtitle }),
                        fontSizePt = 15, bold = true, colorHex = theme.titleHex
                    )
                )
                // Bullets below metric card
                shapes.append(
                    textBox(
                        id = nextId++,
                        x = 685800L, y = 3400000L, cx = 5200000L, cy = 2500000L,
                        lines = slide.bullets.map { "•  $it" },
                        fontSizePt = 15, bold = false, colorHex = theme.bodyHex
                    )
                )
                if (hasImage) {
                    shapes.append(pictureShape(nextId++, "rId2", 6200000L, 1500000L, 5300000L, 4350000L))
                }
            }

            else -> {
                // SPLIT_PHOTO_RIGHT, FULL_HERO_PHOTO, COMPARISON
                shapes.append(rectShape(nextId++, 685800L, 457200L, 900000L, 70000L, theme.accentHex))
                shapes.append(
                    textBox(
                        id = nextId++,
                        x = 685800L, y = 620000L, cx = 10800000L, cy = 700000L,
                        lines = listOf(slide.title),
                        fontSizePt = 28, bold = true, colorHex = theme.titleHex
                    )
                )
                shapes.append(rectShape(nextId++, 685800L, 1550000L, 5200000L, 4300000L, theme.surfaceHex))
                val contentLines = buildList {
                    if (slide.subtitle.isNotBlank()) add(slide.subtitle)
                    slide.bullets.forEach { add("•  $it") }
                }
                shapes.append(
                    textBox(
                        id = nextId++,
                        x = 920000L, y = 1780000L, cx = 4750000L, cy = 3850000L,
                        lines = contentLines,
                        fontSizePt = 16, bold = false, colorHex = theme.bodyHex
                    )
                )
                if (hasImage) {
                    shapes.append(pictureShape(nextId++, "rId2", 6200000L, 1550000L, 5300000L, 4300000L))
                } else {
                    shapes.append(rectShape(nextId++, 6200000L, 1550000L, 5300000L, 4300000L, theme.surfaceHex))
                }
            }
        }

        // Consistent footer on all slides + optional Institution Crest PNG badge
        val footerTextX = if (hasCrest) {
            shapes.append(
                pictureShape(
                    id = nextId++,
                    rId = "rId3",
                    x = 685800L, y = 6310000L, cx = 380000L, cy = 380000L
                )
            )
            1140000L
        } else {
            685800L
        }
        val footerText = "${deck.studentName}  •  Roll No: ${deck.rollNumber}  •  $watermarkFooter    |    $slideIdx / $totalSlides"
        shapes.append(
            textBox(
                id = nextId++,
                x = footerTextX, y = 6350000L, cx = SLIDE_WIDTH_EMU - footerTextX - 500000L, cy = 350000L,
                lines = listOf(footerText),
                fontSizePt = 10, bold = false, colorHex = theme.bodyHex
            )
        )

        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sld xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
  <p:cSld>
    <p:spTree>
      <p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>
      <p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/><a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr>
      $shapes
    </p:spTree>
  </p:cSld>
  <p:clrMapOvr><a:masterClrMapping/></p:clrMapOvr>
</p:sld>"""
    }

    private fun rectShape(
        id: Int,
        x: Long,
        y: Long,
        cx: Long,
        cy: Long,
        fillHex: String
    ): String = """
      <p:sp>
        <p:nvSpPr><p:cNvPr id="$id" name="Rect $id"/><p:cNvSpPr/><p:nvPr/></p:nvSpPr>
        <p:spPr>
          <a:xfrm><a:off x="$x" y="$y"/><a:ext cx="$cx" cy="$cy"/></a:xfrm>
          <a:prstGeom prst="rect"><a:avLst/></a:prstGeom>
          <a:solidFill><a:srgbClr val="$fillHex"/></a:solidFill>
          <a:ln><a:noFill/></a:ln>
        </p:spPr>
      </p:sp>"""

    private fun textBox(
        id: Int,
        x: Long,
        y: Long,
        cx: Long,
        cy: Long,
        lines: List<String>,
        fontSizePt: Int,
        bold: Boolean,
        colorHex: String
    ): String {
        val sz = fontSizePt * 100
        val bAttr = if (bold) " b=\"1\"" else ""
        val paragraphs = lines.joinToString("\n") { line ->
            """<a:p><a:pPr marL="0" indent="0"/><a:r><a:rPr lang="en-US" sz="$sz"$bAttr dirty="0"><a:solidFill><a:srgbClr val="$colorHex"/></a:solidFill></a:rPr><a:t>${esc(line)}</a:t></a:r></a:p>"""
        }
        return """
      <p:sp>
        <p:nvSpPr><p:cNvPr id="$id" name="TextBox $id"/><p:cNvSpPr txBox="1"/><p:nvPr/></p:nvSpPr>
        <p:spPr>
          <a:xfrm><a:off x="$x" y="$y"/><a:ext cx="$cx" cy="$cy"/></a:xfrm>
          <a:prstGeom prst="rect"><a:avLst/></a:prstGeom>
          <a:noFill/>
        </p:spPr>
        <p:txBody>
          <a:bodyPr wrap="square" lIns="91440" tIns="45720" rIns="91440" bIns="45720"/>
          <a:lstStyle/>
          $paragraphs
        </p:txBody>
      </p:sp>"""
    }

    private fun pictureShape(
        id: Int,
        rId: String,
        x: Long,
        y: Long,
        cx: Long,
        cy: Long
    ): String = """
      <p:pic>
        <p:nvPicPr>
          <p:cNvPr id="$id" name="SlidePhoto $id"/>
          <p:cNvPicPr><a:picLocks noChangeAspect="1"/></p:cNvPicPr>
          <p:nvPr/>
        </p:nvPicPr>
        <p:blipFill>
          <a:blip r:embed="$rId"/>
          <a:stretch><a:fillRect/></a:stretch>
        </p:blipFill>
        <p:spPr>
          <a:xfrm><a:off x="$x" y="$y"/><a:ext cx="$cx" cy="$cy"/></a:xfrm>
          <a:prstGeom prst="roundRect"><a:avLst><a:gd name="adj" fmla="val 3500"/></a:avLst></a:prstGeom>
        </p:spPr>
      </p:pic>"""
}
