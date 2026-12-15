package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import java.io.File
import java.io.FileOutputStream

/**
 * Spec-compliant ISO/IEC 18004 Byte-mode QR Code encoder (Error Correction Level M, Versions 1..6)
 * with zero third-party dependency overhead. Renders crisp scannable QR bitmaps and branded share cards.
 */
object QrCodeGenerator {

    private data class VersionSpec(
        val version: Int,
        val size: Int,
        val totalCodewords: Int,
        val ecCodewordsPerBlock: Int,
        val blocks: Int,
        val alignmentCenters: IntArray
    )

    // Level M specs for QR versions 1..6
    private val VERSION_SPECS = listOf(
        VersionSpec(1, 21, 26, 10, 1, intArrayOf()),
        VersionSpec(2, 25, 44, 16, 1, intArrayOf(6, 18)),
        VersionSpec(3, 29, 70, 26, 1, intArrayOf(6, 22)),
        VersionSpec(4, 33, 100, 18, 2, intArrayOf(6, 26)),
        VersionSpec(5, 37, 134, 24, 2, intArrayOf(6, 30)),
        VersionSpec(6, 41, 172, 16, 4, intArrayOf(6, 34))
    )

    private val GF_EXP = IntArray(512)
    private val GF_LOG = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            GF_EXP[i] = x
            GF_LOG[x] = i
            x = x shl 1
            if (x and 0x100 != 0) {
                x = x xor 0x11D
            }
        }
        for (i in 255 until 512) {
            GF_EXP[i] = GF_EXP[i - 255]
        }
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return GF_EXP[GF_LOG[a] + GF_LOG[b]]
    }

    private fun rsGeneratorPoly(degree: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until degree) {
            val next = IntArray(poly.size + 1)
            val factor = GF_EXP[i]
            for (j in poly.indices) {
                next[j] = next[j] xor poly[j]
                next[j + 1] = next[j + 1] xor gfMul(poly[j], factor)
            }
            poly = next
        }
        return poly
    }

    private fun computeEcc(data: ByteArray, ecCount: Int): ByteArray {
        val gen = rsGeneratorPoly(ecCount)
        val res = IntArray(data.size + ecCount)
        for (i in data.indices) {
            res[i] = data[i].toInt() and 0xFF
        }
        for (i in data.indices) {
            val coef = res[i]
            if (coef != 0) {
                for (j in gen.indices) {
                    res[i + j] = res[i + j] xor gfMul(gen[j], coef)
                }
            }
        }
        return ByteArray(ecCount) { idx -> res[data.size + idx].toByte() }
    }

    /**
     * Generates a square boolean matrix (true = dark module, false = light module)
     * conforming to ISO/IEC 18004 Byte mode at Error Correction Level M.
     */
    fun encodeMatrix(payload: String): Array<BooleanArray> {
        val dataBytes = payload.toByteArray(Charsets.UTF_8)
        val spec = VERSION_SPECS.firstOrNull { spec ->
            val dataCodewords = spec.totalCodewords - spec.ecCodewordsPerBlock * spec.blocks
            val maxBytes = dataCodewords - 2 // mode (4b) + len (8b) + terminator (4b) = 2 bytes
            dataBytes.size <= maxBytes
        } ?: error("Payload too long (${dataBytes.size} bytes) for QR Version 1..6")

        val dataCodewords = spec.totalCodewords - spec.ecCodewordsPerBlock * spec.blocks
        val bits = ArrayList<Int>(dataCodewords * 8)

        fun pushBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) {
                bits.add((value ushr i) and 1)
            }
        }

        // Byte mode indicator 0100 + 8-bit character count (versions 1..9)
        pushBits(0b0100, 4)
        pushBits(dataBytes.size, 8)
        for (b in dataBytes) {
            pushBits(b.toInt() and 0xFF, 8)
        }

        val totalDataBits = dataCodewords * 8
        val terminatorBits = minOf(4, totalDataBits - bits.size)
        pushBits(0, terminatorBits)
        while (bits.size % 8 != 0) {
            bits.add(0)
        }
        var padByteIdx = 0
        while (bits.size < totalDataBits) {
            pushBits(if (padByteIdx % 2 == 0) 0xEC else 0x11, 8)
            padByteIdx++
        }

        val fullData = ByteArray(dataCodewords) { idx ->
            var v = 0
            for (b in 0 until 8) {
                v = (v shl 1) or bits[idx * 8 + b]
            }
            v.toByte()
        }

        // Split into RS blocks (all level M versions 1..6 have equal block sizes)
        val blockDataSize = dataCodewords / spec.blocks
        val dataBlocks = Array(spec.blocks) { blk ->
            fullData.copyOfRange(blk * blockDataSize, (blk + 1) * blockDataSize)
        }
        val eccBlocks = Array(spec.blocks) { blk ->
            computeEcc(dataBlocks[blk], spec.ecCodewordsPerBlock)
        }

        val interleaved = ArrayList<Byte>(spec.totalCodewords)
        for (i in 0 until blockDataSize) {
            for (blk in 0 until spec.blocks) interleaved.add(dataBlocks[blk][i])
        }
        for (i in 0 until spec.ecCodewordsPerBlock) {
            for (blk in 0 until spec.blocks) interleaved.add(eccBlocks[blk][i])
        }

        val size = spec.size
        val modules = Array(size) { BooleanArray(size) }
        val isFunction = Array(size) { BooleanArray(size) }

        fun setFunction(x: Int, y: Int, dark: Boolean) {
            if (x in 0 until size && y in 0 until size) {
                modules[y][x] = dark
                isFunction[y][x] = true
            }
        }

        fun drawFinder(cx: Int, cy: Int) {
            for (dy in -4..4) {
                for (dx in -4..4) {
                    val x = cx + dx
                    val y = cy + dy
                    if (x in 0 until size && y in 0 until size) {
                        val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                        val dark = dist != 2 && dist != 4
                        setFunction(x, y, dark)
                    }
                }
            }
        }

        fun drawAlignment(cx: Int, cy: Int) {
            for (dy in -2..2) {
                for (dx in -2..2) {
                    val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                    setFunction(cx + dx, cy + dy, dist != 1)
                }
            }
        }

        // Finder patterns + separators
        drawFinder(3, 3)
        drawFinder(size - 4, 3)
        drawFinder(3, size - 4)

        // Alignment patterns
        val centers = spec.alignmentCenters
        for (i in centers.indices) {
            for (j in centers.indices) {
                if ((i == 0 && j == 0) ||
                    (i == 0 && j == centers.lastIndex) ||
                    (i == centers.lastIndex && j == 0)
                ) continue
                drawAlignment(centers[i], centers[j])
            }
        }

        // Timing patterns
        for (i in 8 until size - 8) {
            val dark = (i % 2 == 0)
            setFunction(i, 6, dark)
            setFunction(6, i, dark)
        }

        // Dark module & reserve format info strips
        setFunction(8, size - 8, true)
        for (i in 0..8) {
            if (!isFunction[8][i]) setFunction(i, 8, false)
            if (!isFunction[i][8]) setFunction(8, i, false)
        }
        for (i in 0..7) {
            if (!isFunction[8][size - 1 - i]) setFunction(size - 1 - i, 8, false)
            if (!isFunction[size - 1 - i][8]) setFunction(8, size - 1 - i, false)
        }

        // Place data bits in zigzag vertical column pairs
        var bitIdx = 0
        val totalBits = interleaved.size * 8
        var rightCol = size - 1
        while (rightCol >= 1) {
            if (rightCol == 6) rightCol-- // Skip vertical timing strip
            for (vert in 0 until size) {
                val upward = ((rightCol + 1) and 2) == 0
                val y = if (upward) size - 1 - vert else vert
                for (j in 0 until 2) {
                    val x = rightCol - j
                    if (!isFunction[y][x]) {
                        var dark = false
                        if (bitIdx < totalBits) {
                            val b = interleaved[bitIdx ushr 3].toInt() and 0xFF
                            dark = ((b ushr (7 - (bitIdx and 7))) and 1) == 1
                            bitIdx++
                        }
                        modules[y][x] = dark
                    }
                }
            }
            rightCol -= 2
        }

        // Evaluate masks 0..7 & pick lowest penalty
        var bestMask = 0
        var lowestPenalty = Int.MAX_VALUE
        for (mask in 0..7) {
            val candidate = applyMaskAndFormat(modules, isFunction, mask)
            val penalty = computePenalty(candidate)
            if (penalty < lowestPenalty) {
                lowestPenalty = penalty
                bestMask = mask
            }
        }
        return applyMaskAndFormat(modules, isFunction, bestMask)
    }

    private fun applyMaskAndFormat(
        base: Array<BooleanArray>,
        isFunction: Array<BooleanArray>,
        mask: Int
    ): Array<BooleanArray> {
        val size = base.size
        val out = Array(size) { y -> BooleanArray(size) { x -> base[y][x] } }
        for (y in 0 until size) {
            for (x in 0 until size) {
                if (!isFunction[y][x]) {
                    val flip = when (mask) {
                        0 -> (x + y) % 2 == 0
                        1 -> y % 2 == 0
                        2 -> x % 3 == 0
                        3 -> (x + y) % 3 == 0
                        4 -> ((y / 2) + (x / 3)) % 2 == 0
                        5 -> ((x * y) % 2) + ((x * y) % 3) == 0
                        6 -> (((x * y) % 2) + ((x * y) % 3)) % 2 == 0
                        else -> (((x + y) % 2) + ((x * y) % 3)) % 2 == 0
                    }
                    if (flip) out[y][x] = !out[y][x]
                }
            }
        }

        // Level M format indicator is 00 (bits 0..1), 3-bit mask (0..7) -> 5-bit data
        val data = (0b00 shl 3) or mask
        var rem = data
        for (i in 0 until 10) {
            rem = (rem shl 1) xor (((rem ushr 9) and 1) * 0x537)
        }
        val formatBits = ((data shl 10) or rem) xor 0x5412

        // Place format bits in both copies (MSB bit 14 -> LSB bit 0)
        for (i in 0..5) {
            val bit = ((formatBits ushr i) and 1) == 1
            out[8][i] = bit
        }
        out[8][7] = ((formatBits ushr 6) and 1) == 1
        out[8][8] = ((formatBits ushr 7) and 1) == 1
        out[7][8] = ((formatBits ushr 8) and 1) == 1
        for (i in 9..14) {
            out[14 - i][8] = ((formatBits ushr i) and 1) == 1
        }
        for (i in 0..7) {
            out[size - 1 - i][8] = ((formatBits ushr i) and 1) == 1
        }
        for (i in 8..14) {
            out[8][size - 15 + i] = ((formatBits ushr i) and 1) == 1
        }
        out[size - 8][8] = true
        return out
    }

    private fun computePenalty(m: Array<BooleanArray>): Int {
        val n = m.size
        var penalty = 0
        // Horizontal and vertical runs >= 5
        for (y in 0 until n) {
            var runLen = 1
            var prev = m[y][0]
            for (x in 1 until n) {
                if (m[y][x] == prev) {
                    runLen++
                } else {
                    if (runLen >= 5) penalty += 3 + (runLen - 5)
                    prev = m[y][x]
                    runLen = 1
                }
            }
            if (runLen >= 5) penalty += 3 + (runLen - 5)
        }
        for (x in 0 until n) {
            var runLen = 1
            var prev = m[0][x]
            for (y in 1 until n) {
                if (m[y][x] == prev) {
                    runLen++
                } else {
                    if (runLen >= 5) penalty += 3 + (runLen - 5)
                    prev = m[y][x]
                    runLen = 1
                }
            }
            if (runLen >= 5) penalty += 3 + (runLen - 5)
        }
        // 2x2 blocks
        for (y in 0 until n - 1) {
            for (x in 0 until n - 1) {
                val c = m[y][x]
                if (m[y][x + 1] == c && m[y + 1][x] == c && m[y + 1][x + 1] == c) {
                    penalty += 3
                }
            }
        }
        return penalty
    }

    fun createQrBitmap(
        payload: String,
        sizePx: Int = 640,
        quietModules: Int = 3,
        darkColor: Int = Color.parseColor("#060913"),
        lightColor: Int = Color.WHITE
    ): Bitmap {
        val matrix = encodeMatrix(payload)
        val totalModules = matrix.size + quietModules * 2
        val modulePx = (sizePx / totalModules).coerceAtLeast(4)
        val outSize = totalModules * modulePx

        val bitmap = Bitmap.createBitmap(outSize, outSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(lightColor)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkColor
            style = Paint.Style.FILL
        }
        for (y in matrix.indices) {
            for (x in matrix[y].indices) {
                if (matrix[y][x]) {
                    val left = ((x + quietModules) * modulePx).toFloat()
                    val top = ((y + quietModules) * modulePx).toFloat()
                    canvas.drawRect(left, top, left + modulePx, top + modulePx, paint)
                }
            }
        }
        return bitmap
    }

    fun createShareCardPngFile(
        context: Context,
        topic: String,
        joinCode: String,
        studentName: String,
        slideCount: Int
    ): File {
        val qrBitmap = createQrBitmap(
            payload = "ayzenix://join/$joinCode",
            sizePx = 560,
            darkColor = Color.parseColor("#060913"),
            lightColor = Color.WHITE
        )
        val cardW = 900
        val cardH = 1120
        val card = Bitmap.createBitmap(cardW, cardH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(card)

        // Dark cyber background
        canvas.drawColor(Color.parseColor("#060913"))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = Color.parseColor("#11182B")
        canvas.drawRoundRect(RectF(40f, 40f, cardW - 40f, cardH - 40f), 36f, 36f, paint)

        // Top cyan bar
        paint.color = Color.parseColor("#00D4FF")
        canvas.drawRoundRect(RectF(80f, 80f, 260f, 92f), 6f, 6f, paint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 42f
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText("AYZENIX CLASSROOM SHARE", 80f, 152f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 30f
        }
        canvas.drawText(topic.take(40), 80f, 206f, subPaint)

        // White QR frame
        paint.color = Color.WHITE
        val qrLeft = (cardW - 580f) / 2f
        canvas.drawRoundRect(RectF(qrLeft, 250f, qrLeft + 580f, 830f), 28f, 28f, paint)
        canvas.drawBitmap(qrBitmap, null, RectF(qrLeft + 24f, 274f, qrLeft + 556f, 806f), null)
        qrBitmap.recycle()

        val codePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#00D4FF")
            textSize = 68f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(joinCode, cardW / 2f, 940f, codePaint)

        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 26f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "By $studentName  •  $slideCount Slides  •  Enter code in AYZENIX",
            cardW / 2f,
            1012f,
            metaPaint
        )

        val dir = File(context.cacheDir, "qr_shares").apply { mkdirs() }
        val file = File(dir, "ayzenix_qr_${joinCode}.png")
        FileOutputStream(file).use { fos ->
            card.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        card.recycle()
        return file
    }

    fun createIdentityCardPngFile(
        context: Context,
        fullName: String,
        roleBadge: String,
        roleFirestoreKey: String,
        idCardNumber: String,
        email: String,
        institution: String,
        department: String,
        uid: String
    ): File {
        val cleanId = idCardNumber.trim().ifBlank { "AYZ-ID-0000" }
        val isHackerRoot = roleFirestoreKey.equals("OWNER", ignoreCase = true)
        val isSeniorAdmin = roleFirestoreKey.equals("HALF_ADMIN", ignoreCase = true) ||
            roleFirestoreKey.equals("SUB_ADMIN", ignoreCase = true)

        val bgColor = if (isHackerRoot) Color.parseColor("#090C0B") else Color.parseColor("#060913")
        val cardSurface = if (isHackerRoot) Color.parseColor("#101513") else Color.parseColor("#11182B")
        val accentHex = when {
            isHackerRoot -> "#22E58A"
            isSeniorAdmin -> "#00D4FF"
            roleFirestoreKey.equals("MODERATOR", ignoreCase = true) ||
                roleFirestoreKey.equals("EDITOR", ignoreCase = true) -> "#FF2E54"
            else -> "#38BDF8"
        }
        val accentColor = Color.parseColor(accentHex)
        val secondaryColor = if (isHackerRoot) Color.parseColor("#39FF14") else Color.parseColor("#8B5CF6")

        val qrPayload = "AYZENIX-ID|$cleanId|$roleFirestoreKey|${fullName.take(28)}|${uid.take(16)}"
        val qrBitmap = createQrBitmap(
            payload = qrPayload,
            sizePx = 420,
            quietModules = 2,
            darkColor = bgColor,
            lightColor = Color.WHITE
        )

        val cardW = 1080
        val cardH = 680
        val card = Bitmap.createBitmap(cardW, cardH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(card)
        canvas.drawColor(bgColor)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        // Outer card body
        paint.color = cardSurface
        canvas.drawRoundRect(RectF(32f, 32f, cardW - 32f, cardH - 32f), 34f, 34f, paint)

        // Subtle border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawRoundRect(RectF(32f, 32f, cardW - 32f, cardH - 32f), 34f, 34f, borderPaint)

        // Top security ribbon
        paint.color = accentColor
        canvas.drawRoundRect(RectF(68f, 70f, 310f, 82f), 6f, 6f, paint)

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 26f
            typeface = Typeface.MONOSPACE
            isFakeBoldText = true
        }
        canvas.drawText("AYZENIX OFFICIAL IDENTITY CARD", 68f, 128f, headerPaint)

        // Role badge pill on top right
        val badgeText = roleBadge.uppercase().take(20)
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 24f
            typeface = Typeface.MONOSPACE
            isFakeBoldText = true
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("[ $badgeText ]", cardW - 68f, 126f, badgePaint)

        // Holder Name
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 54f
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText(fullName.ifBlank { "AYZENIX Member" }.take(24), 68f, 224f, namePaint)

        // Institution & department
        val infoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 26f
        }
        val orgLine = listOfNotNull(
            department.takeIf { it.isNotBlank() },
            institution.takeIf { it.isNotBlank() }
        ).joinToString(" • ").ifBlank { "AYZENIX Digital Workspace" }
        canvas.drawText(orgLine.take(46), 68f, 272f, infoPaint)

        val emailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 24f
        }
        canvas.drawText(email.ifBlank { "Verified Google Account" }.take(46), 68f, 314f, emailPaint)

        // Highlighted ID Card Number panel
        paint.color = bgColor
        canvas.drawRoundRect(RectF(68f, 360f, 700f, 515f), 22f, 22f, paint)
        val idBoxBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryColor
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        canvas.drawRoundRect(RectF(68f, 360f, 700f, 515f), 22f, 22f, idBoxBorder)

        val idLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 20f
            typeface = Typeface.MONOSPACE
        }
        canvas.drawText("OFFICIAL ID CARD NUMBER", 96f, 404f, idLabelPaint)

        val idValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 50f
            typeface = Typeface.MONOSPACE
            isFakeBoldText = true
        }
        canvas.drawText(cleanId.take(22), 96f, 474f, idValuePaint)

        // QR Verification frame on right
        paint.color = Color.WHITE
        val qrLeft = 746f
        val qrTop = 210f
        val qrSize = 266f
        canvas.drawRoundRect(RectF(qrLeft, qrTop, qrLeft + qrSize, qrTop + qrSize), 22f, 22f, paint)
        canvas.drawBitmap(
            qrBitmap,
            null,
            RectF(qrLeft + 14f, qrTop + 14f, qrLeft + qrSize - 14f, qrTop + qrSize - 14f),
            null
        )
        qrBitmap.recycle()

        val qrCaptionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 20f
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("SCAN TO VERIFY ID", qrLeft + qrSize / 2f, qrTop + qrSize + 32f, qrCaptionPaint)

        // Footer verification seal
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 22f
            typeface = Typeface.MONOSPACE
        }
        val safeUid = uid.take(14).ifBlank { "VERIFIED" }
        canvas.drawText("ISSUED BY AYZENIX ROOT // UID:$safeUid", 68f, 608f, footerPaint)

        val dir = File(context.cacheDir, "qr_shares").apply { mkdirs() }
        val fileNameSafeId = cleanId.replace(Regex("[^A-Za-z0-9\\-_]"), "_")
        val file = File(dir, "ayzenix_id_${fileNameSafeId}.png")
        FileOutputStream(file).use { fos ->
            card.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        card.recycle()
        return file
    }
}
