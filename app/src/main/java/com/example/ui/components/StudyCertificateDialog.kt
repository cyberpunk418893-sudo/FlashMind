package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.data.QrCodeGenerator
import com.example.model.StudyParticipant
import com.example.model.StudySession
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCard
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.HackerMatrixBright
import com.example.ui.theme.HackerMatrixDeep
import com.example.ui.theme.HackerMatrixGreen
import com.example.ui.theme.LocalAyzenixGlassMood
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlasmaViolet
import com.example.ui.theme.StarAmber
import com.example.ui.theme.TextSecondaryDark
import com.google.firebase.Timestamp
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatAttendanceTime(ts: Timestamp?): String {
    if (ts == null) return "Live"
    return runCatching {
        SimpleDateFormat("hh:mm a, dd MMM", Locale.getDefault()).format(ts.toDate())
    }.getOrElse { "Present" }
}

@Composable
fun StudyAttendanceAndCertificateDialog(
    session: StudySession,
    participants: List<StudyParticipant>,
    currentUserId: String,
    currentUserName: String,
    onShowMessage: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val mood = LocalAyzenixGlassMood.current
    val cleanSessionId = session.id.ifBlank { "CLASS" }
    val cleanUid = currentUserId.ifBlank { "STUDENT" }
    val attendeeDisplayName = remember(participants, currentUserId, currentUserName) {
        participants.firstOrNull { it.uid == currentUserId }?.displayName?.takeIf { it.isNotBlank() }
            ?: currentUserName.ifBlank { "AYZENIX Scholar" }
    }
    val certId = remember(cleanSessionId, cleanUid) {
        "AYZ-CERT-${cleanSessionId.take(6).uppercase()}-${cleanUid.take(4).uppercase()}"
    }
    val qrPayload = remember(certId, session.title, attendeeDisplayName) {
        "ayzenix://cert/$certId|${attendeeDisplayName.take(24)}|${session.title.take(28)}"
    }
    val qrBitmap = remember(qrPayload) {
        runCatching {
            QrCodeGenerator.createQrBitmap(
                payload = qrPayload,
                sizePx = 360,
                quietModules = 2
            )
        }.getOrNull()
    }
    val dateLabel = remember(session.updatedAt, session.createdAt) {
        val date = (session.updatedAt ?: session.createdAt)?.toDate() ?: Date()
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(date)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = CyberVoid.copy(alpha = 0.98f),
            modifier = Modifier
                .fillMaxSize()
                .testTag("study_attendance_certificate_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = mood.accentPrimary.copy(alpha = 0.16f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, mood.accentPrimary.copy(alpha = 0.65f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = null,
                                    tint = mood.accentPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "ATTENDANCE & QR CERTIFICATE",
                                    fontFamily = FontFamily.Monospace,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = mood.accentPrimary
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_certificate_dialog_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close Attendance & Certificate", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .widthIn(max = 640.dp)
                        .align(Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // QR-Verified Certificate Card
                    Surface(
                        color = Color(0xFF071124),
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.5.dp, NeonCyan.copy(alpha = 0.72f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "AYZENIX VERIFIED CERTIFICATE",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = NeonCyan,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = attendeeDisplayName,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    color = EmeraldAccent.copy(alpha = 0.16f),
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = "VERIFIED",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldAccent,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Text(
                                text = "Successfully attended live session: \"${session.title.ifBlank { "AYZENIX Masterclass" }}\" (${session.resolvedTrack().shortBadge} Track) led by ${session.instructorName.ifBlank { "Instructor" }} on $dateLabel.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCBD5E1)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    color = Color.White,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.size(98.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize().padding(6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (qrBitmap != null) {
                                            Image(
                                                bitmap = qrBitmap.asImageBitmap(),
                                                contentDescription = "Certificate verification QR code",
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.QrCode2,
                                                contentDescription = "Certificate QR",
                                                tint = Color(0xFF060913),
                                                modifier = Modifier.size(48.dp)
                                            )
                                        }
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "CERTIFICATE ID",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondaryDark
                                    )
                                    Text(
                                        text = certId,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = HackerMatrixBright,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "Scan QR to verify attendance authenticity",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondaryDark
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    runCatching {
                                        val file = createCertificatePngFile(
                                            context = context,
                                            certId = certId,
                                            qrPayload = qrPayload,
                                            studentName = attendeeDisplayName,
                                            classTitle = session.title.ifBlank { "AYZENIX Live Session" },
                                            trackLabel = session.resolvedTrack().displayName,
                                            instructorName = session.instructorName.ifBlank { "AYZENIX Mentor" },
                                            dateLabel = dateLabel
                                        )
                                        val uri = FileProvider.getUriForFile(
                                            context,
                                            "${context.packageName}.fileprovider",
                                            file
                                        )
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "image/png"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            putExtra(Intent.EXTRA_SUBJECT, "AYZENIX Certificate - $attendeeDisplayName")
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "Share Certificate PNG"))
                                    }.onFailure { err ->
                                        onShowMessage(err.localizedMessage ?: "Could not share certificate PNG.")
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonCyan,
                                    contentColor = Color(0xFF04101D)
                                ),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(vertical = 12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("share_certificate_png_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Share Certificate PNG", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }

                    // Live Auto-Attendance Register
                    Surface(
                        color = CyberCard,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, PlasmaViolet.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Groups,
                                        contentDescription = null,
                                        tint = PlasmaViolet,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Live Attendance Register",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Surface(
                                    color = PlasmaViolet.copy(alpha = 0.18f),
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = "${participants.size} Present",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonCyan,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            if (participants.isEmpty()) {
                                Text(
                                    text = "Students joining this live room are logged automatically in real time with join timestamp.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondaryDark
                                )
                            } else {
                                participants.forEachIndexed { idx, p ->
                                    val isHost = p.uid == session.instructorUid ||
                                        p.roleLabel.equals("HOST", ignoreCase = true) ||
                                        p.roleLabel.equals("INSTRUCTOR", ignoreCase = true)
                                    Surface(
                                        color = CyberVoid.copy(alpha = 0.68f),
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (p.handRaised) StarAmber.copy(alpha = 0.65f) else CyberBorder
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (isHost) HackerMatrixDeep else NeonCyan.copy(alpha = 0.16f)
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "${idx + 1}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = if (isHost) HackerMatrixGreen else NeonCyan
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = p.displayName.ifBlank { "Student ${p.uid.take(6)}" },
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = Color.White,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "${if (isHost) "HOST" else p.roleLabel} • Joined ${formatAttendanceTime(p.joinedAt ?: p.lastSeenAt)}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextSecondaryDark,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            if (p.handRaised) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PanTool,
                                                    contentDescription = "Hand raised",
                                                    tint = StarAmber,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            } else {
                                                Surface(
                                                    color = EmeraldAccent.copy(alpha = 0.15f),
                                                    shape = CircleShape
                                                ) {
                                                    Text(
                                                        text = "Present",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = EmeraldAccent,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }
}

private fun createCertificatePngFile(
    context: Context,
    certId: String,
    qrPayload: String,
    studentName: String,
    classTitle: String,
    trackLabel: String,
    instructorName: String,
    dateLabel: String
): File {
    val qrBitmap = QrCodeGenerator.createQrBitmap(
        payload = qrPayload,
        sizePx = 420,
        quietModules = 2,
        darkColor = android.graphics.Color.parseColor("#040814"),
        lightColor = android.graphics.Color.WHITE
    )
    val w = 1280
    val h = 840
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(android.graphics.Color.parseColor("#040814"))

    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#0B1426")
    }
    canvas.drawRoundRect(RectF(40f, 40f, w - 40f, h - 40f), 36f, 36f, cardPaint)

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#00E5FF")
        style = Paint.Style.STROKE
        strokeWidth = 5f
    }
    canvas.drawRoundRect(RectF(40f, 40f, w - 40f, h - 40f), 36f, 36f, borderPaint)

    val ribbonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#8B5CF6")
    }
    canvas.drawRoundRect(RectF(84f, 84f, 410f, 98f), 8f, 8f, ribbonPaint)

    val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#00E5FF")
        textSize = 28f
        typeface = Typeface.MONOSPACE
        isFakeBoldText = true
    }
    canvas.drawText("AYZENIX OS // VERIFIED STUDY CERTIFICATE", 84f, 152f, monoPaint)

    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#94A3B8")
        textSize = 28f
    }
    canvas.drawText("THIS CERTIFIES THAT", 84f, 240f, subPaint)

    val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = 64f
        typeface = Typeface.DEFAULT_BOLD
    }
    canvas.drawText(studentName.take(28), 84f, 326f, namePaint)

    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#E2E8F0")
        textSize = 30f
    }
    canvas.drawText("Successfully completed the live interactive masterclass:", 84f, 400f, bodyPaint)

    val classPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#22E58A")
        textSize = 38f
        typeface = Typeface.DEFAULT_BOLD
    }
    canvas.drawText(classTitle.take(40), 84f, 464f, classPaint)

    canvas.drawText("Track: $trackLabel  •  Mentor: $instructorName", 84f, 526f, subPaint)
    canvas.drawText("Date Issued: $dateLabel", 84f, 574f, subPaint)

    // Certificate ID pill
    val idBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#050B16")
    }
    canvas.drawRoundRect(RectF(84f, 626f, 760f, 742f), 20f, 20f, idBgPaint)
    val idBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#8B5CF6")
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    canvas.drawRoundRect(RectF(84f, 626f, 760f, 742f), 20f, 20f, idBorderPaint)
    val idLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#94A3B8")
        textSize = 22f
        typeface = Typeface.MONOSPACE
    }
    canvas.drawText("VERIFICATION SERIAL", 112f, 668f, idLabel)
    val idVal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = 34f
        typeface = Typeface.MONOSPACE
        isFakeBoldText = true
    }
    canvas.drawText(certId, 112f, 718f, idVal)

    // QR Code panel on right
    val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
    val qrX = 876f
    val qrY = 236f
    val qrS = 316f
    canvas.drawRoundRect(RectF(qrX, qrY, qrX + qrS, qrY + qrS), 26f, 26f, whitePaint)
    canvas.drawBitmap(qrBitmap, null, RectF(qrX + 18f, qrY + 18f, qrX + qrS - 18f, qrY + qrS - 18f), null)
    qrBitmap.recycle()

    val qrCaption = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#00E5FF")
        textSize = 22f
        typeface = Typeface.MONOSPACE
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText("SCAN TO VERIFY", qrX + qrS / 2f, qrY + qrS + 38f, qrCaption)

    val dir = File(context.cacheDir, "qr_shares").apply { mkdirs() }
    val safeName = certId.replace(Regex("[^A-Za-z0-9\\-_]"), "_")
    val outFile = File(dir, "ayzenix_cert_${safeName}.png")
    FileOutputStream(outFile).use { fos ->
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
    }
    bmp.recycle()
    return outFile
}
