package com.example

import com.example.data.local.ExamEntity
import com.example.data.parser.RoutineParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ExampleUnitTest {

    @Test
    fun routineParser_parsesBengaliAndEnglishFormats() {
        val raw = """
            Date, Time, Subject, Room
            15/12/2026, 10:00 AM, পদার্থবিজ্ঞান ১ম পত্র, PHY-101, রুম ৩০২
            ২০২৬-১২-১৮ | দুপুর ২:৩০ | উচ্চতর গণিত | হল-১
            22 Dec 2026 09:30 AM CSE-301 Algorithms Room 405
        """.trimIndent()

        val parsed = RoutineParser.parseText(raw)
        assertEquals(3, parsed.size)

        val first = parsed[0]
        assertEquals(2026, first.year)
        assertEquals(12, first.month)
        assertEquals(15, first.dayOfMonth)
        assertEquals(10, first.examHour)
        assertEquals(0, first.examMinute)
        assertEquals("PHY-101", first.courseCode)
        assertTrue(first.subjectName.contains("পদার্থবিজ্ঞান"))

        val second = parsed[1]
        assertEquals(2026, second.year)
        assertEquals(12, second.month)
        assertEquals(18, second.dayOfMonth)
        assertEquals(14, second.examHour)
        assertEquals(30, second.examMinute)

        val third = parsed[2]
        assertEquals(2026, third.year)
        assertEquals(12, third.month)
        assertEquals(22, third.dayOfMonth)
        assertEquals(9, third.examHour)
        assertEquals(30, third.examMinute)
        assertEquals("CSE-301", third.courseCode)
    }

    @Test
    fun examEntity_calculatesNightBeforeAndExamMorningTriggersAccurately() {
        val exam = ExamEntity(
            id = 1L,
            subjectName = "গণিত ১ম পত্র",
            year = 2026,
            month = 12,
            dayOfMonth = 20,
            examHour = 10,
            examMinute = 0,
            nightReminderHour = 21,
            nightReminderMinute = 15,
            morningAlarmHour = 6,
            morningAlarmMinute = 30
        )

        val nightCal = Calendar.getInstance().apply {
            timeInMillis = exam.nightReminderTriggerMillis()
        }
        assertEquals(2026, nightCal.get(Calendar.YEAR))
        assertEquals(11, nightCal.get(Calendar.MONTH)) // 0-indexed December
        assertEquals(19, nightCal.get(Calendar.DAY_OF_MONTH)) // Night BEFORE 20th
        assertEquals(21, nightCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(15, nightCal.get(Calendar.MINUTE))

        val morningCal = Calendar.getInstance().apply {
            timeInMillis = exam.morningAlarmTriggerMillis()
        }
        assertEquals(2026, morningCal.get(Calendar.YEAR))
        assertEquals(11, morningCal.get(Calendar.MONTH))
        assertEquals(20, morningCal.get(Calendar.DAY_OF_MONTH)) // Morning OF exam day
        assertEquals(6, morningCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, morningCal.get(Calendar.MINUTE))
    }

    @Test
    fun routineParser_parsesOcrReconstructedTableRows() {
        val ocrRows = """
            1. 15-Dec-2026 | Sunday | 10.00 AM - 01.00 PM | CSE-301 | Data Structures | Room 302
            2. Dec 18, 2026 | Wednesday | 02:30 PM | EEE-201 | Digital Logic Design | Lab-4
        """.trimIndent()

        val parsed = RoutineParser.parseText(ocrRows)
        assertEquals(2, parsed.size)

        assertEquals("Data Structures", parsed[0].subjectName)
        assertEquals("CSE-301", parsed[0].courseCode)
        assertEquals(10, parsed[0].examHour)
        assertEquals(0, parsed[0].examMinute)
        assertEquals("Room 302", parsed[0].roomOrCenter)

        assertEquals("Digital Logic Design", parsed[1].subjectName)
        assertEquals("EEE-201", parsed[1].courseCode)
        assertEquals(14, parsed[1].examHour)
        assertEquals(30, parsed[1].examMinute)
        assertEquals("Lab-4", parsed[1].roomOrCenter)
    }
}
