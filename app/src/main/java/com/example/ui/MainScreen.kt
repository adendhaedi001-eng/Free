package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.SyncAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.SyncAlt
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.print.RaportPdfPrinter
import com.example.ui.screens.AbsenScreen
import com.example.ui.screens.AturScreen
import com.example.ui.screens.DataScreen
import com.example.ui.screens.NilaiScreen
import com.example.ui.screens.RaportScreen

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val destinations = listOf(
    NavDestination(AppTab.ABSEN, R.string.nav_absen, Icons.Filled.CheckBox, Icons.Outlined.CheckBox, "nav_absen"),
    NavDestination(AppTab.NILAI, R.string.nav_nilai, Icons.Filled.Assessment, Icons.Outlined.Assessment, "nav_nilai"),
    NavDestination(AppTab.RAPORT, R.string.nav_raport, Icons.Filled.Description, Icons.Outlined.Description, "nav_raport"),
    NavDestination(AppTab.DATA, R.string.nav_data, Icons.Filled.SyncAlt, Icons.Outlined.SyncAlt, "nav_data"),
    NavDestination(AppTab.ATUR, R.string.nav_atur, Icons.Filled.Tune, Icons.Outlined.Tune, "nav_atur"),
)

@Composable
fun AbsensiRaportApp(
    viewModel: MainViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val homeTab = if (uiState.students.isNotEmpty()) AppTab.ABSEN else AppTab.ATUR
    BackHandler(enabled = uiState.currentTab != homeTab) {
        viewModel.selectTab(homeTab)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        destinations.forEach { dest ->
                            val selected = uiState.currentTab == dest.tab
                            val label = stringResource(dest.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        destinations.forEach { dest ->
                            val selected = uiState.currentTab == dest.tab
                            val label = stringResource(dest.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    if (uiState.isLoading) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth()
                                .widthIn(max = 720.dp),
                        ) {
                            when (uiState.currentTab) {
                                AppTab.ABSEN -> AbsenScreen(
                                    uiState = uiState,
                                    onDateChange = viewModel::setDate,
                                    onShiftDate = viewModel::shiftDate,
                                    onToggleAttendance = viewModel::toggleAttendance,
                                    onMarkAllPresent = viewModel::markUnfilledPresent,
                                    onGoToAtur = { viewModel.selectTab(AppTab.ATUR) },
                                )

                                AppTab.NILAI -> NilaiScreen(
                                    uiState = uiState,
                                    onSelectStudentForRaport = { studentId ->
                                        viewModel.selectReportStudent(studentId)
                                        viewModel.selectTab(AppTab.RAPORT)
                                    },
                                )

                                AppTab.RAPORT -> RaportScreen(
                                    uiState = uiState,
                                    onSelectStudent = viewModel::selectReportStudent,
                                    onPrintReport = { student ->
                                        RaportPdfPrinter.printStudentReport(
                                            context = context,
                                            config = uiState.config,
                                            months = uiState.months,
                                            student = student,
                                            attendance = uiState.attendance,
                                        )
                                    },
                                )

                                AppTab.DATA -> DataScreen(
                                    uiState = uiState,
                                    onPrepareExport = viewModel::prepareExportJson,
                                    onExportFilename = viewModel::exportFilename,
                                    onSetStatusMessage = viewModel::setDataStatusMessage,
                                    onLoadImportText = viewModel::loadImportText,
                                    onSetConflictMode = viewModel::setConflictMode,
                                    onExecuteMerge = viewModel::executeMerge,
                                    onReplaceAllClick = viewModel::onReplaceAllClick,
                                )

                                AppTab.ATUR -> AturScreen(
                                    uiState = uiState,
                                    onUpdateConfig = viewModel::updateConfig,
                                    onAddStudent = viewModel::addStudent,
                                    onDeleteStudentClick = viewModel::onDeleteStudentClick,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
