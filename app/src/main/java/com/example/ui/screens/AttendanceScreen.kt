package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.AttendanceEntity
import com.example.data.local.UserEntity
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.Formatters
import com.example.util.LocationHelper
import kotlinx.coroutines.launch

@Composable
fun AttendanceScreen(
    currentUser: UserEntity,
    allUsers: List<UserEntity>,
    allAttendance: List<AttendanceEntity>,
    todayDateKey: String,
    listState: LazyListState,
    onCheckIn: (lat: Double?, lng: Double?, notes: String) -> Unit,
    onCheckOut: (lat: Double?, lng: Double?, notes: String) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val usersById = remember(allUsers) { allUsers.associateBy { it.id } }

    val visibleRecords = remember(currentUser, allAttendance) {
        if (currentUser.role == "owner") allAttendance
        else allAttendance.filter { it.userId == currentUser.id }
    }
    val todayRecord = remember(currentUser, allAttendance, todayDateKey) {
        allAttendance.firstOrNull { it.userId == currentUser.id && it.workDate == todayDateKey }
    }

    var notes by remember { mutableStateOf("") }
    var capturedLat by remember { mutableStateOf<Double?>(null) }
    var capturedLng by remember { mutableStateOf<Double?>(null) }
    var isFetchingGps by remember { mutableStateOf(false) }

    fun fetchGpsNow() {
        scope.launch {
            isFetchingGps = true
            val loc = LocationHelper.fetchCurrentLocation(context)
            isFetchingGps = false
            if (loc != null) {
                capturedLat = loc.first
                capturedLng = loc.second
                onNotify("Live GPS captured: ${Formatters.formatGps(loc.first, loc.second)}")
            } else {
                onNotify("GPS signal unavailable right now. You can still record attendance.")
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchGpsNow()
        } else {
            onNotify("Location permission denied. Attendance will save without GPS.")
        }
    }

    fun requestGpsOrFetch() {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (fine || coarse) {
            fetchGpsNow()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            CrispWhiteCard(borderColor = Azure200) {
                SectionHeader(
                    title = "Daily Attendance · $todayDateKey",
                    subtitle = "Automatic timestamp + live GPS verification",
                    icon = Icons.Default.AccessTimeFilled,
                    accentColor = Azure700
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Live GPS Coordinates", style = MaterialTheme.typography.labelMedium, color = Slate500)
                        Text(
                            text = Formatters.formatGps(capturedLat, capturedLng),
                            style = MonoTabularStyle,
                            color = if (capturedLat != null) StatusEmerald else Slate600
                        )
                    }
                    OutlinedButton(
                        onClick = { requestGpsOrFetch() },
                        enabled = !isFetchingGps,
                        modifier = Modifier.testTag("attendance_capture_gps_button")
                    ) {
                        if (isFetchingGps) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Capture GPS")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Shift / Site Notes (Optional)") },
                    placeholder = { Text("e.g., Reached Indiranagar site on time") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            onCheckIn(capturedLat, capturedLng, notes)
                            notes = ""
                        },
                        enabled = todayRecord?.checkInTime == null,
                        colors = ButtonDefaults.buttonColors(containerColor = Azure700),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("attendance_check_in_button")
                    ) {
                        Icon(Icons.Default.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (todayRecord?.checkInTime != null) "Checked In" else "Check In")
                    }

                    Button(
                        onClick = {
                            onCheckOut(capturedLat, capturedLng, notes)
                            notes = ""
                        },
                        enabled = todayRecord?.checkInTime != null && todayRecord.checkOutTime == null,
                        colors = ButtonDefaults.buttonColors(containerColor = SolarRed),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("attendance_check_out_button")
                    ) {
                        Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (todayRecord?.checkOutTime != null) "Checked Out" else "Check Out")
                    }
                }

                if (todayRecord != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = Slate200)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "In: ${Formatters.formatTimeOnly(todayRecord.checkInTime)}",
                            style = MonoTabularStyle,
                            color = StatusEmerald
                        )
                        Text(
                            text = "Out: ${Formatters.formatTimeOnly(todayRecord.checkOutTime)}",
                            style = MonoTabularStyle,
                            color = if (todayRecord.checkOutTime != null) SolarRed else Slate500
                        )
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = if (currentUser.role == "owner") "All Team Attendance Log" else "My Attendance History",
                subtitle = "${visibleRecords.size} record(s)",
                icon = Icons.Default.History,
                accentColor = Obsidian900
            )
        }

        if (visibleRecords.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Default.Schedule,
                    title = "No Attendance Logs Yet",
                    subtitle = "Tap Check In above to log today's attendance with live GPS."
                )
            }
        } else {
            items(visibleRecords, key = { it.id }) { rec ->
                val employee = usersById[rec.userId]
                CrispWhiteCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = employee?.fullName ?: "Employee #${rec.userId}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Obsidian900
                                )
                                if (employee != null) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    RoleBadge(role = employee.role)
                                }
                            }
                            Text(
                                text = rec.workDate,
                                style = MonoTabularStyle,
                                color = Slate500
                            )
                        }
                        StatusPill(status = if (rec.checkOutTime != null) "completed" else "in_progress")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Check-In: ${Formatters.formatTimeOnly(rec.checkInTime)} · GPS: ${Formatters.formatGps(rec.checkInLat, rec.checkInLng)}",
                        style = MonoTabularStyle,
                        color = Slate700
                    )
                    if (rec.checkInNotes.isNotBlank()) {
                        Text("Note: ${rec.checkInNotes}", style = MaterialTheme.typography.bodySmall, color = Slate500)
                    }
                    if (rec.checkOutTime != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Check-Out: ${Formatters.formatTimeOnly(rec.checkOutTime)} · GPS: ${Formatters.formatGps(rec.checkOutLat, rec.checkOutLng)}",
                            style = MonoTabularStyle,
                            color = Slate700
                        )
                        if (rec.checkOutNotes.isNotBlank()) {
                            Text("Out Note: ${rec.checkOutNotes}", style = MaterialTheme.typography.bodySmall, color = Slate500)
                        }
                    }
                }
            }
        }
    }
}
