package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HvacDao {
    // --- Users ---
    @Query("SELECT * FROM users ORDER BY id ASC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users ORDER BY id ASC")
    suspend fun getAllUsersOnce(): List<UserEntity>

    @Query("SELECT * FROM users WHERE role = 'technician' ORDER BY full_name ASC")
    fun observeTechnicians(): Flow<List<UserEntity>>

    @Query("SELECT COUNT(*) FROM users")
    suspend fun countUsers(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUsers(users: List<UserEntity>)

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: Long): UserEntity?

    // --- Sessions ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: SessionEntity)

    @Query("SELECT * FROM sessions WHERE token_hash = :tokenHash AND expires_at > :now LIMIT 1")
    suspend fun getValidSession(tokenHash: String, now: Long): SessionEntity?

    @Query("DELETE FROM sessions WHERE token_hash = :tokenHash")
    suspend fun deleteSession(tokenHash: String)

    @Query("DELETE FROM sessions WHERE expires_at <= :now")
    suspend fun purgeExpiredSessions(now: Long)

    // --- Attendance ---
    @Query("SELECT * FROM attendance ORDER BY work_date DESC, created_at DESC")
    fun observeAllAttendance(): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance WHERE user_id = :userId ORDER BY work_date DESC, created_at DESC")
    fun observeAttendanceForUser(userId: Long): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance WHERE user_id = :userId AND work_date = :workDate LIMIT 1")
    suspend fun getAttendanceForUserOnDate(userId: Long, workDate: String): AttendanceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendance(attendance: AttendanceEntity): Long

    @Update
    suspend fun updateAttendance(attendance: AttendanceEntity)

    // --- Sales Leads ---
    @Query("SELECT * FROM sales_leads ORDER BY created_at DESC")
    fun observeAllSalesLeads(): Flow<List<SalesLeadEntity>>

    @Query("SELECT * FROM sales_leads WHERE sales_user_id = :salesUserId ORDER BY created_at DESC")
    fun observeSalesLeadsForUser(salesUserId: Long): Flow<List<SalesLeadEntity>>

    @Query("SELECT * FROM sales_leads WHERE id = :leadId LIMIT 1")
    fun observeSalesLead(leadId: Long): Flow<SalesLeadEntity?>

    @Query("SELECT * FROM sales_leads WHERE id = :leadId LIMIT 1")
    suspend fun getSalesLeadOnce(leadId: Long): SalesLeadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSalesLead(lead: SalesLeadEntity): Long

    @Update
    suspend fun updateSalesLead(lead: SalesLeadEntity)

    // --- Sales Photos ---
    @Query("SELECT * FROM sales_photos WHERE lead_id = :leadId ORDER BY created_at DESC")
    fun observeSalesPhotos(leadId: Long): Flow<List<SalesPhotoEntity>>

    @Query("SELECT * FROM sales_photos WHERE lead_id = :leadId ORDER BY created_at DESC")
    suspend fun getSalesPhotosOnce(leadId: Long): List<SalesPhotoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSalesPhoto(photo: SalesPhotoEntity): Long

    // --- Sales Documents ---
    @Query("SELECT * FROM sales_documents WHERE lead_id = :leadId ORDER BY created_at DESC")
    fun observeSalesDocuments(leadId: Long): Flow<List<SalesDocumentEntity>>

    @Query("SELECT * FROM sales_documents WHERE lead_id = :leadId ORDER BY created_at DESC")
    suspend fun getSalesDocumentsOnce(leadId: Long): List<SalesDocumentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSalesDocument(doc: SalesDocumentEntity): Long

    // --- Sales Meetings ---
    @Query("SELECT * FROM sales_meetings WHERE lead_id = :leadId ORDER BY created_at DESC")
    fun observeSalesMeetings(leadId: Long): Flow<List<SalesMeetingEntity>>

    @Query("SELECT * FROM sales_meetings WHERE lead_id = :leadId ORDER BY created_at DESC")
    suspend fun getSalesMeetingsOnce(leadId: Long): List<SalesMeetingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSalesMeeting(meeting: SalesMeetingEntity): Long

    // --- Sales Schedules ---
    @Query("SELECT * FROM sales_schedules WHERE lead_id = :leadId ORDER BY is_completed ASC, created_at DESC")
    fun observeSalesSchedules(leadId: Long): Flow<List<SalesScheduleEntity>>

    @Query("SELECT * FROM sales_schedules WHERE lead_id = :leadId ORDER BY is_completed ASC, created_at DESC")
    suspend fun getSalesSchedulesOnce(leadId: Long): List<SalesScheduleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSalesSchedule(schedule: SalesScheduleEntity): Long

    @Query("UPDATE sales_schedules SET is_completed = :completed WHERE id = :id")
    suspend fun updateScheduleCompleted(id: Long, completed: Boolean)

    // --- Jobs ---
    @Query("SELECT * FROM jobs ORDER BY updated_at DESC, created_at DESC")
    fun observeAllJobs(): Flow<List<JobEntity>>

    @Query("SELECT * FROM jobs WHERE id = :jobId LIMIT 1")
    fun observeJob(jobId: Long): Flow<JobEntity?>

    @Query("SELECT * FROM jobs WHERE id = :jobId LIMIT 1")
    suspend fun getJobOnce(jobId: Long): JobEntity?

    @Query("SELECT * FROM jobs WHERE lead_id = :leadId LIMIT 1")
    suspend fun getJobByLeadId(leadId: Long): JobEntity?

    @Query("SELECT COUNT(*) FROM jobs")
    suspend fun countJobs(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJob(job: JobEntity): Long

    @Update
    suspend fun updateJob(job: JobEntity)

    @Query("UPDATE jobs SET assigned_technician_id = :techId, updated_at = :updatedAt WHERE id = :jobId")
    suspend fun assignJobTechnician(jobId: Long, techId: Long?, updatedAt: Long)

    @Query("UPDATE jobs SET status = :status, updated_at = :updatedAt WHERE id = :jobId")
    suspend fun updateJobStatus(jobId: Long, status: String, updatedAt: Long)

    // --- Site Issues ---
    @Query("SELECT * FROM site_issues ORDER BY created_at DESC")
    fun observeAllSiteIssues(): Flow<List<SiteIssueEntity>>

    @Query("SELECT * FROM site_issues WHERE job_id = :jobId ORDER BY created_at DESC")
    fun observeSiteIssuesForJob(jobId: Long): Flow<List<SiteIssueEntity>>

    @Query("SELECT * FROM site_issues WHERE job_id = :jobId ORDER BY created_at DESC")
    suspend fun getSiteIssuesForJobOnce(jobId: Long): List<SiteIssueEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSiteIssue(issue: SiteIssueEntity): Long

    @Query("UPDATE site_issues SET status = :status, resolution_notes = :resolutionNotes, updated_at = :updatedAt WHERE id = :id")
    suspend fun updateSiteIssueStatus(id: Long, status: String, resolutionNotes: String, updatedAt: Long)

    // --- Job Daily Logs ---
    @Query("SELECT * FROM job_daily_logs WHERE job_id = :jobId ORDER BY day_number DESC, created_at DESC")
    fun observeDailyLogsForJob(jobId: Long): Flow<List<JobDailyLogEntity>>

    @Query("SELECT * FROM job_daily_logs ORDER BY created_at DESC")
    fun observeAllDailyLogs(): Flow<List<JobDailyLogEntity>>

    @Query("SELECT * FROM job_daily_logs WHERE job_id = :jobId ORDER BY day_number ASC, created_at ASC")
    suspend fun getDailyLogsForJobOnce(jobId: Long): List<JobDailyLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyLog(log: JobDailyLogEntity): Long

    // --- Job Checklists ---
    @Query("SELECT * FROM job_checklists WHERE job_id = :jobId LIMIT 1")
    fun observeChecklistForJob(jobId: Long): Flow<JobChecklistEntity?>

    @Query("SELECT * FROM job_checklists WHERE job_id = :jobId LIMIT 1")
    suspend fun getChecklistForJobOnce(jobId: Long): JobChecklistEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChecklist(checklist: JobChecklistEntity)

    // --- Job Machines (legacy summary table kept in sync) ---
    @Query("SELECT * FROM job_machines WHERE job_id = :jobId LIMIT 1")
    fun observeJobMachineSummary(jobId: Long): Flow<JobMachineEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJobMachineSummary(machine: JobMachineEntity)

    // --- Job Machine Units (multi-machine support) ---
    @Query("SELECT * FROM job_machine_units WHERE job_id = :jobId ORDER BY created_at ASC")
    fun observeMachineUnitsForJob(jobId: Long): Flow<List<JobMachineUnitEntity>>

    @Query("SELECT * FROM job_machine_units ORDER BY created_at DESC")
    fun observeAllMachineUnits(): Flow<List<JobMachineUnitEntity>>

    @Query("SELECT * FROM job_machine_units WHERE job_id = :jobId ORDER BY created_at ASC")
    suspend fun getMachineUnitsForJobOnce(jobId: Long): List<JobMachineUnitEntity>

    @Query("SELECT * FROM job_machine_units WHERE id = :id LIMIT 1")
    suspend fun getMachineUnitById(id: Long): JobMachineUnitEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMachineUnit(unit: JobMachineUnitEntity): Long

    @Query("DELETE FROM job_machine_units WHERE id = :id")
    suspend fun deleteMachineUnitById(id: Long)

    // --- Job Commissioning ---
    @Query("SELECT * FROM job_commissioning WHERE job_id = :jobId LIMIT 1")
    fun observeCommissioningForJob(jobId: Long): Flow<JobCommissioningEntity?>

    @Query("SELECT * FROM job_commissioning WHERE job_id = :jobId LIMIT 1")
    suspend fun getCommissioningForJobOnce(jobId: Long): JobCommissioningEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCommissioning(commissioning: JobCommissioningEntity)

    // --- Job Handover Reports ---
    @Query("SELECT * FROM job_handover_reports")
    fun observeAllHandoverReports(): Flow<List<JobHandoverReportEntity>>

    @Query("SELECT * FROM job_handover_reports WHERE job_id = :jobId LIMIT 1")
    fun observeHandoverForJob(jobId: Long): Flow<JobHandoverReportEntity?>

    @Query("SELECT * FROM job_handover_reports WHERE job_id = :jobId LIMIT 1")
    suspend fun getHandoverForJobOnce(jobId: Long): JobHandoverReportEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHandoverReport(report: JobHandoverReportEntity)
}
