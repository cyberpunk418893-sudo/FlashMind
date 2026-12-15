package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.model.AdminSettings
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.HackerAmberWarn
import com.example.ui.theme.HackerCharcoal
import com.example.ui.theme.HackerMatrixBright
import com.example.ui.theme.HackerMatrixDeep
import com.example.ui.theme.HackerMatrixGreen
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextSecondaryDark

@Composable
fun AyzenixUpdateAvailableDialog(
    adminSettings: AdminSettings,
    isOwner: Boolean,
    onDismiss: () -> Unit,
    onLaunchStarted: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val downloadUrl = adminSettings.resolvedUpdateHttpsUrl()
    val canDismiss = !adminSettings.forceUpdate || isOwner
    val changelog = adminSettings.updateChangelog.trim().ifBlank {
        "New features, speed upgrades, and bug fixes are ready. Download and install directly over your existing app without losing any data."
    }

    AlertDialog(
        onDismissRequest = { if (canDismiss) onDismiss() },
        containerColor = AyzenixDefaults.dialogContainerColor(),
        icon = {
            Surface(
                color = HackerMatrixDeep,
                shape = CircleShape,
                border = BorderStroke(1.2.dp, HackerMatrixGreen.copy(alpha = 0.8f)),
                modifier = Modifier.size(52.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = "App Update Available",
                        tint = HackerMatrixBright,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        },
        title = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    color = HackerMatrixDeep,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, HackerMatrixGreen.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NewReleases,
                            contentDescription = null,
                            tint = HackerMatrixBright,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (adminSettings.forceUpdate) "REQUIRED UPDATE" else "WIRELESS UPDATE READY",
                            style = MaterialTheme.typography.labelSmall,
                            color = HackerMatrixBright,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Text(
                    text = "AYZENIX ${adminSettings.resolvedLatestVersionLabel()}",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.06f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Installed",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondaryDark
                            )
                            Text(
                                text = "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = FontFamily.Monospace,
                                color = Color.White
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "New Release",
                                style = MaterialTheme.typography.labelSmall,
                                color = HackerMatrixGreen
                            )
                            Text(
                                text = adminSettings.resolvedLatestVersionLabel(),
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = FontFamily.Monospace,
                                color = HackerMatrixBright,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Surface(
                    color = Color(0xFF0A1D2B),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CyberBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "What's New",
                                style = MaterialTheme.typography.labelLarge,
                                color = NeonCyan,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = changelog,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = if (adminSettings.forceUpdate) HackerAmberWarn else EmeraldAccent,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(15.dp)
                    )
                    Text(
                        text = "No USB cable needed! Purana app uninstall kiye bina direct browser se naya APK download & update install ho jayega.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondaryDark
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (downloadUrl.isNotBlank()) {
                        val opened = runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(downloadUrl)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        }
                        if (opened.isSuccess) {
                            onLaunchStarted?.invoke()
                            if (canDismiss) onDismiss()
                        } else {
                            Toast.makeText(
                                context,
                                "Unable to open browser link. Check your download URL.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                },
                enabled = downloadUrl.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = HackerMatrixGreen,
                    contentColor = HackerCharcoal
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("update_dialog_download_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.FileDownload,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Download Update", fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = if (canDismiss) {
            {
                OutlinedButton(
                    onClick = onDismiss,
                    border = BorderStroke(1.dp, CyberBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("update_dialog_later_button")
                ) {
                    Text(if (isOwner && adminSettings.forceUpdate) "Dismiss (Owner)" else "Later")
                }
            }
        } else null
    )
}
