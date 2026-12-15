package com.example.ui.screens.tools

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AiToolsRepository
import com.example.data.QuotaErrorSanitizer
import com.example.model.WhatsAppAiDraft
import com.example.model.WhatsAppReplyTone
import com.example.security.DeviceCryptoVault
import com.example.security.SecurityUrlSanitizer
import com.example.ui.components.AyzenixQuotaErrorBanner
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextSecondaryDark
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch

private const val WA_PREFS_NAME = "ayzenix_whatsapp_bridge"
private const val KEY_MY_NUMBER = "my_wa_number"
private const val KEY_MY_NAME = "my_wa_name"
private const val KEY_CUSTOM_PERSONA = "custom_wa_persona"
private const val KEY_CLOUD_PHONE_ID = "meta_phone_number_id"
private const val KEY_CLOUD_TOKEN = "meta_cloud_token"
private const val KEY_CLOUD_TOKEN_ENC = "meta_cloud_token_enc"
private const val DEFAULT_WHATSAPP_NUMBER = "+91 7631452816"

private data class PersonaPreset(
    val label: String,
    val instruction: String
)

private val PERSONA_PRESETS = listOf(
    PersonaPreset(
        label = "Classes & Notes",
        instruction = "Answer students warmly in Hinglish about classes, PDF notes, assignments, and schedules on +91 7631452816."
    ),
    PersonaPreset(
        label = "PPT & AI Help",
        instruction = "Help people with AYZENIX AI presentations, slide topics, PPTX/PDF downloads, and project guidance."
    ),
    PersonaPreset(
        label = "Friendly Auto-Reply",
        instruction = "Give clear, polite, helpful answers on behalf of Ayush (+91 7631452816) and let them know I will follow up shortly if needed."
    )
)

private data class WhatsAppReplyLogItem(
    val recipientOrSender: String,
    val incomingSnippet: String,
    val sentReply: String,
    val viaChannel: String
)

private fun normalizeWaDigits(rawNumber: String): String {
    val digits = rawNumber.filter { it.isDigit() }
    return when {
        digits.length == 10 -> "91$digits"
        digits.length == 11 && digits.startsWith("0") -> "91${digits.drop(1)}"
        else -> digits
    }
}

@Composable
fun WhatsAppAiPanel() {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val repository = remember(context) { AiToolsRepository(context) }
    val scope = rememberCoroutineScope()
    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences(WA_PREFS_NAME, Context.MODE_PRIVATE)
    }

    // Auto-bind +91 7631452816 by default when not previously customized
    val initialNumber = remember(prefs) {
        val stored = prefs.getString(KEY_MY_NUMBER, "").orEmpty().trim()
        if (stored.isBlank()) {
            prefs.edit().putString(KEY_MY_NUMBER, DEFAULT_WHATSAPP_NUMBER).apply()
            DEFAULT_WHATSAPP_NUMBER
        } else {
            stored
        }
    }

    var myNumber by remember { mutableStateOf(initialNumber) }
    var myName by remember { mutableStateOf(prefs.getString(KEY_MY_NAME, "Ayush").orEmpty()) }
    var customInstructions by remember {
        mutableStateOf(
            prefs.getString(KEY_CUSTOM_PERSONA, "").orEmpty().ifBlank { PERSONA_PRESETS.first().instruction }
        )
    }
    var cloudPhoneId by remember { mutableStateOf(prefs.getString(KEY_CLOUD_PHONE_ID, "").orEmpty()) }
    var cloudToken by remember {
        mutableStateOf(
            DeviceCryptoVault.getEncryptedSecret(
                prefs = prefs,
                encryptedKey = KEY_CLOUD_TOKEN_ENC,
                legacyPlaintextKey = KEY_CLOUD_TOKEN
            )
        )
    }
    var showNumberSetup by remember { mutableStateOf(false) }

    var recipientNumber by remember { mutableStateOf("") }
    var senderName by remember { mutableStateOf("") }
    var incomingMessage by remember { mutableStateOf("") }
    var selectedTone by remember { mutableStateOf(WhatsAppReplyTone.HINGLISH_FRIENDLY) }

    var isGenerating by remember { mutableStateOf(false) }
    var isSendingCloud by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf<WhatsAppAiDraft?>(null) }
    var editableReply by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val replyLog = remember { mutableStateListOf<WhatsAppReplyLogItem>() }

    val textFieldColors = AyzenixDefaults.cyberTextFieldColors()
    val isCloudConfigured = cloudPhoneId.isNotBlank() && cloudToken.isNotBlank()
    val waDigits = normalizeWaDigits(myNumber.ifBlank { DEFAULT_WHATSAPP_NUMBER })
    val waChatLink = "https://wa.me/$waDigits"

    fun saveBridgeConfig() {
        val resolvedNumber = myNumber.trim().ifBlank { DEFAULT_WHATSAPP_NUMBER }
        myNumber = resolvedNumber
        prefs.edit()
            .putString(KEY_MY_NUMBER, resolvedNumber)
            .putString(KEY_MY_NAME, myName.trim().ifBlank { "Ayush" })
            .putString(KEY_CUSTOM_PERSONA, customInstructions.trim())
            .putString(KEY_CLOUD_PHONE_ID, cloudPhoneId.trim())
            .apply()
        DeviceCryptoVault.putEncryptedSecret(
            prefs = prefs,
            encryptedKey = KEY_CLOUD_TOKEN_ENC,
            legacyPlaintextKey = KEY_CLOUD_TOKEN,
            plaintext = cloudToken.trim()
        )
        statusMessage = if (isCloudConfigured) {
            "WhatsApp $resolvedNumber & Cloud API encrypted via Android Keystore!"
        } else {
            "WhatsApp $resolvedNumber linked! AI is ready to answer people from this number."
        }
        errorMessage = null
        showNumberSetup = false
    }

    fun openWhatsAppChatUrl(url: String) {
        val safeUrl = SecurityUrlSanitizer.sanitizeExternalWebUrl(url)
        if (safeUrl.isBlank()) {
            errorMessage = "Blocked unsafe WhatsApp link."
            return
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl))
        runCatching { context.startActivity(intent) }.onFailure {
            clipboard.setText(AnnotatedString(safeUrl))
            errorMessage = "WhatsApp could not open directly. Link copied: $safeUrl"
        }
    }

    fun shareMyAiWhatsAppLink() {
        val shareText = "Message ${myName.ifBlank { "Ayush" }} on WhatsApp ($myNumber) for AI-powered help & instant answers: $waChatLink"
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        runCatching {
            context.startActivity(Intent.createChooser(shareIntent, "Share WhatsApp AI Link"))
        }.onFailure {
            clipboard.setText(AnnotatedString(waChatLink))
            statusMessage = "Copied WhatsApp link: $waChatLink"
        }
    }

    fun generateReply() {
        val cleanIncoming = incomingMessage.trim()
        if (cleanIncoming.isBlank()) {
            errorMessage = "Paste or type the incoming WhatsApp message to answer."
            return
        }
        isGenerating = true
        errorMessage = null
        statusMessage = null
        scope.launch {
            try {
                val result = repository.generateWhatsAppReply(
                    incomingMessage = cleanIncoming,
                    senderName = senderName.trim(),
                    ownerDisplayName = myName.trim().ifBlank { "Ayush" },
                    tone = selectedTone,
                    customInstructions = customInstructions.trim(),
                    linkedNumber = myNumber.trim().ifBlank { DEFAULT_WHATSAPP_NUMBER }
                )
                draft = result
                editableReply = result.replyText
            } catch (e: TimeoutCancellationException) {
                errorMessage = "WhatsApp AI timed out after 45s. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorMessage = QuotaErrorSanitizer.sanitizeAiError(e, "Failed to generate WhatsApp reply.")
            } finally {
                isGenerating = false
            }
        }
    }

    fun launchPersonalWhatsApp() {
        val reply = editableReply.trim()
        if (reply.isBlank()) {
            errorMessage = "Generate or type a reply first."
            return
        }
        val digits = normalizeWaDigits(recipientNumber).ifBlank { "917631452816" }
        val encoded = Uri.encode(reply)
        val waUrl = "https://wa.me/$digits?text=$encoded"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(waUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        clipboard.setText(AnnotatedString(reply))
        replyLog.add(
            0,
            WhatsAppReplyLogItem(
                recipientOrSender = senderName.trim().ifBlank { recipientNumber.ifBlank { "WhatsApp Chat" } },
                incomingSnippet = incomingMessage.trim().take(60),
                sentReply = reply,
                viaChannel = "WhatsApp ($myNumber)"
            )
        )
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, reply)
            }
            runCatching {
                context.startActivity(Intent.createChooser(fallback, "Send WhatsApp Reply"))
            }.onFailure {
                errorMessage = "Could not open WhatsApp. Reply copied — paste directly in WhatsApp."
                clipboard.setText(AnnotatedString(reply))
            }
        }
    }

    fun sendAutomatedCloudReply() {
        val reply = editableReply.trim()
        if (reply.isBlank()) {
            errorMessage = "Generate or enter a reply message first."
            return
        }
        val normalizedTarget = normalizeWaDigits(recipientNumber)
        isSendingCloud = true
        errorMessage = null
        statusMessage = null
        scope.launch {
            repository.sendViaWhatsAppCloudApi(
                phoneNumberId = cloudPhoneId,
                accessToken = cloudToken,
                recipientDigits = normalizedTarget,
                messageBody = reply
            ).fold(
                onSuccess = { msgId ->
                    replyLog.add(
                        0,
                        WhatsAppReplyLogItem(
                            recipientOrSender = senderName.trim().ifBlank { recipientNumber },
                            incomingSnippet = incomingMessage.trim().take(60),
                            sentReply = reply,
                            viaChannel = "Cloud Auto-Send ($myNumber)"
                        )
                    )
                    statusMessage = "Auto-sent from $myNumber via Cloud API! Meta ID: $msgId"
                },
                onFailure = { err ->
                    errorMessage = err.localizedMessage ?: "Meta Cloud API send failed."
                }
            )
            isSendingCloud = false
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Active Linked WhatsApp Number (+91 7631452816) Status Card
        item {
            Card(
                colors = AyzenixDefaults.cardColors(),
                border = AyzenixDefaults.subtleBorder(0.75f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("whatsapp_linked_number_card")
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Chat, contentDescription = null, tint = EmeraldAccent)
                            Column {
                                Text(
                                    text = "WhatsApp AI Auto-Responder",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = buildString {
                                        append("Linked: $myNumber • AI Integrated")
                                        if (isCloudConfigured) append(" • Cloud Auto-Send On")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        TextButton(
                            onClick = { showNumberSetup = !showNumberSetup },
                            modifier = Modifier.testTag("toggle_whatsapp_setup_button")
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (showNumberSetup) "Hide" else "Setup")
                        }
                    }

                    // Active Number & Direct Chat Link Bar
                    Surface(
                        color = EmeraldSoft,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Link, contentDescription = null, tint = EmeraldAccent, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Customer Chat Link: wa.me/$waDigits",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(waChatLink))
                                        statusMessage = "Copied WhatsApp link ($waChatLink)!"
                                    },
                                    border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("copy_wa_link_button")
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = EmeraldAccent, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Copy Link", color = Color.White, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = ::shareMyAiWhatsAppLink,
                                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("share_wa_link_button")
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Share", color = Color.White, maxLines = 1)
                                }
                                Button(
                                    onClick = { openWhatsAppChatUrl(waChatLink) },
                                    colors = AyzenixDefaults.primaryCtaColors(),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("open_linked_wa_chat_button")
                                ) {
                                    Text("Test Chat", fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }
                    }

                    // Quick Persona / FAQ Presets
                    Text(
                        text = "AI Auto-Reply Role Presets for $myNumber",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonCyan
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PERSONA_PRESETS.forEach { preset ->
                            FilterChip(
                                selected = customInstructions.trim() == preset.instruction.trim(),
                                onClick = {
                                    customInstructions = preset.instruction
                                    prefs.edit().putString(KEY_CUSTOM_PERSONA, preset.instruction).apply()
                                    statusMessage = "AI persona updated: ${preset.label}"
                                },
                                label = { Text(preset.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                                    selectedLabelColor = NeonCyan
                                )
                            )
                        }
                    }

                    if (showNumberSetup) {
                        Surface(
                            color = CyberVoid.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CyberBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "Number & Cloud API Setup",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = NeonCyan
                                    )
                                }
                                Button(
                                    onClick = {
                                        myNumber = "+91 7631452816"
                                        myName = "Ayush"
                                        saveBridgeConfig()
                                        statusMessage = "Real WhatsApp (+91 7631452816) successfully connected and AI responder armed!"
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldAccent,
                                        contentColor = Color.Black
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("connect_real_whatsapp_button")
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Connect Real WhatsApp (+91 7631452816)", fontWeight = FontWeight.Bold)
                                }
                                OutlinedTextField(
                                    value = myName,
                                    onValueChange = { myName = it },
                                    label = { Text("Your Name / Business Name") },
                                    singleLine = true,
                                    colors = textFieldColors,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = myNumber,
                                    onValueChange = { myNumber = it },
                                    label = { Text("Linked WhatsApp Number (with +91)") },
                                    placeholder = { Text(DEFAULT_WHATSAPP_NUMBER) },
                                    singleLine = true,
                                    colors = textFieldColors,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("whatsapp_my_number_input")
                                )
                                OutlinedTextField(
                                    value = customInstructions,
                                    onValueChange = { customInstructions = it },
                                    label = { Text("How AI should answer from $myNumber") },
                                    placeholder = { Text("e.g. Answer questions about classes, PPTs, notes, and timings") },
                                    minLines = 2,
                                    maxLines = 4,
                                    colors = textFieldColors,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.Key, contentDescription = null, tint = EmeraldAccent, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "Optional: Meta WhatsApp Business Cloud API (Direct 1-Tap Cloud Send)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldAccent
                                    )
                                }
                                Text(
                                    text = "Without Cloud credentials, replies open directly in your personal WhatsApp app in 1 tap. Connect Meta Phone Number ID & Bearer Token below for direct API dispatch from $myNumber.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondaryDark
                                )
                                OutlinedTextField(
                                    value = cloudPhoneId,
                                    onValueChange = { cloudPhoneId = it },
                                    label = { Text("Meta Phone Number ID (Optional)") },
                                    singleLine = true,
                                    colors = textFieldColors,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = cloudToken,
                                    onValueChange = { cloudToken = it },
                                    label = { Text("WhatsApp Cloud Bearer Token (Optional)") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    colors = textFieldColors,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Surface(
                                    color = EmeraldSoft,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "How to get Meta Cloud API credentials:",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = EmeraldAccent
                                        )
                                        Text(
                                            text = "1. Visit developers.facebook.com & create a free app.\n2. Add WhatsApp product -> Getting Started.\n3. Copy your Phone Number ID and Access Token here.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White
                                        )
                                    }
                                }
                                Button(
                                    onClick = ::saveBridgeConfig,
                                    colors = AyzenixDefaults.primaryCtaColors(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("save_whatsapp_config_button")
                                ) {
                                    Text("Save WhatsApp Settings", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Compose / Incoming Message Reply Card
        item {
            Card(
                colors = AyzenixDefaults.cardColors(),
                border = AyzenixDefaults.subtleBorder(0.55f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Reply from $myNumber with AI",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = recipientNumber,
                            onValueChange = { recipientNumber = it },
                            label = { Text("Customer No. (+91...)") },
                            placeholder = { Text("98XXXXXXXX") },
                            singleLine = true,
                            colors = textFieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("whatsapp_recipient_input")
                        )
                        OutlinedTextField(
                            value = senderName,
                            onValueChange = { senderName = it },
                            label = { Text("Contact Name") },
                            placeholder = { Text("Rahul") },
                            singleLine = true,
                            colors = textFieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = incomingMessage,
                        onValueChange = { incomingMessage = it },
                        label = { Text("Customer / Friend WhatsApp Message *") },
                        placeholder = { Text("Paste their message, e.g. 'Bhai kal assignment PPT bhej dega kya?'") },
                        minLines = 3,
                        maxLines = 5,
                        colors = textFieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("whatsapp_incoming_input")
                    )

                    Text("Reply Tone", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WhatsAppReplyTone.entries.forEach { tone ->
                            FilterChip(
                                selected = selectedTone == tone,
                                onClick = { selectedTone = tone },
                                label = { Text(tone.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                                    selectedLabelColor = NeonCyan
                                )
                            )
                        }
                    }

                    Button(
                        onClick = ::generateReply,
                        enabled = !isGenerating && incomingMessage.isNotBlank(),
                        colors = AyzenixDefaults.primaryCtaColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("generate_whatsapp_reply_button")
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.Black, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Crafting Reply...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Generate AI Reply", fontWeight = FontWeight.Bold)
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

        statusMessage?.let { msg ->
            item {
                Surface(
                    color = EmeraldSoft,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldAccent)
                        Text(msg, color = Color.White, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        if (draft != null || editableReply.isNotBlank()) {
            item {
                Card(
                    colors = AyzenixDefaults.cardColors(),
                    border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(20.dp),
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
                            Text(
                                text = "AI Reply ($myNumber)",
                                style = MaterialTheme.typography.titleMedium,
                                color = EmeraldAccent,
                                fontWeight = FontWeight.Bold
                            )
                            draft?.detectedIntent?.takeIf { it.isNotBlank() }?.let { intentLabel ->
                                Surface(color = NeonCyan.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        text = intentLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonCyan,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = editableReply,
                            onValueChange = { editableReply = it },
                            label = { Text("Editable WhatsApp Answer") },
                            minLines = 3,
                            maxLines = 6,
                            colors = textFieldColors,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("whatsapp_editable_reply_input")
                        )

                        draft?.alternativeShortReply?.takeIf { it.isNotBlank() }?.let { quick ->
                            TextButton(onClick = { editableReply = quick }) {
                                Text("Use Quick 1-Line Reply: \"$quick\"", maxLines = 1)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = ::launchPersonalWhatsApp,
                                colors = AyzenixDefaults.primaryCtaColors(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("send_via_personal_whatsapp_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Send via WhatsApp", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(editableReply))
                                    statusMessage = "Reply copied!"
                                },
                                border = BorderStroke(1.dp, CyberBorder),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy reply", modifier = Modifier.size(16.dp))
                            }
                        }

                        if (isCloudConfigured) {
                            Button(
                                onClick = ::sendAutomatedCloudReply,
                                enabled = !isSendingCloud && normalizeWaDigits(recipientNumber).length >= 8,
                                colors = AyzenixDefaults.crimsonCtaColors(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("send_via_cloud_api_button")
                            ) {
                                if (isSendingCloud) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Auto-Sending via Meta API...", fontWeight = FontWeight.Bold)
                                } else {
                                    Text("Direct Auto-Send (Cloud API)", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (replyLog.isNotEmpty()) {
            item {
                Card(
                    colors = AyzenixDefaults.cardColors(),
                    border = AyzenixDefaults.subtleBorder(0.45f),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Recent Replies (${replyLog.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = NeonCyan,
                            fontWeight = FontWeight.Bold
                        )
                        replyLog.take(5).forEach { entry ->
                            Surface(
                                color = CyberVoid.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, CyberBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "${entry.recipientOrSender} • ${entry.viaChannel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldAccent,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (entry.incomingSnippet.isNotBlank()) {
                                        Text(
                                            text = "Q: ${entry.incomingSnippet}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondaryDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = entry.sentReply,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
