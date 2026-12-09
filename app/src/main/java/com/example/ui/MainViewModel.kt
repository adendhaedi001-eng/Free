package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.AttendanceCalculator
import com.example.data.model.AttendanceStatus
import com.example.data.model.ClassConfig
import com.example.data.model.ConflictMode
import com.example.data.model.DataExchange
import com.example.data.model.ImportPayload
import com.example.data.model.MergePlan
import com.example.data.model.MonthInfo
import com.example.data.model.Student
import com.example.data.repository.AttendanceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab {
    ABSEN,
    NILAI,
    RAPORT,
    DATA,
    ATUR,
}

data class TransientUiState(
    val currentTab: AppTab? = null,
    val selectedDate: String = AttendanceCalculator.todayIso(),
    val selectedReportStudentId: String? = null,
    val armedDeleteStudentId: String? = null,
    val pendingImport: ImportPayload? = null,
    val pendingMergePlan: MergePlan? = null,
    val conflictMode: ConflictMode = ConflictMode.MINE,
    val armedReplaceAll: Boolean = false,
    val exportedJson: String = "",
    val dataStatusMessage: String? = null,
)

data class AppUiState(
    val isLoading: Boolean = true,
    val currentTab: AppTab = AppTab.ATUR,
    val config: ClassConfig = ClassConfig(),
    val months: List<MonthInfo> = AttendanceCalculator.monthsFor(ClassConfig().mulai),
    val students: List<Student> = emptyList(),
    val attendance: Map<String, Map<String, AttendanceStatus>> = emptyMap(),
    val selectedDate: String = AttendanceCalculator.todayIso(),
    val selectedReportStudentId: String? = null,
    val armedDeleteStudentId: String? = null,
    val pendingImport: ImportPayload? = null,
    val pendingMergePlan: MergePlan? = null,
    val conflictMode: ConflictMode = ConflictMode.MINE,
    val armedReplaceAll: Boolean = false,
    val exportedJson: String = "",
    val dataStatusMessage: String? = null,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: AttendanceRepository = AttendanceRepository(
        AppDatabase.getInstance(application).attendanceDao()
    )

    private val transient = MutableStateFlow(TransientUiState())

    init {
        viewModelScope.launch {
            repository.ensureDefaultConfig()
            val initialStudents = repository.studentsFlow.first()
            transient.update { state ->
                if (state.currentTab == null) {
                    state.copy(currentTab = if (initialStudents.isNotEmpty()) AppTab.ABSEN else AppTab.ATUR)
                } else {
                    state
                }
            }
        }
    }

    val uiState: StateFlow<AppUiState> = combine(
        repository.configFlow,
        repository.studentsFlow,
        repository.attendanceFlow,
        transient,
    ) { config, students, attendance, ui ->
        val resolvedTab = ui.currentTab ?: if (students.isNotEmpty()) AppTab.ABSEN else AppTab.ATUR
        val resolvedReportId = ui.selectedReportStudentId?.takeIf { id ->
            students.any { it.id == id }
        } ?: students.firstOrNull()?.id

        AppUiState(
            isLoading = ui.currentTab == null,
            currentTab = resolvedTab,
            config = config,
            months = AttendanceCalculator.monthsFor(config.mulai),
            students = students,
            attendance = attendance,
            selectedDate = ui.selectedDate,
            selectedReportStudentId = resolvedReportId,
            armedDeleteStudentId = ui.armedDeleteStudentId,
            pendingImport = ui.pendingImport,
            pendingMergePlan = ui.pendingMergePlan,
            conflictMode = ui.conflictMode,
            armedReplaceAll = ui.armedReplaceAll,
            exportedJson = ui.exportedJson,
            dataStatusMessage = ui.dataStatusMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppUiState(),
    )

    fun selectTab(tab: AppTab) {
        transient.update {
            it.copy(
                currentTab = tab,
                armedDeleteStudentId = null,
                armedReplaceAll = false,
                dataStatusMessage = null,
            )
        }
    }

    fun setDate(isoDate: String) {
        if (isoDate.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) {
            transient.update { it.copy(selectedDate = isoDate) }
        }
    }

    fun shiftDate(days: Long) {
        val shifted = AttendanceCalculator.shiftIsoDate(transient.value.selectedDate, days.toInt())
        transient.update { it.copy(selectedDate = shifted) }
    }

    fun toggleAttendance(studentId: String, status: AttendanceStatus) {
        val date = uiState.value.selectedDate
        val current = uiState.value.attendance[date]?.get(studentId)
        viewModelScope.launch {
            repository.toggleAttendance(date, studentId, status, current)
        }
    }

    fun markUnfilledPresent() {
        val state = uiState.value
        val dayMap = state.attendance[state.selectedDate].orEmpty()
        viewModelScope.launch {
            repository.markUnfilledPresent(state.selectedDate, state.students, dayMap)
        }
    }

    fun selectReportStudent(studentId: String) {
        transient.update { it.copy(selectedReportStudentId = studentId) }
    }

    fun updateConfig(transform: (ClassConfig) -> ClassConfig) {
        val updated = transform(uiState.value.config)
        viewModelScope.launch {
            repository.saveConfig(updated)
        }
    }

    fun addStudent(nama: String, nis: String) {
        if (nama.isBlank()) return
        viewModelScope.launch {
            repository.addStudent(nama, nis)
        }
    }

    fun onDeleteStudentClick(studentId: String) {
        val armed = transient.value.armedDeleteStudentId
        if (armed != studentId) {
            transient.update { it.copy(armedDeleteStudentId = studentId) }
            return
        }
        transient.update { it.copy(armedDeleteStudentId = null) }
        viewModelScope.launch {
            repository.deleteStudent(studentId)
        }
    }

    fun prepareExportJson(): String {
        val state = uiState.value
        val json = repository.exportJson(state.config, state.students, state.attendance)
        transient.update { it.copy(exportedJson = json, dataStatusMessage = null) }
        return json
    }

    fun exportFilename(): String {
        val state = uiState.value
        return DataExchange.exportFilename(state.config, AttendanceCalculator.todayIso())
    }

    fun setDataStatusMessage(message: String?) {
        transient.update { it.copy(dataStatusMessage = message) }
    }

    fun loadImportText(rawText: String) {
        val result = DataExchange.parseImportJson(rawText)
        result.fold(
            onSuccess = { payload ->
                val state = uiState.value
                val plan = DataExchange.buildMergePlan(
                    localStudents = state.students,
                    localAttendance = state.attendance,
                    payload = payload,
                )
                transient.update {
                    it.copy(
                        pendingImport = payload,
                        pendingMergePlan = plan,
                        armedReplaceAll = false,
                        dataStatusMessage = null,
                    )
                }
            },
            onFailure = { err ->
                transient.update {
                    it.copy(
                        pendingImport = null,
                        pendingMergePlan = null,
                        armedReplaceAll = false,
                        dataStatusMessage = err.message ?: "Isi bukan data absensi yang valid.",
                    )
                }
            },
        )
    }

    fun setConflictMode(mode: ConflictMode) {
        transient.update { it.copy(conflictMode = mode) }
    }

    fun executeMerge() {
        val state = uiState.value
        val payload = state.pendingImport ?: return
        val plan = state.pendingMergePlan ?: return
        val mode = state.conflictMode
        viewModelScope.launch {
            repository.mergeImport(
                payload = payload,
                plan = plan,
                localAttendance = state.attendance,
                mode = mode,
            )
            val conflictText = if (mode == ConflictMode.THEIRS) {
                "bentrok diganti data masuk."
            } else {
                "bentrok tetap memakai data Anda."
            }
            transient.update {
                it.copy(
                    pendingImport = null,
                    pendingMergePlan = null,
                    armedReplaceAll = false,
                    dataStatusMessage = "Selesai: ${plan.newStudentsCount} siswa baru, ${plan.newAttendanceCount} absen ditambah, ${plan.conflictCount} $conflictText",
                )
            }
        }
    }

    fun onReplaceAllClick() {
        val payload = transient.value.pendingImport ?: return
        if (!transient.value.armedReplaceAll) {
            transient.update { it.copy(armedReplaceAll = true) }
            return
        }
        viewModelScope.launch {
            repository.replaceAll(payload)
            transient.update {
                it.copy(
                    pendingImport = null,
                    pendingMergePlan = null,
                    armedReplaceAll = false,
                    dataStatusMessage = "Data diganti dengan isi file.",
                )
            }
        }
    }
}
