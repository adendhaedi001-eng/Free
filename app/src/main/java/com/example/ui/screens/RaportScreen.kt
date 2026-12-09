package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AttendanceCalculator
import com.example.data.model.MonthStat
import com.example.data.model.Student
import com.example.ui.AppUiState
import com.example.ui.components.ScreenHeader
import com.example.ui.components.SectionCard
import com.example.ui.theme.LocalAttendanceColors
import com.example.ui.theme.SourceSerifFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RaportScreen(
    uiState: AppUiState,
    onSelectStudent: (String) -> Unit,
    onPrintReport: (Student) -> Unit,
    modifier: Modifier = Modifier,
) {
    val students = uiState.students
    val selectedStudent = students.firstOrNull { it.id == uiState.selectedReportStudentId }
        ?: students.firstOrNull()
    var dropdownExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            ScreenHeader(title = stringResource(R.string.title_raport))
        }

        if (selectedStudent == null) {
            item {
                SectionCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(40.dp),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.empty_students),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            item {
                SectionCard {
                    Text(
                        text = stringResource(R.string.label_siswa),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    ExposedDropdownMenuBox(
                        expanded = dropdownExpanded,
                        onExpandedChange = { dropdownExpanded = !dropdownExpanded },
                    ) {
                        OutlinedTextField(
                            value = selectedStudent.nama,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .testTag("raport_student_selector"),
                            shape = RoundedCornerShape(10.dp),
                        )
                        ExposedDropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false },
                        ) {
                            students.forEach { student ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (student.nis.isNotBlank()) {
                                                "${student.nama} (${student.nis})"
                                            } else {
                                                student.nama
                                            },
                                        )
                                    },
                                    onClick = {
                                        onSelectStudent(student.id)
                                        dropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { onPrintReport(selectedStudent) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("print_raport_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Print,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.btn_print_raport))
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.hint_print_raport),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item {
                RaportPaperCard(
                    uiState = uiState,
                    student = selectedStudent,
                )
            }
        }
    }
}

@Composable
private fun RaportPaperCard(
    uiState: AppUiState,
    student: Student,
) {
    val months = uiState.months
    val monthStats = remember(student.id, months, uiState.attendance, uiState.config) {
        months.map { m ->
            m to AttendanceCalculator.computeMonthStat(
                studentId = student.id,
                yearMonthKey = m.key,
                attendanceByDate = uiState.attendance,
                config = uiState.config,
            )
        }
    }
    val totals = remember(monthStats) {
        var h = 0
        var s = 0
        var i = 0
        var a = 0
        var n = 0
        monthStats.forEach { (_, st) ->
            h += st.h
            s += st.s
            i += st.i
            a += st.a
            n += st.totalDays
        }
        MonthStat(h = h, s = s, i = i, a = a, totalDays = n)
    }
    val finalScore = remember(monthStats) {
        val valid = monthStats.mapNotNull { it.second.score }
        if (valid.isNotEmpty()) valid.average() else null
    }
    val predicate = AttendanceCalculator.computePredicate(finalScore)
    val attendancePct = if (totals.totalDays > 0) {
        AttendanceCalculator.formatScore(totals.h.toDouble() / totals.totalDays * 100.0) + "%"
    } else {
        "-%"
    }
    val semanticColors = LocalAttendanceColors.current

    SectionCard {
        // Serif header
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = uiState.config.sekolah.ifBlank { "Nama Sekolah" },
                fontFamily = SourceSerifFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (months.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${stringResource(R.string.raport_header_prefix)}, ${months.first().longLabel} sampai ${months.last().longLabel}",
                    fontFamily = SourceSerifFontFamily,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Spacer(modifier = Modifier.height(12.dp))

        // Student metadata grid
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            MetadataLine(label = stringResource(R.string.label_nama), value = student.nama)
            MetadataLine(
                label = stringResource(R.string.label_nis),
                value = student.nis.ifBlank { "-" },
            )
            MetadataLine(
                label = stringResource(R.string.label_kelas),
                value = uiState.config.kelas.ifBlank { "-" },
            )
            MetadataLine(
                label = stringResource(R.string.label_tahun_ajaran),
                value = uiState.config.tahun.ifBlank { "-" },
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Monthly breakdown table
        val tableScroll = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(tableScroll),
        ) {
            Row(
                modifier = Modifier
                    .background(semanticColors.subtleSurface, RoundedCornerShape(6.dp))
                    .padding(vertical = 8.dp, horizontal = 6.dp),
            ) {
                TableCell(stringResource(R.string.label_bulan), 140.dp, bold = true, leftAlign = true)
                TableCell(stringResource(R.string.label_hadir), 56.dp, bold = true)
                TableCell(stringResource(R.string.label_sakit), 56.dp, bold = true)
                TableCell(stringResource(R.string.label_izin), 52.dp, bold = true)
                TableCell(stringResource(R.string.label_alpa), 52.dp, bold = true)
                TableCell(stringResource(R.string.label_nilai), 62.dp, bold = true)
            }
            monthStats.forEach { (month, stat) ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Row(modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)) {
                    TableCell(month.longLabel, 140.dp, leftAlign = true)
                    TableCell(stat.h.toString(), 56.dp)
                    TableCell(stat.s.toString(), 56.dp)
                    TableCell(stat.i.toString(), 52.dp)
                    TableCell(stat.a.toString(), 52.dp)
                    TableCell(AttendanceCalculator.formatScore(stat.score), 62.dp)
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Row(
                modifier = Modifier
                    .background(semanticColors.subtleSurface.copy(alpha = 0.6f))
                    .padding(vertical = 9.dp, horizontal = 6.dp),
            ) {
                TableCell(stringResource(R.string.label_total), 140.dp, bold = true, leftAlign = true)
                TableCell(totals.h.toString(), 56.dp, bold = true)
                TableCell(totals.s.toString(), 56.dp, bold = true)
                TableCell(totals.i.toString(), 52.dp, bold = true)
                TableCell(totals.a.toString(), 52.dp, bold = true)
                TableCell(AttendanceCalculator.formatScore(finalScore), 62.dp, bold = true)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Summary boxes
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SummaryBox(
                bigValue = AttendanceCalculator.formatScore(finalScore),
                caption = stringResource(R.string.label_nilai_akhir),
                modifier = Modifier.weight(1f),
            )
            SummaryBox(
                bigValue = predicate.grade,
                caption = predicate.description,
                modifier = Modifier.weight(1f),
            )
            SummaryBox(
                bigValue = attendancePct,
                caption = stringResource(R.string.label_kehadiran),
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Signature block
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(180.dp),
            ) {
                Text(
                    text = stringResource(R.string.label_wali_kelas),
                    fontFamily = SourceSerifFontFamily,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(42.dp))
                Text(
                    text = uiState.config.wali.ifBlank { "................" },
                    fontFamily = SourceSerifFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun MetadataLine(
    label: String,
    value: String,
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontFamily = SourceSerifFontFamily,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(116.dp),
        )
        Text(
            text = value,
            fontFamily = SourceSerifFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun TableCell(
    text: String,
    widthDp: androidx.compose.ui.unit.Dp,
    bold: Boolean = false,
    leftAlign: Boolean = false,
) {
    Text(
        text = text,
        fontFamily = SourceSerifFontFamily,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        fontSize = 14.sp,
        textAlign = if (leftAlign) TextAlign.Start else TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.width(widthDp),
    )
}

@Composable
private fun SummaryBox(
    bigValue: String,
    caption: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = bigValue,
                fontFamily = SourceSerifFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = caption,
                fontFamily = SourceSerifFontFamily,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
