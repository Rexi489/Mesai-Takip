package com.mesaihesap.app.domain.usecase

import kotlin.math.roundToInt

/**
 * Saat ve dakika bileşenlerini temsil eden saf domain veri modeli.
 */
data class TimeParts(
    val hour: Int,
    val minute: Int
) {
    val hourText: String get() = hour.toString().padStart(2, '0')
    val minuteText: String get() = minute.toString().padStart(2, '0')
    val formatted: String get() = "$hourText:$minuteText"
}

/**
 * Giriş/çıkış saatlerini ve ondalıklı fazla mesai süresini çift sütunlu
 * saat/dakika seçimiyle uyumlu biçime dönüştürür.
 */
object TimeFormatUseCase {

    /**
     * Verilen saat ve dakikayı arka planda `:` ile birleştirerek `HH:mm` metnine çevirir.
     */
    fun formatTime(hour: Int, minute: Int): String =
        TimeParts(hour.coerceIn(0, 23), minute.coerceIn(0, 59)).formatted

    /**
     * `HH:mm` biçimindeki metni [TimeParts] nesnesine ayrıştırır; boş veya geçersizse `null` döner.
     */
    fun parseTime(raw: String?): TimeParts? {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) return null

        val parts = text.split(":")
        if (parts.size == 2) {
            val h = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            return TimeParts(h.coerceIn(0, 23), m.coerceIn(0, 59))
        }

        val digits = text.filter { it.isDigit() }
        if (digits.length == 4) {
            val h = digits.substring(0, 2).toIntOrNull() ?: return null
            val m = digits.substring(2, 4).toIntOrNull() ?: return null
            return TimeParts(h.coerceIn(0, 23), m.coerceIn(0, 59))
        }

        return null
    }

    /**
     * Dakika cinsinden süreyi (örn. 60 -> 01:00, 90 -> 01:30) saat ve dakika bileşenlerine çevirir.
     */
    fun minutesToParts(totalMinutes: Int): TimeParts {
        if (totalMinutes <= 0) return TimeParts(0, 0)
        val hours = totalMinutes / 60
        if (hours > 23) return TimeParts(23, 55)
        return TimeParts(hours, totalMinutes % 60)
    }

    /**
     * Seçilen saat ve dakikayı toplam dakikaya (örn. 1 sa 30 dk -> 90 dk) çevirir.
     */
    fun partsToMinutes(hour: Int, minute: Int): Int {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        return safeHour * 60 + safeMinute
    }

    /**
     * Ondalıklı fazla mesai saatini (örn. 1.5 -> 01:30) saat ve dakika bileşenlerine çevirir.
     */
    fun overtimeHoursToParts(overtimeHours: Double): TimeParts {
        if (overtimeHours.isNaN() || overtimeHours <= 0.0) return TimeParts(0, 0)
        return minutesToParts((overtimeHours * 60.0).roundToInt())
    }

    /**
     * Seçilen saat ve dakikayı hesaplama motorunun beklediği ondalıklı saate (örn. 1 sa 30 dk -> 1.5) çevirir.
     */
    fun partsToOvertimeHours(hour: Int, minute: Int): Double =
        partsToMinutes(hour, minute) / 60.0

    /**
     * Ondalıklı fazla mesai saatini okunabilir süre metnine çevirir (örn. 1.3333 -> "1 sa 20 dk").
     */
    fun formatDuration(overtimeHours: Double): String {
        if (overtimeHours.isNaN() || overtimeHours <= 0.0) return "0 dk"
        val totalMinutes = (overtimeHours * 60.0).roundToInt()
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return when {
            hours > 0 && minutes > 0 -> "$hours sa $minutes dk"
            hours > 0 -> "$hours sa"
            else -> "$minutes dk"
        }
    }
}
