package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.AppSection
import com.example.util.Formatters

@Composable
fun OwnerOverviewScreen(
    allJobs: List<JobEntity>,
    allAttendance: List<AttendanceEntity>,
    allIssues: List<SiteIssueEntity>,
    allSalesLeads: List<SalesLeadEntity>,
    technicians: List<UserEntity>,
    todayDateKey: String,
    listState: LazyListState,
    onNavigateSection: (AppSection) -> Unit,
    onCreateJob: (
        jobCode: String,
        title: String,
        clientName: String,
        clientPhone: String,
        clientEmail: String,
        siteName: String,
        siteAddress: String,
        priority: String,
        dueDate: String,
        assignedTechId: Long?,
        notes: String
    ) -> Unit,
    onNotify: (String) -> Unit
) {
    var showCreateJobDialog by remember { mutableStateOf(false) }

    val activeJobsCount = remember(allJobs) { allJobs.count { it.status != "completed" } }
    val todayAttendanceCount = remember(allAttendance, todayDateKey) { allAttendance.count { it.workDate == todayDateKey } }
    val openIssuesCount = remember(allIssues) { allIssues.count { it.status != "resolved" } }
    val closedDealsTotal = remember(allSalesLeads) {
        allSalesLeads.filter { it.status == "closed_won" }.sumOf { it.estimatedAmount }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SectionHeader(
                title = "Owner Control Center",
                subtitle = "Live operational KPIs across Sales, Field Execution & Handovers",
                icon = Icons.Default.Dashboard,
                accentColor = Obsidian900,
                trailing = {
                    Button(
                        onClick = { showCreateJobDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Obsidian900),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("owner_create_job_button")
                    ) {
                        Icon(Icons.Default.AddTask, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Assign Job")
                    }
                }
            )
        }

        // 4 KPI Overview Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        title = "Total Active Jobs",
                        value = activeJobsCount.toString(),
                        subtitle = "${allJobs.size} total in DB",
                        icon = Icons.Default.Engineering,
                        accent = Azure700,
                        onClick = { onNavigateSection(AppSection.OWNER_TECH) },
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Today's Attendance",
                        value = todayAttendanceCount.toString(),
                        subtitle = todayDateKey,
                        icon = Icons.Default.AccessTimeFilled,
                        accent = StatusEmerald,
                        onClick = { onNavigateSection(AppSection.ATTENDANCE) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        title = "Open Site Issues",
                        value = openIssuesCount.toString(),
                        subtitle = "${allIssues.size} total reported",
                        icon = Icons.Default.ReportProblem,
                        accent = SolarRed,
                        onClick = { onNavigateSection(AppSection.ISSUES) },
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Closed Sales Deals",
                        value = Formatters.formatInr(closedDealsTotal),
                        subtitle = "${allSalesLeads.count { it.status == "closed_won" }} deal(s) won",
                        icon = Icons.Default.CurrencyRupee,
                        accent = Obsidian900,
                        onClick = { onNavigateSection(AppSection.OWNER_SALES) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick jump cards to separated Sales Data and Technician Data
        item {
            CrispWhiteCard(
                onClick = { onNavigateSection(AppSection.OWNER_SALES) },
                borderColor = SolarRed.copy(alpha = 0.25f)
            ) {
                SectionHeader(
                    title = "Sales Team Data (${allSalesLeads.size})",
                    subtitle = "Inspect GPS, site photos, Layout PDFs, DWG files & download Customer ZIP",
                    icon = Icons.Default.TrendingUp,
                    accentColor = SolarRed,
                    trailing = { Icon(Icons.Default.ChevronRight, contentDescription = null, tint = SolarRed) }
                )
            }
        }

        item {
            CrispWhiteCard(
                onClick = { onNavigateSection(AppSection.OWNER_TECH) },
                borderColor = Azure200
            ) {
                SectionHeader(
                    title = "Technician Team Data (${allJobs.size})",
                    subtitle = "Assign technicians, inspect multi-machine stickers, vacuum video & signed handovers",
                    icon = Icons.Default.BuildCircle,
                    accentColor = Azure700,
                    trailing = { Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Azure700) }
                )
            }
        }
    }

    if (showCreateJobDialog) {
        CreateAssignJobDialog(
            technicians = technicians,
            nextJobNumber = allJobs.size + 101,
            onDismiss = { showCreateJobDialog = false },
            onSave = { code, title, client, phone, email, site, addr, prio, due, techId, notes ->
                if (title.isBlank() || client.isBlank() || site.isBlank()) {
                    onNotify("Job Title, Client Name, and Site Name are required.")
                } else {
                    onCreateJob(code, title, client, phone, email, site, addr, prio, due, techId, notes)
                    showCreateJobDialog = false
                }
            }
        )
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    CrispWhiteCard(
        modifier = modifier,
        onClick = onClick,
        borderColor = accent.copy(alpha = 0.24f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = Slate600)
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            color = accent,
            fontWeight = FontWeight.Bold
        )
        Text(subtitle, style = MonoTabularStyle, color = Slate500)
    }
}

@Composable
fun OwnerSalesDataScreen(
    allUsers: List<UserEntity>,
    allSalesLeads: List<SalesLeadEntity>,
    listState: LazyListState,
    onInspectLead: (Long) -> Unit,
    onDownloadLeadZip: (Long) -> Unit
) {
    val usersById = remember(allUsers) { allUsers.associateBy { it.id } }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SectionHeader(
                title = "Sales Team Data",
                subtitle = "Full attribution, INR project value, survey inspection & one-click ZIP export",
                icon = Icons.Default.BusinessCenter,
                accentColor = SolarRed
            )
        }

        if (allSalesLeads.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Default.RequestQuote,
                    title = "No Sales Records Yet",
                    subtitle = "Sign in as Sales (Priya Kulkarni) to submit site surveys, drawings, and deals."
                )
            }
        } else {
            items(allSalesLeads, key = { it.id }) { lead ->
                val rep = usersById[lead.salesUserId]
                CrispWhiteCard(borderColor = SolarRed.copy(alpha = 0.2f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${rep?.fullName ?: "Sales User"}  (@${rep?.username ?: "sales"})",
                                style = MaterialTheme.typography.labelLarge,
                                color = SolarRed
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(lead.customerName, style = MaterialTheme.typography.titleMedium, color = Obsidian900)
                            Text(lead.siteName, style = MaterialTheme.typography.bodyMedium, color = Azure700)
                            Text(lead.siteAddress, style = MaterialTheme.typography.bodySmall, color = Slate500)
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            StatusPill(status = lead.status)
                            Text(
                                text = Formatters.formatInr(lead.estimatedAmount),
                                style = MonoTabularStyle,
                                color = Obsidian900,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (lead.submittedAt != null) "Submitted: ${Formatters.formatDateTime(lead.submittedAt)}" else "Status: Draft (Not yet submitted)",
                        style = MonoTabularStyle,
                        color = if (lead.submittedAt != null) StatusEmerald else StatusAmber
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onInspectLead(lead.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = Azure700),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("owner_inspect_lead_${lead.id}")
                        ) {
                            Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Inspect Sales Data")
                        }
                        OutlinedButton(
                            onClick = { onDownloadLeadZip(lead.id) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("owner_zip_lead_${lead.id}")
                        ) {
                            Icon(Icons.Default.FolderZip, contentDescription = "Download ZIP", tint = Obsidian900, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("ZIP", color = Obsidian900)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnerTechnicianDataScreen(
    allUsers: List<UserEntity>,
    technicians: List<UserEntity>,
    allJobs: List<JobEntity>,
    allMachineUnits: List<JobMachineUnitEntity>,
    allDailyLogs: List<JobDailyLogEntity>,
    allHandovers: List<JobHandoverReportEntity>,
    listState: LazyListState,
    onAssignTechnician: (jobId: Long, techId: Long?) -> Unit,
    onInspectJob: (Long) -> Unit,
    onDownloadJobZip: (Long) -> Unit
) {
    val usersById = remember(allUsers) { allUsers.associateBy { it.id } }
    val machinesCountByJob = remember(allMachineUnits) { allMachineUnits.groupingBy { it.jobId }.eachCount() }
    val handoverByJob = remember(allHandovers) { allHandovers.associateBy { it.jobId } }
    val lastLogByJob = remember(allDailyLogs) { allDailyLogs.groupBy { it.jobId }.mapValues { it.value.firstOrNull() } }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SectionHeader(
                title = "Technician Team Data",
                subtitle = "Primary technician attribution, visiting tech updates, assignment & ZIP exports",
                icon = Icons.Default.Engineering,
                accentColor = Azure700
            )
        }

        if (allJobs.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Default.WorkOutline,
                    title = "No Installation Jobs Yet",
                    subtitle = "Create a job from Overview or close a Sales deal to automatically sync a job here."
                )
            }
        } else {
            items(allJobs, key = { it.id }) { job ->
                val assignedTech = job.assignedTechnicianId?.let { usersById[it] }
                val lastLogTech = lastLogByJob[job.id]?.let { usersById[it.technicianId] }
                val unitCount = machinesCountByJob[job.id] ?: 0
                val handover = handoverByJob[job.id]
                var techDropdownExpanded by remember { mutableStateOf(false) }

                CrispWhiteCard(borderColor = Azure200) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (assignedTech != null) {
                                    "Assigned: ${assignedTech.fullName} (@${assignedTech.username})"
                                } else {
                                    "Unassigned — Select Technician below"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (assignedTech != null) Azure700 else SolarRed
                            )
                            if (lastLogTech != null && lastLogTech.id != assignedTech?.id) {
                                Text(
                                    text = "Last updated by visiting tech: ${lastLogTech.fullName} (@${lastLogTech.username})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = FlameOrange
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text("${job.jobCode} · ${job.clientName}", style = MaterialTheme.typography.titleMedium, color = Obsidian900)
                            Text(job.siteName, style = MaterialTheme.typography.bodyMedium, color = Slate700)
                        }
                        StatusPill(status = job.status)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Machines: $unitCount  ·  ${if (handover != null) "Handover Submitted ✓" else "Handover Pending"}",
                        style = MonoTabularStyle,
                        color = if (handover != null) StatusEmerald else StatusAmber
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    // Inline Technician Assignment Dropdown
                    ExposedDropdownMenuBox(
                        expanded = techDropdownExpanded,
                        onExpandedChange = { techDropdownExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = assignedTech?.let { "${it.fullName} (@${it.username})" } ?: "Assign Technician...",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Assign / Reassign Technician") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = techDropdownExpanded) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = techDropdownExpanded,
                            onDismissRequest = { techDropdownExpanded = false }
                        ) {
                            technicians.forEach { tech ->
                                DropdownMenuItem(
                                    text = { Text("${tech.fullName} (@${tech.username})") },
                                    onClick = {
                                        onAssignTechnician(job.id, tech.id)
                                        techDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onInspectJob(job.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = Obsidian900),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("owner_inspect_job_${job.id}")
                        ) {
                            Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Inspect Job & Handover")
                        }
                        OutlinedButton(
                            onClick = { onDownloadJobZip(job.id) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("owner_zip_job_${job.id}")
                        ) {
                            Icon(Icons.Default.FolderZip, contentDescription = "Download ZIP", tint = Azure700, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("ZIP", color = Azure700)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateAssignJobDialog(
    technicians: List<UserEntity>,
    nextJobNumber: Int,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String, String, String, Long?, String) -> Unit
) {
    var jobCode by remember { mutableStateOf("INF-JOB-$nextJobNumber") }
    var title by remember { mutableStateOf("") }
    var clientName by remember { mutableStateOf("") }
    var clientPhone by remember { mutableStateOf("") }
    var clientEmail by remember { mutableStateOf("") }
    var siteName by remember { mutableStateOf("") }
    var siteAddress by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf("high") }
    var dueDate by remember { mutableStateOf("") }
    var selectedTechId by remember { mutableStateOf(technicians.firstOrNull()?.id) }
    var notes by remember { mutableStateOf("") }
    var techExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text("Create & Assign Installation Job", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = jobCode, onValueChange = { jobCode = it }, label = { Text("Job Code") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Job Title *") }, placeholder = { Text("VRF 16HP Installation") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = clientName, onValueChange = { clientName = it }, label = { Text("Client Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = clientPhone, onValueChange = { clientPhone = it }, label = { Text("Client Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = clientEmail, onValueChange = { clientEmail = it }, label = { Text("Client Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = siteName, onValueChange = { siteName = it }, label = { Text("Site Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = siteAddress, onValueChange = { siteAddress = it }, label = { Text("Site Address") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = dueDate, onValueChange = { dueDate = it }, label = { Text("Due Date (e.g., 22 Dec 2026)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Text("Priority", style = MaterialTheme.typography.labelMedium, color = Slate600)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("low", "medium", "high", "critical").forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(Formatters.formatStatusLabel(p)) }
                        )
                    }
                }

                ExposedDropdownMenuBox(expanded = techExpanded, onExpandedChange = { techExpanded = it }) {
                    val chosen = technicians.firstOrNull { it.id == selectedTechId }
                    OutlinedTextField(
                        value = chosen?.let { "${it.fullName} (@${it.username})" } ?: "Unassigned",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Assign Technician") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = techExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = techExpanded, onDismissRequest = { techExpanded = false }) {
                        technicians.forEach { t ->
                            DropdownMenuItem(
                                text = { Text("${t.fullName} (@${t.username})") },
                                onClick = { selectedTechId = t.id; techExpanded = false }
                            )
                        }
                    }
                }

                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Engineering Notes") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(jobCode, title, clientName, clientPhone, clientEmail, siteName, siteAddress, priority, dueDate, selectedTechId, notes)
                },
                colors = ButtonDefaults.buttonColors(containerColor = Obsidian900)
            ) {
                Text("Create Job")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
