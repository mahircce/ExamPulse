package com.example.data.parser

import com.example.util.DateTimeFormatters
import java.util.Calendar
import java.util.Locale

data class ParsedExamDraft(
    val id: Int,
    val subjectName: String,
    val courseCode: String,
    val year: Int,
    val month: Int,
    val dayOfMonth: Int,
    val examHour: Int,
    val examMinute: Int,
    val roomOrCenter: String,
    val selected: Boolean = true
)

/**
 * 100% offline parser that extracts exam routine entries from CSV, TXT, pasted text,
 * or table-reconstructed OCR lines from routine photos.
 * Supports Bengali & English digits, multiple date formats (DD/MM/YYYY, YYYY-MM-DD,
 * 15-Dec-2026, Dec 15, 2026), AM/PM & Bengali time periods, time ranges (10:00 AM - 01:00 PM),
 * optional course codes (e.g., CSE-301), and room/hall details.
 */
object RoutineParser {

    private val monthMap: Map<String, Int> = mapOf(
        "jan" to 1, "january" to 1, "জানু" to 1, "জানুয়ারি" to 1, "জানুয়ারি" to 1,
        "feb" to 2, "february" to 2, "ফেব্রু" to 2, "ফেব্রুয়ারি" to 2, "ফেব্রুয়ারি" to 2,
        "mar" to 3, "march" to 3, "মার্চ" to 3,
        "apr" to 4, "april" to 4, "এপ্রিল" to 4, "এপ্রি" to 4,
        "may" to 5, "মে" to 5,
        "jun" to 6, "june" to 6, "জুন" to 6,
        "jul" to 7, "july" to 7, "জুলাই" to 7,
        "aug" to 8, "august" to 8, "আগস্ট" to 8,
        "sep" to 9, "sept" to 9, "september" to 9, "সেপ্টেম্বর" to 9, "সেপ্টে" to 9,
        "oct" to 10, "october" to 10, "অক্টোবর" to 10, "অক্টো" to 10,
        "nov" to 11, "november" to 11, "নভেম্বর" to 11, "নভে" to 11,
        "dec" to 12, "december" to 12, "ডিসেম্বর" to 12, "ডিসে" to 12
    )

    private val monthPattern =
        "jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|jun(?:e)?|jul(?:y)?|aug(?:ust)?|sep(?:t(?:ember)?)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?|জানুয়ারি|জানুয়ারি|ফেব্রুয়ারি|ফেব্রুয়ারি|মার্চ|এপ্রিল|মে|জুন|জুলাই|আগস্ট|সেপ্টেম্বর|অক্টোবর|নভেম্বর|ডিসেম্বর"

    private val isoDateRegex = Regex("""\b(20\d{2})[-/.](\d{1,2})[-/.](\d{1,2})\b""")
    private val dmyDateRegex = Regex("""\b(\d{1,2})[-/.](\d{1,2})[-/.](20\d{2}|\d{2})\b""")
    private val dMonYRegex = Regex(
        """\b(\d{1,2})[\s\-/.]+($monthPattern)(?:[\s,\-/.]*(20\d{2}|\d{2}))?\b""",
        RegexOption.IGNORE_CASE
    )
    private val monDYRegex = Regex(
        """\b($monthPattern)[\s\-/.]+(\d{1,2})(?:st|nd|rd|th)?(?:[\s,\-/.]+(20\d{2}|\d{2}))?\b""",
        RegexOption.IGNORE_CASE
    )

    // Supports time ranges like "10:00 AM - 01:00 PM" or "10.00AM to 12.30PM"
    private val timeRangeRegex = Regex(
        """(সকাল|দুপুর|বিকাল|রাত|ভোর)?\s*(\d{1,2})[:.](\d{2})\s*(am|pm)?\s*(?:-|–|—|to)\s*\d{1,2}[:.]\d{2}\s*(?:am|pm)?""",
        RegexOption.IGNORE_CASE
    )
    private val singleTimeRegex = Regex(
        """(সকাল|দুপুর|বিকাল|রাত|ভোর)?\s*(\d{1,2})[:.](\d{2})\s*(am|pm)?""",
        RegexOption.IGNORE_CASE
    )

    private val courseCodeRegex = Regex("""\b([A-Z]{2,5}[-\s]?\d{3,4}[A-Z]?)\b""")
    private val roomRegex = Regex(
        """(?:room|hall|building|center|lab|রুম|হল|কক্ষ|ভবন|কেন্দ্র|ল্যাব)\s*[:#-]?\s*([A-Za-z0-9\u0980-\u09FF\-]+)""",
        RegexOption.IGNORE_CASE
    )
    private val weekdayNoiseRegex = Regex(
        """\b(?:sunday|monday|tuesday|wednesday|thursday|friday|saturday|sun|mon|tue|tues|wed|thu|thur|thurs|fri|sat)\b|রবিবার|সোমবার|মঙ্গলবার|বুধবার|বৃহস্পতিবার|শুক্রবার|শনিবার""",
        RegexOption.IGNORE_CASE
    )
    private val serialPrefixRegex = Regex("""^\s*\d{1,2}[.)]\s+""")

    fun parseText(rawText: String): List<ParsedExamDraft> {
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val lines = rawText.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val results = mutableListOf<ParsedExamDraft>()
        var nextDraftId = 1

        for (rawLine in lines) {
            val normalized = DateTimeFormatters.toAsciiDigits(rawLine)
                .replace(serialPrefixRegex, "")
            val lower = normalized.lowercase(Locale.ROOT)
            if ((lower.contains("subject") || lower.contains("course") || lower.contains("বিষয়")) &&
                (lower.contains("date") || lower.contains("তারিখ"))
            ) {
                continue
            }

            val dateMatch = extractDate(normalized, currentYear) ?: continue
            val (year, month, day, dateRawRange) = dateMatch

            var remaining = normalized.removeRange(dateRawRange)

            // Extract start time (preferring time-range match first so end time doesn't pollute subject name)
            var examHour = 10
            var examMinute = 0
            val rangeMatch = timeRangeRegex.find(remaining)
            if (rangeMatch != null) {
                val bnPeriod = rangeMatch.groupValues[1]
                val rawHour = rangeMatch.groupValues[2].toIntOrNull() ?: 10
                val rawMin = rangeMatch.groupValues[3].toIntOrNull() ?: 0
                val amPm = rangeMatch.groupValues[4].lowercase(Locale.ROOT)
                examHour = resolve24Hour(rawHour, amPm, bnPeriod)
                examMinute = rawMin.coerceIn(0, 59)
                remaining = remaining.removeRange(rangeMatch.range)
            } else {
                val timeMatch = singleTimeRegex.find(remaining)
                if (timeMatch != null) {
                    val bnPeriod = timeMatch.groupValues[1]
                    val rawHour = timeMatch.groupValues[2].toIntOrNull() ?: 10
                    val rawMin = timeMatch.groupValues[3].toIntOrNull() ?: 0
                    val amPm = timeMatch.groupValues[4].lowercase(Locale.ROOT)
                    examHour = resolve24Hour(rawHour, amPm, bnPeriod)
                    examMinute = rawMin.coerceIn(0, 59)
                    remaining = remaining.removeRange(timeMatch.range)
                }
            }

            // Remove standalone weekday labels (e.g., Sunday / Mon / রবিবার)
            remaining = remaining.replace(weekdayNoiseRegex, " ")

            // Extract room/hall if labeled
            var room = ""
            val roomMatch = roomRegex.find(remaining)
            if (roomMatch != null) {
                room = roomMatch.value.trim()
                remaining = remaining.removeRange(roomMatch.range)
            }

            // Extract optional course code
            var courseCode = ""
            val codeMatch = courseCodeRegex.find(remaining)
            if (codeMatch != null) {
                courseCode = codeMatch.groupValues[1].trim()
                remaining = remaining.removeRange(codeMatch.range)
            }

            // Split remaining CSV/pipe/tab parts to extract clean subject & optional unlabeled room
            val tokens = remaining
                .split(Regex("""[,|\t;]+"""))
                .map { it.trim(' ', '-', ':', '—', '–', '"', '\'', '(', ')') }
                .filter { it.isNotEmpty() && !it.matches(Regex("""^\d{1,2}$""")) }

            val subject = when {
                tokens.isNotEmpty() -> {
                    if (room.isEmpty() && tokens.size >= 2 && tokens.last().length <= 16) {
                        room = tokens.last()
                        tokens.dropLast(1).joinToString(" - ")
                    } else {
                        tokens.joinToString(" - ")
                    }
                }
                courseCode.isNotEmpty() -> courseCode
                else -> "Exam $nextDraftId"
            }

            results.add(
                ParsedExamDraft(
                    id = nextDraftId++,
                    subjectName = subject.replace(Regex("""\s+"""), " ").trim(),
                    courseCode = courseCode,
                    year = year,
                    month = month,
                    dayOfMonth = day,
                    examHour = examHour,
                    examMinute = examMinute,
                    roomOrCenter = room
                )
            )
        }

        return results.sortedBy { it.year * 10000 + it.month * 100 + it.dayOfMonth }
    }

    private data class DateMatch(
        val year: Int,
        val month: Int,
        val day: Int,
        val range: IntRange
    )

    private fun extractDate(text: String, fallbackYear: Int): DateMatch? {
        isoDateRegex.find(text)?.let { m ->
            val y = m.groupValues[1].toInt()
            val mo = m.groupValues[2].toInt()
            val d = m.groupValues[3].toInt()
            if (isValidDate(y, mo, d)) return DateMatch(y, mo, d, m.range)
        }
        dmyDateRegex.find(text)?.let { m ->
            val p1 = m.groupValues[1].toInt()
            val p2 = m.groupValues[2].toInt()
            val rawY = m.groupValues[3].toInt()
            val y = if (rawY < 100) 2000 + rawY else rawY
            if (isValidDate(y, p2, p1)) {
                return DateMatch(y, p2, p1, m.range)
            } else if (isValidDate(y, p1, p2)) {
                return DateMatch(y, p1, p2, m.range)
            }
        }
        dMonYRegex.find(text)?.let { m ->
            val d = m.groupValues[1].toInt()
            val monthKey = m.groupValues[2].lowercase(Locale.ROOT)
            val mo = monthMap[monthKey] ?: return@let
            val rawY = m.groupValues[3].toIntOrNull()
            val y = when {
                rawY == null -> fallbackYear
                rawY < 100 -> 2000 + rawY
                else -> rawY
            }
            if (isValidDate(y, mo, d)) return DateMatch(y, mo, d, m.range)
        }
        monDYRegex.find(text)?.let { m ->
            val monthKey = m.groupValues[1].lowercase(Locale.ROOT)
            val mo = monthMap[monthKey] ?: return@let
            val d = m.groupValues[2].toInt()
            val rawY = m.groupValues[3].toIntOrNull()
            val y = when {
                rawY == null -> fallbackYear
                rawY < 100 -> 2000 + rawY
                else -> rawY
            }
            if (isValidDate(y, mo, d)) return DateMatch(y, mo, d, m.range)
        }
        return null
    }

    private fun resolve24Hour(hour: Int, amPm: String, bnPeriod: String): Int {
        val h = hour.coerceIn(0, 23)
        return when {
            amPm == "pm" && h in 1..11 -> h + 12
            amPm == "am" && h == 12 -> 0
            (bnPeriod == "দুপুর" || bnPeriod == "বিকাল" || bnPeriod == "রাত") && h in 1..11 -> h + 12
            bnPeriod == "ভোর" && h == 12 -> 0
            else -> h
        }
    }

    private fun isValidDate(year: Int, month: Int, day: Int): Boolean {
        if (year !in 2020..2100 || month !in 1..12 || day !in 1..31) return false
        val cal = Calendar.getInstance().apply {
            isLenient = false
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
        }
        return try {
            cal.time
            true
        } catch (_: Exception) {
            false
        }
    }

    fun sampleRoutineText(): String {
        val cal = Calendar.getInstance()
        fun futureDate(daysAhead: Int): String {
            val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, daysAhead) }
            val d = c.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
            val m = (c.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
            val y = c.get(Calendar.YEAR)
            return "$d/$m/$y"
        }
        return """
            ${futureDate(2)}, 10:00 AM, বাংলা ১ম পত্র, রুম ৩০২
            ${futureDate(5)}, 10:00 AM, পদার্থবিজ্ঞান ১ম পত্র, PHY-101, ভবন-২
            ${futureDate(8)}, 02:00 PM, উচ্চতর গণিত, MAT-102, হল-১
            ${futureDate(11)}, 10:00 AM, তথ্য ও যোগাযোগ প্রযুক্তি, ICT-105, ল্যাব-৩
        """.trimIndent()
    }
}
