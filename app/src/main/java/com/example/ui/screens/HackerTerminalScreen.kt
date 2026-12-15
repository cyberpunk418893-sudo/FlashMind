package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.model.AyzenixIdCardHelper
import com.example.model.AdminSettings
import com.example.model.AdminUserRecord
import com.example.model.CuratedTemplate
import com.example.model.DeckStatus
import com.example.model.PresentationDeck
import com.example.model.SupportTicket
import com.example.model.SupportTicketStatus
import com.example.model.UserRole
import com.example.ui.theme.AyzenixGlassMood
import com.example.ui.theme.HackerAlertRed
import com.example.ui.theme.HackerAmberWarn
import com.example.ui.theme.HackerCharcoal
import com.example.ui.theme.HackerCharcoalBorder
import com.example.ui.theme.HackerCharcoalCard
import com.example.ui.theme.HackerCharcoalSurface
import com.example.ui.theme.HackerMatrixBright
import com.example.ui.theme.HackerMatrixDeep
import com.example.ui.theme.HackerMatrixGreen
import com.example.ui.theme.LocalAyzenixGlassMood
import com.example.ui.theme.TextSecondaryDark
import com.example.ui.viewmodel.UiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private enum class TerminalLogLevel(val prefix: String, val color: Color) {
    SYS("[SYS]", HackerMatrixGreen),
    OK("[OK ]", HackerMatrixBright),
    CMD("[CMD]", Color(0xFFD1FAE5)),
    WARN("[OVR]", HackerAmberWarn),
    ERR("[ERR]", HackerAlertRed)
}

private data class TerminalLogEntry(
    val timestamp: String,
    val level: TerminalLogLevel,
    val message: String
)

private fun currentTerminalTime(): String =
    SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HackerTerminalScreen(
    userRole: UserRole,
    userEmail: String,
    userId: String,
    adminSettings: AdminSettings,
    allDecksState: UiState<List<PresentationDeck>>,
    curatedTemplates: List<CuratedTemplate>,
    adminsList: List<AdminUserRecord>,
    supportTickets: List<SupportTicket>,
    registeredDeviceCount: Int,
    onSaveAdminSettings: (AdminSettings) -> Unit,
    onModerateDeck: (deckId: String, status: DeckStatus, note: String) -> Unit,
    onSendBroadcast: (title: String, message: String, audience: String, priority: String, joinCode: String) -> Unit,
    onSelectGlassMood: (AyzenixGlassMood) -> Unit,
    onOpenAdminCenter: () -> Unit,
    onBack: () -> Unit,
    flaggedUsersCount: Int = 0,
    unreviewedLogsCount: Int = 0,
    onRunAutoBugFix: (() -> Unit)? = null,
    onScanUsersWithAi: (() -> Unit)? = null
) {
    BackHandler(onBack = onBack)

    // Strict security boundary: non-owners cannot access Hacker Terminal Mode
    if (!userRole.isOwner) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(HackerCharcoal)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = HackerCharcoalSurface),
                border = BorderStroke(1.2.dp, HackerAlertRed.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.widthIn(max = 420.dp)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Access Denied",
                        tint = HackerAlertRed,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = "CLEARANCE DENIED // TIER 0 REQUIRED",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        color = HackerAlertRed,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Hacker Terminal Mode is strictly locked to the verified Tier-0 Owner account.",
                        color = TextSecondaryDark,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(
                        onClick = onBack,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HackerCharcoalCard,
                            contentColor = HackerMatrixGreen
                        )
                    ) {
                        Text("Return Safely", fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
        return
    }

    val activeMood = LocalAyzenixGlassMood.current
    val allDecks = (allDecksState as? UiState.Success)?.data.orEmpty()
    val pendingDecks = remember(allDecks) {
        allDecks.filter { it.resolvedStatus() == DeckStatus.GENERATED }
    }
    val approvedCount = remember(allDecks) {
        allDecks.count { it.resolvedStatus() == DeckStatus.APPROVED || it.resolvedStatus() == DeckStatus.FEATURED }
    }
    val openTicketCount = remember(supportTickets) {
        supportTickets.count { it.resolvedStatus() != SupportTicketStatus.RESOLVED }
    }

    var matrixFxEnabled by rememberSaveable { mutableStateOf(true) }
    var commandInput by rememberSaveable { mutableStateOf("") }
    var watermarkOverride by rememberSaveable(adminSettings.footerWatermark) {
        mutableStateOf(adminSettings.footerWatermark)
    }
    var institutionOverride by rememberSaveable(adminSettings.institutionName) {
        mutableStateOf(adminSettings.institutionName)
    }
    var slideCountOverride by rememberSaveable(adminSettings.defaultSlideCount) {
        mutableFloatStateOf(adminSettings.defaultSlideCount.toFloat().coerceIn(4f, 10f))
    }
    var broadcastTitle by rememberSaveable { mutableStateOf("") }
    var broadcastMessage by rememberSaveable { mutableStateOf("") }
    var otaBuildCodeText by rememberSaveable(adminSettings.latestVersionCode) {
        mutableStateOf(
            if (adminSettings.latestVersionCode > 0L) adminSettings.latestVersionCode.toString()
            else (BuildConfig.VERSION_CODE + 1).toString()
        )
    }
    var otaVersionName by rememberSaveable(adminSettings.latestVersionName) {
        mutableStateOf(adminSettings.latestVersionName)
    }
    var otaDownloadUrl by rememberSaveable(adminSettings.updateApkUrl) {
        mutableStateOf(adminSettings.updateApkUrl)
    }
    var otaChangelog by rememberSaveable(adminSettings.updateChangelog) {
        mutableStateOf(adminSettings.updateChangelog)
    }
    var otaForceUpdate by rememberSaveable(adminSettings.forceUpdate) {
        mutableStateOf(adminSettings.forceUpdate)
    }
    var otaAlsoBroadcast by rememberSaveable { mutableStateOf(true) }

    val terminalLogs = remember {
        mutableStateListOf(
            TerminalLogEntry(currentTerminalTime(), TerminalLogLevel.SYS, "AYZENIX KERNEL SHELL v30.0.0 // HYPERNOVA SOVEREIGN PROTOCOL ACTIVE"),
            TerminalLogEntry(currentTerminalTime(), TerminalLogLevel.OK, "AUTH VERIFIED -> ${userEmail.ifBlank { "OWNER" }} [ID: ${AyzenixIdCardHelper.OWNER_ID_CARD_NUMBER}]"),
            TerminalLogEntry(currentTerminalTime(), TerminalLogLevel.SYS, "UID: ${userId.take(18)}... | CLEARANCE: 100% ROOT OVERRIDE"),
            TerminalLogEntry(currentTerminalTime(), TerminalLogLevel.OK, "Type 'help' or tap a quick command chip below.")
        )
    }

    fun appendLog(level: TerminalLogLevel, msg: String) {
        terminalLogs.add(TerminalLogEntry(currentTerminalTime(), level, msg))
        if (terminalLogs.size > 80) {
            terminalLogs.removeAt(0)
        }
    }

    fun executeCommand(rawCmd: String) {
        val cmd = rawCmd.trim()
        if (cmd.isBlank()) return
        appendLog(TerminalLogLevel.CMD, "root@ayzenix:~# $cmd")

        val lower = cmd.lowercase()
        when {
            lower == "clear" -> {
                terminalLogs.clear()
                appendLog(TerminalLogLevel.SYS, "Console buffer cleared. Session active for $userEmail.")
            }
            lower == "help" -> {
                appendLog(TerminalLogLevel.SYS, "Available Root Commands:")
                appendLog(TerminalLogLevel.OK, "  status                -> Inspect live telemetry & global settings")
                appendLog(TerminalLogLevel.OK, "  theme matrix|hypernova|solar|prism|crimson|sapphire|cyber")
                appendLog(TerminalLogLevel.OK, "  templates on|off      -> Override global curated templates")
                appendLog(TerminalLogLevel.OK, "  override slides <4-10> -> Override default slide count")
                appendLog(TerminalLogLevel.OK, "  override watermark <txt> -> Set global PPTX/PDF watermark")
                appendLog(TerminalLogLevel.OK, "  override institution <txt> -> Set global institution name")
                appendLog(TerminalLogLevel.OK, "  approve pending       -> Approve all pending GENERATED decks")
                appendLog(TerminalLogLevel.OK, "  doctor | autofix      -> Run Auto Bug Fix across decks, cache & /users")
                appendLog(TerminalLogLevel.OK, "  watch | ai-admin      -> Run AI Admin Sentinel scan across active users")
                appendLog(TerminalLogLevel.OK, "  broadcast <message>   -> Dispatch URGENT push broadcast")
                appendLog(TerminalLogLevel.OK, "  clear                 -> Clear terminal buffer")
            }
            lower == "status" -> {
                appendLog(TerminalLogLevel.SYS, "DEVICES=$registeredDeviceCount | DECKS=${allDecks.size} (PENDING=${pendingDecks.size}, APPROVED=$approvedCount)")
                appendLog(TerminalLogLevel.SYS, "STAFF=${adminsList.size} | TEMPLATES=${curatedTemplates.size} (PUBLIC=${adminSettings.publicTemplatesEnabled}) | TICKETS_OPEN=$openTicketCount")
                appendLog(TerminalLogLevel.SYS, "SENTINEL_WATCH: FLAGGED_USERS=$flaggedUsersCount | UNREVIEWED_LOGS=$unreviewedLogsCount")
                appendLog(TerminalLogLevel.OK, "INSTITUTION='${adminSettings.institutionName}' | WATERMARK='${adminSettings.footerWatermark}' | SLIDES=${adminSettings.defaultSlideCount}")
                appendLog(TerminalLogLevel.OK, "UI_MOOD=${activeMood.name} (${activeMood.displayName})")
                val otaState = if (adminSettings.latestVersionCode > 0L) {
                    "${adminSettings.resolvedLatestVersionLabel()} (${adminSettings.resolvedUpdateHttpsUrl().ifBlank { "NO_URL" }})"
                } else "NONE"
                appendLog(TerminalLogLevel.SYS, "INSTALLED=v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) | OTA_LIVE=$otaState")
            }
            lower == "doctor" || lower == "autofix" -> {
                if (onRunAutoBugFix != null) {
                    onRunAutoBugFix()
                    appendLog(TerminalLogLevel.OK, "AUTO BUG FIX ENGINE DISPATCHED -> Repairing decks, local cache & /users parity.")
                } else {
                    appendLog(TerminalLogLevel.WARN, "Auto Bug Fix callback unavailable in standalone shell.")
                }
            }
            lower == "watch" || lower == "ai-admin" -> {
                if (onScanUsersWithAi != null) {
                    onScanUsersWithAi()
                    appendLog(TerminalLogLevel.OK, "AI ADMIN SENTINEL SCAN INITIATED -> Evaluating $flaggedUsersCount flagged / $unreviewedLogsCount alerts.")
                } else {
                    appendLog(TerminalLogLevel.WARN, "AI Sentinel scan unavailable.")
                }
            }
            lower == "templates on" || lower == "override templates on" -> {
                onSaveAdminSettings(adminSettings.copy(publicTemplatesEnabled = true))
                appendLog(TerminalLogLevel.WARN, "OVERRIDE APPLIED: publicTemplatesEnabled = TRUE")
            }
            lower == "templates off" || lower == "override templates off" -> {
                onSaveAdminSettings(adminSettings.copy(publicTemplatesEnabled = false))
                appendLog(TerminalLogLevel.WARN, "OVERRIDE APPLIED: publicTemplatesEnabled = FALSE (Templates locked)")
            }
            lower.startsWith("override slides ") -> {
                val num = cmd.substringAfter("override slides ").trim().toIntOrNull()
                if (num != null && num in 4..10) {
                    slideCountOverride = num.toFloat()
                    onSaveAdminSettings(adminSettings.copy(defaultSlideCount = num.toLong()))
                    appendLog(TerminalLogLevel.WARN, "OVERRIDE APPLIED: defaultSlideCount = $num")
                } else {
                    appendLog(TerminalLogLevel.ERR, "Usage: override slides <4..10>")
                }
            }
            lower.startsWith("override watermark ") -> {
                val wm = cmd.substringAfter("override watermark ").trim()
                if (wm.isNotBlank()) {
                    watermarkOverride = wm
                    onSaveAdminSettings(adminSettings.copy(footerWatermark = wm))
                    appendLog(TerminalLogLevel.WARN, "OVERRIDE APPLIED: footerWatermark = '$wm'")
                } else {
                    appendLog(TerminalLogLevel.ERR, "Watermark cannot be blank.")
                }
            }
            lower.startsWith("override institution ") -> {
                val inst = cmd.substringAfter("override institution ").trim()
                if (inst.isNotBlank()) {
                    institutionOverride = inst
                    onSaveAdminSettings(adminSettings.copy(institutionName = inst))
                    appendLog(TerminalLogLevel.WARN, "OVERRIDE APPLIED: institutionName = '$inst'")
                } else {
                    appendLog(TerminalLogLevel.ERR, "Institution name cannot be blank.")
                }
            }
            lower.startsWith("theme ") -> {
                val arg = lower.removePrefix("theme ").trim()
                val targetMood = when (arg) {
                    "matrix", "hacker", "neon_matrix_v5" -> AyzenixGlassMood.NEON_MATRIX_V5
                    "hypernova", "v5", "hypernova_v5" -> AyzenixGlassMood.HYPERNOVA_V5
                    "solar", "ember", "solar_ember_v5" -> AyzenixGlassMood.SOLAR_EMBER_V5
                    "prism", "liquid" -> AyzenixGlassMood.LIQUID_PRISM
                    "crimson", "pulse" -> AyzenixGlassMood.CRIMSON_ECLIPSE
                    "sapphire", "midnight" -> AyzenixGlassMood.COSMIC_SAPPHIRE
                    "cyber", "aurora" -> AyzenixGlassMood.AURORA_CYBER
                    else -> null
                }
                if (targetMood != null) {
                    onSelectGlassMood(targetMood)
                    appendLog(TerminalLogLevel.OK, "UI THEME OVERRIDE -> ${targetMood.displayName} [${targetMood.name}]")
                } else {
                    appendLog(TerminalLogLevel.ERR, "Unknown theme '$arg'. Try: matrix, hypernova, solar, prism, crimson, sapphire, cyber")
                }
            }
            lower == "approve pending" || lower == "approve all" -> {
                if (pendingDecks.isEmpty()) {
                    appendLog(TerminalLogLevel.SYS, "No pending GENERATED decks found in queue.")
                } else {
                    pendingDecks.forEach { deck ->
                        onModerateDeck(deck.id, DeckStatus.APPROVED, "Root Terminal Override Approved")
                        appendLog(TerminalLogLevel.OK, "APPROVED -> ${deck.topic.take(36)} (${deck.studentName})")
                    }
                    appendLog(TerminalLogLevel.WARN, "BATCH OVERRIDE COMPLETE: ${pendingDecks.size} deck(s) approved.")
                }
            }
            lower.startsWith("broadcast ") -> {
                val msg = cmd.substringAfter("broadcast ").trim()
                if (msg.isNotBlank()) {
                    onSendBroadcast(
                        "ROOT SYSTEM NOTICE",
                        msg,
                        "ALL_STUDENTS",
                        "URGENT",
                        ""
                    )
                    appendLog(TerminalLogLevel.WARN, "URGENT BROADCAST DISPATCHED TO ALL DEVICES: '$msg'")
                } else {
                    appendLog(TerminalLogLevel.ERR, "Usage: broadcast <announcement text>")
                }
            }
            else -> {
                appendLog(TerminalLogLevel.ERR, "Unknown command '$cmd'. Type 'help' to see valid root commands.")
            }
        }
    }

    val consoleScrollState = rememberScrollState()
    LaunchedEffect(terminalLogs.size) {
        consoleScrollState.animateScrollTo(consoleScrollState.maxValue)
    }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = HackerMatrixGreen,
        unfocusedBorderColor = HackerCharcoalBorder,
        focusedTextColor = HackerMatrixBright,
        unfocusedTextColor = HackerMatrixGreen,
        focusedLabelColor = HackerMatrixGreen,
        unfocusedLabelColor = TextSecondaryDark,
        cursorColor = HackerMatrixBright,
        focusedContainerColor = HackerCharcoal,
        unfocusedContainerColor = HackerCharcoal
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HackerCharcoal)
    ) {
        if (matrixFxEnabled) {
            MatrixDigitalRainBackdrop(modifier = Modifier.fillMaxSize())
        }

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.navigationBars,
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Terminal,
                                contentDescription = "Hacker Terminal",
                                tint = HackerMatrixBright
                            )
                            Column {
                                Text(
                                    text = "ROOT@AYZENIX://TERMINAL",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = HackerMatrixBright,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "ID: ${AyzenixIdCardHelper.OWNER_ID_CARD_NUMBER} • TIER 0 HACKER ROOT",
                                    fontFamily = FontFamily.Monospace,
                                    color = HackerMatrixGreen.copy(alpha = 0.85f),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("hacker_terminal_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Exit Terminal Mode",
                                tint = HackerMatrixGreen
                            )
                        }
                    },
                    actions = {
                        FilterChip(
                            selected = matrixFxEnabled,
                            onClick = { matrixFxEnabled = !matrixFxEnabled },
                            label = {
                                Text(
                                    text = if (matrixFxEnabled) "FX:ON" else "FX:OFF",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = HackerMatrixDeep,
                                selectedLabelColor = HackerMatrixBright,
                                containerColor = HackerCharcoalCard,
                                labelColor = TextSecondaryDark
                            ),
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .testTag("hacker_terminal_fx_toggle")
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = HackerCharcoalSurface.copy(alpha = 0.94f)
                    )
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .widthIn(max = 820.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Live Telemetry Matrix Strip
                Card(
                    colors = CardDefaults.cardColors(containerColor = HackerCharcoalSurface.copy(alpha = 0.94f)),
                    border = BorderStroke(1.2.dp, HackerMatrixGreen.copy(alpha = 0.72f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "[ LIVE KERNEL TELEMETRY ]",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                color = HackerMatrixBright,
                                style = MaterialTheme.typography.labelLarge
                            )
                            Surface(
                                color = HackerMatrixDeep,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, HackerMatrixBright.copy(alpha = 0.65f))
                            ) {
                                Text(
                                    text = "CLEARANCE: 100%",
                                    fontFamily = FontFamily.Monospace,
                                    color = HackerMatrixBright,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TerminalStatBox("DEVICES", registeredDeviceCount.toString(), HackerMatrixBright, Modifier.weight(1f))
                            TerminalStatBox("PENDING", pendingDecks.size.toString(), HackerAmberWarn, Modifier.weight(1f))
                            TerminalStatBox("STAFF", adminsList.size.toString(), HackerMatrixGreen, Modifier.weight(1f))
                            TerminalStatBox("TICKETS", openTicketCount.toString(), if (openTicketCount > 0) HackerAlertRed else HackerMatrixGreen, Modifier.weight(1f))
                        }

                        Text(
                            text = "OPERATOR: ${userEmail.ifBlank { "OWNER" }}  |  MOOD: ${activeMood.displayName.uppercase()}",
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.labelSmall,
                            color = HackerMatrixGreen.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // 2. Interactive Matrix Command Console
                Card(
                    colors = CardDefaults.cardColors(containerColor = HackerCharcoal.copy(alpha = 0.96f)),
                    border = BorderStroke(1.4.dp, HackerMatrixBright.copy(alpha = 0.78f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = ">> INTERACTIVE ROOT SHELL",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                color = HackerMatrixBright,
                                style = MaterialTheme.typography.labelLarge
                            )
                            OutlinedButton(
                                onClick = { executeCommand("clear") },
                                border = BorderStroke(1.dp, HackerCharcoalBorder),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteSweep,
                                    contentDescription = "Clear terminal",
                                    tint = HackerMatrixGreen,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("CLR", fontFamily = FontFamily.Monospace, color = HackerMatrixGreen, fontSize = 11.sp)
                            }
                        }

                        // Scrolling Matrix Output Log Window
                        Surface(
                            color = Color(0xFF050807),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, HackerCharcoalBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 175.dp, max = 230.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(consoleScrollState)
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                terminalLogs.forEach { entry ->
                                    Text(
                                        text = "${entry.timestamp} ${entry.level.prefix} ${entry.message}",
                                        fontFamily = FontFamily.Monospace,
                                        color = entry.level.color,
                                        style = TextStyle(
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.5.sp,
                                            lineHeight = 16.sp
                                        )
                                    )
                                }
                            }
                        }

                        // Quick Root Command Chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "status",
                                "doctor",
                                "watch",
                                "help",
                                "theme matrix",
                                "theme hypernova",
                                if (adminSettings.publicTemplatesEnabled) "templates off" else "templates on",
                                "approve pending"
                            ).forEach { quickCmd ->
                                Surface(
                                    color = HackerCharcoalCard,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, HackerMatrixGreen.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .clickable { executeCommand(quickCmd) }
                                        .testTag("terminal_quick_${quickCmd.replace(' ', '_')}")
                                ) {
                                    Text(
                                        text = "$ $quickCmd",
                                        fontFamily = FontFamily.Monospace,
                                        color = HackerMatrixBright,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        // Command Input Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = commandInput,
                                onValueChange = { commandInput = it },
                                placeholder = {
                                    Text(
                                        text = "root@ayzenix:~# enter command (e.g. status)",
                                        fontFamily = FontFamily.Monospace,
                                        color = HackerMatrixGreen.copy(alpha = 0.45f),
                                        fontSize = 12.sp
                                    )
                                },
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    color = HackerMatrixBright,
                                    fontSize = 13.sp
                                ),
                                colors = textFieldColors,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(
                                    onSend = {
                                        val cmd = commandInput
                                        commandInput = ""
                                        executeCommand(cmd)
                                    }
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("hacker_terminal_command_input")
                            )
                            Button(
                                onClick = {
                                    val cmd = commandInput
                                    commandInput = ""
                                    executeCommand(cmd)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HackerMatrixGreen,
                                    contentColor = HackerCharcoal
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("hacker_terminal_exec_button")
                            ) {
                                Text(
                                    text = "EXEC",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                // 3. Real System Overrides Deck
                Card(
                    colors = CardDefaults.cardColors(containerColor = HackerCharcoalSurface.copy(alpha = 0.95f)),
                    border = BorderStroke(1.2.dp, HackerCharcoalBorder),
                    shape = RoundedCornerShape(16.dp),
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
                            Icon(Icons.Rounded.Security, contentDescription = null, tint = HackerMatrixBright)
                            Text(
                                text = "SYSTEM OVERRIDES // GLOBAL ROOT",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                color = HackerMatrixBright,
                                style = MaterialTheme.typography.titleSmall
                            )
                        }

                        // Toggle: Public Templates Lockdown Override
                        Surface(
                            color = HackerCharcoalCard,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, HackerCharcoalBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "PUBLIC TEMPLATES OVERRIDE",
                                        fontFamily = FontFamily.Monospace,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(
                                        text = if (adminSettings.publicTemplatesEnabled) {
                                            "ACTIVE: All users can view curated templates"
                                        } else {
                                            "LOCKED: Curated templates hidden by Root"
                                        },
                                        fontFamily = FontFamily.Monospace,
                                        color = if (adminSettings.publicTemplatesEnabled) HackerMatrixGreen else HackerAmberWarn,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                Switch(
                                    checked = adminSettings.publicTemplatesEnabled,
                                    onCheckedChange = { enabled ->
                                        onSaveAdminSettings(adminSettings.copy(publicTemplatesEnabled = enabled))
                                        appendLog(
                                            TerminalLogLevel.WARN,
                                            "SWITCH OVERRIDE -> publicTemplatesEnabled = $enabled"
                                        )
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = HackerCharcoal,
                                        checkedTrackColor = HackerMatrixBright,
                                        uncheckedThumbColor = TextSecondaryDark,
                                        uncheckedTrackColor = HackerCharcoal
                                    ),
                                    modifier = Modifier.testTag("terminal_override_templates_switch")
                                )
                            }
                        }

                        // UI Theme Matrix Quick Switcher
                        Text(
                            text = "LIVE UI SKIN OVERRIDE",
                            fontFamily = FontFamily.Monospace,
                            color = HackerMatrixGreen,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                AyzenixGlassMood.NEON_MATRIX_V5 to "Matrix Cyber",
                                AyzenixGlassMood.HYPERNOVA_V5 to "HyperNova v5",
                                AyzenixGlassMood.SOLAR_EMBER_V5 to "Solar Ember",
                                AyzenixGlassMood.AURORA_CYBER to "Classic Cyber"
                            ).forEach { (moodOption, shortName) ->
                                val selected = activeMood == moodOption
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        onSelectGlassMood(moodOption)
                                        appendLog(TerminalLogLevel.OK, "THEME OVERRIDE -> ${moodOption.displayName}")
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.Palette,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = shortName,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = HackerMatrixDeep,
                                        selectedLabelColor = HackerMatrixBright,
                                        selectedLeadingIconColor = HackerMatrixBright,
                                        containerColor = HackerCharcoalCard,
                                        labelColor = TextSecondaryDark
                                    )
                                )
                            }
                        }

                        HorizontalDivider(color = HackerCharcoalBorder)

                        // Watermark & Institution Override Fields
                        OutlinedTextField(
                            value = institutionOverride,
                            onValueChange = { institutionOverride = it },
                            label = { Text("GLOBAL INSTITUTION OVERRIDE", fontFamily = FontFamily.Monospace) },
                            singleLine = true,
                            textStyle = TextStyle(fontFamily = FontFamily.Monospace, color = HackerMatrixBright),
                            colors = textFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = watermarkOverride,
                            onValueChange = { watermarkOverride = it },
                            label = { Text("GLOBAL FOOTER WATERMARK OVERRIDE", fontFamily = FontFamily.Monospace) },
                            singleLine = true,
                            textStyle = TextStyle(fontFamily = FontFamily.Monospace, color = HackerMatrixBright),
                            colors = textFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Slide Count Override Chips
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "DEFAULT SLIDE COUNT OVERRIDE",
                                fontFamily = FontFamily.Monospace,
                                color = HackerMatrixGreen,
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(
                                text = "${slideCountOverride.roundToInt()} SLIDES",
                                fontFamily = FontFamily.Monospace,
                                color = HackerMatrixBright,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(4, 5, 6, 8, 10).forEach { count ->
                                FilterChip(
                                    selected = slideCountOverride.roundToInt() == count,
                                    onClick = { slideCountOverride = count.toFloat() },
                                    label = { Text("$count", fontFamily = FontFamily.Monospace) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = HackerMatrixDeep,
                                        selectedLabelColor = HackerMatrixBright,
                                        containerColor = HackerCharcoalCard,
                                        labelColor = TextSecondaryDark
                                    )
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val nextSettings = adminSettings.copy(
                                    institutionName = institutionOverride.trim().ifBlank { "AYZENIX Institute" },
                                    footerWatermark = watermarkOverride.trim().ifBlank { "AYZENIX • Hack The Limits" },
                                    defaultSlideCount = slideCountOverride.roundToInt().toLong().coerceIn(4L, 10L)
                                )
                                onSaveAdminSettings(nextSettings)
                                appendLog(
                                    TerminalLogLevel.WARN,
                                    "GLOBAL OVERRIDE COMMITTED -> INST='${nextSettings.institutionName}', SLIDES=${nextSettings.defaultSlideCount}"
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HackerMatrixGreen,
                                contentColor = HackerCharcoal
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("terminal_apply_global_overrides_button")
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "COMMIT GLOBAL SYSTEM OVERRIDES",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                // 3.5 Wireless OTA Release Push (No USB Cable Needed)
                Card(
                    colors = CardDefaults.cardColors(containerColor = HackerCharcoalSurface.copy(alpha = 0.96f)),
                    border = BorderStroke(1.2.dp, HackerMatrixGreen.copy(alpha = 0.72f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("terminal_ota_release_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = HackerMatrixBright)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "WIRELESS OTA RELEASE PUSH (NO USB)",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = HackerMatrixBright,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "CURRENT APK: v${BuildConfig.VERSION_NAME} (BUILD ${BuildConfig.VERSION_CODE})",
                                    fontFamily = FontFamily.Monospace,
                                    color = HackerMatrixGreen,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        Text(
                            text = "Publish a new version + HTTPS APK download link directly to all devices. Every user gets the update prompt wirelessly on next open.",
                            color = TextSecondaryDark,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = otaBuildCodeText,
                                onValueChange = { otaBuildCodeText = it.filter { ch -> ch.isDigit() }.take(6) },
                                label = { Text("BUILD CODE", fontFamily = FontFamily.Monospace) },
                                placeholder = { Text("${BuildConfig.VERSION_CODE + 1}", fontFamily = FontFamily.Monospace) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                textStyle = TextStyle(fontFamily = FontFamily.Monospace, color = HackerMatrixBright),
                                colors = textFieldColors,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(0.42f)
                            )
                            OutlinedTextField(
                                value = otaVersionName,
                                onValueChange = { if (it.length <= 32) otaVersionName = it },
                                label = { Text("VERSION", fontFamily = FontFamily.Monospace) },
                                placeholder = { Text("5.2.0", fontFamily = FontFamily.Monospace) },
                                singleLine = true,
                                textStyle = TextStyle(fontFamily = FontFamily.Monospace, color = HackerMatrixBright),
                                colors = textFieldColors,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(0.58f)
                            )
                        }
                        OutlinedTextField(
                            value = otaDownloadUrl,
                            onValueChange = { if (it.length <= 400) otaDownloadUrl = it },
                            label = { Text("HTTPS APK DOWNLOAD LINK", fontFamily = FontFamily.Monospace) },
                            placeholder = { Text("https://drive.google.com/... or https://github.com/...", fontFamily = FontFamily.Monospace) },
                            singleLine = true,
                            textStyle = TextStyle(fontFamily = FontFamily.Monospace, color = HackerMatrixBright),
                            colors = textFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = otaChangelog,
                            onValueChange = { if (it.length <= 600) otaChangelog = it },
                            label = { Text("CHANGELOG / RELEASE NOTES", fontFamily = FontFamily.Monospace) },
                            minLines = 2,
                            maxLines = 3,
                            textStyle = TextStyle(fontFamily = FontFamily.Monospace, color = HackerMatrixBright),
                            colors = textFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "FORCE UPDATE (HIDE LATER)",
                                fontFamily = FontFamily.Monospace,
                                color = HackerMatrixGreen,
                                style = MaterialTheme.typography.labelSmall
                            )
                            Switch(
                                checked = otaForceUpdate,
                                onCheckedChange = { otaForceUpdate = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = HackerCharcoal,
                                    checkedTrackColor = HackerMatrixBright,
                                    uncheckedThumbColor = TextSecondaryDark,
                                    uncheckedTrackColor = HackerCharcoal
                                )
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "DISPATCH URGENT PUSH BROADCAST",
                                fontFamily = FontFamily.Monospace,
                                color = HackerMatrixGreen,
                                style = MaterialTheme.typography.labelSmall
                            )
                            Switch(
                                checked = otaAlsoBroadcast,
                                onCheckedChange = { otaAlsoBroadcast = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = HackerCharcoal,
                                    checkedTrackColor = HackerMatrixBright,
                                    uncheckedThumbColor = TextSecondaryDark,
                                    uncheckedTrackColor = HackerCharcoal
                                )
                            )
                        }
                        Button(
                            onClick = {
                                val parsedCode = otaBuildCodeText.trim().toLongOrNull() ?: 0L
                                val candidate = adminSettings.copy(
                                    latestVersionCode = parsedCode,
                                    latestVersionName = otaVersionName.trim(),
                                    updateApkUrl = otaDownloadUrl.trim(),
                                    updateChangelog = otaChangelog.trim(),
                                    forceUpdate = otaForceUpdate
                                )
                                val cleanUrl = candidate.resolvedUpdateHttpsUrl()
                                if (parsedCode <= 0L || cleanUrl.isBlank()) {
                                    appendLog(TerminalLogLevel.ERR, "OTA PUSH FAILED -> Provide valid Build Code > 0 and HTTPS URL.")
                                } else {
                                    val finalized = candidate.copy(updateApkUrl = cleanUrl)
                                    onSaveAdminSettings(finalized)
                                    appendLog(
                                        TerminalLogLevel.WARN,
                                        "OTA RELEASE PUSHED -> ${finalized.resolvedLatestVersionLabel()} [$cleanUrl]"
                                    )
                                    if (otaAlsoBroadcast) {
                                        onSendBroadcast(
                                            "New Update Available: ${finalized.resolvedLatestVersionLabel()}",
                                            finalized.updateChangelog.ifBlank {
                                                "Tap Download Update inside AYZENIX to get ${finalized.resolvedLatestVersionLabel()} wirelessly!"
                                            },
                                            "ALL_STUDENTS",
                                            "URGENT",
                                            ""
                                        )
                                        appendLog(TerminalLogLevel.OK, "OTA PUSH BROADCAST DISPATCHED TO ALL DEVICES")
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HackerMatrixGreen,
                                contentColor = HackerCharcoal
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("terminal_push_ota_button")
                        ) {
                            Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "PUSH OTA UPDATE LIVE",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                // 4. Batch Submission & Urgent Broadcast Overrides
                Card(
                    colors = CardDefaults.cardColors(containerColor = HackerCharcoalSurface.copy(alpha = 0.95f)),
                    border = BorderStroke(1.2.dp, HackerCharcoalBorder),
                    shape = RoundedCornerShape(16.dp),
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
                            Icon(Icons.Rounded.Campaign, contentDescription = null, tint = HackerAmberWarn)
                            Text(
                                text = "URGENT BROADCAST & DECK OVERRIDES",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                color = HackerAmberWarn,
                                style = MaterialTheme.typography.titleSmall
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { executeCommand("approve pending") },
                                enabled = pendingDecks.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HackerMatrixDeep,
                                    contentColor = HackerMatrixBright
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("terminal_approve_pending_button")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "APPROVE ALL (${pendingDecks.size})",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            OutlinedButton(
                                onClick = onOpenAdminCenter,
                                border = BorderStroke(1.dp, HackerMatrixGreen.copy(alpha = 0.65f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = HackerMatrixGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "COMMAND UI",
                                    fontFamily = FontFamily.Monospace,
                                    color = HackerMatrixGreen,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }

                        HorizontalDivider(color = HackerCharcoalBorder)

                        OutlinedTextField(
                            value = broadcastTitle,
                            onValueChange = { broadcastTitle = it },
                            label = { Text("URGENT BROADCAST TITLE", fontFamily = FontFamily.Monospace) },
                            placeholder = { Text("e.g. SYSTEM OVERRIDE ALERT", fontFamily = FontFamily.Monospace) },
                            singleLine = true,
                            textStyle = TextStyle(fontFamily = FontFamily.Monospace, color = HackerMatrixBright),
                            colors = textFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = broadcastMessage,
                            onValueChange = { broadcastMessage = it },
                            label = { Text("BROADCAST PAYLOAD MESSAGE", fontFamily = FontFamily.Monospace) },
                            minLines = 2,
                            maxLines = 3,
                            textStyle = TextStyle(fontFamily = FontFamily.Monospace, color = HackerMatrixBright),
                            colors = textFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                val titleClean = broadcastTitle.trim().ifBlank { "ROOT SYSTEM OVERRIDE" }
                                val msgClean = broadcastMessage.trim()
                                if (msgClean.isNotBlank()) {
                                    onSendBroadcast(titleClean, msgClean, "ALL_STUDENTS", "URGENT", "")
                                    appendLog(TerminalLogLevel.WARN, "URGENT BROADCAST SENT -> [$titleClean] $msgClean")
                                    broadcastTitle = ""
                                    broadcastMessage = ""
                                }
                            },
                            enabled = broadcastMessage.trim().isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HackerAmberWarn,
                                contentColor = HackerCharcoal
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("terminal_dispatch_broadcast_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "DISPATCH URGENT ROOT BROADCAST",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TerminalStatBox(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = HackerCharcoalCard,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, HackerCharcoalBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = label,
                fontFamily = FontFamily.Monospace,
                color = TextSecondaryDark,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MatrixDigitalRainBackdrop(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "matrix_rain_transition")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "matrix_rain_phase"
    )
    val textMeasurer = rememberTextMeasurer()
    val glyphSets = remember {
        listOf("0", "1", "A", "Y", "Z", "X", "#", "9", "7", "F", "C", "E", ">", "_")
    }
    val glyphStyle = remember {
        TextStyle(
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }

    Canvas(modifier = modifier) {
        // Subtle dark charcoal scanline pattern
        val scanStep = 14f
        var yScan = 0f
        while (yScan < size.height) {
            drawLine(
                color = HackerMatrixGreen.copy(alpha = 0.035f),
                start = Offset(0f, yScan),
                end = Offset(size.width, yScan),
                strokeWidth = 1f
            )
            yScan += scanStep
        }

        // Responsive Matrix Green falling columns computed purely from DrawScope size
        val columnCount = (size.width / 54f).roundToInt().coerceIn(6, 18)
        val colSpacing = size.width / columnCount
        val trailLength = 8

        for (col in 0 until columnCount) {
            val speedFactor = 1f + (col % 3) * 0.35f
            val offsetSeed = (col * 0.19f) % 1f
            val headProgress = ((phase * speedFactor + offsetSeed) % 1f)
            val x = col * colSpacing + colSpacing * 0.25f
            val headY = headProgress * (size.height + 240f) - 120f

            for (step in 0 until trailLength) {
                val glyphY = headY - step * 26f
                if (glyphY in -24f..size.height) {
                    val alpha = if (step == 0) 0.26f else ((1f - step.toFloat() / trailLength) * 0.14f)
                    val color = if (step == 0) {
                        HackerMatrixBright.copy(alpha = alpha)
                    } else {
                        HackerMatrixGreen.copy(alpha = alpha)
                    }
                    val glyph = glyphSets[(col * 5 + step + (phase * 12).toInt()) % glyphSets.size]
                    val measured = textMeasurer.measure(glyph, glyphStyle)
                    drawText(
                        textLayoutResult = measured,
                        color = color,
                        topLeft = Offset(x, glyphY)
                    )
                }
            }
        }
    }
}
