package com.example.autograph_fe.ui.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** 57 → "0:57", 125 → "2:05". */
fun formatCountdown(totalSeconds: Int): String {
    val seconds = totalSeconds.coerceAtLeast(0)
    return "%d:%02d".format(Locale.ROOT, seconds / 60, seconds % 60)
}

fun formatNoteTimestamp(
    epochMs: Long,
    nowMs: Long = System.currentTimeMillis(),
    locale: Locale = Locale.ENGLISH,
): String {
    val noteCal = Calendar.getInstance(locale).apply { timeInMillis = epochMs }
    val nowCal = Calendar.getInstance(locale).apply { timeInMillis = nowMs }

    val noteDay = noteCal.dayStartMillis()
    val today = nowCal.dayStartMillis()
    val diffDays = ((today - noteDay) / DAY_MILLIS).toInt()

    return when {
        diffDays == 0 && (nowMs - epochMs) in 0L until 60_000L -> "Just now"
        diffDays == 0 -> "Today, " + SimpleDateFormat("h:mm a", locale).format(Date(epochMs))
        diffDays == 1 -> "Yesterday"
        diffDays in 2..6 -> SimpleDateFormat("EEE", locale).format(Date(epochMs))
        else -> SimpleDateFormat("MMM d", locale).format(Date(epochMs))
    }
}

fun formatHeaderDate(
    nowMs: Long = System.currentTimeMillis(),
    locale: Locale = Locale.ENGLISH,
): String = SimpleDateFormat("EEEE, MMM d", locale).format(Date(nowMs)).uppercase(locale)

private const val DAY_MILLIS = 24L * 60L * 60L * 1000L

private fun Calendar.dayStartMillis(): Long = (clone() as Calendar).apply {
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis
