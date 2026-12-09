package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class ConflictMode {
    MINE,
    THEIRS,
}

data class ImportPayload(
    val dari: String,
    val cfg: ClassConfig?,
    val students: List<Student>,
    val attendance: Map<String, Map<String, AttendanceStatus>>,
)

data class MergePlan(
    val sourceFileStudentCount: Int,
    val newStudentsCount: Int,
    val newAttendanceCount: Int,
    val sameAttendanceCount: Int,
    val conflictCount: Int,
    val studentIdMap: Map<String, String>,
    val newStudents: List<Student>,
    val nisUpdates: Map<String, String>,
)

object DataExchange {
    private val validStudentIdRegex = Regex("^[\\w-]{1,40}$")
    private val validDateRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")
    private val validMonthRegex = Regex("^\\d{4}-\\d{2}$")

    fun exportToJson(
        config: ClassConfig,
        students: List<Student>,
        attendance: Map<String, Map<String, AttendanceStatus>>,
    ): String {
        val root = JSONObject()
        root.put("app", "absensi-raport")
        root.put("v", 1)
        root.put("dari", config.wali.ifBlank { config.kelas })
        root.put("waktu", AttendanceCalculator.nowIsoTimestamp())

        val cfgJson = JSONObject().apply {
            put("sekolah", config.sekolah)
            put("kelas", config.kelas)
            put("tahun", config.tahun)
            put("wali", config.wali)
            put("mulai", config.mulai)
            put("bobot", JSONObject().apply {
                put("H", config.bobotH)
                put("S", config.bobotS)
                put("I", config.bobotI)
                put("A", config.bobotA)
            })
        }
        root.put("cfg", cfgJson)

        val siswaArr = JSONArray()
        students.forEach { s ->
            siswaArr.put(JSONObject().apply {
                put("id", s.id)
                put("nama", s.nama)
                put("nis", s.nis)
            })
        }
        root.put("siswa", siswaArr)

        val absenObj = JSONObject()
        attendance.keys.sorted().forEach { date ->
            val dayMap = attendance[date].orEmpty()
            if (dayMap.isNotEmpty()) {
                val dayObj = JSONObject()
                dayMap.forEach { (sid, status) ->
                    dayObj.put(sid, status.code)
                }
                absenObj.put(date, dayObj)
            }
        }
        root.put("absen", absenObj)

        return root.toString()
    }

    fun exportFilename(config: ClassConfig, isoDate: String): String {
        val safeClass = config.kelas.ifBlank { "kelas" }
            .replace(Regex("[^a-zA-Z0-9]+"), "-")
            .trim('-')
            .ifBlank { "kelas" }
        return "absensi-$safeClass-$isoDate.json"
    }

    fun parseImportJson(raw: String): Result<ImportPayload> {
        return try {
            val root = JSONObject(raw.trim())
            if (root.optString("app") != "absensi-raport") {
                return Result.failure(IllegalArgumentException("Isi bukan data absensi yang valid."))
            }
            val siswaArr = root.optJSONArray("siswa")
                ?: return Result.failure(IllegalArgumentException("Isi bukan data absensi yang valid."))
            val absenObj = root.optJSONObject("absen")
                ?: return Result.failure(IllegalArgumentException("Isi bukan data absensi yang valid."))

            val validStudents = mutableListOf<Student>()
            val validIds = HashSet<String>()
            for (i in 0 until siswaArr.length()) {
                val item = siswaArr.optJSONObject(i) ?: continue
                val id = item.optString("id")
                val nama = item.optString("nama").trim()
                if (id.isEmpty() || id == "__proto__" || !validStudentIdRegex.matches(id) || nama.isEmpty()) {
                    continue
                }
                val nis = item.optString("nis", "").take(30)
                if (validIds.add(id)) {
                    validStudents.add(
                        Student(
                            id = id,
                            nama = nama.take(80),
                            nis = nis,
                            sortOrder = validStudents.size,
                        )
                    )
                }
            }

            val parsedAttendance = mutableMapOf<String, MutableMap<String, AttendanceStatus>>()
            val dateKeys = absenObj.keys()
            while (dateKeys.hasNext()) {
                val date = dateKeys.next()
                if (!validDateRegex.matches(date)) continue
                val dayObj = absenObj.optJSONObject(date) ?: continue
                val sidKeys = dayObj.keys()
                while (sidKeys.hasNext()) {
                    val sid = sidKeys.next()
                    if (sid !in validIds) continue
                    val status = AttendanceStatus.fromCode(dayObj.optString(sid)) ?: continue
                    val dayMap = parsedAttendance.getOrPut(date) { mutableMapOf() }
                    dayMap[sid] = status
                }
            }

            val cfgObj = root.optJSONObject("cfg")
            val parsedCfg = cfgObj?.let { c ->
                val def = ClassConfig()
                val rawMulai = c.optString("mulai", def.mulai)
                val mulai = if (validMonthRegex.matches(rawMulai)) rawMulai else def.mulai
                val bobotObj = c.optJSONObject("bobot")
                ClassConfig(
                    sekolah = c.optString("sekolah").take(80).ifBlank { def.sekolah },
                    kelas = c.optString("kelas").take(80).ifBlank { def.kelas },
                    tahun = c.optString("tahun").take(80).ifBlank { def.tahun },
                    wali = c.optString("wali").take(80),
                    mulai = mulai,
                    bobotH = (bobotObj?.optDouble("H", def.bobotH.toDouble()) ?: def.bobotH.toDouble())
                        .let { if (it.isFinite()) it.toInt().coerceIn(0, 100) else def.bobotH },
                    bobotS = (bobotObj?.optDouble("S", def.bobotS.toDouble()) ?: def.bobotS.toDouble())
                        .let { if (it.isFinite()) it.toInt().coerceIn(0, 100) else def.bobotS },
                    bobotI = (bobotObj?.optDouble("I", def.bobotI.toDouble()) ?: def.bobotI.toDouble())
                        .let { if (it.isFinite()) it.toInt().coerceIn(0, 100) else def.bobotI },
                    bobotA = (bobotObj?.optDouble("A", def.bobotA.toDouble()) ?: def.bobotA.toDouble())
                        .let { if (it.isFinite()) it.toInt().coerceIn(0, 100) else def.bobotA },
                )
            }

            Result.success(
                ImportPayload(
                    dari = root.optString("dari", "").take(60),
                    cfg = parsedCfg,
                    students = validStudents,
                    attendance = parsedAttendance,
                )
            )
        } catch (_: Exception) {
            Result.failure(IllegalArgumentException("Isi bukan data absensi yang valid."))
        }
    }

    private fun normalize(text: String?): String = text.orEmpty().trim().lowercase()

    fun findMatchingLocalStudent(incoming: Student, localStudents: List<Student>): Student? {
        val incNis = normalize(incoming.nis)
        if (incNis.isNotEmpty()) {
            localStudents.firstOrNull { normalize(it.nis) == incNis }?.let { return it }
        }
        val incNama = normalize(incoming.nama)
        return localStudents.firstOrNull { local ->
            normalize(local.nama) == incNama && (normalize(local.nis).isEmpty() || incNis.isEmpty())
        }
    }

    fun buildMergePlan(
        localStudents: List<Student>,
        localAttendance: Map<String, Map<String, AttendanceStatus>>,
        payload: ImportPayload,
    ): MergePlan {
        val studentIdMap = mutableMapOf<String, String>()
        val newStudents = mutableListOf<Student>()
        val nisUpdates = mutableMapOf<String, String>()
        val matchedIdsSoFar = localStudents.toMutableList()
        var nextSortOrder = (localStudents.maxOfOrNull { it.sortOrder } ?: -1) + 1

        for (incoming in payload.students) {
            val match = findMatchingLocalStudent(incoming, matchedIdsSoFar)
            if (match != null) {
                studentIdMap[incoming.id] = match.id
                if (normalize(match.nis).isEmpty() && incoming.nis.isNotBlank()) {
                    nisUpdates[match.id] = incoming.nis
                }
            } else {
                val newId = "s" + System.currentTimeMillis() + UUID.randomUUID().toString().take(5)
                val created = Student(
                    id = newId,
                    nama = incoming.nama,
                    nis = incoming.nis,
                    sortOrder = nextSortOrder++,
                )
                studentIdMap[incoming.id] = newId
                newStudents.add(created)
                matchedIdsSoFar.add(created)
            }
        }

        var tambah = 0
        var sama = 0
        var bentrok = 0
        for ((date, dayMap) in payload.attendance) {
            for ((incomingSid, incomingStatus) in dayMap) {
                val localSid = studentIdMap[incomingSid] ?: continue
                val current = localAttendance[date]?.get(localSid)
                when {
                    current == null -> tambah++
                    current == incomingStatus -> sama++
                    else -> bentrok++
                }
            }
        }

        return MergePlan(
            sourceFileStudentCount = payload.students.size,
            newStudentsCount = newStudents.size,
            newAttendanceCount = tambah,
            sameAttendanceCount = sama,
            conflictCount = bentrok,
            studentIdMap = studentIdMap,
            newStudents = newStudents,
            nisUpdates = nisUpdates,
        )
    }
}
