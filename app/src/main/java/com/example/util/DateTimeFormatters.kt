package com.example.util

import java.util.Calendar
import java.util.concurrent.TimeUnit

object DateTimeFormatters {

    private val bengaliDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    private val bengaliMonths = arrayOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    )
    private val englishMonths = arrayOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    private val bengaliShortMonths = arrayOf(
        "জানু", "ফেব্রু", "মার্চ", "এপ্রি", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টে", "অক্টো", "নভে", "ডিসে"
    )
    private val englishShortMonths = arrayOf(
        "JAN", "FEB", "MAR", "APR", "MAY", "JUN",
        "JUL", "AUG", "SEP", "OCT", "NOV", "DEC"
    )

    private val bengaliWeekdays = arrayOf(
        "রবিবার", "সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার", "শনিবার"
    )
    private val englishWeekdays = arrayOf(
        "Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"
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

    fun toBengaliNumber(number: Int): String = toBengaliDigits(number.toString())

    fun formatNumber(number: Int, language: AppLanguage = AppLanguage.BN): String =
        if (language == AppLanguage.EN) number.toString() else toBengaliNumber(number)

    fun toAsciiDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val idx = bengaliDigits.indexOf(ch)
            if (idx >= 0) sb.append(('0'.code + idx).toChar()) else sb.append(ch)
        }
        return sb.toString()
    }

    fun formatDate(
        year: Int,
        month: Int,
        dayOfMonth: Int,
        language: AppLanguage = AppLanguage.BN
    ): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, (month - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
        }
        val dayIdx = (cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)
        val monthIdx = (month - 1).coerceIn(0, 11)
        return if (language == AppLanguage.EN) {
            "${englishWeekdays[dayIdx]}, $dayOfMonth ${englishMonths[monthIdx]} $year"
        } else {
            "${bengaliWeekdays[dayIdx]}, ${toBengaliNumber(dayOfMonth)} ${bengaliMonths[monthIdx]} ${toBengaliNumber(year)}"
        }
    }

    fun formatDateBengali(year: Int, month: Int, dayOfMonth: Int): String =
        formatDate(year, month, dayOfMonth, AppLanguage.BN)

    fun formatShortMonth(month: Int, language: AppLanguage = AppLanguage.BN): String {
        val idx = (month - 1).coerceIn(0, 11)
        return if (language == AppLanguage.EN) englishShortMonths[idx] else bengaliShortMonths[idx]
    }

    fun formatWeekday(
        year: Int,
        month: Int,
        dayOfMonth: Int,
        language: AppLanguage = AppLanguage.BN
    ): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, (month - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
        }
        val dayIdx = (cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)
        return if (language == AppLanguage.EN) englishWeekdays[dayIdx] else bengaliWeekdays[dayIdx]
    }

    fun formatTime(
        hour24: Int,
        minute: Int,
        language: AppLanguage = AppLanguage.BN
    ): String {
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        val minStr = minute.toString().padStart(2, '0')
        return if (language == AppLanguage.EN) {
            val amPm = if (hour24 < 12) "AM" else "PM"
            "$hour12:$minStr $amPm"
        } else {
            val period = when (hour24) {
                in 4..11 -> "সকাল"
                in 12..15 -> "দুপুর"
                in 16..18 -> "বিকাল"
                in 19..23 -> "রাত"
                else -> "ভোর"
            }
            "$period ${toBengaliDigits("$hour12:$minStr")}"
        }
    }

    fun formatTimeBengali(hour24: Int, minute: Int): String =
        formatTime(hour24, minute, AppLanguage.BN)

    fun formatCountdown(
        examStartMillis: Long,
        language: AppLanguage = AppLanguage.BN,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val diff = examStartMillis - nowMillis
        if (diff <= 0L) {
            return if (language == AppLanguage.EN) "Passed" else "সময় অতিক্রান্ত"
        }
        val todayStart = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val examDayStart = Calendar.getInstance().apply {
            timeInMillis = examStartMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val daysDiff = TimeUnit.MILLISECONDS.toDays(examDayStart - todayStart).toInt()
        val hoursLeft = TimeUnit.MILLISECONDS.toHours(diff).toInt()
        val minutesLeft = TimeUnit.MILLISECONDS.toMinutes(diff).toInt()

        return if (language == AppLanguage.EN) {
            when {
                daysDiff == 0 && hoursLeft > 0 -> "Today (${hoursLeft}h left)"
                daysDiff == 0 -> "Today (${minutesLeft.coerceAtLeast(1)}m left)"
                daysDiff == 1 -> "Exam Tomorrow"
                else -> "$daysDiff days left"
            }
        } else {
            when {
                daysDiff == 0 && hoursLeft > 0 -> "আজকেই (${toBengaliNumber(hoursLeft)} ঘণ্টা বাকি)"
                daysDiff == 0 -> "আজকেই (${toBengaliNumber(minutesLeft.coerceAtLeast(1))} মিনিট বাকি)"
                daysDiff == 1 -> "আগামীকাল পরীক্ষা"
                else -> "${toBengaliNumber(daysDiff)} দিন বাকি"
            }
        }
    }

    fun formatTimestamp(millis: Long, language: AppLanguage = AppLanguage.BN): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        val h = cal.get(Calendar.HOUR_OF_DAY)
        val min = cal.get(Calendar.MINUTE)
        return "${formatDate(y, m, d, language)} • ${formatTime(h, min, language)}"
    }

    fun tomorrowTriple(): Triple<Int, Int, Int> {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
        return Triple(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }
}
