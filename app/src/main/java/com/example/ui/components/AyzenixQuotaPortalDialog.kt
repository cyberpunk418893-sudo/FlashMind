package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.webkit.JavascriptInterface
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.data.QuotaErrorSanitizer
import com.example.security.PortalNavDecision
import com.example.security.SecurityUrlSanitizer
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCard
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextSecondaryDark
import kotlinx.coroutines.delay
import java.io.File

private class AyzenixPortalJsBridge(
    private val onSwitchToFlashLite: () -> Unit,
    private val onSwitchToAutoLadder: () -> Unit,
    private val onClose: () -> Unit
) {
    @JavascriptInterface
    fun switchToFlashLite() {
        onSwitchToFlashLite()
    }

    @JavascriptInterface
    fun switchToAutoLadder() {
        onSwitchToAutoLadder()
    }

    @JavascriptInterface
    fun closePortal() {
        onClose()
    }
}

private fun loadPortalHtmlFromAssets(context: Context): String? {
    return runCatching {
        context.assets.open("ayzenix_quota_portal.html").bufferedReader().use { it.readText() }
    }.getOrNull()
}

private fun openPortalHtmlExternally(context: Context): Boolean {
    val html = loadPortalHtmlFromAssets(context) ?: return false
    return runCatching {
        val dir = File(context.filesDir, "portal").apply { mkdirs() }
        val htmlFile = File(dir, "ayzenix_quota_hub.html")
        htmlFile.writeText(html)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            htmlFile
        )
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "text/html")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(viewIntent, "Open AYZENIX Quota Website")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
        true
    }.getOrElse { false }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AyzenixQuotaPortalDialog(
    onDismiss: () -> Unit,
    onSwitchToFlashLite: () -> Unit = onDismiss,
    onSwitchToAutoLadder: () -> Unit = onDismiss
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var statusNotice by remember { mutableStateOf<String?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val portalHtml = remember(context) { loadPortalHtmlFromAssets(context) }
    var useNativeFallback by remember(portalHtml) { mutableStateOf(portalHtml.isNullOrBlank()) }

    LaunchedEffect(statusNotice) {
        if (statusNotice != null) {
            delay(2200L)
            statusNotice = null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF050811))
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Sleek AYZENIX Browser Chrome Top Bar
            Surface(
                color = Color(0xFF0B1222),
                border = BorderStroke(1.dp, CyberBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("quota_portal_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close AYZENIX Quota Portal",
                            tint = Color.White
                        )
                    }

                    // Branded Address Pill
                    Surface(
                        color = CyberVoid,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Built-in AYZENIX Portal",
                                tint = EmeraldAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = statusNotice ?: QuotaErrorSanitizer.AYZENIX_PORTAL_URL,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (statusNotice != null) EmeraldAccent else Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(QuotaErrorSanitizer.AYZENIX_PORTAL_URL))
                            statusNotice = "Copied ayzenix://quota-hub"
                        },
                        modifier = Modifier.testTag("quota_portal_copy_url_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy Portal Deep Link",
                            tint = NeonCyan,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            val opened = openPortalHtmlExternally(context)
                            if (!opened) {
                                statusNotice = "Built-in portal active here"
                            }
                        },
                        modifier = Modifier.testTag("quota_portal_open_html_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInNew,
                            contentDescription = "Open HTML in External Viewer",
                            tint = NeonCyan,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            val html = portalHtml
                            val view = webViewRef
                            if (!html.isNullOrBlank() && view != null) {
                                useNativeFallback = false
                                view.loadDataWithBaseURL(
                                    "https://ayzenix.local/quota-hub",
                                    html,
                                    "text/html",
                                    "UTF-8",
                                    null
                                )
                            } else {
                                useNativeFallback = true
                            }
                        },
                        modifier = Modifier.testTag("quota_portal_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Reload Portal",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Embedded AYZENIX Quota & Engine Website (with automatic native Compose fallback)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val htmlContent = portalHtml
                if (useNativeFallback || htmlContent.isNullOrBlank()) {
                    AyzenixQuotaPortalNativeFallback(
                        onSwitchToFlashLite = {
                            onSwitchToFlashLite()
                            onDismiss()
                        },
                        onSwitchToAutoLadder = {
                            onSwitchToAutoLadder()
                            onDismiss()
                        },
                        onClose = onDismiss
                    )
                } else {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            runCatching {
                                WebView(ctx).apply {
                                    setBackgroundColor(android.graphics.Color.parseColor("#050811"))
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.allowFileAccess = false
                                    settings.allowContentAccess = false
                                    @Suppress("DEPRECATION")
                                    settings.allowFileAccessFromFileURLs = false
                                    @Suppress("DEPRECATION")
                                    settings.allowUniversalAccessFromFileURLs = false
                                    settings.setSupportMultipleWindows(false)
                                    settings.useWideViewPort = true
                                    settings.loadWithOverviewMode = true
                                    webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(
                                            view: WebView?,
                                            request: WebResourceRequest?
                                        ): Boolean {
                                            val uri = request?.url ?: return true
                                            return when (SecurityUrlSanitizer.isAllowedPortalWebViewNavigation(uri.toString())) {
                                                PortalNavDecision.HANDLE_DEEP_ACTION -> {
                                                    when (uri.getQueryParameter("action")) {
                                                        "flash_lite" -> onSwitchToFlashLite()
                                                        "auto_ladder" -> onSwitchToAutoLadder()
                                                    }
                                                    onDismiss()
                                                    true
                                                }
                                                PortalNavDecision.ALLOW_LOCAL -> false
                                                PortalNavDecision.BLOCK -> true
                                            }
                                        }

                                        override fun onReceivedError(
                                            view: WebView?,
                                            request: WebResourceRequest?,
                                            error: WebResourceError?
                                        ) {
                                            if (request?.isForMainFrame == true) {
                                                post { useNativeFallback = true }
                                            }
                                        }
                                    }
                                    addJavascriptInterface(
                                        AyzenixPortalJsBridge(
                                            onSwitchToFlashLite = {
                                                post {
                                                    onSwitchToFlashLite()
                                                    onDismiss()
                                                }
                                            },
                                            onSwitchToAutoLadder = {
                                                post {
                                                    onSwitchToAutoLadder()
                                                    onDismiss()
                                                }
                                            },
                                            onClose = {
                                                post { onDismiss() }
                                            }
                                        ),
                                        "AyzenixPortal"
                                    )
                                    loadDataWithBaseURL(
                                        "https://ayzenix.local/quota-hub",
                                        htmlContent,
                                        "text/html",
                                        "UTF-8",
                                        null
                                    )
                                    webViewRef = this
                                }
                            }.getOrElse {
                                useNativeFallback = true
                                android.view.View(ctx)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AyzenixQuotaPortalNativeFallback(
    onSwitchToFlashLite: () -> Unit,
    onSwitchToAutoLadder: () -> Unit,
    onClose: () -> Unit
) {
    var secondsLeft by remember { mutableIntStateOf(45) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            secondsLeft = if (secondsLeft > 0) secondsLeft - 1 else 60
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            color = CyberCard,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, NeonCrimson.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = NeonCrimson.copy(alpha = 0.16f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, NeonCrimson.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "RATE-LIMIT & ENGINE RECOVERY",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFDA4AF),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "AI Engine Quota Temporarily Busy",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Text(
                    text = "High demand hit the active model window. AYZENIX automatically protects your draft and lets you switch to an available high-speed model in our 4-Tier Ladder.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryDark
                )

                Surface(
                    color = Color(0xFF050811),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "NEXT QUOTA WINDOW RESET",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondaryDark
                            )
                            Text(
                                text = "00:${secondsLeft.toString().padStart(2, '0')}",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = NeonCyan
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "FAILOVER POOL",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondaryDark
                            )
                            Text(
                                text = "4 Models Ready",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldAccent
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onSwitchToFlashLite,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonCyan,
                            contentColor = Color(0xFF03101E)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Flash-Lite 3.5", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onSwitchToAutoLadder,
                        border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = EmeraldAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Auto Ladder", color = EmeraldAccent, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }

        Surface(
            color = CyberCard,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, CyberBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "AYZENIX 4-Model Capacity Matrix",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                NativeModelCapacityRow("Gemini 3.5 Flash-Lite", "FASTEST HEADROOM", 0.92f, EmeraldAccent)
                NativeModelCapacityRow("Gemini 3.8 Flash", "BALANCED WORKHORSE", 0.80f, NeonCyan)
                NativeModelCapacityRow("Gemini 4 Hydrogen", "FLAGSHIP MULTIMODAL", 0.74f, Color(0xFF38BDF8))
                NativeModelCapacityRow("Gemini 4 Argon", "PRO REASONING", 0.65f, Color(0xFFF59E0B))
            }
        }

        OutlinedButton(
            onClick = onClose,
            border = BorderStroke(1.dp, CyberBorder),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Return to AYZENIX Studio", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun NativeModelCapacityRow(
    name: String,
    badge: String,
    progress: Float,
    accent: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = Color.White)
            Text(badge, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = accent)
        }
        LinearProgressIndicator(
            progress = { progress },
            color = accent,
            trackColor = Color.White.copy(alpha = 0.12f),
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
        )
    }
}

@Composable
fun AyzenixQuotaErrorBanner(
    message: String,
    modifier: Modifier = Modifier,
    onOpenPortal: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    onSwitchToFlashLite: () -> Unit = {},
    onSwitchToAutoLadder: () -> Unit = {}
) {
    var showInternalPortal by remember { mutableStateOf(false) }
    val sanitized = remember(message) {
        QuotaErrorSanitizer.sanitizeRawMessage(message) ?: message
    }
    val showPortalButton = remember(sanitized) {
        QuotaErrorSanitizer.containsPortalOrQuotaHint(sanitized)
    }

    if (showInternalPortal) {
        AyzenixQuotaPortalDialog(
            onDismiss = { showInternalPortal = false },
            onSwitchToFlashLite = onSwitchToFlashLite,
            onSwitchToAutoLadder = onSwitchToAutoLadder
        )
    }

    val openAction: () -> Unit = {
        if (onOpenPortal != null) {
            onOpenPortal()
        } else {
            showInternalPortal = true
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.dp,
            if (showPortalButton) NeonCyan.copy(alpha = 0.55f) else MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = "Error",
                    tint = MaterialTheme.colorScheme.error
                )
                Text(
                    text = sanitized,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.weight(1f)
                )
                if (onDismiss != null) {
                    TextButton(
                        onClick = onDismiss,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("Dismiss")
                    }
                }
            }
            if (showPortalButton) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = QuotaErrorSanitizer.AYZENIX_PORTAL_URL,
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonCyan,
                        textDecoration = TextDecoration.Underline,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { openAction() }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = openAction,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonCyan,
                            contentColor = Color(0xFF04101D)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("open_ayzenix_quota_portal_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Open Website",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
