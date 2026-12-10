package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.HvacViewModel
import com.example.util.AudioPlayerController

@Composable
fun JobWorkbenchScreen(
    jobId: Long,
    currentUser: UserEntity,
    readOnlyInspector: Boolean,
    viewModel: HvacViewModel
) {
    val context = LocalContext.current

    val job by viewModel.repository.observeJob(jobId).collectAsStateWithLifecycle(initialValue = null)
    val dailyLogs by viewModel.repository.observeDailyLogsForJob(jobId).collectAsStateWithLifecycle(initialValue = emptyList())
    val checklist by viewModel.repository.observeChecklistForJob(jobId).collectAsStateWithLifecycle(initialValue = null)
    val machineUnits by viewModel.repository.observeMachineUnitsForJob(jobId).collectAsStateWithLifecycle(initialValue = emptyList())
    val commissioning by viewModel.repository.observeCommissioningForJob(jobId).collectAsStateWithLifecycle(initialValue = null)
    val handover by viewModel.repository.observeHandoverForJob(jobId).collectAsStateWithLifecycle(initialValue = null)
    val jobIssues by viewModel.repository.observeSiteIssuesForJob(jobId).collectAsStateWithLifecycle(initialValue = emptyList())
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()

    val currentJob = job
    if (currentJob == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Azure700)
        }
        return
    }

    val usersById = remember(allUsers) { allUsers.associateBy { it.id } }
    val primaryTech = currentJob.assignedTechnicianId?.let { usersById[it] }
    val isVisitingTech = !readOnlyInspector &&
        currentUser.role == "technician" &&
        currentJob.assignedTechnicianId != null &&
        currentJob.assignedTechnicianId != currentUser.id

    val tabs = remember {
        listOf("Overview", "Daily Logs", "Checklist", "Machines", "Commissioning", "Handover")
    }
    var selectedTab by remember { mutableIntStateOf(0) }

    var lightboxPhoto by remember { mutableStateOf<Pair<String, String>?>(null) }
    var playingVideo by remember { mutableStateOf<Pair<String, String>?>(null) }
    val audioController = remember { AudioPlayerController() }
    var playingAudioPath by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { audioController.stop() }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Visiting Technician Banner or Owner Full Inspection Banner
        if (isVisitingTech) {
            Surface(
                color = Azure50,
                border = BorderStroke(1.dp, Azure300),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = Azure700)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Visiting Customer Site · Primary Assigned: ${primaryTech?.fullName ?: "Assigned Tech"}",
                            style = MaterialTheme.typography.titleSmall,
                            color = Azure900,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "All logs, machines, readings & handover entries you add are attributed to ${currentUser.fullName}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Azure800
                        )
                    }
                }
            }
        } else if (readOnlyInspector) {
            Surface(
                color = Obsidian900,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Owner Job & Handover Inspector",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White
                        )
                        Text(
                            text = "${currentJob.jobCode} · Tech: ${primaryTech?.fullName ?: "Unassigned"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Azure300
                        )
                    }
                    Button(
                        onClick = { viewModel.exportJobZip(context, jobId) },
                        colors = ButtonDefaults.buttonColors(containerColor = Azure600),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("owner_download_job_zip_button")
                    ) {
                        Icon(Icons.Default.FolderZip, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Download ZIP")
                    }
                }
            }
        }

        // Scrollable Section Tabs
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.White.copy(alpha = 0.96f),
            contentColor = Azure700,
            edgePadding = 12.dp
        ) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = {
                        val badge = when (idx) {
                            1 -> if (dailyLogs.isNotEmpty()) " (${dailyLogs.size})" else ""
                            3 -> if (machineUnits.isNotEmpty()) " (${machineUnits.size})" else ""
                            5 -> if (handover != null) " ✓" else ""
                            else -> ""
                        }
                        Text("$label$badge", style = MaterialTheme.typography.labelLarge)
                    },
                    modifier = Modifier.testTag("workbench_tab_$idx")
                )
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when (selectedTab) {
                0 -> JobOverviewTab(
                    job = currentJob,
                    primaryTech = primaryTech,
                    handover = handover,
                    jobIssues = jobIssues,
                    usersById = usersById,
                    readOnly = readOnlyInspector,
                    audioController = audioController,
                    playingAudioPath = playingAudioPath,
                    onPlayingChanged = { playingAudioPath = it },
                    onUpdateStatus = { st -> viewModel.updateJobStatus(jobId, st) },
                    onReportIssue = { viewModel.jumpToReportIssueForJob(jobId) },
                    onOpenPhoto = { path, cap -> lightboxPhoto = path to cap },
                    onOpenVideo = { path, title -> playingVideo = path to title }
                )
                1 -> JobDailyLogsTab(
                    jobId = jobId,
                    logs = dailyLogs,
                    usersById = usersById,
                    readOnly = readOnlyInspector,
                    onAddLog = { day, summary, photo -> viewModel.addDailyLog(jobId, day, summary, photo) },
                    onOpenPhoto = { path, cap -> lightboxPhoto = path to cap },
                    onNotify = { viewModel.showToast(it) }
                )
                2 -> JobChecklistTab(
                    jobId = jobId,
                    checklist = checklist,
                    readOnly = readOnlyInspector,
                    onSaveChecklist = { viewModel.saveChecklist(it) }
                )
                3 -> JobMachinesTab(
                    jobId = jobId,
                    currentUser = currentUser,
                    units = machineUnits,
                    usersById = usersById,
                    readOnly = readOnlyInspector,
                    onAddUnit = { loc, lbl, im, iser, om, oser, photo, notes ->
                        viewModel.addMachineUnit(jobId, loc, lbl, im, iser, om, oser, photo, notes)
                    },
                    onDeleteUnit = { unitId -> viewModel.deleteMachineUnit(unitId) },
                    onOpenPhoto = { path, cap -> lightboxPhoto = path to cap },
                    onNotify = { viewModel.showToast(it) }
                )
                4 -> JobCommissioningTab(
                    jobId = jobId,
                    commissioning = commissioning,
                    readOnly = readOnlyInspector,
                    onSave = { viewModel.saveCommissioning(it) },
                    onOpenVideo = { path -> playingVideo = path to "Vacuum Proof Video" },
                    onNotify = { viewModel.showToast(it) }
                )
                5 -> JobHandoverTab(
                    jobId = jobId,
                    handover = handover,
                    usersById = usersById,
                    readOnly = readOnlyInspector,
                    onSubmitHandover = { signoff, notes, path, name, type ->
                        viewModel.submitHandover(jobId, signoff, notes, path, name, type)
                    },
                    onOpenPhoto = { path, cap -> lightboxPhoto = path to cap },
                    onNotify = { viewModel.showToast(it) }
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
        title = playingVideo?.second ?: "Site Video",
        onDismiss = { playingVideo = null }
    )
}
