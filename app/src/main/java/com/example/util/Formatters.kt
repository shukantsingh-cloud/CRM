package com.example.util

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object Formatters {

    /**
     * Formats INR currency using Indian numbering (lakh/crore grouping), e.g., ₹12,50,000.
     */
    fun formatInr(amount: Double): String {
        val negative = amount < 0
        val whole = abs(amount).toLong()
        val str = whole.toString()
        val grouped = if (str.length <= 3) {
            str
        } else {
            val lastThree = str.takeLast(3)
            val remaining = str.dropLast(3)
            val pairs = remaining.reversed().chunked(2).joinToString(",").reversed()
            "$pairs,$lastThree"
        }
        return if (negative) "-₹$grouped" else "₹$grouped"
    }

    fun formatDateTime(millis: Long?): String {
        if (millis == null || millis <= 0L) return "—"
        return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date(millis))
    }

    fun formatTimeOnly(millis: Long?): String {
        if (millis == null || millis <= 0L) return "—"
        return SimpleDateFormat("hh:mm:ss a", Locale.US).format(Date(millis))
    }

    fun formatShortDate(millis: Long?): String {
        if (millis == null || millis <= 0L) return "—"
        return SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(millis))
    }

    fun formatGps(lat: Double?, lng: Double?): String {
        if (lat == null || lng == null) return "GPS not captured"
        val df = DecimalFormat("0.00000")
        return "${df.format(lat)}, ${df.format(lng)}"
    }

    fun formatRoleLabel(role: String): String = when (role) {
        "owner" -> "Owner"
        "technician" -> "Technician"
        "sales" -> "Sales"
        else -> role.replaceFirstChar { it.uppercase() }
    }

    fun formatStatusLabel(status: String): String = when (status) {
        "lead" -> "Lead"
        "surveyed" -> "Surveyed"
        "proposal" -> "Proposal"
        "closed_won" -> "Closed Won"
        "pending" -> "Pending"
        "in_progress" -> "In Progress"
        "completed" -> "Completed"
        "open" -> "Open"
        "in_review" -> "In Review"
        "resolved" -> "Resolved"
        "ok" -> "OK"
        "not_ok" -> "Not OK"
        else -> status.replace("_", " ").replaceFirstChar { it.uppercase() }
    }

    /**
     * Escapes untrusted text before embedding in generated HTML reports to prevent XSS.
     */
    fun escapeHtml(raw: String?): String {
        if (raw.isNullOrEmpty()) return ""
        return buildString(raw.length) {
            for (ch in raw) {
                when (ch) {
                    '&' -> append("&amp;")
                    '<' -> append("&lt;")
                    '>' -> append("&gt;")
                    '"' -> append("&quot;")
                    '\'' -> append("&#39;")
                    else -> append(ch)
                }
            }
        }
    }
}
