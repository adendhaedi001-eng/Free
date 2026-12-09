package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface AttendanceDao {
    @Query("SELECT * FROM class_config WHERE id = 1")
    fun observeConfig(): Flow<ClassConfigEntity?>

    @Query("SELECT * FROM class_config WHERE id = 1")
    suspend fun getConfigOnce(): ClassConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConfig(config: ClassConfigEntity)

    @Query("SELECT * FROM students ORDER BY sortOrder ASC, nama ASC")
    fun observeStudents(): Flow<List<StudentEntity>>

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM students")
    suspend fun getMaxStudentSortOrder(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudent(student: StudentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudents(students: List<StudentEntity>)

    @Query("UPDATE students SET nis = :nis WHERE id = :studentId")
    suspend fun updateStudentNis(studentId: String, nis: String)

    @Query("DELETE FROM students WHERE id = :studentId")
    suspend fun deleteStudentById(studentId: String)

    @Query("SELECT * FROM attendance")
    fun observeAllAttendance(): Flow<List<AttendanceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttendance(record: AttendanceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttendances(records: List<AttendanceEntity>)

    @Query("DELETE FROM attendance WHERE date = :date AND studentId = :studentId")
    suspend fun deleteAttendance(date: String, studentId: String)

    @Query("DELETE FROM attendance WHERE studentId = :studentId")
    suspend fun deleteAttendanceForStudent(studentId: String)

    @Query("DELETE FROM students")
    suspend fun deleteAllStudents()

    @Query("DELETE FROM attendance")
    suspend fun deleteAllAttendance()

    @Transaction
    suspend fun deleteStudentAndAttendance(studentId: String) {
        deleteAttendanceForStudent(studentId)
        deleteStudentById(studentId)
    }

    @Transaction
    suspend fun applyMerge(
        newStudents: List<StudentEntity>,
        nisUpdates: Map<String, String>,
        attendanceToUpsert: List<AttendanceEntity>,
    ) {
        if (newStudents.isNotEmpty()) {
            insertStudents(newStudents)
        }
        nisUpdates.forEach { (id, nis) ->
            updateStudentNis(id, nis)
        }
        if (attendanceToUpsert.isNotEmpty()) {
            upsertAttendances(attendanceToUpsert)
        }
    }

    @Transaction
    suspend fun replaceAllData(
        config: ClassConfigEntity,
        students: List<StudentEntity>,
        attendance: List<AttendanceEntity>,
    ) {
        deleteAllAttendance()
        deleteAllStudents()
        upsertConfig(config)
        if (students.isNotEmpty()) {
            insertStudents(students)
        }
        if (attendance.isNotEmpty()) {
            upsertAttendances(attendance)
        }
    }
}
