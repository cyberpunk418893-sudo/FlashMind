package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AdminSettings
import com.example.model.AdminUserRecord
import com.example.model.AyzenixIdCardHelper
import com.example.model.BroadcastAnnouncement
import com.example.model.ClassroomShare
import com.example.model.DownloadStats
import com.example.model.FcmDeviceRecord
import com.example.model.PresentationDeck
import com.example.model.WebsiteDownloadEvent
import com.example.model.PresenterProfile
import com.example.model.SlideThemeId
import com.example.model.StudySession
import com.example.model.StudySessionStatus
import com.example.model.UserRole
import com.example.ui.components.AyzenixIdentityCardData
import com.example.ui.components.AyzenixIdentityCardDialog
import com.example.ui.theme.AyzenixDefaults
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCard
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.HackerCharcoal
import com.example.ui.theme.HackerMatrixBright
import com.example.ui.theme.HackerMatrixDeep
import com.example.ui.theme.HackerMatrixGreen
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlasmaViolet
import com.example.ui.theme.PlasmaVioletSoft
import com.example.ui.theme.StarAmber
import com.example.ui.theme.TextSecondaryDark
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

private data class FirebaseQuickChip(
    val tabKey: String,
    val label: String,
    val countText: String,
    val accent: Color,
    val tag: String
)

private data class MissingProfileDeckCreator(
    val userId: String,
    val studentName: String,
    val rollNumber: String,
    val course: String,
    val institution: String,
    val preferredThemeId: String,
    val deckCount: Int
)

private fun formatAdminTimestamp(ts: Timestamp?): String {
    if (ts == null) return "Just now"
    return runCatching {
        SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(ts.toDate())
    }.getOrElse { "Synced" }
}

@Composable
internal fun FirebaseLiveSummaryStrip(
    availableTabs: List<String>,
    selectedTabTitle: String?,
    studentsCount: Int,
    decksCount: Int,
    openTicketsCount: Int,
    broadcastsCount: Int,
    sharesAndClassesCount: Int,
    devicesCount: Int,
    watchedAlertCount: Int = 0,
    onJumpToTab: (String) -> Unit
) {
    val chips = remember(
        availableTabs,
        studentsCount,
        decksCount,
        openTicketsCount,
        broadcastsCount,
        sharesAndClassesCount,
        devicesCount,
        watchedAlertCount
    ) {
        buildList {
            if ("AI Admin" in availableTabs) {
                add(
                    FirebaseQuickChip(
                        "AI Admin",
                        "AI Watch",
                        "$watchedAlertCount",
                        if (watchedAlertCount > 0) NeonCrimson else HackerMatrixGreen,
                        "summary_chip_ai_admin"
                    )
                )
            }
            if ("Students" in availableTabs) {
                add(FirebaseQuickChip("Students", "Students", "$studentsCount", NeonCyan, "summary_chip_students"))
            }
            if ("Submissions" in availableTabs) {
                add(FirebaseQuickChip("Submissions", "Decks", "$decksCount", PlasmaViolet, "summary_chip_decks"))
            }
            if ("Support" in availableTabs) {
                add(
                    FirebaseQuickChip(
                        "Support",
                        "Tickets",
                        "$openTicketsCount",
                        if (openTicketsCount > 0) NeonCrimson else EmeraldAccent,
                        "summary_chip_tickets"
                    )
                )
            }
            if ("Broadcasts" in availableTabs) {
                add(FirebaseQuickChip("Broadcasts", "Alerts", "$broadcastsCount", StarAmber, "summary_chip_broadcasts"))
            }
            if ("Live & QRs" in availableTabs) {
                add(FirebaseQuickChip("Live & QRs", "QRs & Live", "$sharesAndClassesCount", HackerMatrixGreen, "summary_chip_qrs_live"))
            }
            if ("Devices" in availableTabs) {
                add(FirebaseQuickChip("Devices", "Devices", "$devicesCount", NeonCyan, "summary_chip_devices"))
            }
        }
    }

    if (chips.isEmpty()) return

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 8.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        chips.forEach { chip ->
            val isSelected = selectedTabTitle == chip.tabKey
            Surface(
                color = if (isSelected) chip.accent.copy(alpha = 0.22f) else CyberCard.copy(alpha = 0.85f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    width = if (isSelected) 1.3.dp else 0.9.dp,
                    color = if (isSelected) chip.accent else CyberBorder
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable { onJumpToTab(chip.tabKey) }
                    .testTag(chip.tag)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = chip.countText,
                        style = MaterialTheme.typography.titleSmall,
                        color = chip.accent,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = chip.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) Color.White else TextSecondaryDark,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
internal fun AdminStudentsDirectoryTab(
    currentUserRole: UserRole,
    currentUserId: String,
    adminSettings: AdminSettings,
    students: List<PresenterProfile>,
    allDecks: List<PresentationDeck>,
    adminsList: List<AdminUserRecord>,
    onSaveStudentProfile: (PresenterProfile) -> Unit,
    onDeleteStudentProfile: (String) -> Unit,
    onAppointAdminDirectly: (uid: String, email: String, displayName: String, role: UserRole, customIdCardNumber: String) -> Unit,
    onInspectStudentDecks: (String) -> Unit,
    onShareIdentityCard: ((AyzenixIdentityCardData) -> Unit)?
) {
    val isOwner = currentUserRole.isOwner
    val canAppoint = currentUserRole.canManageTeam
    val clipboard = LocalClipboardManager.current

    var searchQuery by remember { mutableStateOf("") }
    var previewCard by remember { mutableStateOf<AyzenixIdentityCardData?>(null) }
    var editingStudent by remember { mutableStateOf<PresenterProfile?>(null) }
    var appointingStudent by remember { mutableStateOf<PresenterProfile?>(null) }
    var deletingStudent by remember { mutableStateOf<PresenterProfile?>(null) }

    val deckCountsByUid = remember(allDecks) {
        allDecks.filter { it.userId.isNotBlank() }.groupingBy { it.userId }.eachCount()
    }
    val adminByUid = remember(adminsList) { adminsList.associateBy { it.uid } }
    val knownStudentUids = remember(students) { students.map { it.userId.ifBlank { it.id } }.toSet() }

    val missingProfileCreators = remember(allDecks, knownStudentUids) {
        allDecks
            .filter { it.userId.isNotBlank() && it.userId !in knownStudentUids }
            .groupBy { it.userId }
            .map { (uid, decks) ->
                val latest = decks.first()
                MissingProfileDeckCreator(
                    userId = uid,
                    studentName = latest.studentName.ifBlank { "Student Creator" },
                    rollNumber = latest.rollNumber,
                    course = latest.course,
                    institution = latest.institution,
                    preferredThemeId = latest.themeId,
                    deckCount = decks.size
                )
            }
            .sortedByDescending { it.deckCount }
    }

    val filteredStudents = remember(students, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) students
        else students.filter {
            it.studentName.lowercase().contains(q) ||
                it.rollNumber.lowercase().contains(q) ||
                it.course.lowercase().contains(q) ||
                it.institution.lowercase().contains(q) ||
                it.idCardNumber.lowercase().contains(q) ||
                it.userId.lowercase().contains(q)
        }
    }

    val filteredMissing = remember(missingProfileCreators, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) missingProfileCreators
        else missingProfileCreators.filter {
            it.studentName.lowercase().contains(q) ||
                it.rollNumber.lowercase().contains(q) ||
                it.course.lowercase().contains(q) ||
                it.userId.lowercase().contains(q)
        }
    }

    previewCard?.let { card ->
        AyzenixIdentityCardDialog(
            data = card,
            onShareCardPng = onShareIdentityCard,
            onDismiss = { previewCard = null }
        )
    }

    editingStudent?.let { target ->
        AdminEditStudentDialog(
            profile = target,
            onDismiss = { editingStudent = null },
            onSave = { updated ->
                onSaveStudentProfile(updated)
                editingStudent = null
            }
        )
    }

    appointingStudent?.let { target ->
        AdminQuickAppointStudentDialog(
            student = target,
            assignableRoles = currentUserRole.assignableRoles(),
            onDismiss = { appointingStudent = null },
            onAppoint = { email, role, customIdCard ->
                onAppointAdminDirectly(
                    target.userId.ifBlank { target.id },
                    email,
                    target.studentName.ifBlank { "Staff Member" },
                    role,
                    customIdCard
                )
                appointingStudent = null
            }
        )
    }

    deletingStudent?.let { target ->
        val uid = target.userId.ifBlank { target.id }
        AlertDialog(
            onDismissRequest = { deletingStudent = null },
            containerColor = CyberCard,
            title = { Text("Remove Student Profile?") },
            text = {
                Text(
                    "Remove ${target.studentName.ifBlank { uid }} (Roll: ${target.rollNumber.ifBlank { "N/A" }}) from Firebase users directory? Their saved decks remain in Submissions unless deleted separately."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteStudentProfile(uid)
                        deletingStudent = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete Profile", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingStudent = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatMiniCard("Registered", students.size.toString(), Modifier.weight(1f))
                StatMiniCard("Creators", (students.size + missingProfileCreators.size).toString(), Modifier.weight(1f))
                StatMiniCard("No Profile", missingProfileCreators.size.toString(), Modifier.weight(1f))
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Search Name, Roll No, Course, ID # or UID...") },
                singleLine = true,
                colors = AyzenixDefaults.cyberTextFieldColors(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_students_search_input")
            )
        }

        if (filteredStudents.isEmpty() && filteredMissing.isEmpty()) {
            item {
                Card(
                    colors = AyzenixDefaults.cardColors(),
                    border = AyzenixDefaults.subtleBorder(0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Groups, contentDescription = null, tint = NeonCyan)
                            Text("No matching students found", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = "Students appear automatically here as soon as they save their Presenter Profile or create a deck.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondaryDark
                        )
                    }
                }
            }
        } else {
            itemsIndexed(filteredStudents, key = { index, item -> "stu_${index}_${item.userId.ifBlank { item.id }}" }) { _, student ->
                val uid = student.userId.ifBlank { student.id }
                val deckCount = deckCountsByUid[uid] ?: 0
                val existingStaff = adminByUid[uid]
                val effectiveRole = if (uid == currentUserId) currentUserRole else existingStaff?.resolvedRole() ?: UserRole.STUDENT
                val resolvedIdCard = AyzenixIdCardHelper.resolve(
                    role = effectiveRole,
                    explicit = student.idCardNumber,
                    seed = uid.ifBlank { student.rollNumber }
                )

                Card(
                    colors = AyzenixDefaults.cardColors(),
                    border = BorderStroke(
                        1.dp,
                        if (existingStaff != null) HackerMatrixGreen.copy(alpha = 0.55f) else CyberBorder
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_student_card_$uid")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = student.studentName.ifBlank { "Unnamed Student" },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = buildString {
                                        append("Roll: ${student.rollNumber.ifBlank { "N/A" }}")
                                        if (student.course.isNotBlank()) append(" • ${student.course}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondaryDark
                                )
                                if (student.institution.isNotBlank()) {
                                    Text(
                                        text = student.institution,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondaryDark.copy(alpha = 0.85f)
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Surface(
                                    color = NeonCyan.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(0.8.dp, NeonCyan.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = resolvedIdCard,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonCyan,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                if (existingStaff != null) {
                                    Surface(
                                        color = HackerMatrixDeep,
                                        shape = CircleShape,
                                        border = BorderStroke(0.8.dp, HackerMatrixGreen.copy(alpha = 0.65f))
                                    ) {
                                        Text(
                                            text = existingStaff.resolvedRole().shortBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = HackerMatrixGreen,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(color = PlasmaVioletSoft, shape = CircleShape) {
                                Text(
                                    text = "$deckCount ${if (deckCount == 1) "Deck" else "Decks"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Surface(color = Color.White.copy(alpha = 0.08f), shape = CircleShape) {
                                Text(
                                    text = SlideThemeId.fromRaw(student.preferredThemeId).displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondaryDark,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .heightIn(min = 36.dp)
                                    .clickable { clipboard.setText(AnnotatedString(uid)) }
                                    .padding(horizontal = 4.dp)
                            ) {
                                Text(
                                    text = "UID: ${uid.take(8)}…",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = TextSecondaryDark
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy UID",
                                    tint = NeonCyan,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    previewCard = AyzenixIdentityCardData(
                                        fullName = student.studentName.ifBlank { "Student" },
                                        email = existingStaff?.email.orEmpty(),
                                        role = effectiveRole,
                                        idCardNumber = resolvedIdCard,
                                        uid = uid,
                                        department = student.course.ifBlank { adminSettings.defaultDepartment },
                                        institution = student.institution.ifBlank { adminSettings.institutionName },
                                        rollOrRef = student.rollNumber
                                    )
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("student_id_card_$uid")
                            ) {
                                Icon(Icons.Rounded.Badge, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("ID Card")
                            }

                            OutlinedButton(
                                onClick = {
                                    onInspectStudentDecks(student.studentName.ifBlank { student.rollNumber })
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("student_decks_$uid")
                            ) {
                                Icon(Icons.Rounded.Slideshow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Decks ($deckCount)")
                            }

                            if (isOwner) {
                                OutlinedButton(
                                    onClick = { editingStudent = student.copy(userId = uid) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("student_edit_$uid")
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = EmeraldAccent, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Edit")
                                }
                            }

                            if (canAppoint && existingStaff == null && uid != currentUserId) {
                                Button(
                                    onClick = { appointingStudent = student.copy(userId = uid) },
                                    colors = AyzenixDefaults.primaryCtaColors(),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("student_appoint_$uid")
                                ) {
                                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Appoint", fontWeight = FontWeight.Bold)
                                }
                            }

                            if (isOwner && uid != currentUserId) {
                                IconButton(
                                    onClick = { deletingStudent = student.copy(userId = uid) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("student_delete_$uid")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete student profile",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (filteredMissing.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Deck Creators Without Profile Doc (${filteredMissing.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = StarAmber,
                        fontWeight = FontWeight.Bold
                    )
                }
                itemsIndexed(filteredMissing, key = { index, item -> "missing_stu_${index}_${item.userId}" }) { _, creator ->
                    Card(
                        colors = AyzenixDefaults.cardColors(Color(0xFF141728)),
                        border = BorderStroke(1.dp, StarAmber.copy(alpha = 0.45f)),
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = creator.studentName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Roll: ${creator.rollNumber.ifBlank { "N/A" }} • ${creator.deckCount} Decks • UID ${creator.userId.take(8)}…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondaryDark
                                    )
                                }
                                Surface(color = StarAmber.copy(alpha = 0.16f), shape = CircleShape) {
                                    Text(
                                        text = "DECK CREATOR",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StarAmber,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onInspectStudentDecks(creator.studentName.ifBlank { creator.rollNumber })
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.Slideshow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("View Decks")
                                }
                                if (isOwner) {
                                    Button(
                                        onClick = {
                                            onSaveStudentProfile(
                                                PresenterProfile(
                                                    id = creator.userId,
                                                    userId = creator.userId,
                                                    studentName = creator.studentName,
                                                    rollNumber = creator.rollNumber.ifBlank { "STU-${creator.userId.take(4).uppercase()}" },
                                                    course = creator.course,
                                                    institution = creator.institution.ifBlank { adminSettings.institutionName },
                                                    preferredThemeId = SlideThemeId.fromRaw(creator.preferredThemeId).name,
                                                    idCardNumber = AyzenixIdCardHelper.generateDeterministic(
                                                        UserRole.STUDENT,
                                                        creator.userId
                                                    )
                                                )
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = StarAmber,
                                            contentColor = HackerCharcoal
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("create_profile_doc_${creator.userId}")
                                    ) {
                                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Save Profile Doc", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminEditStudentDialog(
    profile: PresenterProfile,
    onDismiss: () -> Unit,
    onSave: (PresenterProfile) -> Unit
) {
    var name by remember { mutableStateOf(profile.studentName) }
    var roll by remember { mutableStateOf(profile.rollNumber) }
    var course by remember { mutableStateOf(profile.course) }
    var institution by remember { mutableStateOf(profile.institution) }
    var idCardNumber by remember {
        mutableStateOf(
            AyzenixIdCardHelper.resolve(
                role = UserRole.STUDENT,
                explicit = profile.idCardNumber,
                seed = profile.userId.ifBlank { profile.rollNumber }
            )
        )
    }
    var themeId by remember { mutableStateOf(SlideThemeId.fromRaw(profile.preferredThemeId).name) }
    val tfColors = AyzenixDefaults.cyberTextFieldColors()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberCard,
        title = { Text("Edit Student Profile") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 80) name = it },
                    label = { Text("Student Name *") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = roll,
                    onValueChange = { if (it.length <= 40) roll = it },
                    label = { Text("Roll Number *") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = course,
                    onValueChange = { if (it.length <= 80) course = it },
                    label = { Text("Course / Branch") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = institution,
                    onValueChange = { if (it.length <= 120) institution = it },
                    label = { Text("Institution") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = idCardNumber,
                    onValueChange = { idCardNumber = AyzenixIdCardHelper.normalize(it) },
                    label = { Text("ID Card Number") },
                    singleLine = true,
                    colors = tfColors,
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                idCardNumber = AyzenixIdCardHelper.generateDeterministic(
                                    UserRole.STUDENT,
                                    profile.userId.ifBlank { roll }
                                )
                            }
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = "Auto-generate", tint = NeonCyan)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Preferred Slide Theme", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SlideThemeId.entries.forEach { t ->
                        FilterChip(
                            selected = t.name == themeId,
                            onClick = { themeId = t.name },
                            label = { Text(t.displayName) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        profile.copy(
                            studentName = name.trim(),
                            rollNumber = roll.trim(),
                            course = course.trim(),
                            institution = institution.trim(),
                            idCardNumber = idCardNumber.trim(),
                            preferredThemeId = themeId
                        )
                    )
                },
                enabled = name.isNotBlank() && roll.isNotBlank(),
                colors = AyzenixDefaults.primaryCtaColors()
            ) {
                Text("Save Changes", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun AdminQuickAppointStudentDialog(
    student: PresenterProfile,
    assignableRoles: List<UserRole>,
    onDismiss: () -> Unit,
    onAppoint: (email: String, role: UserRole, customIdCard: String) -> Unit
) {
    var selectedRole by remember(assignableRoles) {
        mutableStateOf(assignableRoles.firstOrNull() ?: UserRole.SUB_ADMIN)
    }
    var email by remember { mutableStateOf("") }
    var customId by remember { mutableStateOf("") }
    val tfColors = AyzenixDefaults.cyberTextFieldColors()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberCard,
        title = { Text("Appoint ${student.studentName.ifBlank { "Student" }}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Grant staff authority to UID ${student.userId.take(10)}… without opening Firebase Console.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryDark
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    assignableRoles.forEach { role ->
                        FilterChip(
                            selected = selectedRole == role,
                            onClick = { selectedRole = role },
                            label = { Text(role.shortBadge) }
                        )
                    }
                }
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Google Email Address *") },
                    placeholder = { Text("student@gmail.com") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = customId,
                    onValueChange = { customId = AyzenixIdCardHelper.normalize(it) },
                    label = { Text("Custom ID Card # (Optional)") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAppoint(email.trim(), selectedRole, customId.trim()) },
                enabled = email.trim().contains("@"),
                colors = AyzenixDefaults.primaryCtaColors()
            ) {
                Text("Appoint ${selectedRole.shortBadge}", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
internal fun AdminBroadcastsTab(
    broadcasts: List<BroadcastAnnouncement>,
    onSendBroadcast: ((title: String, message: String, audience: String, priority: String, joinCode: String) -> Unit)?,
    onDeleteBroadcast: (String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var audience by remember { mutableStateOf("ALL_STUDENTS") }
    var priority by remember { mutableStateOf("NORMAL") }
    var joinCode by remember { mutableStateOf("") }
    var deletingBroadcast by remember { mutableStateOf<BroadcastAnnouncement?>(null) }
    val tfColors = AyzenixDefaults.cyberTextFieldColors()

    deletingBroadcast?.let { item ->
        AlertDialog(
            onDismissRequest = { deletingBroadcast = null },
            containerColor = CyberCard,
            title = { Text("Delete Broadcast?") },
            text = { Text("Remove \"${item.title}\" from all student notification centers?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteBroadcast(item.id)
                        deletingBroadcast = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingBroadcast = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (onSendBroadcast != null) {
            item {
                Card(
                    colors = AyzenixDefaults.cardColors(Color(0xFF0F1326)),
                    border = BorderStroke(1.1.dp, StarAmber.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Campaign, contentDescription = null, tint = StarAmber)
                            Text(
                                text = "Send Live Push Broadcast",
                                style = MaterialTheme.typography.titleMedium,
                                color = StarAmber,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedTextField(
                            value = title,
                            onValueChange = { if (it.length <= 90) title = it },
                            label = { Text("Announcement Title *") },
                            placeholder = { Text("e.g. Live AI Workshop at 7 PM") },
                            singleLine = true,
                            colors = tfColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_broadcast_title_input")
                        )
                        OutlinedTextField(
                            value = message,
                            onValueChange = { if (it.length <= 500) message = it },
                            label = { Text("Announcement Message *") },
                            minLines = 2,
                            maxLines = 4,
                            colors = tfColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_broadcast_message_input")
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = audience == "ALL_STUDENTS",
                                onClick = { audience = "ALL_STUDENTS" },
                                label = { Text("All Students") }
                            )
                            FilterChip(
                                selected = audience == "ADMINS_ONLY",
                                onClick = { audience = "ADMINS_ONLY" },
                                label = { Text("Admins Only") }
                            )
                            FilterChip(
                                selected = priority == "NORMAL",
                                onClick = { priority = "NORMAL" },
                                label = { Text("Normal") }
                            )
                            FilterChip(
                                selected = priority == "URGENT",
                                onClick = { priority = "URGENT" },
                                label = { Text("Urgent Alert") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonCrimson.copy(alpha = 0.24f),
                                    selectedLabelColor = NeonCrimson
                                )
                            )
                        }
                        OutlinedTextField(
                            value = joinCode,
                            onValueChange = { input ->
                                joinCode = input.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(6)
                            },
                            label = { Text("Attach Classroom Join Code (Optional)") },
                            placeholder = { Text("6-char code e.g. AYZ30X") },
                            singleLine = true,
                            colors = tfColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                onSendBroadcast(title.trim(), message.trim(), audience, priority, joinCode.trim())
                                title = ""
                                message = ""
                                joinCode = ""
                            },
                            enabled = title.trim().length >= 3 && message.trim().length >= 3,
                            colors = AyzenixDefaults.primaryCtaColors(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("admin_publish_broadcast_button")
                        ) {
                            Icon(Icons.Rounded.Send, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Publish Broadcast Now", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Published Broadcast History (${broadcasts.size})",
                style = MaterialTheme.typography.titleMedium,
                color = NeonCyan,
                fontWeight = FontWeight.Bold
            )
        }

        if (broadcasts.isEmpty()) {
            item {
                Card(
                    colors = AyzenixDefaults.cardColors(),
                    border = AyzenixDefaults.subtleBorder(0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No broadcasts published yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondaryDark,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            itemsIndexed(broadcasts, key = { index, item -> "bcast_${index}_${item.id}" }) { _, item ->
                val isUrgent = item.priority.equals("URGENT", ignoreCase = true)
                Card(
                    colors = AyzenixDefaults.cardColors(),
                    border = BorderStroke(
                        1.dp,
                        if (isUrgent) NeonCrimson.copy(alpha = 0.6f) else CyberBorder
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = if (isUrgent) NeonCrimson.copy(alpha = 0.2f) else NeonCyan.copy(alpha = 0.16f),
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = if (isUrgent) "URGENT" else "NORMAL",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isUrgent) NeonCrimson else NeonCyan,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Surface(color = PlasmaVioletSoft, shape = CircleShape) {
                                    Text(
                                        text = if (item.audience == "ADMINS_ONLY") "ADMINS" else "ALL STUDENTS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                if (item.joinCode.isNotBlank()) {
                                    Surface(color = EmeraldSoft, shape = CircleShape) {
                                        Text(
                                            text = "QR: ${item.joinCode}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldAccent,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = { deletingBroadcast = item },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("delete_broadcast_${item.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete broadcast",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = item.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondaryDark
                        )
                        Text(
                            text = "By ${item.senderName.ifBlank { "Owner" }} • ${formatAdminTimestamp(item.createdAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondaryDark.copy(alpha = 0.75f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminLiveAndQrTab(
    currentUserRole: UserRole,
    currentUserId: String,
    classroomShares: List<ClassroomShare>,
    studySessions: List<StudySession>,
    onToggleShareActive: (joinCode: String, active: Boolean) -> Unit,
    onDeleteShare: (joinCode: String) -> Unit,
    onPreviewClassroomShare: (ClassroomShare) -> Unit,
    onSetStudySessionStatus: (sessionId: String, status: StudySessionStatus) -> Unit,
    onDeleteStudySession: (sessionId: String) -> Unit
) {
    val isOwner = currentUserRole.isOwner
    val clipboard = LocalClipboardManager.current
    var subMode by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var deletingShare by remember { mutableStateOf<ClassroomShare?>(null) }
    var deletingSession by remember { mutableStateOf<StudySession?>(null) }

    deletingShare?.let { share ->
        AlertDialog(
            onDismissRequest = { deletingShare = null },
            containerColor = CyberCard,
            title = { Text("Delete Classroom QR?") },
            text = { Text("Delete QR Join Code ${share.joinCode} (${share.topic})? Students will no longer be able to scan or join it.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteShare(share.joinCode)
                        deletingShare = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete QR", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingShare = null }) { Text("Cancel") }
            }
        )
    }

    deletingSession?.let { session ->
        AlertDialog(
            onDismissRequest = { deletingSession = null },
            containerColor = CyberCard,
            title = { Text("Delete Study Class?") },
            text = { Text("Remove Live Study session \"${session.title}\" from Firebase?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteStudySession(session.id)
                        deletingSession = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete Class", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingSession = null }) { Text("Cancel") }
            }
        )
    }

    val filteredShares = remember(classroomShares, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) classroomShares
        else classroomShares.filter {
            it.joinCode.lowercase().contains(q) ||
                it.topic.lowercase().contains(q) ||
                it.studentName.lowercase().contains(q) ||
                it.rollNumber.lowercase().contains(q)
        }
    }

    val filteredSessions = remember(studySessions, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) studySessions
        else studySessions.filter {
            it.title.lowercase().contains(q) ||
                it.instructorName.lowercase().contains(q) ||
                it.resolvedTrack().displayName.lowercase().contains(q)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = subMode == 0,
                    onClick = { subMode = 0 },
                    leadingIcon = { Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Classroom QRs (${classroomShares.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                        selectedLabelColor = NeonCyan
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("admin_subtab_qrs")
                )
                FilterChip(
                    selected = subMode == 1,
                    onClick = { subMode = 1 },
                    leadingIcon = { Icon(Icons.Rounded.Slideshow, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Live Study (${studySessions.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = HackerMatrixGreen.copy(alpha = 0.22f),
                        selectedLabelColor = HackerMatrixGreen
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("admin_subtab_study")
                )
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = {
                    Text(if (subMode == 0) "Search Join Code, Topic, or Student..." else "Search Class Title, Instructor, or Track...")
                },
                singleLine = true,
                colors = AyzenixDefaults.cyberTextFieldColors(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (subMode == 0) {
            if (filteredShares.isEmpty()) {
                item {
                    Card(colors = AyzenixDefaults.cardColors(), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No Classroom QR shares found.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondaryDark,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                itemsIndexed(filteredShares, key = { index, item -> "qr_${index}_${item.joinCode}" }) { _, share ->
                    val canToggle = isOwner || currentUserRole == UserRole.ADMIN || share.ownerUid == currentUserId
                    val canDelete = isOwner || share.ownerUid == currentUserId
                    Card(
                        colors = AyzenixDefaults.cardColors(),
                        border = BorderStroke(
                            1.dp,
                            if (share.active) NeonCyan.copy(alpha = 0.55f) else CyberBorder
                        ),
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        color = NeonCyan.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.clickable { clipboard.setText(AnnotatedString(share.joinCode)) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = share.joinCode,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontFamily = FontFamily.Monospace,
                                                color = NeonCyan,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy join code", tint = NeonCyan, modifier = Modifier.size(13.dp))
                                        }
                                    }
                                    Surface(
                                        color = if (share.active) EmeraldSoft else CyberVoid,
                                        shape = CircleShape
                                    ) {
                                        Text(
                                            text = if (share.active) "ACTIVE" else "PAUSED",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (share.active) EmeraldAccent else TextSecondaryDark,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                if (canToggle) {
                                    Switch(
                                        checked = share.active,
                                        onCheckedChange = { onToggleShareActive(share.joinCode, it) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = HackerCharcoal,
                                            checkedTrackColor = EmeraldAccent
                                        ),
                                        modifier = Modifier.testTag("qr_active_switch_${share.joinCode}")
                                    )
                                }
                            }
                            Text(
                                text = share.topic,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${share.studentName.ifBlank { share.ownerName }} • Roll: ${share.rollNumber.ifBlank { "N/A" }} • ${share.slides.size.coerceAtLeast(share.slideCount.toInt())} slides",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondaryDark
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { onPreviewClassroomShare(share) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("preview_qr_${share.joinCode}")
                                ) {
                                    Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Preview Slides")
                                }
                                if (canDelete) {
                                    Spacer(modifier = Modifier.weight(1f))
                                    IconButton(
                                        onClick = { deletingShare = share },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("delete_qr_${share.joinCode}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete QR share",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (filteredSessions.isEmpty()) {
                item {
                    Card(colors = AyzenixDefaults.cardColors(), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No Live Study sessions found.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondaryDark,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                itemsIndexed(filteredSessions, key = { index, item -> "study_${index}_${item.id}" }) { _, session ->
                    val status = session.resolvedStatus()
                    val canManageSession = isOwner || session.instructorUid == currentUserId
                    Card(
                        colors = AyzenixDefaults.cardColors(),
                        border = BorderStroke(
                            1.dp,
                            if (status == StudySessionStatus.LIVE) HackerMatrixGreen.copy(alpha = 0.65f) else CyberBorder
                        ),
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
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(
                                        color = when (status) {
                                            StudySessionStatus.LIVE -> HackerMatrixDeep
                                            StudySessionStatus.SCHEDULED -> NeonCyan.copy(alpha = 0.16f)
                                            StudySessionStatus.ARCHIVED -> CyberVoid
                                        },
                                        shape = CircleShape
                                    ) {
                                        Text(
                                            text = status.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = when (status) {
                                                StudySessionStatus.LIVE -> HackerMatrixBright
                                                StudySessionStatus.SCHEDULED -> NeonCyan
                                                StudySessionStatus.ARCHIVED -> TextSecondaryDark
                                            },
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Surface(color = PlasmaVioletSoft, shape = CircleShape) {
                                        Text(
                                            text = session.resolvedTrack().shortBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                if (session.hasRecapPpt()) {
                                    Surface(color = EmeraldSoft, shape = CircleShape) {
                                        Text(
                                            text = "Recap PPT (${session.recapSlideCount})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldAccent,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = session.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Instructor: ${session.instructorName.ifBlank { "AYZENIX Host" }} • ${formatAdminTimestamp(session.updatedAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondaryDark
                            )
                            if (canManageSession) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (status != StudySessionStatus.LIVE) {
                                        Button(
                                            onClick = { onSetStudySessionStatus(session.id, StudySessionStatus.LIVE) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = HackerMatrixGreen,
                                                contentColor = HackerCharcoal
                                            ),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Set Live", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    if (status != StudySessionStatus.ARCHIVED) {
                                        OutlinedButton(
                                            onClick = { onSetStudySessionStatus(session.id, StudySessionStatus.ARCHIVED) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("End Class")
                                        }
                                    }
                                    IconButton(
                                        onClick = { deletingSession = session },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("delete_study_session_${session.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete study class",
                                            tint = MaterialTheme.colorScheme.error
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
}

@Composable
internal fun AdminRegisteredDevicesTab(
    devices: List<FcmDeviceRecord>,
    currentUserId: String,
    onDeleteDevice: (String) -> Unit,
    downloadStats: DownloadStats = DownloadStats(),
    downloadEvents: List<WebsiteDownloadEvent> = emptyList(),
    onDeleteDownloadEvent: (String) -> Unit = {}
) {
    val clipboard = LocalClipboardManager.current
    var searchQuery by remember { mutableStateOf("") }
    var deletingDevice by remember { mutableStateOf<FcmDeviceRecord?>(null) }

    deletingDevice?.let { device ->
        AlertDialog(
            onDismissRequest = { deletingDevice = null },
            containerColor = CyberCard,
            title = { Text("Remove Device Token?") },
            text = { Text("Remove FCM push device for ${device.displayName.ifBlank { device.email.ifBlank { device.userId } }}? The device will re-register automatically when opened again.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteDevice(device.userId)
                        deletingDevice = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Remove", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingDevice = null }) { Text("Cancel") }
            }
        )
    }

    val filtered = remember(devices, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) devices
        else devices.filter {
            it.displayName.lowercase().contains(q) ||
                it.email.lowercase().contains(q) ||
                it.userId.lowercase().contains(q) ||
                it.appVersion.lowercase().contains(q)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF091B2D)),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = NeonCyan)
                        Text(
                            text = "LIVE WEBSITE APK DOWNLOADS",
                            style = MaterialTheme.typography.labelLarge,
                            color = NeonCyan,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatMiniCard("Web Downloads", downloadStats.totalDownloads.toString(), Modifier.weight(1f))
                        StatMiniCard("Recent Logs", downloadEvents.size.toString(), Modifier.weight(1f))
                        StatMiniCard("App Devices", devices.size.toString(), Modifier.weight(1f))
                    }
                    if (downloadStats.latestDeviceLabel.isNotBlank()) {
                        Text(
                            text = "Latest Download: ${downloadStats.latestDeviceLabel} • ${formatDownloadRelativeTime(downloadStats.lastDownloadAtMs)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else {
                        Text(
                            text = "Real-time sync active — every APK download from your website appears here instantly.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondaryDark
                        )
                    }
                }
            }
        }

        if (downloadEvents.isNotEmpty()) {
            item {
                Text(
                    text = "Recent Website Download Feed (${downloadEvents.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
            itemsIndexed(
                items = downloadEvents.take(15),
                key = { index, item -> "wbdl_${index}_${item.id}" }
            ) { _, dl ->
                Card(
                    colors = AyzenixDefaults.cardColors(),
                    border = AyzenixDefaults.subtleBorder(0.45f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Rounded.Download,
                                contentDescription = null,
                                tint = EmeraldAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${dl.deviceLabel} (${dl.platform})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "v${dl.versionName} • ${dl.source} • ${formatDownloadRelativeTime(dl.downloadedAtMs)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondaryDark
                                )
                            }
                        }
                        if (dl.id.isNotBlank()) {
                            IconButton(onClick = { onDeleteDownloadEvent(dl.id) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete download entry",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatMiniCard("Devices", devices.size.toString(), Modifier.weight(1f))
                StatMiniCard("Push On", devices.count { it.topicSubscribed }.toString(), Modifier.weight(1f))
                StatMiniCard("Android", devices.count { it.platform.equals("android", true) }.toString(), Modifier.weight(1f))
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Search device user, email, UID, or app version...") },
                singleLine = true,
                colors = AyzenixDefaults.cyberTextFieldColors(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (filtered.isEmpty()) {
            item {
                Card(colors = AyzenixDefaults.cardColors(), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Devices, contentDescription = null, tint = NeonCyan)
                        Text(
                            text = "No registered FCM devices match your search.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondaryDark
                        )
                    }
                }
            }
        } else {
            itemsIndexed(filtered, key = { index, item -> "dev_${index}_${item.userId}" }) { _, dev ->
                val maskedToken = if (dev.fcmToken.length > 16) {
                    "${dev.fcmToken.take(8)}…${dev.fcmToken.takeLast(6)}"
                } else {
                    dev.fcmToken.ifBlank { "No token" }
                }
                Card(
                    colors = AyzenixDefaults.cardColors(),
                    border = AyzenixDefaults.subtleBorder(0.45f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = dev.displayName.ifBlank { dev.email.ifBlank { dev.userId } },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    color = if (dev.topicSubscribed) EmeraldSoft else CyberVoid,
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = if (dev.topicSubscribed) "SUBSCRIBED" else "MUTED",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (dev.topicSubscribed) EmeraldAccent else TextSecondaryDark,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (dev.email.isNotBlank()) {
                                Text(
                                    text = dev.email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondaryDark
                                )
                            }
                            Text(
                                text = "${dev.platform.uppercase()} • v${dev.appVersion.ifBlank { "1.0" }} • ${formatAdminTimestamp(dev.updatedAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.clickable { clipboard.setText(AnnotatedString(dev.userId)) }
                            ) {
                                Text(
                                    text = "UID: ${dev.userId.take(10)}… • Token: $maskedToken",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = TextSecondaryDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy UID", tint = NeonCyan, modifier = Modifier.size(12.dp))
                            }
                        }
                        if (dev.userId != currentUserId) {
                            IconButton(
                                onClick = { deletingDevice = dev },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("delete_device_${dev.userId}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Remove device",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatDownloadRelativeTime(timestampMs: Long): String {
    if (timestampMs <= 0L) return "Just now"
    val diffSec = ((System.currentTimeMillis() - timestampMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "Just now"
        diffSec < 3600L -> "${diffSec / 60L}m ago"
        diffSec < 86400L -> "${diffSec / 3600L}h ago"
        else -> "${diffSec / 86400L}d ago"
    }
}

