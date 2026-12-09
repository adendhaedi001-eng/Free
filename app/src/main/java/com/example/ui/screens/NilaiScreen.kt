package com.example.ui.screens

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
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AttendanceCalculator
import com.example.ui.AppUiState
import com.example.ui.components.ScreenHeader
import com.example.ui.components.SectionCard
import com.example.ui.theme.LocalAttendanceColors

@Composable
fun NilaiScreen(
    uiState: AppUiState,
    onSelectStudentForRaport: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val months = uiState.months
    val periodSubtitle = if (months.isNotEmpty()) {
        "${uiState.config.kelas}, periode ${months.first().shortLabel} sampai ${months.last().shortLabel}."
    } else {
        uiState.config.kelas
    }
    val semanticColors = LocalAttendanceColors.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            ScreenHeader(
                title = stringResource(R.string.title_nilai),
                subtitle = periodSubtitle,
            )
        }

        if (uiState.students.isEmpty()) {
            item {
                SectionCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Assessment,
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
                val hScroll = rememberScrollState()
                SectionCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(hScroll),
                    ) {
                        // Header Row
                        Row(
                            modifier = Modifier
                                .background(
                                    color = semanticColors.subtleSurface,
                                    shape = RoundedCornerShape(8.dp),
                                )
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.label_nama),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(136.dp),
                            )
                            months.forEach { month ->
                                Text(
                                    text = month.shortLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.width(66.dp),
                                )
                            }
                            Text(
                                text = "Akhir",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(64.dp),
                            )
                            Text(
                                text = "Predikat",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(72.dp),
                            )
                        }

                        uiState.students.forEachIndexed { index, student ->
                            if (index > 0) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                            }
                            val finalScore = AttendanceCalculator.computeFinalScore(
                                studentId = student.id,
                                months = months,
                                attendanceByDate = uiState.attendance,
                                config = uiState.config,
                            )
                            val predicate = AttendanceCalculator.computePredicate(finalScore)

                            Surface(
                                onClick = { onSelectStudentForRaport(student.id) },
                                color = MaterialTheme.colorScheme.surface,
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 11.dp, horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = student.nama,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.width(136.dp),
                                    )
                                    months.forEach { month ->
                                        val monthStat = AttendanceCalculator.computeMonthStat(
                                            studentId = student.id,
                                            yearMonthKey = month.key,
                                            attendanceByDate = uiState.attendance,
                                            config = uiState.config,
                                        )
                                        Text(
                                            text = AttendanceCalculator.formatScore(monthStat.score),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (monthStat.score == null) {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.width(66.dp),
                                        )
                                    }
                                    Text(
                                        text = AttendanceCalculator.formatScore(finalScore),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.width(64.dp),
                                    )
                                    Box(
                                        modifier = Modifier.width(72.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        val badgeColor = when (predicate.grade) {
                                            "A" -> semanticColors.hadir
                                            "B" -> semanticColors.sakit
                                            "C" -> semanticColors.izin
                                            "D" -> semanticColors.alpa
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = badgeColor.copy(alpha = 0.14f),
                                        ) {
                                            Text(
                                                text = predicate.grade,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = badgeColor,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = stringResource(R.string.hint_nilai),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
