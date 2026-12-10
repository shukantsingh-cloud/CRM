package com.example.util

import android.content.Context
import com.example.data.local.*
import com.example.data.repository.FullJobBundle
import com.example.data.repository.FullLeadBundle
import com.example.util.Formatters.escapeHtml
import com.example.util.Formatters.formatDateTime
import com.example.util.Formatters.formatGps
import com.example.util.Formatters.formatInr
import com.example.util.Formatters.formatStatusLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object CustomerZipExporter {

    private fun exportsDir(context: Context): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun sanitizeFileName(raw: String): String {
        val cleaned = raw.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
        return cleaned.ifBlank { "customer" }.take(36)
    }

    suspend fun exportSalesLeadZip(context: Context, bundle: FullLeadBundle): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val safeName = sanitizeFileName(bundle.lead.customerName)
                val zipFile = File(exportsDir(context), "infinity_sales_${safeName}_${bundle.lead.id}.zip")
                val html = buildCustomerReportHtml(
                    customerName = bundle.lead.customerName,
                    customerPhone = bundle.lead.customerPhone,
                    customerEmail = bundle.lead.customerEmail,
                    siteName = bundle.lead.siteName,
                    siteAddress = bundle.lead.siteAddress,
                    lead = bundle.lead,
                    salesUser = bundle.salesUser,
                    photos = bundle.photos,
                    documents = bundle.documents,
                    meetings = bundle.meetings,
                    schedules = bundle.schedules,
                    job = bundle.linkedJob,
                    assignedTech = bundle.linkedJob?.assignedTechnicianId?.let { bundle.usersById[it] },
                    dailyLogs = bundle.dailyLogs,
                    checklist = bundle.checklist,
                    machineUnits = bundle.machineUnits,
                    commissioning = bundle.commissioning,
                    handover = bundle.handover,
                    issues = bundle.issues,
                    usersById = bundle.usersById
                )
                writeZipPackage(
                    context = context,
                    zipFile = zipFile,
                    htmlReport = html,
                    salesPhotos = bundle.photos,
                    salesDocuments = bundle.documents,
                    dailyLogs = bundle.dailyLogs,
                    machineUnits = bundle.machineUnits,
                    commissioning = bundle.commissioning,
                    handover = bundle.handover,
                    issues = bundle.issues
                )
                zipFile
            }
        }

    suspend fun exportJobZip(context: Context, bundle: FullJobBundle): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val safeName = sanitizeFileName(bundle.job.clientName)
                val zipFile = File(exportsDir(context), "infinity_job_${bundle.job.jobCode}_${safeName}.zip")
                val html = buildCustomerReportHtml(
                    customerName = bundle.job.clientName,
                    customerPhone = bundle.job.clientPhone,
                    customerEmail = bundle.job.clientEmail,
                    siteName = bundle.job.siteName,
                    siteAddress = bundle.job.siteAddress,
                    lead = bundle.linkedLead,
                    salesUser = bundle.linkedLead?.let { bundle.usersById[it.salesUserId] },
                    photos = bundle.salesPhotos,
                    documents = bundle.salesDocuments,
                    meetings = bundle.salesMeetings,
                    schedules = bundle.salesSchedules,
                    job = bundle.job,
                    assignedTech = bundle.assignedTech,
                    dailyLogs = bundle.dailyLogs,
                    checklist = bundle.checklist,
                    machineUnits = bundle.machineUnits,
                    commissioning = bundle.commissioning,
                    handover = bundle.handover,
                    issues = bundle.issues,
                    usersById = bundle.usersById
                )
                writeZipPackage(
                    context = context,
                    zipFile = zipFile,
                    htmlReport = html,
                    salesPhotos = bundle.salesPhotos,
                    salesDocuments = bundle.salesDocuments,
                    dailyLogs = bundle.dailyLogs,
                    machineUnits = bundle.machineUnits,
                    commissioning = bundle.commissioning,
                    handover = bundle.handover,
                    issues = bundle.issues
                )
                zipFile
            }
        }

    private fun writeZipPackage(
        context: Context,
        zipFile: File,
        htmlReport: String,
        salesPhotos: List<SalesPhotoEntity>,
        salesDocuments: List<SalesDocumentEntity>,
        dailyLogs: List<JobDailyLogEntity>,
        machineUnits: List<JobMachineUnitEntity>,
        commissioning: JobCommissioningEntity?,
        handover: JobHandoverReportEntity?,
        issues: List<SiteIssueEntity>
    ) {
        val addedEntries = mutableSetOf<String>()
        ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zos ->
            // 1. Branded HTML Report
            zos.putNextEntry(ZipEntry("Customer_Profile_Report.html"))
            zos.write(htmlReport.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
            addedEntries.add("Customer_Profile_Report.html")

            fun addFileEntry(folder: String, path: String?, preferredName: String? = null) {
                val file = MediaStorageHelper.isConfinedUploadFile(context, path) ?: return
                val baseName = preferredName?.takeIf { it.isNotBlank() } ?: file.name
                val cleanName = baseName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                var entryPath = "$folder/$cleanName"
                var idx = 1
                while (entryPath in addedEntries) {
                    entryPath = "$folder/${idx}_$cleanName"
                    idx++
                }
                addedEntries.add(entryPath)
                zos.putNextEntry(ZipEntry(entryPath))
                file.inputStream().use { it.copyTo(zos) }
                zos.closeEntry()
            }

            salesPhotos.forEachIndexed { idx, photo ->
                addFileEntry("01_Sales_Site_Photos", photo.fileUrl, "site_photo_${idx + 1}_${File(photo.fileUrl).name}")
            }
            salesDocuments.forEach { doc ->
                addFileEntry("02_Sales_Drawings_${doc.fileType.uppercase()}", doc.fileUrl, doc.originalName)
            }
            dailyLogs.forEach { log ->
                addFileEntry("03_Daily_Log_Photos", log.photoUrl, "day_${log.dayNumber}_${File(log.photoUrl ?: "").name}")
            }
            machineUnits.forEachIndexed { idx, unit ->
                addFileEntry(
                    "04_Machine_Stickers",
                    unit.stickerPhotoUrl,
                    "unit_${idx + 1}_${sanitizeFileName(unit.indoorLocation)}_${File(unit.stickerPhotoUrl ?: "").name}"
                )
            }
            addFileEntry("05_Vacuum_Proof_Video", commissioning?.vacuumVideoUrl)
            addFileEntry("06_Signed_Handover_Report", handover?.signedReportUrl, handover?.signedReportName)
            issues.forEachIndexed { idx, issue ->
                addFileEntry("07_Site_Issues/issue_${idx + 1}", issue.photoUrl)
                addFileEntry("07_Site_Issues/issue_${idx + 1}", issue.videoUrl)
                addFileEntry("07_Site_Issues/issue_${idx + 1}", issue.voiceNoteUrl)
            }
        }
    }

    private fun buildCustomerReportHtml(
        customerName: String,
        customerPhone: String,
        customerEmail: String,
        siteName: String,
        siteAddress: String,
        lead: SalesLeadEntity?,
        salesUser: UserEntity?,
        photos: List<SalesPhotoEntity>,
        documents: List<SalesDocumentEntity>,
        meetings: List<SalesMeetingEntity>,
        schedules: List<SalesScheduleEntity>,
        job: JobEntity?,
        assignedTech: UserEntity?,
        dailyLogs: List<JobDailyLogEntity>,
        checklist: JobChecklistEntity?,
        machineUnits: List<JobMachineUnitEntity>,
        commissioning: JobCommissioningEntity?,
        handover: JobHandoverReportEntity?,
        issues: List<SiteIssueEntity>,
        usersById: Map<Long, UserEntity>
    ): String {
        val sb = StringBuilder()
        sb.append(
            """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="UTF-8" />
              <title>INFINITY HVAC DESIGN SOLUTION — Complete Customer Profile Report</title>
              <style>
                body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; color: #111827; margin: 0; background: #fbfdff; }
                .accent { height: 6px; background: linear-gradient(90deg, #e11d18 0%, #f97316 22%, #111827 50%, #0095ff 78%, #0055ff 100%); }
                .wrap { max-width: 920px; margin: 24px auto; background: #fff; border: 1px solid #e2e8f0; border-radius: 14px; padding: 28px; }
                h1 { margin: 0 0 6px; font-size: 22px; color: #111827; }
                .sub { color: #475569; font-size: 13px; margin-bottom: 20px; }
                h2 { font-size: 15px; border-bottom: 2px solid #eff8ff; padding-bottom: 6px; margin-top: 24px; color: #0062c4; }
                table { width: 100%; border-collapse: collapse; margin-top: 10px; font-size: 13px; }
                th, td { border: 1px solid #e2e8f0; padding: 8px 10px; text-align: left; }
                th { background: #f8fafc; font-weight: 600; }
                .mono { font-family: ui-monospace, SFMono-Regular, Menlo, monospace; }
                .badge { display: inline-block; padding: 2px 8px; border-radius: 999px; font-size: 11px; font-weight: 600; background: #eff8ff; color: #0062c4; }
              </style>
            </head>
            <body>
              <div class="accent"></div>
              <div class="wrap">
                <h1>INFINITY HVAC DESIGN SOLUTION — Complete Customer Profile Report</h1>
                <div class="sub">Generated on <span class="mono">${escapeHtml(formatDateTime(System.currentTimeMillis()))}</span></div>
                <h2>Customer &amp; Site Summary</h2>
                <table>
                  <tr><th>Customer Name</th><td>${escapeHtml(customerName)}</td><th>Phone</th><td class="mono">${escapeHtml(customerPhone)}</td></tr>
                  <tr><th>Email</th><td>${escapeHtml(customerEmail.ifBlank { "—" })}</td><th>Site Name</th><td>${escapeHtml(siteName)}</td></tr>
                  <tr><th>Site Address</th><td colspan="3">${escapeHtml(siteAddress)}</td></tr>
                </table>
            """.trimIndent()
        )

        if (lead != null) {
            sb.append(
                """
                <h2>Sales Survey &amp; Deal Details</h2>
                <table>
                  <tr><th>Sales Representative</th><td>${escapeHtml(salesUser?.fullName ?: "Unknown")} (@${escapeHtml(salesUser?.username ?: "-")})</td><th>Stage</th><td><span class="badge">${escapeHtml(formatStatusLabel(lead.status))}</span></td></tr>
                  <tr><th>Estimated Project Value</th><td class="mono">${escapeHtml(formatInr(lead.estimatedAmount))}</td><th>Site GPS</th><td class="mono">${escapeHtml(formatGps(lead.latitude, lead.longitude))}</td></tr>
                  <tr><th>Submitted At</th><td class="mono">${escapeHtml(formatDateTime(lead.submittedAt))}</td><th>Closed At</th><td class="mono">${escapeHtml(formatDateTime(lead.closedAt))}</td></tr>
                  <tr><th>Requirement Notes</th><td colspan="3">${escapeHtml(lead.requirementNotes.ifBlank { "—" })}</td></tr>
                </table>
                """.trimIndent()
            )
            if (meetings.isNotEmpty()) {
                sb.append("<h2>Sales Meeting Logs (${meetings.size})</h2><table><tr><th>Meeting Time</th><th>Attendees</th><th>Summary</th><th>GPS</th></tr>")
                meetings.forEach { m ->
                    sb.append("<tr><td class='mono'>${escapeHtml(m.meetingTime)}</td><td>${escapeHtml(m.attendees)}</td><td>${escapeHtml(m.discussionSummary)}</td><td class='mono'>${escapeHtml(formatGps(m.latitude, m.longitude))}</td></tr>")
                }
                sb.append("</table>")
            }
            if (schedules.isNotEmpty()) {
                sb.append("<h2>Site Visit &amp; Follow-Up Schedules (${schedules.size})</h2><table><tr><th>Title</th><th>Scheduled For</th><th>Status</th><th>Notes</th></tr>")
                schedules.forEach { s ->
                    sb.append("<tr><td>${escapeHtml(s.title)}</td><td class='mono'>${escapeHtml(s.scheduledFor)}</td><td>${if (s.isCompleted) "Completed" else "Pending"}</td><td>${escapeHtml(s.notes)}</td></tr>")
                }
                sb.append("</table>")
            }
            if (documents.isNotEmpty() || photos.isNotEmpty()) {
                sb.append("<h2>Attached Sales Photos (${photos.size}) &amp; Drawings (${documents.size})</h2><ul>")
                photos.forEach { p ->
                    sb.append("<li>Site Photo: ${escapeHtml(p.caption.ifBlank { File(p.fileUrl).name })}</li>")
                }
                documents.forEach { d ->
                    sb.append("<li>[${escapeHtml(d.fileType.uppercase())}] ${escapeHtml(d.originalName)} — ${escapeHtml(d.notes)}</li>")
                }
                sb.append("</ul>")
            }
        }

        if (job != null) {
            sb.append(
                """
                <h2>Installation Job &amp; Execution</h2>
                <table>
                  <tr><th>Job Code</th><td class="mono">${escapeHtml(job.jobCode)}</td><th>Status</th><td><span class="badge">${escapeHtml(formatStatusLabel(job.status))}</span></td></tr>
                  <tr><th>Title</th><td>${escapeHtml(job.title)}</td><th>Priority</th><td>${escapeHtml(formatStatusLabel(job.priority))}</td></tr>
                  <tr><th>Assigned Technician</th><td>${escapeHtml(assignedTech?.fullName ?: "Unassigned")}</td><th>Due Date</th><td class="mono">${escapeHtml(job.dueDate.ifBlank { "—" })}</td></tr>
                  <tr><th>Notes</th><td colspan="3">${escapeHtml(job.notes.ifBlank { "—" })}</td></tr>
                </table>
                """.trimIndent()
            )
            if (checklist != null) {
                sb.append(
                    """
                    <h2>Technical Checklist</h2>
                    <table>
                      <tr><th>Copper Pipe</th><td>${escapeHtml(formatStatusLabel(checklist.copperPipeStatus))} (${escapeHtml(checklist.copperPipeNotes)})</td><th>Pressure Test</th><td>${escapeHtml(formatStatusLabel(checklist.pressureTestStatus))} · <span class="mono">${escapeHtml(checklist.pressureTestPsi)} PSI</span></td></tr>
                      <tr><th>Wiring Check</th><td>${escapeHtml(formatStatusLabel(checklist.wiringStatus))}</td><th>Drain Line</th><td>${escapeHtml(formatStatusLabel(checklist.drainLineStatus))}</td></tr>
                      <tr><th>Remote Check</th><td colspan="3">${escapeHtml(formatStatusLabel(checklist.remoteStatus))}</td></tr>
                    </table>
                    """.trimIndent()
                )
            }
            if (machineUnits.isNotEmpty()) {
                sb.append("<h2>Installed Machine Units (${machineUnits.size})</h2><table><tr><th>Indoor Location</th><th>Label</th><th>Indoor Model / Serial</th><th>Outdoor Model / Serial</th><th>Recorded By</th></tr>")
                machineUnits.forEach { u ->
                    val techName = usersById[u.technicianId]?.fullName ?: "Technician"
                    sb.append("<tr><td><strong>${escapeHtml(u.indoorLocation)}</strong></td><td>${escapeHtml(u.unitLabel)}</td><td class='mono'>${escapeHtml(u.indoorModel)} / ${escapeHtml(u.indoorSerial)}</td><td class='mono'>${escapeHtml(u.outdoorModel)} / ${escapeHtml(u.outdoorSerial)}</td><td>${escapeHtml(techName)}</td></tr>")
                }
                sb.append("</table>")
            }
            if (commissioning != null) {
                sb.append(
                    """
                    <h2>Commissioning &amp; Vacuum Proof</h2>
                    <table>
                      <tr><th>Power Voltage</th><td class="mono">${escapeHtml(commissioning.powerVoltage)} V</td><th>Neutral Voltage</th><td class="mono">${escapeHtml(commissioning.neutralVoltage)} V</td></tr>
                      <tr><th>Earthing Voltage</th><td class="mono">${escapeHtml(commissioning.earthingVoltage)} V</td><th>Vacuum Micron</th><td class="mono">${escapeHtml(commissioning.vacuumMicron)} microns</td></tr>
                    </table>
                    """.trimIndent()
                )
            }
            if (dailyLogs.isNotEmpty()) {
                sb.append("<h2>Day-by-Day Installation Logs (${dailyLogs.size})</h2><table><tr><th>Day</th><th>Work Summary</th><th>Technician</th><th>Timestamp</th></tr>")
                dailyLogs.forEach { l ->
                    val techName = usersById[l.technicianId]?.fullName ?: "Technician"
                    sb.append("<tr><td class='mono'>Day ${l.dayNumber}</td><td>${escapeHtml(l.workSummary)}</td><td>${escapeHtml(techName)}</td><td class='mono'>${escapeHtml(formatDateTime(l.createdAt))}</td></tr>")
                }
                sb.append("</table>")
            }
            if (handover != null) {
                val techName = usersById[handover.technicianId]?.fullName ?: "Technician"
                sb.append(
                    """
                    <h2>Final Customer-Signed Handover Report</h2>
                    <table>
                      <tr><th>Customer Sign-Off Name</th><td>${escapeHtml(handover.customerSignoffName)}</td><th>Submitted By</th><td>${escapeHtml(techName)}</td></tr>
                      <tr><th>Signed File</th><td class="mono">${escapeHtml(handover.signedReportName)} (${escapeHtml(handover.signedReportType.uppercase())})</td><th>Submitted At</th><td class="mono">${escapeHtml(formatDateTime(handover.submittedAt))}</td></tr>
                      <tr><th>Handover Notes</th><td colspan="3">${escapeHtml(handover.handoverNotes.ifBlank { "—" })}</td></tr>
                    </table>
                    """.trimIndent()
                )
            }
            if (issues.isNotEmpty()) {
                sb.append("<h2>Reported Site Issues (${issues.size})</h2><table><tr><th>Title</th><th>Severity</th><th>Status</th><th>Reported By</th><th>Resolution</th></tr>")
                issues.forEach { iss ->
                    val rep = usersById[iss.reportedBy]?.fullName ?: "User"
                    sb.append("<tr><td>${escapeHtml(iss.title)}<br/><small>${escapeHtml(iss.description)}</small></td><td>${escapeHtml(formatStatusLabel(iss.severity))}</td><td>${escapeHtml(formatStatusLabel(iss.status))}</td><td>${escapeHtml(rep)}</td><td>${escapeHtml(iss.resolutionNotes.ifBlank { "—" })}</td></tr>")
                }
                sb.append("</table>")
            }
        }

        sb.append("</div></body></html>")
        return sb.toString()
    }
}
