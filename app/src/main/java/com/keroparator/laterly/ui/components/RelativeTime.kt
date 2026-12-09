package com.keroparator.laterly.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.core.os.ConfigurationCompat
import com.keroparator.laterly.R
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Kısa göreli zaman ("5 dk", "3 sa", "2 g"); bir haftadan eskiyse tarih. Uygulama dilini izler. */
@Composable
fun relativeTime(timestamp: Long, now: Long = System.currentTimeMillis()): String {
    val diff = (now - timestamp).coerceAtLeast(0)
    val minutes = diff / 60_000
    val hours = minutes / 60
    val days = hours / 24
    return when {
        minutes < 1 -> stringResource(R.string.time_now)
        hours < 1 -> stringResource(R.string.time_minutes, minutes.toInt())
        days < 1 -> stringResource(R.string.time_hours, hours.toInt())
        days < 7 -> stringResource(R.string.time_days, days.toInt())
        else -> {
            val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.getDefault()
            val date = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault())
            val sameYear = date.year == Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).year
            DateTimeFormatter.ofPattern(if (sameYear) "d MMM" else "d MMM yyyy", locale).format(date)
        }
    }
}
