package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.*
import com.example.data.repository.AuthResult
import com.example.data.repository.AuthSession
import com.example.data.repository.HvacRepository
import com.example.util.ConnectivityObserver
import com.example.util.CustomerZipExporter
import com.example.util.MediaStorageHelper
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class AppSection(val label: String) {
    // Owner sections
    OWNER_OVERVIEW("Overview"),
    OWNER_SALES("Sales Data"),
    OWNER_TECH("Technician Data"),
    // Technician sections
    TECH_WORKBENCH("Site Jobs"),
    // Sales sections
    SALES_LEADS("Sales & Survey"),
    // Shared sections
    ATTENDANCE("Attendance"),
    ISSUES("Site Issues")
}

sealed class DetailRoute {
    data class SalesLeadDetail(val leadId: Long, val readOnlyInspector: Boolean = false) : DetailRoute()
    data class JobDetail(val jobId: Long, val readOnlyInspector: Boolean = false) : DetailRoute()
}

data class PopupAlert(val title: String, val message: String)

class HvacViewModel(application: Application) : AndroidViewModel(application) {
    private val db = HvacDatabase.getInstance(application)
    val repository = HvacRepository(db.hvacDao())

    // In-memory authenticated session (token never persisted to SharedPreferences)
    private val _session = MutableStateFlow<AuthSession?>(null)
    val session: StateFlow<AuthSession?> = _session.asStateFlow()

    private val _isSeedingReady = MutableStateFlow(false)
    val isSeedingReady: StateFlow<Boolean> = _isSeedingReady.asStateFlow()

    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError.asStateFlow()

    private val _activeSection = MutableStateFlow(AppSection.OWNER_OVERVIEW)
    val activeSection: StateFlow<AppSection> = _activeSection.asStateFlow()

    private val _sectionHistory = MutableStateFlow<List<AppSection>>(emptyList())
    private val _detailRoute = MutableStateFlow<DetailRoute?>(null)
    val detailRoute: StateFlow<DetailRoute?> = _detailRoute.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _popupAlert = MutableStateFlow<PopupAlert?>(null)
    val popupAlert: StateFlow<PopupAlert?> = _popupAlert.asStateFlow()

    private val _issuePreselectedJobId = MutableStateFlow<Long?>(null)
    val issuePreselectedJobId: StateFlow<Long?> = _issuePreselectedJobId.asStateFlow()

    val isOnline: StateFlow<Boolean> = ConnectivityObserver.observeIsOnline(application)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    // Core reactive data streams
    val allUsers: StateFlow<List<UserEntity>> = repository.allUsers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val technicians: StateFlow<List<UserEntity>> = repository.technicians
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAttendance: StateFlow<List<AttendanceEntity>> = repository.allAttendance
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSalesLeads: StateFlow<List<SalesLeadEntity>> = repository.allSalesLeads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allJobs: StateFlow<List<JobEntity>> = repository.allJobs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSiteIssues: StateFlow<List<SiteIssueEntity>> = repository.allSiteIssues
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allHandoverReports: StateFlow<List<JobHandoverReportEntity>> = repository.allHandoverReports
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMachineUnits: StateFlow<List<JobMachineUnitEntity>> = repository.allMachineUnits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allDailyLogs: StateFlow<List<JobDailyLogEntity>> = repository.allDailyLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            HvacDatabase.ensureSeededDemoAccounts(db)
            _isSeedingReady.value = true
        }
    }

    fun clearLoginError() {
        _loginError.value = null
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun dismissPopup() {
        _popupAlert.value = null
    }

    fun signIn(identifier: String, password: String, role: String, isMobileMode: Boolean) {
        viewModelScope.launch {
            _loginError.value = null
            when (val res = repository.signIn(identifier, password, role, isMobileMode)) {
                is AuthResult.Success -> {
                    _session.value = res.session
                    _detailRoute.value = null
                    _sectionHistory.value = emptyList()
                    _activeSection.value = defaultSectionForRole(res.session.user.role)
                }
                is AuthResult.Error -> {
                    _loginError.value = res.message
                }
            }
        }
    }

    fun signOut() {
        val token = _session.value?.token.orEmpty()
        viewModelScope.launch {
            repository.signOut(token)
            _session.value = null
            _detailRoute.value = null
            _sectionHistory.value = emptyList()
        }
    }

    fun defaultSectionForRole(role: String): AppSection = when (role) {
        "owner" -> AppSection.OWNER_OVERVIEW
        "technician" -> AppSection.TECH_WORKBENCH
        "sales" -> AppSection.SALES_LEADS
        else -> AppSection.ATTENDANCE
    }

    fun navigateToSection(section: AppSection) {
        if (_detailRoute.value != null) {
            _detailRoute.value = null
        }
        val current = _activeSection.value
        if (current != section) {
            _sectionHistory.value = (_sectionHistory.value + current).takeLast(12)
            _activeSection.value = section
        }
    }

    fun openSalesLeadDetail(leadId: Long, readOnlyInspector: Boolean = false) {
        _detailRoute.value = DetailRoute.SalesLeadDetail(leadId, readOnlyInspector)
    }

    fun openJobDetail(jobId: Long, readOnlyInspector: Boolean = false) {
        _detailRoute.value = DetailRoute.JobDetail(jobId, readOnlyInspector)
    }

    fun jumpToReportIssueForJob(jobId: Long) {
        _issuePreselectedJobId.value = jobId
        _detailRoute.value = null
        val current = _activeSection.value
        if (current != AppSection.ISSUES) {
            _sectionHistory.value = (_sectionHistory.value + current).takeLast(12)
            _activeSection.value = AppSection.ISSUES
        }
    }

    fun clearPreselectedIssueJob() {
        _issuePreselectedJobId.value = null
    }

    fun canNavigateBack(): Boolean {
        val role = _session.value?.user?.role ?: return false
        return _detailRoute.value != null ||
            _sectionHistory.value.isNotEmpty() ||
            _activeSection.value != defaultSectionForRole(role)
    }

    fun navigateBack(): Boolean {
        if (_detailRoute.value != null) {
            _detailRoute.value = null
            return true
        }
        val hist = _sectionHistory.value
        if (hist.isNotEmpty()) {
            _activeSection.value = hist.last()
            _sectionHistory.value = hist.dropLast(1)
            return true
        }
        val role = _session.value?.user?.role ?: return false
        val home = defaultSectionForRole(role)
        if (_activeSection.value != home) {
            _activeSection.value = home
            return true
        }
        return false
    }

    // --- Attendance actions ---
    fun performCheckIn(lat: Double?, lng: Double?, notes: String) {
        val user = _session.value?.user ?: return
        viewModelScope.launch {
            repository.checkIn(user.id, lat, lng, notes)
                .onSuccess { showToast("Checked in successfully with timestamp & GPS.") }
                .onFailure { showToast(it.message ?: "Check-in failed.") }
        }
    }

    fun performCheckOut(lat: Double?, lng: Double?, notes: String) {
        val user = _session.value?.user ?: return
        viewModelScope.launch {
            repository.checkOut(user.id, lat, lng, notes)
                .onSuccess { showToast("Checked out successfully.") }
                .onFailure { showToast(it.message ?: "Check-out failed.") }
        }
    }

    // --- Sales actions ---
    fun createOrUpdateLead(
        existing: SalesLeadEntity?,
        customerName: String,
        customerPhone: String,
        customerEmail: String,
        siteName: String,
        siteAddress: String,
        requirementNotes: String,
        estimatedAmount: Double,
        status: String,
        lat: Double?,
        lng: Double?,
        onSaved: (Long) -> Unit = {}
    ) {
        val user = _session.value?.user ?: return
        viewModelScope.launch {
            val entity = if (existing == null) {
                SalesLeadEntity(
                    salesUserId = user.id,
                    customerName = customerName.trim(),
                    customerPhone = customerPhone.trim(),
                    customerEmail = customerEmail.trim(),
                    siteName = siteName.trim(),
                    siteAddress = siteAddress.trim(),
                    requirementNotes = requirementNotes.trim(),
                    estimatedAmount = estimatedAmount,
                    latitude = lat,
                    longitude = lng,
                    status = status
                )
            } else {
                existing.copy(
                    customerName = customerName.trim(),
                    customerPhone = customerPhone.trim(),
                    customerEmail = customerEmail.trim(),
                    siteName = siteName.trim(),
                    siteAddress = siteAddress.trim(),
                    requirementNotes = requirementNotes.trim(),
                    estimatedAmount = estimatedAmount,
                    latitude = lat ?: existing.latitude,
                    longitude = lng ?: existing.longitude,
                    status = status
                )
            }
            val id = repository.saveLead(entity)
            showToast(if (existing == null) "Lead & site saved." else "Site details updated.")
            onSaved(id)
        }
    }

    fun updateLeadGps(leadId: Long, lat: Double, lng: Double) {
        viewModelScope.launch {
            repository.updateLeadGps(leadId, lat, lng)
            showToast("Live site GPS coordinates saved.")
        }
    }

    fun addSalesPhoto(leadId: Long, path: String, caption: String) {
        val user = _session.value?.user ?: return
        viewModelScope.launch {
            repository.addSalesPhoto(leadId, path, caption, user.id)
            showToast("Site photo uploaded.")
        }
    }

    fun addSalesDocument(leadId: Long, path: String, fileType: String, originalName: String, notes: String) {
        val user = _session.value?.user ?: return
        viewModelScope.launch {
            repository.addSalesDocument(leadId, path, fileType, originalName, notes, user.id)
            showToast("${fileType.uppercase()} drawing uploaded.")
        }
    }

    fun addSalesMeeting(
        leadId: Long,
        attendees: String,
        summary: String,
        lat: Double?,
        lng: Double?,
        meetingTime: String
    ) {
        val user = _session.value?.user ?: return
        viewModelScope.launch {
            repository.addSalesMeeting(leadId, user.id, attendees, summary, lat, lng, meetingTime)
            showToast("Client meeting logged.")
        }
    }

    fun addSalesSchedule(leadId: Long, title: String, scheduledFor: String, notes: String) {
        val user = _session.value?.user ?: return
        viewModelScope.launch {
            repository.addSalesSchedule(leadId, user.id, title, scheduledFor, notes)
            showToast("Site visit schedule added.")
        }
    }

    fun toggleScheduleCompleted(id: Long, completed: Boolean) {
        viewModelScope.launch {
            repository.toggleScheduleCompleted(id, completed)
        }
    }

    fun submitSalesLead(leadId: Long) {
        viewModelScope.launch {
            repository.submitLeadData(leadId)
                .onSuccess {
                    _popupAlert.value = PopupAlert(
                        title = "Successfully Submitted",
                        message = "All site survey details, GPS coordinates, drawings, and logs have been saved and submitted for Owner review."
                    )
                }
                .onFailure { showToast(it.message ?: "Submit failed.") }
        }
    }

    fun closeDealAndSync(leadId: Long) {
        val user = _session.value?.user ?: return
        viewModelScope.launch {
            repository.closeDealAndSyncJob(leadId, user.id)
                .onSuccess {
                    _popupAlert.value = PopupAlert(
                        title = "Deal Closed & Synced",
                        message = "Deal marked Closed Won and automatically synced into the Main Jobs database for Owner technician assignment."
                    )
                }
                .onFailure { showToast(it.message ?: "Could not close deal.") }
        }
    }

    // --- Job & Technician actions ---
    fun createJob(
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
    ) {
        val user = _session.value?.user ?: return
        viewModelScope.launch {
            repository.createJob(
                jobCode = jobCode,
                title = title,
                clientName = clientName,
                clientPhone = clientPhone,
                clientEmail = clientEmail,
                siteName = siteName,
                siteAddress = siteAddress,
                priority = priority,
                dueDate = dueDate,
                assignedTechId = assignedTechId,
                createdBy = user.id,
                notes = notes
            )
            showToast("Installation job created & assigned.")
        }
    }

    fun assignJobTechnician(jobId: Long, techId: Long?) {
        viewModelScope.launch {
            repository.assignJobTechnician(jobId, techId)
            showToast("Technician assignment updated.")
        }
    }

    fun updateJobStatus(jobId: Long, newStatus: String) {
        viewModelScope.launch {
            repository.updateJobStatus(jobId, newStatus)
                .onSuccess { showToast("Job status updated to ${newStatus.replace("_", " ")}.") }
                .onFailure { err ->
                    _popupAlert.value = PopupAlert(
                        title = "Handover Report Required",
                        message = err.message ?: "Submit the Customer-Signed Handover Report first."
                    )
                }
        }
    }

    fun addDailyLog(jobId: Long, dayNumber: Int, summary: String, photoPath: String?) {
        val user = _session.value?.user ?: return
        viewModelScope.launch {
            repository.addDailyLog(jobId, user.id, dayNumber, summary, photoPath)
            showToast("Day $dayNumber progress log recorded.")
        }
    }

    fun saveChecklist(checklist: JobChecklistEntity) {
        viewModelScope.launch {
            repository.saveChecklist(checklist)
            showToast("Technical checklist saved.")
        }
    }

    fun addMachineUnit(
        jobId: Long,
        indoorLocation: String,
        unitLabel: String,
        indoorModel: String,
        indoorSerial: String,
        outdoorModel: String,
        outdoorSerial: String,
        stickerPhotoPath: String?,
        notes: String
    ) {
        val user = _session.value?.user ?: return
        viewModelScope.launch {
            val unit = JobMachineUnitEntity(
                jobId = jobId,
                technicianId = user.id,
                indoorLocation = indoorLocation,
                unitLabel = unitLabel.trim(),
                indoorModel = indoorModel.trim(),
                indoorSerial = indoorSerial.trim(),
                outdoorModel = outdoorModel.trim(),
                outdoorSerial = outdoorSerial.trim(),
                stickerPhotoUrl = stickerPhotoPath,
                notes = notes.trim()
            )
            repository.addMachineUnit(unit)
                .onSuccess { showToast("Machine unit added for $indoorLocation.") }
                .onFailure { showToast(it.message ?: "Could not add machine unit.") }
        }
    }

    fun deleteMachineUnit(unitId: Long) {
        val user = _session.value?.user ?: return
        viewModelScope.launch {
            repository.deleteMachineUnit(unitId, user)
                .onSuccess { showToast("Machine unit removed.") }
                .onFailure { showToast(it.message ?: "Protected entry.") }
        }
    }

    fun saveCommissioning(commissioning: JobCommissioningEntity) {
        viewModelScope.launch {
            repository.saveCommissioning(commissioning)
            showToast("Commissioning voltages & vacuum proof saved.")
        }
    }

    fun submitHandover(
        jobId: Long,
        customerSignoffName: String,
        handoverNotes: String,
        signedReportPath: String?,
        signedReportName: String,
        signedReportType: String
    ) {
        val user = _session.value?.user ?: return
        viewModelScope.launch {
            repository.submitHandoverReport(
                jobId = jobId,
                technicianId = user.id,
                customerSignoffName = customerSignoffName,
                handoverNotes = handoverNotes,
                signedReportPath = signedReportPath,
                signedReportName = signedReportName,
                signedReportType = signedReportType
            ).onSuccess {
                _popupAlert.value = PopupAlert(
                    title = "Handover Saved & Submitted",
                    message = "Customer-signed handover report has been archived. This job is now unlocked for Completed status."
                )
            }.onFailure {
                showToast(it.message ?: "Handover validation failed.")
            }
        }
    }

    // --- Site Issues ---
    fun reportSiteIssue(
        jobId: Long,
        title: String,
        description: String,
        severity: String,
        photoPath: String?,
        videoPath: String?,
        voiceNotePath: String?
    ) {
        val user = _session.value?.user ?: return
        viewModelScope.launch {
            repository.reportSiteIssue(
                jobId = jobId,
                reportedBy = user.id,
                title = title,
                description = description,
                severity = severity,
                photoPath = photoPath,
                videoPath = videoPath,
                voiceNotePath = voiceNotePath
            )
            showToast("Site issue reported to Owner.")
        }
    }

    fun updateSiteIssue(issueId: Long, status: String, resolutionNotes: String) {
        viewModelScope.launch {
            repository.updateSiteIssueStatus(issueId, status, resolutionNotes)
            showToast("Issue status updated to ${status.replace("_", " ")}.")
        }
    }

    // --- Owner ZIP Downloads ---
    fun exportSalesLeadZip(context: Context, leadId: Long) {
        viewModelScope.launch {
            val bundle = repository.getFullLeadBundle(leadId)
            if (bundle == null) {
                showToast("Sales profile not found.")
                return@launch
            }
            CustomerZipExporter.exportSalesLeadZip(context, bundle)
                .onSuccess { zipFile ->
                    showToast("ZIP ready: ${zipFile.name}")
                    MediaStorageHelper.shareFile(
                        context = context,
                        file = zipFile,
                        mimeType = "application/zip",
                        chooserTitle = "Save or Share Customer Profile ZIP"
                    )
                }
                .onFailure { showToast("ZIP export failed: ${it.message}") }
        }
    }

    fun exportJobZip(context: Context, jobId: Long) {
        viewModelScope.launch {
            val bundle = repository.getFullJobBundle(jobId)
            if (bundle == null) {
                showToast("Job profile not found.")
                return@launch
            }
            CustomerZipExporter.exportJobZip(context, bundle)
                .onSuccess { zipFile ->
                    showToast("ZIP ready: ${zipFile.name}")
                    MediaStorageHelper.shareFile(
                        context = context,
                        file = zipFile,
                        mimeType = "application/zip",
                        chooserTitle = "Save or Share Customer Job & Handover ZIP"
                    )
                }
                .onFailure { showToast("ZIP export failed: ${it.message}") }
        }
    }
}
