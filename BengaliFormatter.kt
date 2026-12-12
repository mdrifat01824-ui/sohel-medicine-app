package com.example.util

import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object BengaliFormatter {

    private val bengaliDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    private val bengaliMonths = arrayOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    )

    private val bengaliMonthsShort = arrayOf(
        "জানু", "ফেব্রু", "মার্চ", "এপ্রি", "মে", "জুন",
        "জুলা", "আগ", "সেপ্টে", "অক্টো", "নভে", "ডিসে"
    )

    private val bengaliWeekdays = arrayOf(
        "রবিবার", "সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার", "শনিবার"
    )

    fun toBengaliDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(bengaliDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toBengaliDigits(value: Int): String = toBengaliDigits(value.toString())

    fun toBengaliDigits(value: Long): String = toBengaliDigits(value.toString())

    fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val idx = bengaliDigits.indexOf(ch)
            if (idx >= 0) {
                sb.append(('0'.code + idx).toChar())
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun parseAmount(input: String): Double? {
        val normalized = normalizeDigits(input)
            .replace(",", "")
            .replace("৳", "")
            .trim()
        val parsed = normalized.toDoubleOrNull() ?: return null
        return if (parsed.isFinite() && parsed > 0.0) parsed else null
    }

    fun formatIndianGroupedNumber(number: Long): String {
        val str = abs(number).toString()
        if (str.length <= 3) return str
        val lastThree = str.takeLast(3)
        val rest = str.dropLast(3)
        val groupedRest = StringBuilder()
        var count = 0
        for (i in rest.length - 1 downTo 0) {
            groupedRest.append(rest[i])
            count++
            if (count % 2 == 0 && i != 0) {
                groupedRest.append(',')
            }
        }
        return "${groupedRest.reverse()},$lastThree"
    }

    fun formatAmount(amount: Double): String {
        val roundedTwoDecimals = (abs(amount) * 100.0).roundToLong()
        val whole = roundedTwoDecimals / 100L
        val fraction = (roundedTwoDecimals % 100L).toInt()
        val groupedWhole = formatIndianGroupedNumber(whole)
        val raw = if (fraction == 0) {
            groupedWhole
        } else {
            String.format(Locale.US, "%s.%02d", groupedWhole, fraction)
        }
        val sign = if (amount < -0.005) "-" else ""
        return toBengaliDigits("$sign$raw")
    }

    fun formatTaka(amount: Double): String {
        val absFormatted = formatAmount(abs(amount))
        return if (amount < -0.005) "-৳ $absFormatted" else "৳ $absFormatted"
    }

    fun formatPhone(phone: String): String {
        val trimmed = phone.trim()
        return if (trimmed.isEmpty()) "নম্বর নেই" else toBengaliDigits(trimmed)
    }

    fun formatBengaliDate(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val day = toBengaliDigits(cal.get(Calendar.DAY_OF_MONTH))
        val month = bengaliMonths[cal.get(Calendar.MONTH)]
        val year = toBengaliDigits(cal.get(Calendar.YEAR))
        return "$day $month, $year"
    }

    fun formatBengaliDateWithWeekday(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val weekday = bengaliWeekdays[cal.get(Calendar.DAY_OF_WEEK) - 1]
        return "$weekday, ${formatBengaliDate(millis)}"
    }

    fun formatBengaliShortDate(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val day = toBengaliDigits(cal.get(Calendar.DAY_OF_MONTH))
        val month = bengaliMonthsShort[cal.get(Calendar.MONTH)]
        return "$day $month"
    }

    fun formatBengaliMonthYear(year: Int, monthZeroBased: Int): String {
        val safeMonth = monthZeroBased.coerceIn(0, 11)
        return "${bengaliMonths[safeMonth]}, ${toBengaliDigits(year)}"
    }

    fun formatBengaliTime(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val period = when (hour24) {
            in 4..11 -> "সকাল"
            in 12..15 -> "দুপুর"
            in 16..18 -> "বিকাল"
            in 19..23 -> "রাত"
            else -> "রাত"
        }
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        val timeRaw = String.format(Locale.US, "%02d:%02d", hour12, minute)
        return "$period ${toBengaliDigits(timeRaw)}"
    }

    fun formatBengaliDateTime(millis: Long): String {
        return "${formatBengaliDate(millis)} • ${formatBengaliTime(millis)}"
    }

    fun todayBoundsMillis(nowMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        cal.add(Calendar.DAY_OF_MONTH, 1)
        val end = cal.timeInMillis
        return start to end
    }

    fun dayBoundsMillis(year: Int, monthZeroBased: Int, dayOfMonth: Int): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, monthZeroBased, dayOfMonth, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        cal.add(Calendar.DAY_OF_MONTH, 1)
        val end = cal.timeInMillis
        return start to end
    }

    fun monthBoundsMillis(year: Int, monthZeroBased: Int): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, monthZeroBased, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        cal.add(Calendar.MONTH, 1)
        val end = cal.timeInMillis
        return start to end
    }
}
