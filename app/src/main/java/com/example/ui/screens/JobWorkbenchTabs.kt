package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.AudioPlayerController
import com.example.util.Formatters
import com.example.util.MediaStorageHelper
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun JobOverviewTab(
    job: JobEntity,
    primaryTech: UserEntity?,
    handover: JobHandoverReportEntity?,
    jobIssues: List<SiteIssueEntity>,
    usersById: Map<Long, UserEntity>,
    readOnly: Boolean,
    audioController: AudioPlayerController,
    playingAudioPath: String?,
    onPlayingChanged: (String?) -> Unit,
    onUpdateStatus: (String) -> Unit,
    onReportIssue: () -> Unit,
    onOpenPhoto: (String, String) -> Unit,
    onOpenVideo: (String, String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            CrispWhiteCard(borderColor = Azure200) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(job.jobCode, style = MonoTabularStyle, color = Azure700)
                        Text(job.title, style = MaterialTheme.typography.headlineSmall, color = Obsidian900)
                        Text("${job.clientName} · ${job.siteName}", style = MaterialTheme.typography.bodyMedium, color = Slate700)
                    }
                    StatusPill(status = job.status)
                }
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = Slate200)
                Spacer(modifier = Modifier.height(8.dp))
                InfoRow("Client Phone", job.clientPhone)
                InfoRow("Site Address", job.siteAddress.ifBlank { "—" })
                InfoRow("Priority", Formatters.formatStatusLabel(job.priority))
                InfoRow("Due Date", job.dueDate.ifBlank { "—" })
                InfoRow("Primary Technician", primaryTech?.fullName ?: "Unassigned")
                InfoRow("Handover Gate", if (handover != null) "Submitted ✓ (Unlocked)" else "Required before Completion")
                if (job.notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Job Notes: ${job.notes}", style = MaterialTheme.typography.bodySmall, color = Slate600)
                }
            }
        }

        if (!readOnly) {
            item {
                CrispWhiteCard {
                    SectionHeader(
                        title = "Job Execution Status",
                        subtitle = "Mandatory Gate: Final Handover Report required for Completed",
                        icon = Icons.Default.TrackChanges,
                        accentColor = Azure700
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("pending" to "Pending", "in_progress" to "In Progress", "completed" to "Completed").forEach { (st, lbl) ->
                            val active = job.status == st
                            Button(
                                onClick = { onUpdateStatus(st) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = when {
                                        active && st == "completed" -> StatusEmerald
                                        active && st == "in_progress" -> Azure700
                                        active -> StatusAmber
                                        else -> Slate100
                                    },
                                    contentColor = if (active) Color.White else Slate700
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("job_status_button_$st")
                            ) {
                                Text(lbl, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onReportIssue,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.ReportProblem, contentDescription = null, tint = SolarRed, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Report Site Issue for This Customer", color = SolarRed)
                    }
                }
            }
        }

        if (jobIssues.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Linked Site Issues (${jobIssues.size})",
                    icon = Icons.Default.Warning,
                    accentColor = SolarRed
                )
            }
            items(jobIssues, key = { it.id }) { iss ->
                CrispWhiteCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(iss.title, style = MaterialTheme.typography.titleSmall, color = Obsidian900)
                        StatusPill(status = iss.status)
                    }
                    Text(iss.description, style = MaterialTheme.typography.bodySmall, color = Slate600)
                    Text(
                        "By ${usersById[iss.reportedBy]?.fullName ?: "User"} · ${Formatters.formatDateTime(iss.createdAt)}",
                        style = MonoTabularStyle,
                        color = Slate500
                    )
                    if (iss.photoUrl != null || iss.videoUrl != null || iss.voiceNoteUrl != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            iss.photoUrl?.let { p ->
                                if (File(p).exists()) {
                                    AsyncImage(
                                        model = File(p),
                                        contentDescription = "Issue photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onOpenPhoto(p, iss.title) }
                                    )
                                }
                            }
                            iss.videoUrl?.let { v ->
                                if (File(v).exists()) {
                                    TextButton(onClick = { onOpenVideo(v, iss.title) }) {
                                        Icon(Icons.Default.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Video")
                                    }
                                }
                            }
                            iss.voiceNoteUrl?.let { a ->
                                if (File(a).exists()) {
                                    VoiceNotePlayerChip(a, audioController, playingAudioPath, onPlayingChanged)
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
fun JobDailyLogsTab(
    jobId: Long,
    logs: List<JobDailyLogEntity>,
    usersById: Map<Long, UserEntity>,
    readOnly: Boolean,
    onAddLog: (dayNumber: Int, summary: String, photoPath: String?) -> Unit,
    onOpenPhoto: (String, String) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val nextDay = (logs.maxOfOrNull { it.dayNumber } ?: 0) + 1
    var dayNumberText by remember(nextDay) { mutableStateOf(nextDay.toString()) }
    var workSummary by remember { mutableStateOf("") }
    var photoPath by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                MediaStorageHelper.copyUriToUploads(context, uri, "daily_log_$jobId", "jpg", MediaStorageHelper.MAX_PHOTO_BYTES)
                    .onSuccess { photoPath = it.absolutePath; onNotify("Daily site photo attached.") }
                    .onFailure { onNotify(it.message ?: "Photo upload failed.") }
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (!readOnly) {
            item {
                CrispWhiteCard(borderColor = Azure200) {
                    SectionHeader(
                        title = "Add Day-by-Day Installation Log",
                        subtitle = "Document daily copper piping, indoor/outdoor mounting & site progress",
                        icon = Icons.Default.EditCalendar,
                        accentColor = Azure700
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = dayNumberText,
                            onValueChange = { dayNumberText = it.filter { c -> c.isDigit() } },
                            label = { Text("Day #") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.width(96.dp)
                        )
                        OutlinedButton(
                            onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                        ) {
                            Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (photoPath != null) "Site Photo Attached ✓" else "Attach Site Photo")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = workSummary,
                        onValueChange = { workSummary = it },
                        label = { Text("Work Summary *") },
                        placeholder = { Text("e.g., Completed 38m insulated copper piping & drain lines on 2nd floor") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("daily_log_summary_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            val day = dayNumberText.toIntOrNull() ?: 1
                            if (workSummary.isBlank()) {
                                onNotify("Enter a work summary for Day $day.")
                                return@Button
                            }
                            onAddLog(day, workSummary, photoPath)
                            workSummary = ""
                            photoPath = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Azure700),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_daily_log_button")
                    ) {
                        Text("Save Daily Log")
                    }
                }
            }
        }

        if (logs.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Default.EventNote,
                    title = "No Daily Logs Recorded",
                    subtitle = "Installation day-by-day logs and photos will appear here."
                )
            }
        } else {
            items(logs, key = { it.id }) { log ->
                val techName = usersById[log.technicianId]?.fullName ?: "Technician"
                CrispWhiteCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Day ${log.dayNumber}", style = MaterialTheme.typography.titleMedium, color = Azure700)
                        Text("By $techName", style = MaterialTheme.typography.labelMedium, color = Slate600)
                    }
                    Text(Formatters.formatDateTime(log.createdAt), style = MonoTabularStyle, color = Slate500)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(log.workSummary, style = MaterialTheme.typography.bodyMedium, color = Obsidian900)
                    log.photoUrl?.let { p ->
                        if (File(p).exists()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            AsyncImage(
                                model = File(p),
                                contentDescription = "Day ${log.dayNumber} site photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onOpenPhoto(p, "Day ${log.dayNumber} — $techName") }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun JobChecklistTab(
    jobId: Long,
    checklist: JobChecklistEntity?,
    readOnly: Boolean,
    onSaveChecklist: (JobChecklistEntity) -> Unit
) {
    var copperStatus by remember(checklist) { mutableStateOf(checklist?.copperPipeStatus ?: "pending") }
    var copperNotes by remember(checklist) { mutableStateOf(checklist?.copperPipeNotes ?: "") }
    var pressureStatus by remember(checklist) { mutableStateOf(checklist?.pressureTestStatus ?: "pending") }
    var pressurePsi by remember(checklist) { mutableStateOf(checklist?.pressureTestPsi ?: "") }
    var wiringStatus by remember(checklist) { mutableStateOf(checklist?.wiringStatus ?: "pending") }
    var drainStatus by remember(checklist) { mutableStateOf(checklist?.drainLineStatus ?: "pending") }
    var remoteStatus by remember(checklist) { mutableStateOf(checklist?.remoteStatus ?: "pending") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            CrispWhiteCard(borderColor = Azure200) {
                SectionHeader(
                    title = "Technical Installation Checklist",
                    subtitle = "Verify Copper Pipe, Pressure Testing, Wiring, Drain Line & Remote",
                    icon = Icons.Default.FactCheck,
                    accentColor = Azure700
                )
                Spacer(modifier = Modifier.height(12.dp))

                ChecklistStatusSelector("1. Copper Pipe Check", copperStatus, !readOnly) { copperStatus = it }
                OutlinedTextField(
                    value = copperNotes,
                    onValueChange = { copperNotes = it },
                    enabled = !readOnly,
                    label = { Text("Copper Pipe Notes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))

                ChecklistStatusSelector("2. Pressure Testing", pressureStatus, !readOnly) { pressureStatus = it }
                OutlinedTextField(
                    value = pressurePsi,
                    onValueChange = { pressurePsi = it },
                    enabled = !readOnly,
                    label = { Text("Pressure Test Value (PSI)") },
                    placeholder = { Text("e.g., 450 PSI nitrogen hold") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))

                ChecklistStatusSelector("3. Wiring Check", wiringStatus, !readOnly) { wiringStatus = it }
                Spacer(modifier = Modifier.height(10.dp))
                ChecklistStatusSelector("4. Drain Line Check", drainStatus, !readOnly) { drainStatus = it }
                Spacer(modifier = Modifier.height(10.dp))
                ChecklistStatusSelector("5. Remote Check", remoteStatus, !readOnly) { remoteStatus = it }

                if (!readOnly) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            onSaveChecklist(
                                JobChecklistEntity(
                                    jobId = jobId,
                                    copperPipeStatus = copperStatus,
                                    copperPipeNotes = copperNotes.trim(),
                                    pressureTestPsi = pressurePsi.trim(),
                                    pressureTestStatus = pressureStatus,
                                    wiringStatus = wiringStatus,
                                    drainLineStatus = drainStatus,
                                    remoteStatus = remoteStatus
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Azure700),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_checklist_button")
                    ) {
                        Text("Save Technical Checklist")
                    }
                }
            }
        }
    }
}

@Composable
private fun ChecklistStatusSelector(
    label: String,
    current: String,
    enabled: Boolean,
    onSelect: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.titleSmall, color = Obsidian900)
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("pending" to "Pending", "ok" to "OK", "not_ok" to "Not OK").forEach { (key, text) ->
                val active = current == key
                FilterChip(
                    selected = active,
                    onClick = { if (enabled) onSelect(key) },
                    enabled = enabled,
                    label = { Text(text) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun JobMachinesTab(
    jobId: Long,
    currentUser: UserEntity,
    units: List<JobMachineUnitEntity>,
    usersById: Map<Long, UserEntity>,
    readOnly: Boolean,
    onAddUnit: (
        indoorLocation: String,
        unitLabel: String,
        indoorModel: String,
        indoorSerial: String,
        outdoorModel: String,
        outdoorSerial: String,
        stickerPhotoPath: String?,
        notes: String
    ) -> Unit,
    onDeleteUnit: (Long) -> Unit,
    onOpenPhoto: (String, String) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var indoorLocation by remember { mutableStateOf("") }
    var unitLabel by remember { mutableStateOf("") }
    var indoorModel by remember { mutableStateOf("") }
    var indoorSerial by remember { mutableStateOf("") }
    var outdoorModel by remember { mutableStateOf("") }
    var outdoorSerial by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var stickerPhotoPath by remember { mutableStateOf<String?>(null) }

    val stickerPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                MediaStorageHelper.copyUriToUploads(context, uri, "sticker_$jobId", "jpg", MediaStorageHelper.MAX_PHOTO_BYTES)
                    .onSuccess { stickerPhotoPath = it.absolutePath; onNotify("Machine sticker photo attached.") }
                    .onFailure { onNotify(it.message ?: "Sticker upload failed.") }
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (!readOnly) {
            item {
                CrispWhiteCard(borderColor = Azure200) {
                    SectionHeader(
                        title = "Add Site Machine Unit",
                        subtitle = "Multi-machine support · Indoor Location Name is mandatory",
                        icon = Icons.Default.AcUnit,
                        accentColor = Azure700
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = indoorLocation,
                        onValueChange = { indoorLocation = it },
                        label = { Text("Indoor Location Name *") },
                        placeholder = { Text("e.g., Hall, Master Bedroom, Conference Room") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("machine_indoor_location_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = unitLabel,
                        onValueChange = { unitLabel = it },
                        label = { Text("Unit Label (e.g., IDU-01 / Cassette 3TR)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = indoorModel,
                            onValueChange = { indoorModel = it },
                            label = { Text("Indoor Model") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = indoorSerial,
                            onValueChange = { indoorSerial = it },
                            label = { Text("Indoor Serial") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = outdoorModel,
                            onValueChange = { outdoorModel = it },
                            label = { Text("Outdoor Model") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = outdoorSerial,
                            onValueChange = { outdoorSerial = it },
                            label = { Text("Outdoor Serial") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Unit Notes") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { stickerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (stickerPhotoPath != null) "Sticker ✓" else "Sticker Photo")
                        }
                        Button(
                            onClick = {
                                if (indoorLocation.isBlank()) {
                                    onNotify("Indoor Location Name is mandatory.")
                                    return@Button
                                }
                                onAddUnit(
                                    indoorLocation, unitLabel, indoorModel, indoorSerial,
                                    outdoorModel, outdoorSerial, stickerPhotoPath, notes
                                )
                                indoorLocation = ""
                                unitLabel = ""
                                indoorModel = ""
                                indoorSerial = ""
                                outdoorModel = ""
                                outdoorSerial = ""
                                notes = ""
                                stickerPhotoPath = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Azure700),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("add_machine_unit_button")
                        ) {
                            Text("Add Machine")
                        }
                    }
                }
            }
        }

        if (units.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Default.Hvac,
                    title = "No Machines Added Yet",
                    subtitle = "Add each indoor/outdoor machine with its room location and serial sticker photo."
                )
            }
        } else {
            items(units, key = { it.id }) { unit ->
                val techName = usersById[unit.technicianId]?.fullName ?: "Technician"
                val canDelete = !readOnly && (currentUser.role == "owner" || unit.technicianId == currentUser.id)
                CrispWhiteCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = unit.indoorLocation,
                                style = MaterialTheme.typography.titleMedium,
                                color = Obsidian900
                            )
                            if (unit.unitLabel.isNotBlank()) {
                                Text(unit.unitLabel, style = MaterialTheme.typography.bodySmall, color = Azure700)
                            }
                            Text("By $techName", style = MaterialTheme.typography.labelMedium, color = Slate500)
                        }
                        if (!readOnly) {
                            if (canDelete) {
                                IconButton(
                                    onClick = { onDeleteUnit(unit.id) },
                                    modifier = Modifier.testTag("delete_machine_unit_${unit.id}")
                                ) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete machine unit", tint = SolarRed)
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Slate100,
                                    border = BorderStroke(1.dp, Slate300)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Lock, contentDescription = "Protected entry", tint = Slate600, modifier = Modifier.size(12.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Protected", style = MaterialTheme.typography.labelMedium, color = Slate600)
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "IDU: ${unit.indoorModel.ifBlank { "—" }} · S/N: ${unit.indoorSerial.ifBlank { "—" }}",
                        style = MonoTabularStyle,
                        color = Slate700
                    )
                    Text(
                        text = "ODU: ${unit.outdoorModel.ifBlank { "—" }} · S/N: ${unit.outdoorSerial.ifBlank { "—" }}",
                        style = MonoTabularStyle,
                        color = Slate700
                    )
                    if (unit.notes.isNotBlank()) {
                        Text(unit.notes, style = MaterialTheme.typography.bodySmall, color = Slate500)
                    }
                    unit.stickerPhotoUrl?.let { p ->
                        if (File(p).exists()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            AsyncImage(
                                model = File(p),
                                contentDescription = "Machine sticker for ${unit.indoorLocation}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onOpenPhoto(p, "${unit.indoorLocation} Sticker — By $techName") }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun JobCommissioningTab(
    jobId: Long,
    commissioning: JobCommissioningEntity?,
    readOnly: Boolean,
    onSave: (JobCommissioningEntity) -> Unit,
    onOpenVideo: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var powerVoltage by remember(commissioning) { mutableStateOf(commissioning?.powerVoltage ?: "") }
    var neutralVoltage by remember(commissioning) { mutableStateOf(commissioning?.neutralVoltage ?: "") }
    var earthingVoltage by remember(commissioning) { mutableStateOf(commissioning?.earthingVoltage ?: "") }
    var vacuumMicron by remember(commissioning) { mutableStateOf(commissioning?.vacuumMicron ?: "") }
    var vacuumVideoPath by remember(commissioning) { mutableStateOf(commissioning?.vacuumVideoUrl) }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                MediaStorageHelper.copyUriToUploads(context, uri, "vacuum_$jobId", "mp4", MediaStorageHelper.MAX_VIDEO_BYTES)
                    .onSuccess { vacuumVideoPath = it.absolutePath; onNotify("Vacuum proof video uploaded.") }
                    .onFailure { onNotify(it.message ?: "Video upload failed.") }
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            CrispWhiteCard(borderColor = Azure200) {
                SectionHeader(
                    title = "Commissioning & Vacuum Proof",
                    subtitle = "Voltage readings (V), Vacuum Micron reading & proof video (up to 50 MB)",
                    icon = Icons.Default.ElectricBolt,
                    accentColor = SolarRed
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = powerVoltage,
                    onValueChange = { powerVoltage = it },
                    enabled = !readOnly,
                    label = { Text("Power Voltage (V)") },
                    placeholder = { Text("e.g., 230") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = neutralVoltage,
                        onValueChange = { neutralVoltage = it },
                        enabled = !readOnly,
                        label = { Text("Neutral Voltage (V)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = earthingVoltage,
                        onValueChange = { earthingVoltage = it },
                        enabled = !readOnly,
                        label = { Text("Earthing Voltage (V)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = vacuumMicron,
                    onValueChange = { vacuumMicron = it },
                    enabled = !readOnly,
                    label = { Text("Vacuum Micron Reading (microns)") },
                    placeholder = { Text("e.g., 420") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!readOnly) {
                        OutlinedButton(
                            onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.VideoCall, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (vacuumVideoPath != null) "Change Video" else "Upload Vacuum Video")
                        }
                    }
                    vacuumVideoPath?.let { path ->
                        if (File(path).exists()) {
                            Button(
                                onClick = { onOpenVideo(path) },
                                colors = ButtonDefaults.buttonColors(containerColor = Obsidian900),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Play Proof Video")
                            }
                        }
                    }
                }

                if (!readOnly) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            onSave(
                                JobCommissioningEntity(
                                    jobId = jobId,
                                    powerVoltage = powerVoltage.trim(),
                                    neutralVoltage = neutralVoltage.trim(),
                                    earthingVoltage = earthingVoltage.trim(),
                                    vacuumMicron = vacuumMicron.trim(),
                                    vacuumVideoUrl = vacuumVideoPath
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Azure700),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_commissioning_button")
                    ) {
                        Text("Save Commissioning Values")
                    }
                }
            }
        }
    }
}

@Composable
fun JobHandoverTab(
    jobId: Long,
    handover: JobHandoverReportEntity?,
    usersById: Map<Long, UserEntity>,
    readOnly: Boolean,
    onSubmitHandover: (
        signoffName: String,
        notes: String,
        filePath: String?,
        fileName: String,
        fileType: String
    ) -> Unit,
    onOpenPhoto: (String, String) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var signoffName by remember(handover) { mutableStateOf(handover?.customerSignoffName ?: "") }
    var handoverNotes by remember(handover) { mutableStateOf(handover?.handoverNotes ?: "") }
    var filePath by remember(handover) { mutableStateOf(handover?.signedReportUrl) }
    var fileName by remember(handover) { mutableStateOf(handover?.signedReportName ?: "") }
    var fileType by remember(handover) { mutableStateOf(handover?.signedReportType ?: "") }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                MediaStorageHelper.copyUriToUploads(context, uri, "handover_$jobId", "pdf", MediaStorageHelper.MAX_DOC_BYTES)
                    .onSuccess {
                        filePath = it.absolutePath
                        fileName = it.originalName
                        fileType = "pdf"
                        onNotify("Signed Handover PDF attached.")
                    }
                    .onFailure { onNotify(it.message ?: "PDF upload failed.") }
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                MediaStorageHelper.copyUriToUploads(context, uri, "handover_$jobId", "jpg", MediaStorageHelper.MAX_DOC_BYTES)
                    .onSuccess {
                        filePath = it.absolutePath
                        fileName = it.originalName
                        fileType = "image"
                        onNotify("Signed Handover Photo attached.")
                    }
                    .onFailure { onNotify(it.message ?: "Photo upload failed.") }
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            CrispWhiteCard(borderColor = if (handover != null) StatusEmerald else SolarRed.copy(alpha = 0.35f)) {
                SectionHeader(
                    title = "Final Handover Report (Mandatory Gate)",
                    subtitle = if (handover != null) {
                        "Submitted by ${usersById[handover.technicianId]?.fullName ?: "Tech"} · ${Formatters.formatDateTime(handover.submittedAt)}"
                    } else {
                        "Upload Customer-Signed PDF or Photo to unlock Completed status"
                    },
                    icon = Icons.Default.VerifiedUser,
                    accentColor = if (handover != null) StatusEmerald else SolarRed
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = signoffName,
                    onValueChange = { signoffName = it },
                    enabled = !readOnly,
                    label = { Text("Customer Sign-Off Name *") },
                    placeholder = { Text("Full name of signing client representative") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("handover_signoff_name_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = handoverNotes,
                    onValueChange = { handoverNotes = it },
                    enabled = !readOnly,
                    label = { Text("Handover & Demo Notes") },
                    placeholder = { Text("Remote operation demo given, warranty cards handed over") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))

                if (!readOnly) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Signed PDF")
                        }
                        OutlinedButton(
                            onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Signed Photo")
                        }
                    }
                }

                if (!filePath.isNullOrBlank() && File(filePath!!).exists()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = StatusEmeraldBg,
                        border = BorderStroke(1.dp, StatusEmerald.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (fileType == "image") {
                                    onOpenPhoto(filePath!!, "Signed Handover — $signoffName")
                                } else {
                                    MediaStorageHelper.isConfinedUploadFile(context, filePath)?.let { f ->
                                        MediaStorageHelper.openFile(context, f, "application/pdf")
                                    }
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = if (fileType == "pdf") Icons.Default.PictureAsPdf else Icons.Default.Image,
                                    contentDescription = null,
                                    tint = StatusEmerald
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = fileName.ifBlank { File(filePath!!).name },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Obsidian900
                                )
                            }
                            Text("View", style = MaterialTheme.typography.labelLarge, color = Azure700)
                        }
                    }
                }

                if (!readOnly) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            onSubmitHandover(signoffName, handoverNotes, filePath, fileName, fileType)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = StatusEmerald),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("submit_handover_button")
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save & Submit Handover")
                    }
                }
            }
        }
    }
}
