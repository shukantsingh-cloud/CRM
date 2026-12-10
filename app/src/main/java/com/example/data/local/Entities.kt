package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Exact 16-table SQLite database schema for INFINITY HVAC DESIGN SOLUTION.
 */

// 1. users
@Entity(
    tableName = "users",
    indices = [Index(value = ["username"], unique = true)]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val username: String,
    @ColumnInfo(name = "password_hash") val passwordHash: String,
    val role: String, // "owner" | "technician" | "sales"
    @ColumnInfo(name = "full_name") val fullName: String,
    val phone: String,
    val email: String,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

// 2. sessions
@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey
    @ColumnInfo(name = "token_hash") val tokenHash: String,
    @ColumnInfo(name = "user_id") val userId: Long,
    @ColumnInfo(name = "expires_at") val expiresAt: Long,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

// 3. attendance
@Entity(tableName = "attendance")
data class AttendanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "user_id") val userId: Long,
    @ColumnInfo(name = "work_date") val workDate: String, // yyyy-MM-dd
    @ColumnInfo(name = "check_in_time") val checkInTime: Long? = null,
    @ColumnInfo(name = "check_in_lat") val checkInLat: Double? = null,
    @ColumnInfo(name = "check_in_lng") val checkInLng: Double? = null,
    @ColumnInfo(name = "check_in_notes") val checkInNotes: String = "",
    @ColumnInfo(name = "check_out_time") val checkOutTime: Long? = null,
    @ColumnInfo(name = "check_out_lat") val checkOutLat: Double? = null,
    @ColumnInfo(name = "check_out_lng") val checkOutLng: Double? = null,
    @ColumnInfo(name = "check_out_notes") val checkOutNotes: String = "",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

// 4. sales_leads
@Entity(tableName = "sales_leads")
data class SalesLeadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "sales_user_id") val salesUserId: Long,
    @ColumnInfo(name = "customer_name") val customerName: String,
    @ColumnInfo(name = "customer_phone") val customerPhone: String,
    @ColumnInfo(name = "customer_email") val customerEmail: String = "",
    @ColumnInfo(name = "site_name") val siteName: String,
    @ColumnInfo(name = "site_address") val siteAddress: String,
    @ColumnInfo(name = "requirement_notes") val requirementNotes: String = "",
    @ColumnInfo(name = "estimated_amount") val estimatedAmount: Double = 0.0,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val status: String = "lead", // "lead" | "surveyed" | "proposal" | "closed_won"
    @ColumnInfo(name = "submitted_at") val submittedAt: Long? = null,
    @ColumnInfo(name = "closed_at") val closedAt: Long? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

// 5. sales_photos
@Entity(tableName = "sales_photos")
data class SalesPhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "lead_id") val leadId: Long,
    @ColumnInfo(name = "file_url") val fileUrl: String,
    val caption: String = "",
    @ColumnInfo(name = "uploaded_by") val uploadedBy: Long,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

// 6. sales_documents
@Entity(tableName = "sales_documents")
data class SalesDocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "lead_id") val leadId: Long,
    @ColumnInfo(name = "file_url") val fileUrl: String,
    @ColumnInfo(name = "file_type") val fileType: String, // "pdf" | "dwg"
    @ColumnInfo(name = "original_name") val originalName: String,
    val notes: String = "",
    @ColumnInfo(name = "uploaded_by") val uploadedBy: Long,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

// 7. sales_meetings
@Entity(tableName = "sales_meetings")
data class SalesMeetingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "lead_id") val leadId: Long,
    @ColumnInfo(name = "sales_user_id") val salesUserId: Long,
    val attendees: String,
    @ColumnInfo(name = "discussion_summary") val discussionSummary: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @ColumnInfo(name = "meeting_time") val meetingTime: String,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

// 8. sales_schedules
@Entity(tableName = "sales_schedules")
data class SalesScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "lead_id") val leadId: Long,
    @ColumnInfo(name = "sales_user_id") val salesUserId: Long,
    val title: String,
    @ColumnInfo(name = "scheduled_for") val scheduledFor: String,
    val notes: String = "",
    @ColumnInfo(name = "is_completed") val isCompleted: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

// 9. jobs
@Entity(tableName = "jobs")
data class JobEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "job_code") val jobCode: String,
    val title: String,
    @ColumnInfo(name = "lead_id") val leadId: Long? = null,
    @ColumnInfo(name = "client_name") val clientName: String,
    @ColumnInfo(name = "client_phone") val clientPhone: String,
    @ColumnInfo(name = "client_email") val clientEmail: String = "",
    @ColumnInfo(name = "site_name") val siteName: String,
    @ColumnInfo(name = "site_address") val siteAddress: String,
    val priority: String = "medium", // "low" | "medium" | "high" | "critical"
    val status: String = "pending", // "pending" | "in_progress" | "completed"
    @ColumnInfo(name = "due_date") val dueDate: String = "",
    @ColumnInfo(name = "assigned_technician_id") val assignedTechnicianId: Long? = null,
    @ColumnInfo(name = "created_by") val createdBy: Long,
    val notes: String = "",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

// 10. site_issues
@Entity(tableName = "site_issues")
data class SiteIssueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "job_id") val jobId: Long,
    @ColumnInfo(name = "reported_by") val reportedBy: Long,
    val title: String,
    val description: String,
    val severity: String = "medium", // "low" | "medium" | "high" | "critical"
    val status: String = "open", // "open" | "in_review" | "resolved"
    @ColumnInfo(name = "resolution_notes") val resolutionNotes: String = "",
    @ColumnInfo(name = "photo_url") val photoUrl: String? = null,
    @ColumnInfo(name = "video_url") val videoUrl: String? = null,
    @ColumnInfo(name = "voice_note_url") val voiceNoteUrl: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

// 11. job_daily_logs
@Entity(tableName = "job_daily_logs")
data class JobDailyLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "job_id") val jobId: Long,
    @ColumnInfo(name = "technician_id") val technicianId: Long,
    @ColumnInfo(name = "day_number") val dayNumber: Int,
    @ColumnInfo(name = "work_summary") val workSummary: String,
    @ColumnInfo(name = "photo_url") val photoUrl: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

// 12. job_checklists
@Entity(tableName = "job_checklists")
data class JobChecklistEntity(
    @PrimaryKey
    @ColumnInfo(name = "job_id") val jobId: Long,
    @ColumnInfo(name = "copper_pipe_status") val copperPipeStatus: String = "pending", // "pending" | "ok" | "not_ok"
    @ColumnInfo(name = "copper_pipe_notes") val copperPipeNotes: String = "",
    @ColumnInfo(name = "pressure_test_psi") val pressureTestPsi: String = "",
    @ColumnInfo(name = "pressure_test_status") val pressureTestStatus: String = "pending",
    @ColumnInfo(name = "wiring_status") val wiringStatus: String = "pending",
    @ColumnInfo(name = "drain_line_status") val drainLineStatus: String = "pending",
    @ColumnInfo(name = "remote_status") val remoteStatus: String = "pending",
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

// 13. job_machines
@Entity(tableName = "job_machines")
data class JobMachineEntity(
    @PrimaryKey
    @ColumnInfo(name = "job_id") val jobId: Long,
    @ColumnInfo(name = "indoor_model") val indoorModel: String = "",
    @ColumnInfo(name = "indoor_serial") val indoorSerial: String = "",
    @ColumnInfo(name = "outdoor_model") val outdoorModel: String = "",
    @ColumnInfo(name = "outdoor_serial") val outdoorSerial: String = "",
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

// 14. job_machine_units
@Entity(tableName = "job_machine_units")
data class JobMachineUnitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "job_id") val jobId: Long,
    @ColumnInfo(name = "technician_id") val technicianId: Long,
    @ColumnInfo(name = "indoor_location") val indoorLocation: String,
    @ColumnInfo(name = "unit_label") val unitLabel: String = "",
    @ColumnInfo(name = "indoor_model") val indoorModel: String = "",
    @ColumnInfo(name = "indoor_serial") val indoorSerial: String = "",
    @ColumnInfo(name = "outdoor_model") val outdoorModel: String = "",
    @ColumnInfo(name = "outdoor_serial") val outdoorSerial: String = "",
    @ColumnInfo(name = "sticker_photo_url") val stickerPhotoUrl: String? = null,
    val notes: String = "",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

// 15. job_commissioning
@Entity(tableName = "job_commissioning")
data class JobCommissioningEntity(
    @PrimaryKey
    @ColumnInfo(name = "job_id") val jobId: Long,
    @ColumnInfo(name = "power_voltage") val powerVoltage: String = "",
    @ColumnInfo(name = "neutral_voltage") val neutralVoltage: String = "",
    @ColumnInfo(name = "earthing_voltage") val earthingVoltage: String = "",
    @ColumnInfo(name = "vacuum_micron") val vacuumMicron: String = "",
    @ColumnInfo(name = "vacuum_video_url") val vacuumVideoUrl: String? = null,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

// 16. job_handover_reports
@Entity(tableName = "job_handover_reports")
data class JobHandoverReportEntity(
    @PrimaryKey
    @ColumnInfo(name = "job_id") val jobId: Long,
    @ColumnInfo(name = "technician_id") val technicianId: Long,
    @ColumnInfo(name = "handover_notes") val handoverNotes: String = "",
    @ColumnInfo(name = "customer_signoff_name") val customerSignoffName: String = "",
    @ColumnInfo(name = "signed_report_url") val signedReportUrl: String? = null,
    @ColumnInfo(name = "signed_report_name") val signedReportName: String = "",
    @ColumnInfo(name = "signed_report_type") val signedReportType: String = "", // "pdf" | "image"
    @ColumnInfo(name = "submitted_at") val submittedAt: Long = System.currentTimeMillis()
)
