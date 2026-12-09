package com.example.data.model

data class ClassConfig(
    val sekolah: String = "Nama Sekolah",
    val kelas: String = "Kelas 1",
    val tahun: String = "2026/2027",
    val wali: String = "",
    val mulai: String = "2026-07",
    val bobotH: Int = 100,
    val bobotS: Int = 75,
    val bobotI: Int = 60,
    val bobotA: Int = 0,
) {
    fun weightOf(status: AttendanceStatus): Int = when (status) {
        AttendanceStatus.H -> bobotH
        AttendanceStatus.S -> bobotS
        AttendanceStatus.I -> bobotI
        AttendanceStatus.A -> bobotA
    }
}

data class Student(
    val id: String,
    val nama: String,
    val nis: String = "",
    val sortOrder: Int = 0,
)
