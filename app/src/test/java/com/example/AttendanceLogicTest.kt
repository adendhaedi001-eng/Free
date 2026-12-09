package com.example

import com.example.data.model.AttendanceCalculator
import com.example.data.model.AttendanceStatus
import com.example.data.model.ClassConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AttendanceLogicTest {

    @Test
    fun sixMonthPeriodAndGradeCalculationMatchesFormula() {
        val cfg = ClassConfig(mulai = "2026-07", bobotH = 100, bobotS = 75, bobotI = 60, bobotA = 0)
        val months = AttendanceCalculator.monthsFor(cfg.mulai)
        assertEquals(6, months.size)
        assertEquals("2026-07", months.first().key)
        assertEquals("2026-12", months.last().key)

        val attendance = mapOf(
            "2026-07-01" to mapOf("s1" to AttendanceStatus.H),
            "2026-07-02" to mapOf("s1" to AttendanceStatus.S),
            "2026-08-01" to mapOf("s1" to AttendanceStatus.H),
        )
        val july = AttendanceCalculator.computeMonthStat("s1", "2026-07", attendance, cfg)
        assertEquals(2, july.totalDays)
        assertEquals(87.5, july.score!!, 0.001)
        assertEquals("87,5", AttendanceCalculator.formatScore(july.score))

        val sep = AttendanceCalculator.computeMonthStat("s1", "2026-09", attendance, cfg)
        assertNull(sep.score)
        assertEquals("-", AttendanceCalculator.formatScore(sep.score))

        val finalScore = AttendanceCalculator.computeFinalScore("s1", months, attendance, cfg)
        assertEquals(93.75, finalScore!!, 0.001)
        assertEquals("A", AttendanceCalculator.computePredicate(finalScore).grade)
    }
}
