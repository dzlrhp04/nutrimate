package com.example.nutrimate.util

import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Kumpulan helper untuk tanggal, jam, sapaan, dan format Rupiah. */
object DateUtils {

    private val idLocale: Locale = Locale("id", "ID")

    fun todayIso(): String = LocalDate.now().toString()

    fun nowTime(): String =
        LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))

    fun greeting(): String {
        val hour = LocalTime.now().hour
        return when {
            hour < 11 -> "Selamat Pagi,"
            hour < 15 -> "Selamat Siang,"
            hour < 18 -> "Selamat Sore,"
            else -> "Selamat Malam,"
        }
    }

    fun formatDateLong(isoDate: String): String {
        return runCatching {
            LocalDate.parse(isoDate)
                .format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", idLocale))
        }.getOrDefault(isoDate)
    }

    fun formatDateShort(date: LocalDate): String =
        date.format(DateTimeFormatter.ofPattern("d MMM", idLocale))

    fun dayNameShort(date: LocalDate): String =
        date.format(DateTimeFormatter.ofPattern("EEE", idLocale))

    fun monthName(date: LocalDate): String =
        date.format(DateTimeFormatter.ofPattern("MMMM yyyy", idLocale))

    /** Senin sampai Minggu pada minggu berjalan. */
    fun currentWeek(): List<LocalDate> {
        val today = LocalDate.now()
        val monday = today.minusDays((today.dayOfWeek.value - DayOfWeek.MONDAY.value).toLong())
        return (0L..6L).map { monday.plusDays(it) }
    }

    /** Senin dan Minggu pada minggu berjalan (untuk query database). */
    fun weekRange(): Pair<String, String> {
        val week = currentWeek()
        return week.first().toString() to week.last().toString()
    }

    fun formatMinutes(totalMinutes: Int): String {
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return if (hours > 0) "$hours jam $minutes menit" else "$minutes menit"
    }

    fun parseTimeToMinutes(time: String): Int {
        return runCatching {
            val parts = time.split(":")
            parts[0].toInt() * 60 + parts[1].toInt()
        }.getOrDefault(0)
    }

    fun rupiah(value: Int): String {
        val formatter = NumberFormat.getNumberInstance(idLocale)
        return "Rp" + formatter.format(value)
    }

    fun thousand(value: Int): String {
        return NumberFormat.getNumberInstance(idLocale).format(value)
    }
}
