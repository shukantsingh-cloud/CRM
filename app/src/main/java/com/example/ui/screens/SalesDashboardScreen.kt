package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.SalesLeadEntity
import com.example.data.local.UserEntity
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.Formatters

@Composable
fun SalesDashboardScreen(
    currentUser: UserEntity,
    allLeads: List<SalesLeadEntity>,
    listState: LazyListState,
    onOpenLead: (Long) -> Unit,
    onCreateLead: (
        customerName: String,
        customerPhone: String,
        customerEmail: String,
        siteName: String,
        siteAddress: String,
        requirementNotes: String,
        estimatedAmount: Double,
        status: String
    ) -> Unit,
    onNotify: (String) -> Unit
) {
    val myLeads = remember(allLeads, currentUser.id) {
        allLeads.filter { it.salesUserId == currentUser.id }
    }
    var stageFilter by remember { mutableStateOf("all") }
    var showCreateDialog by remember { mutableStateOf(false) }

    val filtered = remember(myLeads, stageFilter) {
        if (stageFilter == "all") myLeads else myLeads.filter { it.status == stageFilter }
    }

    val pipelineValue = remember(myLeads) { myLeads.sumOf { it.estimatedAmount } }
    val closedValue = remember(myLeads) { myLeads.filter { it.status == "closed_won" }.sumOf { it.estimatedAmount } }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CrispWhiteCard(
                        modifier = Modifier.weight(1f),
                        borderColor = SolarRed.copy(alpha = 0.28f)
                    ) {
                        Text("Active Pipeline", style = MaterialTheme.typography.labelMedium, color = Slate500)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = Formatters.formatInr(pipelineValue),
                            style = MaterialTheme.typography.titleLarge,
                            color = SolarRed,
                            fontWeight = FontWeight.Bold
                        )
                        Text("${myLeads.size} total sites", style = MaterialTheme.typography.bodySmall, color = Slate500)
                    }
                    CrispWhiteCard(
                        modifier = Modifier.weight(1f),
                        borderColor = StatusEmerald.copy(alpha = 0.3f)
                    ) {
                        Text("Closed Deals", style = MaterialTheme.typography.labelMedium, color = Slate500)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = Formatters.formatInr(closedValue),
                            style = MaterialTheme.typography.titleLarge,
                            color = StatusEmerald,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${myLeads.count { it.status == "closed_won" }} synced to Jobs",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate500
                        )
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Lead & Site Surveys",
                    subtitle = "Tap any customer site for GPS, drawings, meetings & deal closure",
                    icon = Icons.Default.BusinessCenter,
                    accentColor = SolarRed,
                    trailing = {
                        FilledTonalButton(
                            onClick = { showCreateDialog = true },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = SolarRed,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.testTag("new_sales_lead_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("New Site")
                        }
                    }
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("all" to "All", "lead" to "Lead", "surveyed" to "Surveyed", "proposal" to "Proposal", "closed_won" to "Closed").forEach { (key, label) ->
                        FilterChip(
                            selected = stageFilter == key,
                            onClick = { stageFilter = key },
                            label = { Text(label, maxLines = 1) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Default.AddLocationAlt,
                        title = "No Customer Sites Yet",
                        subtitle = "Create a new Sales lead to capture live GPS, site photos, Layout PDFs, AutoCAD DWG files, and close deals.",
                        actionLabel = "Add Customer Lead",
                        onAction = { showCreateDialog = true }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { lead ->
                    CrispWhiteCard(
                        onClick = { onOpenLead(lead.id) },
                        modifier = Modifier.testTag("sales_lead_card_${lead.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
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
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = Slate200)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (lead.submittedAt != null) "Submitted · ${Formatters.formatShortDate(lead.submittedAt)}" else "Draft · Tap to open survey",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (lead.submittedAt != null) StatusEmerald else StatusAmber
                            )
                            Text(
                                text = Formatters.formatGps(lead.latitude, lead.longitude),
                                style = MonoTabularStyle,
                                color = Slate500
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        NewSalesLeadDialog(
            onDismiss = { showCreateDialog = false },
            onSave = { name, phone, email, site, address, notes, amount, stage ->
                if (name.isBlank() || phone.isBlank() || site.isBlank()) {
                    onNotify("Customer Name, Phone, and Site Name are required.")
                } else {
                    onCreateLead(name, phone, email, site, address, notes, amount, stage)
                    showCreateDialog = false
                }
            }
        )
    }
}

@Composable
private fun NewSalesLeadDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, Double, String) -> Unit
) {
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var customerEmail by remember { mutableStateOf("") }
    var siteName by remember { mutableStateOf("") }
    var siteAddress by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var stage by remember { mutableStateOf("lead") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text("New Lead & Site Survey", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it },
                    label = { Text("Customer Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("lead_customer_name_input")
                )
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { customerPhone = it },
                    label = { Text("Phone Number *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("lead_customer_phone_input")
                )
                OutlinedTextField(
                    value = customerEmail,
                    onValueChange = { customerEmail = it },
                    label = { Text("Email Address") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = siteName,
                    onValueChange = { siteName = it },
                    label = { Text("Site Name *") },
                    placeholder = { Text("e.g., Horizon Tech Park Tower B") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("lead_site_name_input")
                )
                OutlinedTextField(
                    value = siteAddress,
                    onValueChange = { siteAddress = it },
                    label = { Text("Site Address") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Estimated Project Value (₹ INR)") },
                    prefix = { Text("₹ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("lead_amount_input")
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Requirement Notes") },
                    placeholder = { Text("VRF tonnage, ductable / cassette specs...") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Sales Stage", style = MaterialTheme.typography.labelMedium, color = Slate600)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("lead", "surveyed", "proposal").forEach { s ->
                        FilterChip(
                            selected = stage == s,
                            onClick = { stage = s },
                            label = { Text(Formatters.formatStatusLabel(s)) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        customerName,
                        customerPhone,
                        customerEmail,
                        siteName,
                        siteAddress,
                        notes,
                        amountText.toDoubleOrNull() ?: 0.0,
                        stage
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = SolarRed),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("save_new_lead_button")
            ) {
                Text("Save Lead")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
