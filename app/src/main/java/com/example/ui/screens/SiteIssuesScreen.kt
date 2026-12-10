package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.data.local.JobEntity
import com.example.data.local.SiteIssueEntity
import com.example.data.local.UserEntity
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.AudioPlayerController
import com.example.util.Formatters
import com.example.util.MediaStorageHelper
import com.example.util.VoiceRecorderHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteIssuesScreen(
    currentUser: UserEntity,
    allUsers: List<UserEntity>,
    allJobs: List<JobEntity>,
    allIssues: List<SiteIssueEntity>,
    preselectedJobId: Long?,
    listState: LazyListState,
    onClearPreselectedJob: () -> Unit,
    onReportIssue: (
        jobId: Long,
        title: String,
        description: String,
        severity: String,
        photoPath: String?,
        videoPath: String?,
        voiceNotePath: String?
    ) -> Unit,
    onUpdateIssue: (issueId: Long, status: String, resolutionNotes: String) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val usersById = remember(allUsers) { allUsers.associateBy { it.id } }
    val jobsById = remember(allJobs) { allJobs.associateBy { it.id } }

    val voiceRecorder = remember { VoiceRecorderHelper(context) }
    val audioController = remember { AudioPlayerController() }
    var playingAudioPath by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            voiceRecorder.stopAndRelease()
            audioController.stop()
        }
    }

    var lightboxPhoto by remember { mutableStateOf<Pair<String, String>?>(null) }
    var playingVideo by remember { mutableStateOf<Pair<String, String>?>(null) }

    // Report Form state
    var selectedJobId by remember(preselectedJobId, allJobs) {
        mutableStateOf(preselectedJobId ?: allJobs.firstOrNull()?.id)
    }
    var jobMenuExpanded by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var severity by remember { mutableStateOf("medium") }
    var photoPath by remember { mutableStateOf<String?>(null) }
    var videoPath by remember { mutableStateOf<String?>(null) }
    var voicePath by remember { mutableStateOf<String?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var recordSeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(preselectedJobId) {
        if (preselectedJobId != null) {
            selectedJobId = preselectedJobId
            onClearPreselectedJob()
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordSeconds = 0
            while (isRecording) {
                delay(1000L)
                recordSeconds++
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                MediaStorageHelper.copyUriToUploads(context, uri, "issue_photo", "jpg", MediaStorageHelper.MAX_PHOTO_BYTES)
                    .onSuccess { photoPath = it.absolutePath; onNotify("Issue photo attached.") }
                    .onFailure { onNotify(it.message ?: "Photo upload failed.") }
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                MediaStorageHelper.copyUriToUploads(context, uri, "issue_video", "mp4", MediaStorageHelper.MAX_VIDEO_BYTES)
                    .onSuccess { videoPath = it.absolutePath; onNotify("Issue video attached.") }
                    .onFailure { onNotify(it.message ?: "Video upload failed.") }
            }
        }
    }

    val audioFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                MediaStorageHelper.copyUriToUploads(context, uri, "issue_audio", "m4a", MediaStorageHelper.MAX_VIDEO_BYTES)
                    .onSuccess { voicePath = it.absolutePath; onNotify("Voice note audio file attached.") }
                    .onFailure { onNotify(it.message ?: "Audio upload failed.") }
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceRecorder.startRecording()
                .onSuccess { isRecording = true }
                .onFailure { onNotify("Microphone unavailable: ${it.message}") }
        } else {
            onNotify("Microphone permission denied. You can upload an audio file instead.")
        }
    }

    fun toggleMicRecording() {
        if (isRecording) {
            val file = voiceRecorder.stopRecording()
            isRecording = false
            if (file != null) {
                voicePath = file.absolutePath
                onNotify("Voice note recorded (${recordSeconds}s).")
            } else {
                onNotify("Recording too short or failed.")
            }
        } else {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                voiceRecorder.startRecording()
                    .onSuccess { isRecording = true }
                    .onFailure { onNotify("Could not start recorder: ${it.message}") }
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (currentUser.role != "owner") {
            item {
                CrispWhiteCard(borderColor = SolarRed.copy(alpha = 0.25f)) {
                    SectionHeader(
                        title = "Report Site Issue",
                        subtitle = "Attach Photo, Video & Live Voice Note for Owner review",
                        icon = Icons.Default.ReportProblem,
                        accentColor = SolarRed
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    if (allJobs.isEmpty()) {
                        Text(
                            text = "No active site jobs yet. Close a Sales deal or ask Owner to create a job first.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate500
                        )
                    } else {
                        val currentJob = allJobs.firstOrNull { it.id == selectedJobId }
                        ExposedDropdownMenuBox(
                            expanded = jobMenuExpanded,
                            onExpandedChange = { jobMenuExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = currentJob?.let { "${it.jobCode} · ${it.clientName} (${it.siteName})" } ?: "Select Site Job",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Linked Customer Site / Job") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = jobMenuExpanded) },
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = jobMenuExpanded,
                                onDismissRequest = { jobMenuExpanded = false }
                            ) {
                                allJobs.forEach { job ->
                                    DropdownMenuItem(
                                        text = { Text("${job.jobCode} · ${job.clientName} (${job.siteName})") },
                                        onClick = {
                                            selectedJobId = job.id
                                            jobMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Issue Title *") },
                            placeholder = { Text("e.g., Copper line core cutting obstruction") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("issue_title_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("Detailed Description *") },
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("issue_desc_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        Text("Severity Level", style = MaterialTheme.typography.labelMedium, color = Slate600)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("low", "medium", "high", "critical").forEach { sev ->
                                FilterChip(
                                    selected = severity == sev,
                                    onClick = { severity = sev },
                                    label = { Text(Formatters.formatStatusLabel(sev)) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Evidence Attachments (Photo, Video, Voice Note)", style = MaterialTheme.typography.labelMedium, color = Slate600)
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (photoPath != null) "Photo ✓" else "Photo")
                            }
                            OutlinedButton(
                                onClick = {
                                    videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (videoPath != null) "Video ✓" else "Video")
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { toggleMicRecording() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isRecording) SolarRed else Azure700
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("issue_record_voice_button")
                            ) {
                                Icon(
                                    imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isRecording) "Stop (${recordSeconds}s)" else "Record Mic")
                            }
                            OutlinedButton(
                                onClick = { audioFilePicker.launch(arrayOf("audio/*")) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (voicePath != null) "Audio ✓" else "Upload Audio")
                            }
                        }

                        if (voicePath != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            VoiceNotePlayerChip(
                                audioPath = voicePath!!,
                                audioController = audioController,
                                playingPath = playingAudioPath,
                                onPlayingChanged = { playingAudioPath = it }
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = {
                                val jId = selectedJobId ?: return@Button
                                if (title.isBlank() || description.isBlank()) {
                                    onNotify("Please enter an issue title and description.")
                                    return@Button
                                }
                                onReportIssue(jId, title, description, severity, photoPath, videoPath, voicePath)
                                title = ""
                                description = ""
                                severity = "medium"
                                photoPath = null
                                videoPath = null
                                voicePath = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SolarRed),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("submit_site_issue_button")
                        ) {
                            Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Submit Site Issue")
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = if (currentUser.role == "owner") "All Reported Site Issues" else "Site Issues Log",
                subtitle = "${allIssues.size} total issue(s)",
                icon = Icons.Default.WarningAmber,
                accentColor = Obsidian900
            )
        }

        if (allIssues.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Default.Verified,
                    title = "No Site Issues Reported",
                    subtitle = "Reported site obstructions, photo/video evidence, and voice notes will appear here."
                )
            }
        } else {
            items(allIssues, key = { it.id }) { issue ->
                val reporter = usersById[issue.reportedBy]
                val job = jobsById[issue.jobId]
                SiteIssueCard(
                    issue = issue,
                    reporter = reporter,
                    job = job,
                    isOwner = currentUser.role == "owner",
                    audioController = audioController,
                    playingAudioPath = playingAudioPath,
                    onPlayingChanged = { playingAudioPath = it },
                    onOpenPhoto = { path -> lightboxPhoto = path to issue.title },
                    onOpenVideo = { path -> playingVideo = path to issue.title },
                    onUpdateIssue = onUpdateIssue
                )
            }
        }
    }

    PhotoLightboxDialog(
        photoPath = lightboxPhoto?.first,
        caption = lightboxPhoto?.second.orEmpty(),
        onDismiss = { lightboxPhoto = null }
    )
    InlineVideoPlayerDialog(
        videoPath = playingVideo?.first,
        title = playingVideo?.second ?: "Issue Video",
        onDismiss = { playingVideo = null }
    )
}

@Composable
private fun SiteIssueCard(
    issue: SiteIssueEntity,
    reporter: UserEntity?,
    job: JobEntity?,
    isOwner: Boolean,
    audioController: AudioPlayerController,
    playingAudioPath: String?,
    onPlayingChanged: (String?) -> Unit,
    onOpenPhoto: (String) -> Unit,
    onOpenVideo: (String) -> Unit,
    onUpdateIssue: (Long, String, String) -> Unit
) {
    var resolutionNotes by remember(issue.id, issue.resolutionNotes) {
        mutableStateOf(issue.resolutionNotes)
    }

    CrispWhiteCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(issue.title, style = MaterialTheme.typography.titleMedium, color = Obsidian900)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${job?.jobCode ?: "Job #${issue.jobId}"} · ${job?.clientName ?: ""} (${job?.siteName ?: ""})",
                    style = MaterialTheme.typography.bodySmall,
                    color = Azure700
                )
                Text(
                    text = "Reported by ${reporter?.fullName ?: "Team Member"} · ${Formatters.formatDateTime(issue.createdAt)}",
                    style = MonoTabularStyle,
                    color = Slate500
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                StatusPill(status = issue.status)
                StatusPill(status = issue.severity)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(issue.description, style = MaterialTheme.typography.bodyMedium, color = Slate700)

        // Inline Media Viewer Row
        if (issue.photoUrl != null || issue.videoUrl != null || issue.voiceNoteUrl != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                issue.photoUrl?.let { path ->
                    if (File(path).exists()) {
                        AsyncImage(
                            model = File(path),
                            contentDescription = "Issue evidence photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onOpenPhoto(path) }
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    issue.videoUrl?.let { path ->
                        if (File(path).exists()) {
                            Surface(
                                onClick = { onOpenVideo(path) },
                                shape = RoundedCornerShape(10.dp),
                                color = Obsidian900,
                                border = BorderStroke(1.dp, Obsidian900)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Play Issue Video", style = MaterialTheme.typography.labelLarge, color = Color.White)
                                }
                            }
                        }
                    }
                    issue.voiceNoteUrl?.let { path ->
                        if (File(path).exists()) {
                            VoiceNotePlayerChip(
                                audioPath = path,
                                audioController = audioController,
                                playingPath = playingAudioPath,
                                onPlayingChanged = onPlayingChanged
                            )
                        }
                    }
                }
            }
        }

        if (issue.resolutionNotes.isNotBlank() && !isOwner) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Owner Resolution: ${issue.resolutionNotes}",
                style = MaterialTheme.typography.bodySmall,
                color = StatusEmerald
            )
        }

        if (isOwner) {
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = Slate200)
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = resolutionNotes,
                onValueChange = { resolutionNotes = it },
                label = { Text("Owner Resolution Notes") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("open" to "Open", "in_review" to "In Review", "resolved" to "Resolved").forEach { (st, lbl) ->
                    val active = issue.status == st
                    Button(
                        onClick = { onUpdateIssue(issue.id, st, resolutionNotes) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when {
                                active && st == "resolved" -> StatusEmerald
                                active && st == "in_review" -> Azure700
                                active -> SolarRed
                                else -> Slate100
                            },
                            contentColor = if (active) Color.White else Slate700
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(lbl, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
