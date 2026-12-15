package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.ExportProgressState
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCard
import com.example.ui.theme.CyberObsidian
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextSecondaryDark
import kotlin.math.roundToInt

@Composable
fun ExportProgressOverlay(
    exportProgress: ExportProgressState
) {
    if (!exportProgress.isExporting) return

    val isPdf = exportProgress.formatLabel.equals("PDF", ignoreCase = true)
    val accent = if (isPdf) NeonCrimson else NeonCyan
    val hasDeterminateSteps = exportProgress.currentStep > 0 && exportProgress.totalSteps > 0
    val clampedProgress = exportProgress.progressFraction.coerceIn(0f, 1f)
    val percent = (clampedProgress * 100f).roundToInt()

    Dialog(
        onDismissRequest = { /* Keep open while building archive/PDF */ },
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            color = com.example.ui.theme.AyzenixDefaults.dialogContainerColor(),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.2.dp, accent.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pptx_export_progress_dialog")
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = accent.copy(alpha = 0.16f),
                        shape = CircleShape,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (isPdf) Icons.Rounded.PictureAsPdf else Icons.Rounded.FileDownload,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isPdf) "Generating .PDF Presentation" else "Generating .PPTX Presentation",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        if (exportProgress.deckTopic.isNotBlank()) {
                            Text(
                                text = exportProgress.deckTopic,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondaryDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    CircularProgressIndicator(
                        color = accent,
                        trackColor = CyberBorder,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(26.dp)
                    )
                }

                if (hasDeterminateSteps) {
                    LinearProgressIndicator(
                        progress = { clampedProgress.coerceAtLeast(0.06f) },
                        color = accent,
                        trackColor = CyberObsidian,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape)
                            .testTag("pptx_export_linear_progress")
                    )
                } else {
                    LinearProgressIndicator(
                        color = accent,
                        trackColor = CyberObsidian,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape)
                            .testTag("pptx_export_linear_progress")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = exportProgress.statusMessage.ifBlank {
                            if (isPdf) "Building PDF pages..." else "Packaging PowerPoint XML & media..."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = if (hasDeterminateSteps) {
                            "$percent% (${exportProgress.currentStep}/${exportProgress.totalSteps})"
                        } else {
                            "Working..."
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
