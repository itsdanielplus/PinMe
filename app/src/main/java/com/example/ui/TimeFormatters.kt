package com.example.ui

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Formats timestamps in ColorOS 17 notification history style:
 * "HH:mm" for messages from today (e.g., "00:47"), "Yesterday" for yesterday,
 * or "MMM d" for older messages.
 */
fun formatColorOsTime(timestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
    val msgCal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
    val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }

    val sameYear = msgCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR)
    val dayDiff = nowCal.get(Calendar.DAY_OF_YEAR) - msgCal.get(Calendar.DAY_OF_YEAR)

    return when {
        sameYear && dayDiff == 0 ->
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestampMillis))
        sameYear && dayDiff == 1 ->
            "Yesterday"
        else ->
            SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(timestampMillis))
    }
}

fun isWithinLast24Hours(timestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): Boolean {
    return (nowMillis - timestampMillis) <= 24L * 60L * 60L * 1000L
}

fun isWithinLastHour(timestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): Boolean {
    return (nowMillis - timestampMillis) <= 60L * 60L * 1000L
}

fun formatFullTimestamp(timestampMillis: Long): String {
    return SimpleDateFormat("EEE, MMM d · HH:mm", Locale.getDefault())
        .format(Date(timestampMillis))
}
