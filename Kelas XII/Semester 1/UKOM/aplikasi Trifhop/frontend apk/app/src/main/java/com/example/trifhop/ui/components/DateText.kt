package com.example.trifhop.ui.components

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val indonesianLocale = Locale("id", "ID")

private fun apiDate(raw: String?): Date? {
    val datePart = raw?.trim()?.take(10) ?: return null
    if (datePart.length != 10) return null
    val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
    return runCatching { parser.parse(datePart) }.getOrNull()
}

/** Formats an API date (yyyy-MM-dd...) as a readable Indonesian date. */
fun formatApiDate(raw: String?, fallback: String = "-"): String {
    val date = apiDate(raw) ?: return raw?.takeIf { it.isNotBlank() } ?: fallback
    return SimpleDateFormat("d MMM yyyy", indonesianLocale).format(date)
}

/** Short timestamp for chat bubbles and conversation rows. */
fun formatChatTimestamp(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    val datePart = raw.trim().take(10)
    val timePart = raw.substringAfter('T', "").take(5)
        .ifBlank { raw.substringAfter(' ', "").take(5) }

    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        .let { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(it.time) }

    return when (datePart) {
        today -> timePart.ifBlank { "Hari ini" }
        yesterday -> "Kemarin"
        else -> buildString {
            append(formatApiDate(datePart))
            if (timePart.isNotBlank()) append(", ").append(timePart)
        }
    }
}
