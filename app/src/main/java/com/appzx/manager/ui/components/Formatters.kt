package com.appzx.manager.ui.components

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.ln
import kotlin.math.pow

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "—"
    if (bytes < 1024L) return "$bytes B"
    val units = arrayOf("KB", "MB", "GB", "TB")
    val exp = (ln(bytes.toDouble()) / ln(1024.0)).toInt().coerceAtMost(units.size)
    val value = bytes / 1024.0.pow(exp.toDouble())
    return String.format(Locale("pt", "BR"), "%.1f %s", value, units[exp - 1])
}

fun formatDatePtBr(timestampMs: Long): String {
    if (timestampMs <= 0L) return "—"
    val formatter = SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR"))
    return formatter.format(Date(timestampMs))
}

fun formatDateTimePtBr(timestampMs: Long): String {
    if (timestampMs <= 0L) return "—"
    val formatter = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR"))
    return formatter.format(Date(timestampMs))
}

fun formatIsoDateTime(timestampMs: Long): String {
    if (timestampMs <= 0L) return ""
    val formatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return formatter.format(Date(timestampMs))
}

fun formatFileTimestamp(timestampMs: Long): String {
    val formatter = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US)
    return formatter.format(Date(timestampMs))
}
