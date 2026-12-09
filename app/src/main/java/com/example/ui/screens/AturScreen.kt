package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AttendanceCalculator
import com.example.data.model.AttendanceStatus
import com.example.data.model.ClassConfig
import com.example.ui.AppUiState
import com.example.ui.components.ScreenHeader
import com.example.ui.components.SectionCard
import com.example.ui.theme.LocalAttendanceColors
import java.util.Locale

@Composable
fun AturScreen(
    uiState: AppUiState,
    onUpdateConfig: ((ClassConfig) -> ClassConfig) -> Unit,
    onAddStudent: (String, String) -> Unit,
    onDeleteStudentClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cfg = uiState.config
    val months = uiState.months
    var newName by remember { mutableStateOf("") }
    var newNis by remember { mutableStateOf("") }
    var showMonthDialog by remember { mutableStateOf(false) }

    // Local text states synced with persisted config when replaced via import
    var sekolahText by remember(cfg.sekolah) { mutableStateOf(cfg.sekolah) }
    var kelasText by remember(cfg.kelas) { mutableStateOf(cfg.kelas) }
    var tahunText by remember(cfg.tahun) { mutableStateOf(cfg.tahun) }
    var waliText by remember(cfg.wali) { mutableStateOf(cfg.wali) }

    var bobotHText by remember(cfg.bobotH) { mutableStateOf(cfg.bobotH.toString()) }
    var bobotSText by remember(cfg.bobotS) { mutableStateOf(cfg.bobotS.toString()) }
    var bobotIText by remember(cfg.bobotI) { mutableStateOf(cfg.bobotI.toString()) }
    var bobotAText by remember(cfg.bobotA) { mutableStateOf(cfg.bobotA.toString()) }

    if (showMonthDialog) {
        val (initYear, initMonth) = remember(cfg.mulai) { AttendanceCalculator.parseYearMonthPair(cfg.mulai) }
        MonthYearPickerDialog(
            initialYear = initYear,
            initialMonth = initMonth,
            onDismiss = { showMonthDialog = false },
            onConfirm = { year, month ->
                val formatted = "%04d-%02d".format(Locale.US, year, month)
                onUpdateConfig { it.copy(mulai = formatted) }
                showMonthDialog = false
            },
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            ScreenHeader(
                title = stringResource(R.string.title_atur),
                subtitle = stringResource(R.string.sub_atur),
            )
        }

        item {
            SectionCard(title = stringResource(R.string.section_class_data)) {
                OutlinedTextField(
                    value = sekolahText,
                    onValueChange = { value ->
                        sekolahText = value
                        onUpdateConfig { it.copy(sekolah = value) }
                    },
                    label = { Text(stringResource(R.string.label_school_name)) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_sekolah"),
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = kelasText,
                        onValueChange = { value ->
                            kelasText = value
                            onUpdateConfig { it.copy(kelas = value) }
                        },
                        label = { Text(stringResource(R.string.label_kelas)) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_kelas"),
                    )
                    OutlinedTextField(
                        value = tahunText,
                        onValueChange = { value ->
                            tahunText = value
                            onUpdateConfig { it.copy(tahun = value) }
                        },
                        label = { Text(stringResource(R.string.label_tahun_ajaran)) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_tahun"),
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = waliText,
                    onValueChange = { value ->
                        waliText = value
                        onUpdateConfig { it.copy(wali = value) }
                    },
                    label = { Text(stringResource(R.string.label_wali_kelas)) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_wali"),
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.label_start_month),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    onClick = { showMonthDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("start_month_picker_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = months.firstOrNull()?.longLabel ?: cfg.mulai,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                if (months.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Periode: ${months.first().longLabel} sampai ${months.last().longLabel}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item {
            SectionCard(title = stringResource(R.string.section_weights)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WeightField(
                        label = AttendanceStatus.H.label,
                        value = bobotHText,
                        onValueChange = { raw ->
                            bobotHText = raw
                            val parsed = raw.toIntOrNull()?.coerceIn(0, 100) ?: 0
                            onUpdateConfig { it.copy(bobotH = parsed) }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("weight_h_input"),
                    )
                    WeightField(
                        label = AttendanceStatus.S.label,
                        value = bobotSText,
                        onValueChange = { raw ->
                            bobotSText = raw
                            val parsed = raw.toIntOrNull()?.coerceIn(0, 100) ?: 0
                            onUpdateConfig { it.copy(bobotS = parsed) }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("weight_s_input"),
                    )
                    WeightField(
                        label = AttendanceStatus.I.label,
                        value = bobotIText,
                        onValueChange = { raw ->
                            bobotIText = raw
                            val parsed = raw.toIntOrNull()?.coerceIn(0, 100) ?: 0
                            onUpdateConfig { it.copy(bobotI = parsed) }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("weight_i_input"),
                    )
                    WeightField(
                        label = AttendanceStatus.A.label,
                        value = bobotAText,
                        onValueChange = { raw ->
                            bobotAText = raw
                            val parsed = raw.toIntOrNull()?.coerceIn(0, 100) ?: 0
                            onUpdateConfig { it.copy(bobotA = parsed) }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("weight_a_input"),
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.hint_weights),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            val semanticColors = LocalAttendanceColors.current
            SectionCard(title = "Siswa (${uiState.students.size})") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        placeholder = { Text(stringResource(R.string.placeholder_student_name)) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(2f)
                            .testTag("student_name_input"),
                    )
                    OutlinedTextField(
                        value = newNis,
                        onValueChange = { newNis = it },
                        placeholder = { Text(stringResource(R.string.placeholder_student_nis)) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("student_nis_input"),
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = {
                        if (newName.isNotBlank()) {
                            onAddStudent(newName, newNis)
                            newName = ""
                            newNis = ""
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("add_student_button"),
                ) {
                    Text(stringResource(R.string.btn_add_student))
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (uiState.students.isEmpty()) {
                    Text(
                        text = stringResource(R.string.empty_students_atur),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 10.dp),
                    )
                } else {
                    uiState.students.forEachIndexed { index, student ->
                        if (index > 0) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        }
                        val isArmed = uiState.armedDeleteStudentId == student.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = student.nama,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (student.nis.isNotBlank()) {
                                    Text(
                                        text = "NIS ${student.nis}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (isArmed) {
                                Button(
                                    onClick = { onDeleteStudentClick(student.id) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = semanticColors.alpa,
                                        contentColor = Color.White,
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("delete_student_${student.id}"),
                                ) {
                                    Text(stringResource(R.string.btn_delete_confirm))
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { onDeleteStudentClick(student.id) },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("delete_student_${student.id}"),
                                ) {
                                    Text(
                                        text = stringResource(R.string.btn_delete),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeightField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { input ->
            val filtered = input.filter { it.isDigit() }.take(3)
            onValueChange(filtered)
        },
        label = { Text(label, maxLines = 1) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MonthYearPickerDialog(
    initialYear: Int,
    initialMonth: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit,
) {
    var selectedYear by remember { mutableIntStateOf(initialYear) }
    var selectedMonth by remember { mutableIntStateOf(initialMonth) }
    var monthExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Bulan pertama") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    OutlinedButton(onClick = { selectedYear = (selectedYear - 1).coerceAtLeast(2000) }) {
                        Text("-")
                    }
                    Text(
                        text = selectedYear.toString(),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    OutlinedButton(onClick = { selectedYear = (selectedYear + 1).coerceAtMost(2100) }) {
                        Text("+")
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = monthExpanded,
                    onExpandedChange = { monthExpanded = !monthExpanded },
                ) {
                    OutlinedTextField(
                        value = AttendanceCalculator.monthName(selectedMonth),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Bulan") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = monthExpanded)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                    )
                    ExposedDropdownMenu(
                        expanded = monthExpanded,
                        onDismissRequest = { monthExpanded = false },
                    ) {
                        (1..12).forEach { m ->
                            DropdownMenuItem(
                                text = { Text(AttendanceCalculator.monthName(m)) },
                                onClick = {
                                    selectedMonth = m
                                    monthExpanded = false
                                },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(selectedYear, selectedMonth) }) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        },
    )
}
