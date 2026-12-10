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
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.HvacViewModel
import com.example.util.Formatters
import com.example.util.LocationHelper
import com.example.util.MediaStorageHelper
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SalesLeadDetailScreen(
    leadId: Long,
    readOnlyInspector: Boolean,
    viewModel: HvacViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val lead by viewModel.repository.observeSalesLead(leadId).collectAsStateWithLifecycle(initialValue = null)
    val photos by viewModel.repository.observeSalesPhotos(leadId).collectAsStateWithLifecycle(initialValue = emptyList())
    val documents by viewModel.repository.observeSalesDocuments(leadId).collectAsStateWithLifecycle(initialValue = emptyList())
    val meetings by viewModel.repository.observeSalesMeetings(leadId).collectAsStateWithLifecycle(initialValue = emptyList())
    val schedules by viewModel.repository.observeSalesSchedules(leadId).collectAsStateWithLifecycle(initialValue = emptyList())
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()

    val currentLead = lead
    if (currentLead == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = SolarRed)
        }
        return
    }

    val salesRep = allUsers.firstOrNull { it.id == currentLead.salesUserId }

    // Editable fields for Sales mode
    var customerName by remember(currentLead.id) { mutableStateOf(currentLead.customerName) }
    var customerPhone by remember(currentLead.id) { mutableStateOf(currentLead.customerPhone) }
    var customerEmail by remember(currentLead.id) { mutableStateOf(currentLead.customerEmail) }
    var siteName by remember(currentLead.id) { mutableStateOf(currentLead.siteName) }
    var siteAddress by remember(currentLead.id) { mutableStateOf(currentLead.siteAddress) }
    var requirementNotes by remember(currentLead.id) { mutableStateOf(currentLead.requirementNotes) }
    var estimatedAmount by remember(currentLead.id) { mutableStateOf(currentLead.estimatedAmount.toLong().toString()) }
    var stage by remember(currentLead.id, currentLead.status) { mutableStateOf(currentLead.status) }

    var photoCaption by remember { mutableStateOf("") }
    var docNotes by remember { mutableStateOf("") }
    var pendingDocType by remember { mutableStateOf("pdf") }

    var meetingAttendees by remember { mutableStateOf("") }
    var meetingSummary by remember { mutableStateOf("") }
    var meetingTime by remember {
        mutableStateOf(SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date()))
    }

    var scheduleTitle by remember { mutableStateOf("") }
    var scheduleDate by remember { mutableStateOf("") }
    var scheduleNotes by remember { mutableStateOf("") }

    var lightboxPhoto by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingGpsTarget by remember { mutableStateOf("site") } // "site" or "meeting"
    var meetingLat by remember { mutableStateOf<Double?>(null) }
    var meetingLng by remember { mutableStateOf<Double?>(null) }

    fun captureGpsNow(target: String) {
        scope.launch {
            val loc = LocationHelper.fetchCurrentLocation(context)
            if (loc != null) {
                if (target == "site") {
                    viewModel.updateLeadGps(leadId, loc.first, loc.second)
                } else {
                    meetingLat = loc.first
                    meetingLng = loc.second
                    viewModel.showToast("Meeting GPS captured: ${Formatters.formatGps(loc.first, loc.second)}")
                }
            } else {
                viewModel.showToast("GPS unavailable right now.")
            }
        }
    }

    val gpsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            captureGpsNow(pendingGpsTarget)
        } else {
            viewModel.showToast("Location permission denied.")
        }
    }

    fun triggerGps(target: String) {
        pendingGpsTarget = target
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (granted) captureGpsNow(target)
        else gpsPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    val sitePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                MediaStorageHelper.copyUriToUploads(context, uri, "sales_photo", "jpg", MediaStorageHelper.MAX_PHOTO_BYTES)
                    .onSuccess {
                        viewModel.addSalesPhoto(leadId, it.absolutePath, photoCaption)
                        photoCaption = ""
                    }
                    .onFailure { viewModel.showToast(it.message ?: "Photo upload failed.") }
            }
        }
    }

    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val fallback = if (pendingDocType == "dwg") "dwg" else "pdf"
                MediaStorageHelper.copyUriToUploads(context, uri, "sales_$fallback", fallback, MediaStorageHelper.MAX_DOC_BYTES)
                    .onSuccess {
                        viewModel.addSalesDocument(leadId, it.absolutePath, pendingDocType, it.originalName, docNotes)
                        docNotes = ""
                    }
                    .onFailure { viewModel.showToast(it.message ?: "Drawing upload failed.") }
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Owner Export & Attribution Header
        if (readOnlyInspector) {
            item {
                CrispWhiteCard(borderColor = Obsidian900.copy(alpha = 0.25f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Owner Full Sales Inspection", style = MaterialTheme.typography.titleMedium, color = Obsidian900)
                            Text(
                                text = "Sales Rep: ${salesRep?.fullName ?: "Sales"} (@${salesRep?.username ?: "-"})",
                                style = MaterialTheme.typography.bodySmall,
                                color = SolarRed
                            )
                        }
                        Button(
                            onClick = { viewModel.exportSalesLeadZip(context, leadId) },
                            colors = ButtonDefaults.buttonColors(containerColor = Obsidian900),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("owner_download_sales_zip_button")
                        ) {
                            Icon(Icons.Default.FolderZip, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Download ZIP")
                        }
                    }
                }
            }
        }

        // Section 1: Customer & Site Details + INR Estimate + GPS
        item {
            CrispWhiteCard(borderColor = SolarRed.copy(alpha = 0.25f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(currentLead.customerName, style = MaterialTheme.typography.headlineSmall, color = Obsidian900)
                        Text(
                            text = "${currentLead.siteName} · ${Formatters.formatInr(currentLead.estimatedAmount)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = SolarRed
                        )
                    }
                    StatusPill(status = currentLead.status)
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Live Site GPS Location", style = MaterialTheme.typography.labelMedium, color = Slate500)
                        Text(
                            text = Formatters.formatGps(currentLead.latitude, currentLead.longitude),
                            style = MonoTabularStyle,
                            color = if (currentLead.latitude != null) StatusEmerald else Slate600
                        )
                    }
                    if (!readOnlyInspector) {
                        OutlinedButton(
                            onClick = { triggerGps("site") },
                            modifier = Modifier.testTag("sales_capture_gps_button")
                        ) {
                            Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Capture GPS")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = Slate200)
                Spacer(modifier = Modifier.height(10.dp))

                if (readOnlyInspector) {
                    InfoRow("Phone", currentLead.customerPhone)
                    InfoRow("Email", currentLead.customerEmail.ifBlank { "—" })
                    InfoRow("Site Address", currentLead.siteAddress.ifBlank { "—" })
                    InfoRow("Estimated Value", Formatters.formatInr(currentLead.estimatedAmount))
                    InfoRow("Requirements", currentLead.requirementNotes.ifBlank { "—" })
                    InfoRow("Submitted At", Formatters.formatDateTime(currentLead.submittedAt))
                    InfoRow("Closed At", Formatters.formatDateTime(currentLead.closedAt))
                } else {
                    OutlinedTextField(
                        value = customerName,
                        onValueChange = { customerName = it },
                        label = { Text("Customer Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customerPhone,
                            onValueChange = { customerPhone = it },
                            label = { Text("Phone") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = estimatedAmount,
                            onValueChange = { estimatedAmount = it.filter { c -> c.isDigit() } },
                            label = { Text("Est. Value (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = customerEmail,
                        onValueChange = { customerEmail = it },
                        label = { Text("Email") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = siteName,
                        onValueChange = { siteName = it },
                        label = { Text("Site Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = siteAddress,
                        onValueChange = { siteAddress = it },
                        label = { Text("Site Address") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = requirementNotes,
                        onValueChange = { requirementNotes = it },
                        label = { Text("Requirement Notes") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("lead", "surveyed", "proposal", "closed_won").forEach { st ->
                            FilterChip(
                                selected = stage == st,
                                onClick = { stage = st },
                                label = { Text(Formatters.formatStatusLabel(st)) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            viewModel.createOrUpdateLead(
                                existing = currentLead,
                                customerName = customerName,
                                customerPhone = customerPhone,
                                customerEmail = customerEmail,
                                siteName = siteName,
                                siteAddress = siteAddress,
                                requirementNotes = requirementNotes,
                                estimatedAmount = estimatedAmount.toDoubleOrNull() ?: 0.0,
                                status = stage,
                                lat = currentLead.latitude,
                                lng = currentLead.longitude
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Obsidian900),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Site Details")
                    }
                }
            }
        }

        // Section 2: Site Photos
        item {
            CrispWhiteCard {
                SectionHeader(
                    title = "Site Survey Photos (${photos.size})",
                    subtitle = "Upload site photos with captions",
                    icon = Icons.Default.PhotoLibrary,
                    accentColor = Azure700
                )
                if (!readOnlyInspector) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = photoCaption,
                            onValueChange = { photoCaption = it },
                            label = { Text("Photo Caption") },
                            placeholder = { Text("e.g., ODU Terrace Area") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                sitePhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Azure700)
                        ) {
                            Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add")
                        }
                    }
                }
                if (photos.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(photos, key = { it.id }) { p ->
                            Column(
                                modifier = Modifier
                                    .width(120.dp)
                                    .clickable { lightboxPhoto = p.fileUrl to p.caption }
                            ) {
                                AsyncImage(
                                    model = File(p.fileUrl),
                                    contentDescription = p.caption.ifBlank { "Site photo" },
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(120.dp, 92.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = p.caption.ifBlank { "Site Photo" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Slate700,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section 3: Technical Drawings (Layout PDF & AutoCAD DWG)
        item {
            CrispWhiteCard {
                SectionHeader(
                    title = "Technical Drawings (${documents.size})",
                    subtitle = "Layout PDF (.pdf) & AutoCAD DWG (.dwg) up to 25 MB",
                    icon = Icons.Default.Architecture,
                    accentColor = Obsidian900
                )
                if (!readOnlyInspector) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = docNotes,
                        onValueChange = { docNotes = it },
                        label = { Text("Drawing Notes (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                pendingDocType = "pdf"
                                docPicker.launch(arrayOf("application/pdf"))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SolarRed),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Upload PDF")
                        }
                        Button(
                            onClick = {
                                pendingDocType = "dwg"
                                docPicker.launch(arrayOf("*/*"))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Azure700),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.DesignServices, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Upload DWG")
                        }
                    }
                }
                if (documents.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        documents.forEach { doc ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Slate100,
                                border = BorderStroke(1.dp, Slate200)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "[${doc.fileType.uppercase()}] ${doc.originalName}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Obsidian900
                                        )
                                        if (doc.notes.isNotBlank()) {
                                            Text(doc.notes, style = MaterialTheme.typography.bodySmall, color = Slate500)
                                        }
                                    }
                                    IconButton(onClick = {
                                        MediaStorageHelper.isConfinedUploadFile(context, doc.fileUrl)?.let { f ->
                                            MediaStorageHelper.openFile(context, f, MediaStorageHelper.guessMimeType(f.name))
                                        }
                                    }) {
                                        Icon(Icons.Default.OpenInNew, contentDescription = "Open drawing", tint = Azure700)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 4: Client Meeting Logs
        item {
            CrispWhiteCard {
                SectionHeader(
                    title = "Client Meeting Logs (${meetings.size})",
                    subtitle = "Date/time, attendees, summary & GPS coordinates",
                    icon = Icons.Default.Groups,
                    accentColor = Azure700
                )
                if (!readOnlyInspector) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = meetingTime,
                        onValueChange = { meetingTime = it },
                        label = { Text("Meeting Date & Time") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = meetingAttendees,
                        onValueChange = { meetingAttendees = it },
                        label = { Text("Attendees *") },
                        placeholder = { Text("Client Architect, MEP Consultant") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = meetingSummary,
                        onValueChange = { meetingSummary = it },
                        label = { Text("Discussion Summary *") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { triggerGps("meeting") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (meetingLat != null) "GPS ✓" else "Tag GPS")
                        }
                        Button(
                            onClick = {
                                if (meetingAttendees.isBlank() || meetingSummary.isBlank()) {
                                    viewModel.showToast("Enter attendees and discussion summary.")
                                    return@Button
                                }
                                viewModel.addSalesMeeting(
                                    leadId, meetingAttendees, meetingSummary,
                                    meetingLat ?: currentLead.latitude,
                                    meetingLng ?: currentLead.longitude,
                                    meetingTime
                                )
                                meetingAttendees = ""
                                meetingSummary = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Azure700),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Log Meeting")
                        }
                    }
                }
                if (meetings.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        meetings.forEach { m ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Slate100.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, Slate200)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                    Text(m.meetingTime, style = MonoTabularStyle, color = Azure700)
                                    Text("Attendees: ${m.attendees}", style = MaterialTheme.typography.titleSmall, color = Obsidian900)
                                    Text(m.discussionSummary, style = MaterialTheme.typography.bodySmall, color = Slate700)
                                    Text("GPS: ${Formatters.formatGps(m.latitude, m.longitude)}", style = MonoTabularStyle, color = Slate500)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 5: Site Visit & Follow-Up Schedules
        item {
            CrispWhiteCard {
                SectionHeader(
                    title = "Schedules & Follow-Ups (${schedules.size})",
                    subtitle = "Track site visits with completion toggle",
                    icon = Icons.Default.EventAvailable,
                    accentColor = StatusEmerald
                )
                if (!readOnlyInspector) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = scheduleTitle,
                        onValueChange = { scheduleTitle = it },
                        label = { Text("Visit / Follow-Up Title *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = scheduleDate,
                            onValueChange = { scheduleDate = it },
                            label = { Text("Date / Time *") },
                            placeholder = { Text("15 Dec, 11:00 AM") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = scheduleNotes,
                            onValueChange = { scheduleNotes = it },
                            label = { Text("Notes") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (scheduleTitle.isBlank() || scheduleDate.isBlank()) {
                                viewModel.showToast("Enter schedule title and date/time.")
                                return@Button
                            }
                            viewModel.addSalesSchedule(leadId, scheduleTitle, scheduleDate, scheduleNotes)
                            scheduleTitle = ""
                            scheduleDate = ""
                            scheduleNotes = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = StatusEmerald),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Add Schedule")
                    }
                }
                if (schedules.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        schedules.forEach { s ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = s.isCompleted,
                                    onCheckedChange = if (!readOnlyInspector) {
                                        { checked -> viewModel.toggleScheduleCompleted(s.id, checked) }
                                    } else null
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.title, style = MaterialTheme.typography.titleSmall, color = Obsidian900)
                                    Text("${s.scheduledFor}${if (s.notes.isNotBlank()) " · ${s.notes}" else ""}", style = MaterialTheme.typography.bodySmall, color = Slate500)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 6: Final Submit & Close Deal Sync
        if (!readOnlyInspector) {
            item {
                CrispWhiteCard(borderColor = Azure300) {
                    SectionHeader(
                        title = "Final Submission & Deal Closure",
                        subtitle = "Submit survey data to Owner or Close Deal to auto-create Job",
                        icon = Icons.Default.TaskAlt,
                        accentColor = SolarRed
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { viewModel.submitSalesLead(leadId) },
                            colors = ButtonDefaults.buttonColors(containerColor = Azure700),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("sales_final_submit_button")
                        ) {
                            Icon(Icons.Default.CloudDone, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Submit")
                        }
                        Button(
                            onClick = { viewModel.closeDealAndSync(leadId) },
                            enabled = currentLead.status != "closed_won",
                            colors = ButtonDefaults.buttonColors(containerColor = StatusEmerald),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("sales_close_deal_button")
                        ) {
                            Icon(Icons.Default.Handshake, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (currentLead.status == "closed_won") "Deal Closed" else "Close Deal")
                        }
                    }
                }
            }
        }
    }

    PhotoLightboxDialog(
        photoPath = lightboxPhoto?.first,
        caption = lightboxPhoto?.second.orEmpty(),
        onDismiss = { lightboxPhoto = null }
    )
}

@Composable
internal fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = Slate500)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = Obsidian900,
            fontWeight = FontWeight.Medium
        )
    }
}
