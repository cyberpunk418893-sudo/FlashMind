package com.example.ui.screens.tools

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.AiToolsRepository
import com.example.data.QuotaErrorSanitizer
import com.example.model.DocumentDeckExtraction
import com.example.ui.components.AyzenixQuotaErrorBanner
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextSecondaryDark
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch

@Composable
fun DocumentToDeckPanel(
    onSendTopicToPpt: (String) -> Unit,
    onAutoBuildDeckNow: ((topic: String, slideCount: Int) -> Unit)? = null
) {
    val context = LocalContext.current
    val repository = remember(context) { AiToolsRepository(context) }
    val scope = rememberCoroutineScope()

    var isExtracting by remember { mutableStateOf(false) }
    var extracted by remember { mutableStateOf<DocumentDeckExtraction?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun analyzeUri(uri: android.net.Uri) {
        isExtracting = true
        errorMessage = null
        scope.launch {
            try {
                extracted = repository.extractPresentationFromDocumentUri(uri)
            } catch (e: TimeoutCancellationException) {
                errorMessage = "Document scan timed out after 60s. Try a smaller file."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorMessage = QuotaErrorSanitizer.sanitizeAiError(e, "Failed to analyze document.")
            } finally {
                isExtracting = false
            }
        }
    }

    fun analyzeBitmap(bitmap: android.graphics.Bitmap) {
        isExtracting = true
        errorMessage = null
        scope.launch {
            try {
                extracted = repository.extractPresentationFromBitmap(bitmap)
            } catch (e: TimeoutCancellationException) {
                errorMessage = "Camera whiteboard scan timed out. Please retry."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorMessage = QuotaErrorSanitizer.sanitizeAiError(e, "Failed to read camera snapshot.")
            } finally {
                isExtracting = false
            }
        }
    }

    val cameraSnapLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) analyzeBitmap(bitmap)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraSnapLauncher.launch(null)
        } else {
            errorMessage = "Camera permission is needed to scan notebooks or whiteboards live."
        }
    }

    // Zero-permission Photo Picker for textbook/handwritten notes
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) analyzeUri(uri)
    }

    // Zero-permission SAF Document Picker for PDFs or TXT notes
    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) analyzeUri(uri)
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                colors = AyzenixDefaults.cardColors(),
                border = AyzenixDefaults.subtleBorder(0.6f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, tint = NeonCyan)
                        Text(
                            text = "Camera Whiteboard & Document-to-Deck",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Snap a classroom whiteboard or handwritten notebook page, or pick a PDF/photo — AYZENIX Vision AI turns it directly into a full 16:9 presentation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryDark
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    cameraSnapLauncher.launch(null)
                                } else {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                            enabled = !isExtracting,
                            colors = AyzenixDefaults.primaryCtaColors(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("camera_snap_notes_button")
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Camera", fontWeight = FontWeight.Bold, maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isExtracting,
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("pick_notes_photo_button")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Gallery", color = NeonCyan, fontWeight = FontWeight.Bold, maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = {
                                docPickerLauncher.launch(arrayOf("application/pdf", "text/plain"))
                            },
                            enabled = !isExtracting,
                            border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("pick_pdf_document_button")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = EmeraldAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("PDF/TXT", color = EmeraldAccent, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }

                    if (isExtracting) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = NeonCyan, strokeWidth = 2.dp)
                            Text(
                                text = "Scanning whiteboard/notes with AYZENIX Vision AI...",
                                style = MaterialTheme.typography.bodySmall,
                                color = NeonCyan
                            )
                        }
                    }
                }
            }
        }

        errorMessage?.let { err ->
            item {
                AyzenixQuotaErrorBanner(
                    message = err,
                    onDismiss = { errorMessage = null }
                )
            }
        }

        extracted?.let { doc ->
            item {
                Card(
                    colors = AyzenixDefaults.cardColors(),
                    border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = doc.detectedSubject.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = doc.suggestedTopic,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )

                        doc.keyPoints.forEachIndexed { idx, pt ->
                            Surface(
                                color = CyberVoid,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, CyberBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${idx + 1}. $pt",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondaryDark,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        if (onAutoBuildDeckNow != null) {
                            Button(
                                onClick = {
                                    onAutoBuildDeckNow(
                                        doc.readyOutlinePrompt.ifBlank { doc.suggestedTopic },
                                        doc.keyPoints.size.coerceIn(5, 8)
                                    )
                                },
                                colors = AyzenixDefaults.crimsonCtaColors(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("auto_build_deck_from_scan_button")
                            ) {
                                Icon(Icons.Rounded.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Auto-Build Full Deck Now", fontWeight = FontWeight.ExtraBold)
                            }
                        }

                        OutlinedButton(
                            onClick = { onSendTopicToPpt(doc.readyOutlinePrompt) },
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("send_extracted_doc_to_ppt_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Customize Outline in Builder", color = NeonCyan, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
