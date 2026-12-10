package com.example.data.repository

import com.example.data.local.*
import com.example.data.security.PasswordHasher
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AuthSession(
    val token: String,
    val user: UserEntity
)

sealed class AuthResult {
    data class Success(val session: AuthSession) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

data class FullLeadBundle(
    val lead: SalesLeadEntity,
    val salesUser: UserEntity?,
    val photos: List<SalesPhotoEntity>,
    val documents: List<SalesDocumentEntity>,
    val meetings: List<SalesMeetingEntity>,
    val schedules: List<SalesScheduleEntity>,
    val linkedJob: JobEntity?,
    val dailyLogs: List<JobDailyLogEntity>,
    val checklist: JobChecklistEntity?,
    val machineUnits: List<JobMachineUnitEntity>,
    val commissioning: JobCommissioningEntity?,
    val handover: JobHandoverReportEntity?,
    val issues: List<SiteIssueEntity>,
    val usersById: Map<Long, UserEntity>
)

data class FullJobBundle(
    val job: JobEntity,
    val assignedTech: UserEntity?,
    val linkedLead: SalesLeadEntity?,
    val salesPhotos: List<SalesPhotoEntity>,
    val salesDocuments: List<SalesDocumentEntity>,
    val salesMeetings: List<SalesMeetingEntity>,
    val salesSchedules: List<SalesScheduleEntity>,
    val dailyLogs: List<JobDailyLogEntity>,
    val checklist: JobChecklistEntity?,
    val machineUnits: List<JobMachineUnitEntity>,
    val commissioning: JobCommissioningEntity?,
    val handover: JobHandoverReportEntity?,
    val issues: List<SiteIssueEntity>,
    val usersById: Map<Long, UserEntity>
)

class HvacRepository(private val dao: HvacDao) {

    // Reactive streams
    val allUsers: Flow<List<UserEntity>> = dao.observeAllUsers()
    val technicians: Flow<List<UserEntity>> = dao.observeTechnicians()
    val allAttendance: Flow<List<AttendanceEntity>> = dao.observeAllAttendance()
    val allSalesLeads: Flow<List<SalesLeadEntity>> = dao.observeAllSalesLeads()
    val allJobs: Flow<List<JobEntity>> = dao.observeAllJobs()
    val allSiteIssues: Flow<List<SiteIssueEntity>> = dao.observeAllSiteIssues()
    val allHandoverReports: Flow<List<JobHandoverReportEntity>> = dao.observeAllHandoverReports()
    val allMachineUnits: Flow<List<JobMachineUnitEntity>> = dao.observeAllMachineUnits()
    val allDailyLogs: Flow<List<JobDailyLogEntity>> = dao.observeAllDailyLogs()

    fun observeAttendanceForUser(userId: Long): Flow<List<AttendanceEntity>> =
        dao.observeAttendanceForUser(userId)

    fun observeSalesLeadsForUser(userId: Long): Flow<List<SalesLeadEntity>> =
        dao.observeSalesLeadsForUser(userId)

    fun observeSalesLead(leadId: Long): Flow<SalesLeadEntity?> = dao.observeSalesLead(leadId)
    fun observeSalesPhotos(leadId: Long): Flow<List<SalesPhotoEntity>> = dao.observeSalesPhotos(leadId)
    fun observeSalesDocuments(leadId: Long): Flow<List<SalesDocumentEntity>> = dao.observeSalesDocuments(leadId)
    fun observeSalesMeetings(leadId: Long): Flow<List<SalesMeetingEntity>> = dao.observeSalesMeetings(leadId)
    fun observeSalesSchedules(leadId: Long): Flow<List<SalesScheduleEntity>> = dao.observeSalesSchedules(leadId)

    fun observeJob(jobId: Long): Flow<JobEntity?> = dao.observeJob(jobId)
    fun observeDailyLogsForJob(jobId: Long): Flow<List<JobDailyLogEntity>> = dao.observeDailyLogsForJob(jobId)
    fun observeChecklistForJob(jobId: Long): Flow<JobChecklistEntity?> = dao.observeChecklistForJob(jobId)
    fun observeMachineUnitsForJob(jobId: Long): Flow<List<JobMachineUnitEntity>> = dao.observeMachineUnitsForJob(jobId)
    fun observeCommissioningForJob(jobId: Long): Flow<JobCommissioningEntity?> = dao.observeCommissioningForJob(jobId)
    fun observeHandoverForJob(jobId: Long): Flow<JobHandoverReportEntity?> = dao.observeHandoverForJob(jobId)
    fun observeSiteIssuesForJob(jobId: Long): Flow<List<SiteIssueEntity>> = dao.observeSiteIssuesForJob(jobId)

    /**
     * Authenticates by Mobile Number (10-digit normalized), Email ID (case-insensitive),
     * or legacy Username, strictly validating both salted PBKDF2 password hash and selected role.
     */
    suspend fun signIn(
        identifier: String,
        password: String,
        selectedRole: String,
        isMobileMode: Boolean
    ): AuthResult {
        val trimmedId = identifier.trim()
        if (trimmedId.isBlank() || password.isBlank()) {
            return AuthResult.Error("Please enter your credentials and password.")
        }
        val users = dao.getAllUsersOnce()
        val matched = users.firstOrNull { user ->
            val phoneMatch = PasswordHasher.normalizePhone(trimmedId).let { norm ->
                norm.isNotEmpty() && PasswordHasher.normalizePhone(user.phone) == norm
            }
            val emailMatch = user.email.equals(trimmedId, ignoreCase = true)
            val usernameMatch = user.username.equals(trimmedId, ignoreCase = true)
            if (isMobileMode) {
                phoneMatch || usernameMatch
            } else {
                emailMatch || usernameMatch
            }
        } ?: return AuthResult.Error("Account not found for the entered ${if (isMobileMode) "mobile number" else "email ID"}.")

        if (!PasswordHasher.verifyPassword(password, matched.passwordHash)) {
            return AuthResult.Error("Invalid password. Please verify and try again.")
        }
        if (matched.role != selectedRole) {
            val expectedLabel = matched.role.replaceFirstChar { it.uppercase() }
            return AuthResult.Error("This account belongs to the $expectedLabel portal. Switch role tab to $expectedLabel.")
        }

        val now = System.currentTimeMillis()
        dao.purgeExpiredSessions(now)
        val rawToken = PasswordHasher.generateSessionToken()
        val tokenHash = PasswordHasher.sha256Hex(rawToken)
        val expiresAt = now + 7L * 24L * 60L * 60L * 1000L
        dao.insertSession(
            SessionEntity(
                tokenHash = tokenHash,
                userId = matched.id,
                expiresAt = expiresAt,
                createdAt = now
            )
        )
        return AuthResult.Success(AuthSession(token = rawToken, user = matched))
    }

    suspend fun signOut(token: String) {
        if (token.isNotBlank()) {
            dao.deleteSession(PasswordHasher.sha256Hex(token))
        }
    }

    suspend fun validateSession(token: String): UserEntity? {
        if (token.isBlank()) return null
        val session = dao.getValidSession(PasswordHasher.sha256Hex(token), System.currentTimeMillis())
            ?: return null
        return dao.getUserById(session.userId)
    }

    // --- Attendance ---
    fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    suspend fun checkIn(userId: Long, lat: Double?, lng: Double?, notes: String): Result<Unit> {
        val today = todayDateKey()
        val existing = dao.getAttendanceForUserOnDate(userId, today)
        if (existing != null && existing.checkInTime != null) {
            return Result.failure(IllegalStateException("Already checked in for today ($today)."))
        }
        val now = System.currentTimeMillis()
        dao.insertAttendance(
            AttendanceEntity(
                userId = userId,
                workDate = today,
                checkInTime = now,
                checkInLat = lat,
                checkInLng = lng,
                checkInNotes = notes.trim(),
                createdAt = now
            )
        )
        return Result.success(Unit)
    }

    suspend fun checkOut(userId: Long, lat: Double?, lng: Double?, notes: String): Result<Unit> {
        val today = todayDateKey()
        val existing = dao.getAttendanceForUserOnDate(userId, today)
            ?: return Result.failure(IllegalStateException("Please check in first before checking out."))
        if (existing.checkOutTime != null) {
            return Result.failure(IllegalStateException("Already checked out for today ($today)."))
        }
        dao.updateAttendance(
            existing.copy(
                checkOutTime = System.currentTimeMillis(),
                checkOutLat = lat,
                checkOutLng = lng,
                checkOutNotes = notes.trim()
            )
        )
        return Result.success(Unit)
    }

    // --- Sales Leads ---
    suspend fun saveLead(lead: SalesLeadEntity): Long {
        return if (lead.id == 0L) {
            dao.insertSalesLead(lead)
        } else {
            dao.updateSalesLead(lead)
            lead.id
        }
    }

    suspend fun updateLeadGps(leadId: Long, lat: Double, lng: Double) {
        val current = dao.getSalesLeadOnce(leadId) ?: return
        dao.updateSalesLead(current.copy(latitude = lat, longitude = lng))
    }

    suspend fun submitLeadData(leadId: Long): Result<Unit> {
        val current = dao.getSalesLeadOnce(leadId)
            ?: return Result.failure(IllegalStateException("Lead not found."))
        dao.updateSalesLead(current.copy(submittedAt = System.currentTimeMillis()))
        return Result.success(Unit)
    }

    /**
     * Marks a lead as closed_won and automatically syncs/creates a Job in the `jobs` table
     * ready for Owner technician assignment.
     */
    suspend fun closeDealAndSyncJob(leadId: Long, actorUserId: Long): Result<Long> {
        val current = dao.getSalesLeadOnce(leadId)
            ?: return Result.failure(IllegalStateException("Lead not found."))
        val now = System.currentTimeMillis()
        dao.updateSalesLead(
            current.copy(
                status = "closed_won",
                closedAt = current.closedAt ?: now,
                submittedAt = current.submittedAt ?: now
            )
        )
        val existingJob = dao.getJobByLeadId(leadId)
        if (existingJob != null) {
            return Result.success(existingJob.id)
        }
        val nextNum = dao.countJobs() + 101
        val code = "INF-JOB-$nextNum"
        val jobId = dao.insertJob(
            JobEntity(
                jobCode = code,
                title = "${current.siteName} — HVAC Installation",
                leadId = current.id,
                clientName = current.customerName,
                clientPhone = current.customerPhone,
                clientEmail = current.customerEmail,
                siteName = current.siteName,
                siteAddress = current.siteAddress,
                priority = "high",
                status = "pending",
                dueDate = "",
                assignedTechnicianId = null,
                createdBy = actorUserId,
                notes = current.requirementNotes,
                createdAt = now,
                updatedAt = now
            )
        )
        return Result.success(jobId)
    }

    suspend fun addSalesPhoto(leadId: Long, filePath: String, caption: String, userId: Long) {
        dao.insertSalesPhoto(
            SalesPhotoEntity(
                leadId = leadId,
                fileUrl = filePath,
                caption = caption.trim(),
                uploadedBy = userId
            )
        )
    }

    suspend fun addSalesDocument(
        leadId: Long,
        filePath: String,
        fileType: String,
        originalName: String,
        notes: String,
        userId: Long
    ) {
        dao.insertSalesDocument(
            SalesDocumentEntity(
                leadId = leadId,
                fileUrl = filePath,
                fileType = fileType,
                originalName = originalName,
                notes = notes.trim(),
                uploadedBy = userId
            )
        )
    }

    suspend fun addSalesMeeting(
        leadId: Long,
        salesUserId: Long,
        attendees: String,
        discussionSummary: String,
        lat: Double?,
        lng: Double?,
        meetingTime: String
    ) {
        dao.insertSalesMeeting(
            SalesMeetingEntity(
                leadId = leadId,
                salesUserId = salesUserId,
                attendees = attendees.trim(),
                discussionSummary = discussionSummary.trim(),
                latitude = lat,
                longitude = lng,
                meetingTime = meetingTime.trim()
            )
        )
    }

    suspend fun addSalesSchedule(
        leadId: Long,
        salesUserId: Long,
        title: String,
        scheduledFor: String,
        notes: String
    ) {
        dao.insertSalesSchedule(
            SalesScheduleEntity(
                leadId = leadId,
                salesUserId = salesUserId,
                title = title.trim(),
                scheduledFor = scheduledFor.trim(),
                notes = notes.trim(),
                isCompleted = false
            )
        )
    }

    suspend fun toggleScheduleCompleted(id: Long, completed: Boolean) {
        dao.updateScheduleCompleted(id, completed)
    }

    // --- Jobs ---
    suspend fun createJob(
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
        createdBy: Long,
        notes: String
    ): Long {
        val now = System.currentTimeMillis()
        val finalCode = jobCode.trim().ifBlank { "INF-JOB-${dao.countJobs() + 101}" }
        return dao.insertJob(
            JobEntity(
                jobCode = finalCode,
                title = title.trim(),
                clientName = clientName.trim(),
                clientPhone = clientPhone.trim(),
                clientEmail = clientEmail.trim(),
                siteName = siteName.trim(),
                siteAddress = siteAddress.trim(),
                priority = priority,
                status = "pending",
                dueDate = dueDate.trim(),
                assignedTechnicianId = assignedTechId,
                createdBy = createdBy,
                notes = notes.trim(),
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun assignJobTechnician(jobId: Long, techId: Long?) {
        dao.assignJobTechnician(jobId, techId, System.currentTimeMillis())
    }

    /**
     * Enforces the Mandatory Handover Completion Gate:
     * A job CANNOT be marked 'completed' until a Final Handover Report has been submitted.
     */
    suspend fun updateJobStatus(jobId: Long, newStatus: String): Result<Unit> {
        if (newStatus == "completed") {
            val handover = dao.getHandoverForJobOnce(jobId)
            if (handover == null) {
                return Result.failure(
                    IllegalStateException("Mandatory Gate: Upload and submit the Customer-Signed Final Handover Report before marking this job Completed.")
                )
            }
        }
        dao.updateJobStatus(jobId, newStatus, System.currentTimeMillis())
        return Result.success(Unit)
    }

    // --- Technician Workbench ---
    suspend fun addDailyLog(
        jobId: Long,
        technicianId: Long,
        dayNumber: Int,
        workSummary: String,
        photoPath: String?
    ) {
        dao.insertDailyLog(
            JobDailyLogEntity(
                jobId = jobId,
                technicianId = technicianId,
                dayNumber = dayNumber,
                workSummary = workSummary.trim(),
                photoUrl = photoPath
            )
        )
        touchJob(jobId)
    }

    suspend fun saveChecklist(checklist: JobChecklistEntity) {
        dao.upsertChecklist(checklist.copy(updatedAt = System.currentTimeMillis()))
        touchJob(checklist.jobId)
    }

    suspend fun addMachineUnit(unit: JobMachineUnitEntity): Result<Unit> {
        if (unit.indoorLocation.trim().isEmpty()) {
            return Result.failure(IllegalArgumentException("Indoor Location Name is mandatory (e.g., Hall, Master Bedroom)."))
        }
        dao.insertMachineUnit(unit.copy(indoorLocation = unit.indoorLocation.trim()))
        // Keep legacy job_machines table synced with latest machine details
        dao.upsertJobMachineSummary(
            JobMachineEntity(
                jobId = unit.jobId,
                indoorModel = unit.indoorModel,
                indoorSerial = unit.indoorSerial,
                outdoorModel = unit.outdoorModel,
                outdoorSerial = unit.outdoorSerial,
                updatedAt = System.currentTimeMillis()
            )
        )
        touchJob(unit.jobId)
        return Result.success(Unit)
    }

    /**
     * Deletion Guardrail: Visiting technicians can only remove machine units they themselves added.
     * Existing machine entries added by another technician remain protected (Owner can manage all).
     */
    suspend fun deleteMachineUnit(unitId: Long, actor: UserEntity): Result<Unit> {
        val unit = dao.getMachineUnitById(unitId)
            ?: return Result.failure(IllegalStateException("Machine unit not found."))
        if (actor.role != "owner" && unit.technicianId != actor.id) {
            return Result.failure(
                SecurityException("Protected entry: Only the technician who recorded this machine unit can remove it.")
            )
        }
        dao.deleteMachineUnitById(unitId)
        touchJob(unit.jobId)
        return Result.success(Unit)
    }

    suspend fun saveCommissioning(commissioning: JobCommissioningEntity) {
        dao.upsertCommissioning(commissioning.copy(updatedAt = System.currentTimeMillis()))
        touchJob(commissioning.jobId)
    }

    suspend fun submitHandoverReport(
        jobId: Long,
        technicianId: Long,
        customerSignoffName: String,
        handoverNotes: String,
        signedReportPath: String?,
        signedReportName: String,
        signedReportType: String
    ): Result<Unit> {
        if (customerSignoffName.trim().isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter the Customer Sign-Off Name."))
        }
        if (signedReportPath.isNullOrBlank()) {
            return Result.failure(IllegalArgumentException("Please upload the Customer-Signed Handover Report (PDF or Photo)."))
        }
        dao.upsertHandoverReport(
            JobHandoverReportEntity(
                jobId = jobId,
                technicianId = technicianId,
                handoverNotes = handoverNotes.trim(),
                customerSignoffName = customerSignoffName.trim(),
                signedReportUrl = signedReportPath,
                signedReportName = signedReportName,
                signedReportType = signedReportType,
                submittedAt = System.currentTimeMillis()
            )
        )
        touchJob(jobId)
        return Result.success(Unit)
    }

    // --- Site Issues ---
    suspend fun reportSiteIssue(
        jobId: Long,
        reportedBy: Long,
        title: String,
        description: String,
        severity: String,
        photoPath: String?,
        videoPath: String?,
        voiceNotePath: String?
    ) {
        val now = System.currentTimeMillis()
        dao.insertSiteIssue(
            SiteIssueEntity(
                jobId = jobId,
                reportedBy = reportedBy,
                title = title.trim(),
                description = description.trim(),
                severity = severity,
                status = "open",
                photoUrl = photoPath,
                videoUrl = videoPath,
                voiceNoteUrl = voiceNotePath,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun updateSiteIssueStatus(issueId: Long, status: String, resolutionNotes: String) {
        dao.updateSiteIssueStatus(issueId, status, resolutionNotes.trim(), System.currentTimeMillis())
    }

    // --- Owner Export Bundles ---
    suspend fun getFullLeadBundle(leadId: Long): FullLeadBundle? {
        val lead = dao.getSalesLeadOnce(leadId) ?: return null
        val users = dao.getAllUsersOnce().associateBy { it.id }
        val linkedJob = dao.getJobByLeadId(leadId)
        return FullLeadBundle(
            lead = lead,
            salesUser = users[lead.salesUserId],
            photos = dao.getSalesPhotosOnce(leadId),
            documents = dao.getSalesDocumentsOnce(leadId),
            meetings = dao.getSalesMeetingsOnce(leadId),
            schedules = dao.getSalesSchedulesOnce(leadId),
            linkedJob = linkedJob,
            dailyLogs = linkedJob?.let { dao.getDailyLogsForJobOnce(it.id) }.orEmpty(),
            checklist = linkedJob?.let { dao.getChecklistForJobOnce(it.id) },
            machineUnits = linkedJob?.let { dao.getMachineUnitsForJobOnce(it.id) }.orEmpty(),
            commissioning = linkedJob?.let { dao.getCommissioningForJobOnce(it.id) },
            handover = linkedJob?.let { dao.getHandoverForJobOnce(it.id) },
            issues = linkedJob?.let { dao.getSiteIssuesForJobOnce(it.id) }.orEmpty(),
            usersById = users
        )
    }

    suspend fun getFullJobBundle(jobId: Long): FullJobBundle? {
        val job = dao.getJobOnce(jobId) ?: return null
        val users = dao.getAllUsersOnce().associateBy { it.id }
        val linkedLead = job.leadId?.let { dao.getSalesLeadOnce(it) }
        return FullJobBundle(
            job = job,
            assignedTech = job.assignedTechnicianId?.let { users[it] },
            linkedLead = linkedLead,
            salesPhotos = linkedLead?.let { dao.getSalesPhotosOnce(it.id) }.orEmpty(),
            salesDocuments = linkedLead?.let { dao.getSalesDocumentsOnce(it.id) }.orEmpty(),
            salesMeetings = linkedLead?.let { dao.getSalesMeetingsOnce(it.id) }.orEmpty(),
            salesSchedules = linkedLead?.let { dao.getSalesSchedulesOnce(it.id) }.orEmpty(),
            dailyLogs = dao.getDailyLogsForJobOnce(jobId),
            checklist = dao.getChecklistForJobOnce(jobId),
            machineUnits = dao.getMachineUnitsForJobOnce(jobId),
            commissioning = dao.getCommissioningForJobOnce(jobId),
            handover = dao.getHandoverForJobOnce(jobId),
            issues = dao.getSiteIssuesForJobOnce(jobId),
            usersById = users
        )
    }

    private suspend fun touchJob(jobId: Long) {
        val current = dao.getJobOnce(jobId) ?: return
        dao.updateJob(current.copy(updatedAt = System.currentTimeMillis()))
    }
}
