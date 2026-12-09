package com.example.data.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToLong

data class MonthInfo(
    val key: String,
    val shortLabel: String,
    val longLabel: String,
)

data class MonthStat(
    val h: Int = 0,
    val s: Int = 0,
    val i: Int = 0,
    val a: Int = 0,
    val totalDays: Int = 0,
    val score: Double? = null,
)

data class PredicateResult(
    val grade: String,
    val description: String,
)

object AttendanceCalculator {
    private val idLocale = Locale("id", "ID")
    private val shortMonthsId = listOf(
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
        "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    )
    private val longMonthsId = listOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )
    private val dayNamesId = mapOf(
        Calendar.SUNDAY to "Minggu",
        Calendar.MONDAY to "Senin",
        Calendar.TUESDAY to "Selasa",
        Calendar.WEDNESDAY to "Rabu",
        Calendar.THURSDAY to "Kamis",
        Calendar.FRIDAY to "Jumat",
        Calendar.SATURDAY to "Sabtu",
    )

    fun todayIso(): String {
        val cal = Calendar.getInstance()
        return "%04d-%02d-%02d".format(
            Locale.US,
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun nowIsoTimestamp(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date())
    }

    fun shiftIsoDate(isoDate: String, days: Int): String {
        val cal = parseIsoToUtcCalendar(isoDate)
        cal.add(Calendar.DAY_OF_MONTH, days)
        return "%04d-%02d-%02d".format(
            Locale.US,
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun isoDateToUtcMillis(isoDate: String): Long =
        parseIsoToUtcCalendar(isoDate).timeInMillis

    fun utcMillisToIsoDate(millis: Long): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.timeInMillis = millis
        return "%04d-%02d-%02d".format(
            Locale.US,
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    private fun parseIsoToUtcCalendar(isoDate: String): Calendar {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        val parts = isoDate.split("-")
        if (parts.size == 3) {
            val y = parts[0].toIntOrNull()
            val m = parts[1].toIntOrNull()
            val d = parts[2].toIntOrNull()
            if (y != null && m != null && d != null && m in 1..12 && d in 1..31) {
                cal.set(y, m - 1, d, 0, 0, 0)
                cal.set(Calendar.MILLISECOND, 0)
                return cal
            }
        }
        val local = Calendar.getInstance()
        cal.set(
            local.get(Calendar.YEAR),
            local.get(Calendar.MONTH),
            local.get(Calendar.DAY_OF_MONTH),
            0,
            0,
            0,
        )
        cal.set(Calendar.MILLISECOND, 0)
        return cal
    }

    fun parseYearMonthPair(mulai: String): Pair<Int, Int> {
        val parts = mulai.split("-")
        if (parts.size == 2) {
            val year = parts[0].toIntOrNull()
            val month = parts[1].toIntOrNull()
            if (year != null && month != null && month in 1..12) {
                return year to month
            }
        }
        return 2026 to 7
    }

    fun monthsFor(mulai: String): List<MonthInfo> {
        val (startYear, startMonth) = parseYearMonthPair(mulai)
        val cal = Calendar.getInstance().apply {
            set(startYear, startMonth - 1, 1, 0, 0, 0)
        }
        return (0 until 6).map { offset ->
            val iter = cal.clone() as Calendar
            iter.add(Calendar.MONTH, offset)
            val year = iter.get(Calendar.YEAR)
            val monthIndex = iter.get(Calendar.MONTH)
            val key = "%04d-%02d".format(Locale.US, year, monthIndex + 1)
            val shortM = shortMonthsId[monthIndex]
            val longM = longMonthsId[monthIndex]
            val yy = "%02d".format(Locale.US, year % 100)
            MonthInfo(
                key = key,
                shortLabel = "$shortM $yy",
                longLabel = "$longM $year",
            )
        }
    }

    fun monthName(monthValue: Int): String =
        longMonthsId.getOrElse(monthValue - 1) { "Januari" }

    fun computeMonthStat(
        studentId: String,
        yearMonthKey: String,
        attendanceByDate: Map<String, Map<String, AttendanceStatus>>,
        config: ClassConfig,
    ): MonthStat {
        var h = 0
        var s = 0
        var i = 0
        var a = 0
        var n = 0
        var totalScore = 0
        for ((date, dayMap) in attendanceByDate) {
            if (date.startsWith(yearMonthKey)) {
                val status = dayMap[studentId] ?: continue
                when (status) {
                    AttendanceStatus.H -> h++
                    AttendanceStatus.S -> s++
                    AttendanceStatus.I -> i++
                    AttendanceStatus.A -> a++
                }
                n++
                totalScore += config.weightOf(status)
            }
        }
        val score = if (n > 0) totalScore.toDouble() / n else null
        return MonthStat(h = h, s = s, i = i, a = a, totalDays = n, score = score)
    }

    fun computeFinalScore(
        studentId: String,
        months: List<MonthInfo>,
        attendanceByDate: Map<String, Map<String, AttendanceStatus>>,
        config: ClassConfig,
    ): Double? {
        val validScores = months.mapNotNull { month ->
            computeMonthStat(studentId, month.key, attendanceByDate, config).score
        }
        return if (validScores.isNotEmpty()) validScores.average() else null
    }

    fun computePredicate(score: Double?): PredicateResult {
        if (score == null) return PredicateResult("-", "Belum ada data")
        return when {
            score >= 90.0 -> PredicateResult("A", "Sangat baik")
            score >= 80.0 -> PredicateResult("B", "Baik")
            score >= 70.0 -> PredicateResult("C", "Cukup")
            else -> PredicateResult("D", "Perlu pembinaan")
        }
    }

    fun formatScore(value: Double?): String {
        if (value == null || !value.isFinite()) return "-"
        val roundedTenths = (value * 10.0).roundToLong()
        val whole = roundedTenths / 10L
        val frac = abs(roundedTenths % 10L)
        return if (frac == 0L) {
            whole.toString()
        } else {
            "$whole,$frac"
        }
    }

    fun formatDateIndonesia(isoDate: String): String {
        val parts = isoDate.split("-")
        if (parts.size != 3) return isoDate
        val y = parts[0].toIntOrNull() ?: return isoDate
        val m = parts[1].toIntOrNull() ?: return isoDate
        val d = parts[2].toIntOrNull() ?: return isoDate
        if (m !in 1..12 || d !in 1..31) return isoDate
        val cal = Calendar.getInstance(idLocale).apply {
            set(y, m - 1, d)
        }
        val dayName = dayNamesId[cal.get(Calendar.DAY_OF_WEEK)] ?: ""
        val monthShort = shortMonthsId[m - 1]
        return "$dayName, $d $monthShort $y"
    }
}
