package com.example.data.repository

import com.example.data.local.AttendanceDao
import com.example.data.local.AttendanceEntity
import com.example.data.local.ClassConfigEntity
import com.example.data.local.StudentEntity
import com.example.data.model.AttendanceStatus
import com.example.data.model.ClassConfig
import com.example.data.model.ConflictMode
import com.example.data.model.DataExchange
import com.example.data.model.ImportPayload
import com.example.data.model.MergePlan
import com.example.data.model.Student
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class AttendanceRepository(
    private val dao: AttendanceDao,
) {
    val configFlow: Flow<ClassConfig> = dao.observeConfig().map { entity ->
        entity?.toDomain() ?: ClassConfig()
    }

    val studentsFlow: Flow<List<Student>> = dao.observeStudents().map { list ->
        list.map { it.toDomain() }
    }

    val attendanceFlow: Flow<Map<String, Map<String, AttendanceStatus>>> =
        dao.observeAllAttendance().map { entries ->
            val result = mutableMapOf<String, MutableMap<String, AttendanceStatus>>()
            for (entry in entries) {
                val status = entry.status() ?: continue
                val dayMap = result.getOrPut(entry.date) { mutableMapOf() }
                dayMap[entry.studentId] = status
            }
            result
        }

    suspend fun ensureDefaultConfig() {
        if (dao.getConfigOnce() == null) {
            dao.upsertConfig(ClassConfigEntity.fromDomain(ClassConfig()))
        }
    }

    suspend fun saveConfig(config: ClassConfig) {
        dao.upsertConfig(ClassConfigEntity.fromDomain(config))
    }

    suspend fun addStudent(nama: String, nis: String) {
        val cleanName = nama.trim().take(80)
        if (cleanName.isEmpty()) return
        val cleanNis = nis.trim().take(30)
        val nextSort = dao.getMaxStudentSortOrder() + 1
        val newStudent = StudentEntity(
            id = "s" + System.currentTimeMillis() + UUID.randomUUID().toString().take(4),
            nama = cleanName,
            nis = cleanNis,
            sortOrder = nextSort,
        )
        dao.insertStudent(newStudent)
    }

    suspend fun deleteStudent(studentId: String) {
        dao.deleteStudentAndAttendance(studentId)
    }

    suspend fun toggleAttendance(
        date: String,
        studentId: String,
        status: AttendanceStatus,
        currentStatus: AttendanceStatus?,
    ) {
        if (currentStatus == status) {
            dao.deleteAttendance(date, studentId)
        } else {
            dao.upsertAttendance(
                AttendanceEntity(
                    date = date,
                    studentId = studentId,
                    statusCode = status.code,
                )
            )
        }
    }

    suspend fun markUnfilledPresent(
        date: String,
        students: List<Student>,
        currentDayMap: Map<String, AttendanceStatus>,
    ) {
        val toInsert = students.mapNotNull { student ->
            if (currentDayMap[student.id] == null) {
                AttendanceEntity(
                    date = date,
                    studentId = student.id,
                    statusCode = AttendanceStatus.H.code,
                )
            } else {
                null
            }
        }
        if (toInsert.isNotEmpty()) {
            dao.upsertAttendances(toInsert)
        }
    }

    suspend fun mergeImport(
        payload: ImportPayload,
        plan: MergePlan,
        localAttendance: Map<String, Map<String, AttendanceStatus>>,
        mode: ConflictMode,
    ) {
        val toUpsert = mutableListOf<AttendanceEntity>()
        for ((date, dayMap) in payload.attendance) {
            for ((incomingSid, incomingStatus) in dayMap) {
                val localSid = plan.studentIdMap[incomingSid] ?: continue
                val current = localAttendance[date]?.get(localSid)
                if (current == null || (current != incomingStatus && mode == ConflictMode.THEIRS)) {
                    toUpsert.add(
                        AttendanceEntity(
                            date = date,
                            studentId = localSid,
                            statusCode = incomingStatus.code,
                        )
                    )
                }
            }
        }
        dao.applyMerge(
            newStudents = plan.newStudents.map { StudentEntity.fromDomain(it) },
            nisUpdates = plan.nisUpdates,
            attendanceToUpsert = toUpsert,
        )
    }

    suspend fun replaceAll(payload: ImportPayload) {
        val config = payload.cfg ?: ClassConfig()
        val entities = payload.students.mapIndexed { idx, student ->
            StudentEntity.fromDomain(student.copy(sortOrder = idx))
        }
        val attendanceEntities = buildList {
            for ((date, dayMap) in payload.attendance) {
                for ((sid, status) in dayMap) {
                    add(
                        AttendanceEntity(
                            date = date,
                            studentId = sid,
                            statusCode = status.code,
                        )
                    )
                }
            }
        }
        dao.replaceAllData(
            config = ClassConfigEntity.fromDomain(config),
            students = entities,
            attendance = attendanceEntities,
        )
    }

    fun exportJson(
        config: ClassConfig,
        students: List<Student>,
        attendance: Map<String, Map<String, AttendanceStatus>>,
    ): String = DataExchange.exportToJson(config, students, attendance)
}
