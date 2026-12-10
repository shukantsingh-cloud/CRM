package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.Formatters

@Composable
fun TechnicianDashboardScreen(
    currentUser: UserEntity,
    allUsers: List<UserEntity>,
    allJobs: List<JobEntity>,
    allMachineUnits: List<JobMachineUnitEntity>,
    allHandovers: List<JobHandoverReportEntity>,
    listState: LazyListState,
    onOpenJob: (Long) -> Unit
) {
    val usersById = remember(allUsers) { allUsers.associateBy { it.id } }
    val machinesCountByJob = remember(allMachineUnits) { allMachineUnits.groupingBy { it.jobId }.eachCount() }
    val handoverJobIds = remember(allHandovers) { allHandovers.map { it.jobId }.toSet() }

    var searchQuery by remember { mutableStateOf("") }
    var scopeAllSites by remember { mutableStateOf(false) } // false = My Assigned, true = All Customers / Sites
    var statusFilter by remember { mutableStateOf("all") }

    val visibleJobs = remember(allJobs, searchQuery, scopeAllSites, statusFilter, currentUser.id) {
        val q = searchQuery.trim().lowercase()
        allJobs.filter { job ->
            val scopeMatch = if (scopeAllSites || q.isNotEmpty()) {
                true
            } else {
                job.assignedTechnicianId == currentUser.id
            }
            val statusMatch = statusFilter == "all" || job.status == statusFilter
            val queryMatch = q.isEmpty() ||
                job.clientName.lowercase().contains(q) ||
                job.clientPhone.lowercase().contains(q) ||
                job.siteName.lowercase().contains(q) ||
                job.siteAddress.lowercase().contains(q) ||
                job.jobCode.lowercase().contains(q)
            scopeMatch && statusMatch && queryMatch
        }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Customer & Site Lookup + Scope Toggle
        item {
            CrispWhiteCard(borderColor = Azure200) {
                SectionHeader(
                    title = "Customer & Site Lookup",
                    subtitle = "Search any customer site to collaborate as a visiting technician",
                    icon = Icons.Default.Search,
                    accentColor = Azure700
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search Customer, Phone, Site, Address, or Job Code...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Azure700) },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tech_customer_search_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !scopeAllSites,
                        onClick = { scopeAllSites = false },
                        label = { Text("My Assigned") },
                        leadingIcon = { Icon(Icons.Default.Engineering, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("scope_my_assigned_toggle")
                    )
                    FilterChip(
                        selected = scopeAllSites,
                        onClick = { scopeAllSites = true },
                        label = { Text("All Customers / Sites") },
                        leadingIcon = { Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("scope_all_sites_toggle")
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("all" to "All", "pending" to "Pending", "in_progress" to "In Progress", "completed" to "Completed").forEach { (key, lbl) ->
                        FilterChip(
                            selected = statusFilter == key,
                            onClick = { statusFilter = key },
                            label = { Text(lbl, maxLines = 1) }
                        )
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = if (scopeAllSites || searchQuery.isNotBlank()) "Customer Sites Directory" else "My Assigned Installation Jobs",
                subtitle = "${visibleJobs.size} site(s) matching filters",
                icon = Icons.Default.BuildCircle,
                accentColor = Obsidian900
            )
        }

        if (visibleJobs.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Default.HomeRepairService,
                    title = if (scopeAllSites) "No Matching Customer Sites" else "No Assigned Jobs Yet",
                    subtitle = if (scopeAllSites) {
                        "Try clearing search terms or ask Owner/Sales to create a job."
                    } else {
                        "Switch to 'All Customers / Sites' to collaborate on another technician's customer site."
                    },
                    actionLabel = if (!scopeAllSites) "View All Customers / Sites" else null,
                    onAction = if (!scopeAllSites) { { scopeAllSites = true } } else null
                )
            }
        } else {
            items(visibleJobs, key = { it.id }) { job ->
                val primaryTech = job.assignedTechnicianId?.let { usersById[it] }
                val isVisiting = job.assignedTechnicianId != null && job.assignedTechnicianId != currentUser.id
                val unitCount = machinesCountByJob[job.id] ?: 0
                val hasHandover = job.id in handoverJobIds

                CrispWhiteCard(
                    onClick = { onOpenJob(job.id) },
                    borderColor = if (isVisiting) Azure400 else Slate200,
                    modifier = Modifier.testTag("tech_job_card_${job.id}")
                ) {
                    if (isVisiting) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Azure50,
                            border = BorderStroke(1.dp, Azure200),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = Azure700, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Visiting Customer Site · Primary: ${primaryTech?.fullName ?: "Assigned"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Azure800,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(job.jobCode, style = MonoTabularStyle, color = Azure700)
                            Text(job.clientName, style = MaterialTheme.typography.titleMedium, color = Obsidian900)
                            Text(job.siteName, style = MaterialTheme.typography.bodyMedium, color = Slate700)
                            Text(job.siteAddress, style = MaterialTheme.typography.bodySmall, color = Slate500)
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            StatusPill(status = job.status)
                            StatusPill(status = job.priority)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = Slate200)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Units: $unitCount  ·  ${if (hasHandover) "Handover ✓" else "Handover Pending"}",
                            style = MonoTabularStyle,
                            color = if (hasHandover) StatusEmerald else Slate600
                        )
                        Text(
                            text = "Open Workbench →",
                            style = MaterialTheme.typography.labelLarge,
                            color = Azure700
                        )
                    }
                }
            }
        }
    }
}
