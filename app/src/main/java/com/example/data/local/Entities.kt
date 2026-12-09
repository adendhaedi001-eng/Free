package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.AttendanceStatus
import com.example.data.model.ClassConfig
import com.example.data.model.Student

@Entity(tableName = "class_config")
data class ClassConfigEntity(
    @PrimaryKey val id: Int = 1,
    val sekolah: String,
    val kelas: String,
    val tahun: String,
    val wali: String,
    val mulai: String,
    val bobotH: Int,
    val bobotS: Int,
    val bobotI: Int,
    val bobotA: Int,
) {
    fun toDomain() = ClassConfig(
        sekolah = sekolah,
        kelas = kelas,
        tahun = tahun,
        wali = wali,
        mulai = mulai,
        bobotH = bobotH,
        bobotS = bobotS,
        bobotI = bobotI,
        bobotA = bobotA,
    )

    companion object {
        fun fromDomain(cfg: ClassConfig) = ClassConfigEntity(
            id = 1,
            sekolah = cfg.sekolah,
            kelas = cfg.kelas,
            tahun = cfg.tahun,
            wali = cfg.wali,
            mulai = cfg.mulai,
            bobotH = cfg.bobotH,
            bobotS = cfg.bobotS,
            bobotI = cfg.bobotI,
            bobotA = cfg.bobotA,
        )
    }
}

@Entity(tableName = "students")
data class StudentEntity(
    @PrimaryKey val id: String,
    val nama: String,
    val nis: String,
    val sortOrder: Int,
) {
    fun toDomain() = Student(
        id = id,
        nama = nama,
        nis = nis,
        sortOrder = sortOrder,
    )

    companion object {
        fun fromDomain(student: Student) = StudentEntity(
            id = student.id,
            nama = student.nama,
            nis = student.nis,
            sortOrder = student.sortOrder,
        )
    }
}

@Entity(
    tableName = "attendance",
    primaryKeys = ["date", "studentId"],
    indices = [Index(value = ["studentId"])],
)
data class AttendanceEntity(
    val date: String,
    val studentId: String,
    val statusCode: String,
) {
    fun status(): AttendanceStatus? = AttendanceStatus.fromCode(statusCode)
}
