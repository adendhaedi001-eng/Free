package com.example.data.model

enum class AttendanceStatus(
    val code: String,
    val label: String,
    val defaultWeight: Int,
) {
    H("H", "Hadir", 100),
    S("S", "Sakit", 75),
    I("I", "Izin", 60),
    A("A", "Alpa", 0);

    companion object {
        fun fromCode(code: String?): AttendanceStatus? =
            entries.firstOrNull { it.code == code }
    }
}
