package com.example.data.util

import com.example.ui.model.Weekday
import java.util.Calendar
import java.util.Locale

data class SimpleDate(
    val year: Int,
    val month: Int,
    val day: Int,
) : Comparable<SimpleDate> {

    override fun compareTo(other: SimpleDate): Int {
        if (year != other.year) return year - other.year
        if (month != other.month) return month - other.month
        return day - other.day
    }

    fun toIsoString(): String =
        String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

    fun toDisplayString(): String =
        String.format(Locale.US, "%02d/%02d/%04d", day, month, year)

    fun toShortDisplay(): String =
        String.format(Locale.US, "%02d/%02d", day, month)

    /**
     * Howard Hinnant's civil-to-days algorithm (days since 1970-01-01).
     * Pure integer math — compatible with Android minSdk 24 and JVM unit tests.
     */
    fun toEpochDay(): Long {
        val y = if (month <= 2) year - 1 else year
        val era = floorDivLong(y.toLong(), 400L)
        val yoe = y - era * 400L
        val mPrime = month + if (month > 2) -3 else 9
        val doy = (153L * mPrime + 2L) / 5L + day - 1L
        val doe = yoe * 365L + yoe / 4L - yoe / 100L + doy
        return era * 146097L + doe - 719468L
    }

    /** 0 = Monday .. 6 = Sunday */
    val weekdayOrder: Int
        get() = Math.floorMod(toEpochDay() + 3L, 7L).toInt()

    val weekday: Weekday
        get() = Weekday.entries[weekdayOrder]

    fun plusDays(days: Int): SimpleDate = fromEpochDay(toEpochDay() + days.toLong())

    fun startOfWeek(): SimpleDate = plusDays(-weekdayOrder)

    fun isInRange(start: SimpleDate, end: SimpleDate): Boolean =
        this >= start && this <= end

    companion object {
        fun fromEpochDay(epochDay: Long): SimpleDate {
            val z = epochDay + 719468L
            val era = floorDivLong(z, 146097L)
            val doe = z - era * 146097L
            val yoe = (doe - doe / 1460L + doe / 36524L - doe / 146096L) / 365L
            val y = yoe + era * 400L
            val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
            val mp = (5L * doy + 2L) / 153L
            val d = doy - (153L * mp + 2L) / 5L + 1L
            val m = mp + if (mp < 10L) 3L else -9L
            val finalYear = y + if (m <= 2L) 1L else 0L
            return SimpleDate(finalYear.toInt(), m.toInt(), d.toInt())
        }

        fun parseIso(raw: String?): SimpleDate? {
            if (raw.isNullOrBlank()) return null
            val parts = raw.trim().split("-")
            if (parts.size != 3) return null
            val y = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            val d = parts[2].toIntOrNull() ?: return null
            if (y !in 1970..2100 || m !in 1..12 || d !in 1..31) return null
            val candidate = SimpleDate(y, m, d)
            // Validate calendar overflow (e.g. Feb 30)
            return if (fromEpochDay(candidate.toEpochDay()) == candidate) candidate else null
        }

        fun today(): SimpleDate {
            val cal = Calendar.getInstance()
            return SimpleDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH),
            )
        }

        private fun floorDivLong(a: Long, b: Long): Long {
            var q = a / b
            if ((a xor b) < 0 && q * b != a) q -= 1L
            return q
        }
    }
}

fun parseMinutesOfDay(raw: String?): Int? {
    if (raw.isNullOrBlank()) return null
    val parts = raw.trim().split(":")
    if (parts.size != 2) return null
    val h = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    if (h !in 0..23 || m !in 0..59) return null
    return h * 60 + m
}

fun formatMinutesOfDay(totalMinutes: Int): String {
    val wrapped = Math.floorMod(totalMinutes, 24 * 60)
    val h = wrapped / 60
    val m = wrapped % 60
    return String.format(Locale.US, "%02d:%02d", h, m)
}

fun floorDivInt(a: Long, b: Long): Int {
    var q = a / b
    if ((a xor b) < 0 && q * b != a) q -= 1L
    return q.toInt()
}
