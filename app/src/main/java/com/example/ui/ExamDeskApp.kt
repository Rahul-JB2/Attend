package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EventSeat
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.EventSeat
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.export.DocumentExportManager
import com.example.export.SeatingExtraExportManager
import com.example.ui.dashboard.HomeDashboardScreen
import com.example.ui.notice.NoticeScreen
import com.example.ui.seating.SeatingScreen
import com.example.ui.theme.DangerRed
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.RoyalIndigoContainer
import com.example.ui.theme.SlateBackground
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SurfaceWhite
import com.example.viewmodel.ExamDeskViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD("Dashboard", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    SEATING("Seating", Icons.Filled.EventSeat, Icons.Outlined.EventSeat),
    NOTICES("Notices", Icons.Filled.Campaign, Icons.Outlined.Campaign)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamDeskApp(
    viewModel: ExamDeskViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var activeDestination by rememberSaveable { mutableStateOf(AppDestination.DASHBOARD) }
    var showResetDialog by remember { mutableStateOf(false) }

    // Android Back Button returns from Seating or Notices to Home Dashboard
    BackHandler(enabled = activeDestination != AppDestination.DASHBOARD) {
        activeDestination = AppDestination.DASHBOARD
    }

    // Zero-permission Android Photo Pickers for School Logo, Digital Stamp, and Principal Signature
    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.attachSchoolLogo(uri)
    }

    val stampPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.attachSchoolStamp(uri)
    }

    val signaturePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.attachPrincipalSignature(uri)
    }

    // Zero-permission SAF Document Pickers for CSV/TXT Student Roster & JSON Backup Restore
    val rosterPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importRosterFromUri(uri)
    }

    val backupRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importBackupFromUri(uri)
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    // --- Export / Print handlers ---

    val handlePrintSeating: () -> Unit = {
        val plan = uiState.generatedPlan
        if (plan == null || plan.rooms.isEmpty()) {
            viewModel.showMessage("Generate a seating arrangement first.")
        } else {
            scope.launch {
                val pdf = runCatching {
                    withContext(Dispatchers.IO) {
                        DocumentExportManager.createSeatingChartsPdf(context, plan)
                    }
                }.getOrNull()
                if (pdf != null) {
                    DocumentExportManager.printPdfFile(context, pdf, "ExamDesk Seating Charts")
                } else {
                    viewModel.showMessage("Unable to prepare seating charts for printing.")
                }
            }
        }
    }

    val handleShareSeatingPdf: () -> Unit = {
        val plan = uiState.generatedPlan
        if (plan == null || plan.rooms.isEmpty()) {
            viewModel.showMessage("Generate a seating arrangement first.")
        } else {
            scope.launch {
                val pdf = runCatching {
                    withContext(Dispatchers.IO) {
                        DocumentExportManager.createSeatingChartsPdf(context, plan)
                    }
                }.getOrNull()
                if (pdf != null) {
                    DocumentExportManager.shareFile(
                        context = context,
                        file = pdf,
                        mimeType = "application/pdf",
                        chooserTitle = "Share Seating Charts PDF",
                        caption = "Exam Seating Arrangement (${plan.totalSeated} students across ${plan.rooms.size} room(s))."
                    )
                } else {
                    viewModel.showMessage("Unable to export seating PDF.")
                }
            }
        }
    }

    val schoolTitleForExports = uiState.activeNotice.schoolName.ifBlank { "ExamDesk School" }
    val examTitleForExports = uiState.activeProfileName ?: "Examination Schedule"

    val handleExport2dMapsPdf: () -> Unit = {
        val plan = uiState.generatedPlan
        if (plan == null || plan.rooms.isEmpty()) {
            viewModel.showMessage("Generate a seating arrangement first.")
        } else {
            scope.launch {
                val pdf = runCatching {
                    withContext(Dispatchers.IO) {
                        SeatingExtraExportManager.createRoom2dFloorMapsPdf(
                            context = context,
                            plan = plan,
                            schoolName = schoolTitleForExports,
                            examTitle = examTitleForExports
                        )
                    }
                }.getOrNull()
                if (pdf != null) {
                    DocumentExportManager.shareFile(
                        context = context,
                        file = pdf,
                        mimeType = "application/pdf",
                        chooserTitle = "Share / Print 2D Room Floor Maps",
                        caption = "2D Room Floor Maps ($examTitleForExports — ${plan.rooms.size} room(s))"
                    )
                } else {
                    viewModel.showMessage("Unable to generate 2D room floor maps PDF.")
                }
            }
        }
    }

    val handleExportAttendancePdf: () -> Unit = {
        val plan = uiState.generatedPlan
        if (plan == null || plan.rooms.isEmpty()) {
            viewModel.showMessage("Generate a seating arrangement first.")
        } else {
            scope.launch {
                val pdf = runCatching {
                    withContext(Dispatchers.IO) {
                        SeatingExtraExportManager.createAttendanceSheetsPdf(
                            context = context,
                            plan = plan,
                            schoolName = schoolTitleForExports,
                            examTitle = examTitleForExports
                        )
                    }
                }.getOrNull()
                if (pdf != null) {
                    DocumentExportManager.shareFile(
                        context = context,
                        file = pdf,
                        mimeType = "application/pdf",
                        chooserTitle = "Share / Print Student Attendance Sheets",
                        caption = "Room-wise Exam Attendance Sheets ($examTitleForExports)"
                    )
                } else {
                    viewModel.showMessage("Unable to generate attendance sheets PDF.")
                }
            }
        }
    }

    val handleExportDutyRosterPdf: () -> Unit = {
        val plan = uiState.generatedPlan
        if (plan == null || plan.rooms.isEmpty()) {
            viewModel.showMessage("Generate a seating arrangement first.")
        } else {
            scope.launch {
                val pdf = runCatching {
                    withContext(Dispatchers.IO) {
                        SeatingExtraExportManager.createInvigilatorDutyRosterPdf(
                            context = context,
                            plan = plan,
                            schoolName = schoolTitleForExports,
                            examTitle = examTitleForExports
                        )
                    }
                }.getOrNull()
                if (pdf != null) {
                    DocumentExportManager.shareFile(
                        context = context,
                        file = pdf,
                        mimeType = "application/pdf",
                        chooserTitle = "Share / Print Invigilator Duty Roster",
                        caption = "Invigilator Duty Roster ($examTitleForExports)"
                    )
                } else {
                    viewModel.showMessage("Unable to generate invigilator duty roster PDF.")
                }
            }
        }
    }

    val handleExportDeskSlipsPdf: () -> Unit = {
        val plan = uiState.generatedPlan
        if (plan == null || plan.rooms.isEmpty()) {
            viewModel.showMessage("Generate a seating arrangement first.")
        } else {
            scope.launch {
                val pdf = runCatching {
                    withContext(Dispatchers.IO) {
                        SeatingExtraExportManager.createDeskSlipsPdf(context, plan)
                    }
                }.getOrNull()
                if (pdf != null) {
                    DocumentExportManager.shareFile(
                        context = context,
                        file = pdf,
                        mimeType = "application/pdf",
                        chooserTitle = "Share / Print Bench Desk Slips",
                        caption = "Cut-out Bench Desk Slips ($examTitleForExports)"
                    )
                } else {
                    viewModel.showMessage("Unable to generate bench desk slips PDF.")
                }
            }
        }
    }

    val handleExportDoorChartsPdf: () -> Unit = {
        val plan = uiState.generatedPlan
        if (plan == null || plan.rooms.isEmpty()) {
            viewModel.showMessage("Generate a seating arrangement first.")
        } else {
            scope.launch {
                val pdf = runCatching {
                    withContext(Dispatchers.IO) {
                        SeatingExtraExportManager.createRoomDoorSummaryPdf(
                            context = context,
                            plan = plan,
                            schoolName = schoolTitleForExports,
                            examTitle = examTitleForExports
                        )
                    }
                }.getOrNull()
                if (pdf != null) {
                    DocumentExportManager.shareFile(
                        context = context,
                        file = pdf,
                        mimeType = "application/pdf",
                        chooserTitle = "Share / Print Room Door Charts",
                        caption = "Large-print Room Door Roll Summary Charts ($examTitleForExports)"
                    )
                } else {
                    viewModel.showMessage("Unable to generate room door summary PDF.")
                }
            }
        }
    }

    val handlePrintNotice: () -> Unit = {
        viewModel.saveActiveNoticeToArchive(showFeedback = false)
        val draft = uiState.activeNotice
        scope.launch {
            val pdf = runCatching {
                withContext(Dispatchers.IO) {
                    DocumentExportManager.createNoticePdf(context, draft)
                }
            }.getOrNull()
            if (pdf != null) {
                DocumentExportManager.printPdfFile(context, pdf, "ExamDesk School Notice")
            } else {
                viewModel.showMessage("Unable to prepare notice for printing.")
            }
        }
    }

    val handleShareNoticeImage: () -> Unit = {
        viewModel.saveActiveNoticeToArchive(showFeedback = false)
        val draft = uiState.activeNotice
        scope.launch {
            val png = runCatching {
                withContext(Dispatchers.IO) {
                    DocumentExportManager.createNoticePng(context, draft)
                }
            }.getOrNull()
            if (png != null) {
                DocumentExportManager.shareFile(
                    context = context,
                    file = png,
                    mimeType = "image/png",
                    chooserTitle = "Share Notice Image (WhatsApp / Notice Board)",
                    caption = draft.buildShareCaption(),
                    subject = draft.displayTitleForArchive()
                )
            } else {
                viewModel.showMessage("Unable to generate notice image.")
            }
        }
    }

    val handleShareNoticePdf: () -> Unit = {
        viewModel.saveActiveNoticeToArchive(showFeedback = false)
        val draft = uiState.activeNotice
        scope.launch {
            val pdf = runCatching {
                withContext(Dispatchers.IO) {
                    DocumentExportManager.createNoticePdf(context, draft)
                }
            }.getOrNull()
            if (pdf != null) {
                DocumentExportManager.shareFile(
                    context = context,
                    file = pdf,
                    mimeType = "application/pdf",
                    chooserTitle = "Share School Notice PDF",
                    caption = draft.buildShareCaption(),
                    subject = draft.displayTitleForArchive()
                )
            } else {
                viewModel.showMessage("Unable to export notice PDF.")
            }
        }
    }

    val handleExportWorkspaceBackup: () -> Unit = {
        scope.launch {
            val file = runCatching {
                val json = viewModel.exportBackupJson()
                withContext(Dispatchers.IO) {
                    DocumentExportManager.writeBackupJsonFile(context, json)
                }
            }.getOrNull()
            if (file != null) {
                DocumentExportManager.shareFile(
                    context = context,
                    file = file,
                    mimeType = "application/json",
                    chooserTitle = "Export ExamDesk Workspace Backup",
                    caption = "ExamDesk workspace backup (.json) — open via 'Restore Backup' on another device."
                )
            } else {
                viewModel.showMessage("Unable to create workspace backup file.")
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(SlateBackground)
    ) {
        val useNavRail = maxWidth >= 840.dp

        Scaffold(
            containerColor = SlateBackground,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = SurfaceWhite,
                            titleContentColor = InkPrimary
                        ),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(RoyalIndigo),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.School,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "ExamDesk",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = when (activeDestination) {
                                            AppDestination.DASHBOARD -> "School Exam & Notice Studio"
                                            AppDestination.SEATING -> "Seating Arrangement Generator"
                                            AppDestination.NOTICES -> "Notice Board Creator"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = InkMuted
                                    )
                                }
                            }
                        },
                        actions = {
                            Surface(
                                onClick = { showResetDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFFEF2F2),
                                border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .padding(end = 12.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("reset_all_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteSweep,
                                        contentDescription = "Reset all data",
                                        tint = DangerRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Reset",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = DangerRed
                                    )
                                }
                            }
                        }
                    )
                    HorizontalDivider(color = SlateBorder)
                }
            },
            bottomBar = {
                if (!useNavRail) {
                    Column {
                        HorizontalDivider(color = SlateBorder)
                        NavigationBar(
                            containerColor = SurfaceWhite,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            AppDestination.entries.forEach { dest ->
                                val selected = activeDestination == dest
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { activeDestination = dest },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = RoyalIndigo,
                                        selectedTextColor = RoyalIndigo,
                                        indicatorColor = RoyalIndigoContainer,
                                        unselectedIconColor = InkMuted,
                                        unselectedTextColor = InkMuted
                                    ),
                                    modifier = Modifier.testTag("nav_${dest.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = SurfaceWhite,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.size(12.dp))
                        AppDestination.entries.forEach { dest ->
                            val selected = activeDestination == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeDestination = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = RoyalIndigo,
                                    selectedTextColor = RoyalIndigo,
                                    indicatorColor = RoyalIndigoContainer,
                                    unselectedIconColor = InkMuted,
                                    unselectedTextColor = InkMuted
                                ),
                                modifier = Modifier.testTag("rail_${dest.name.lowercase()}")
                            )
                        }
                    }
                    VerticalDivider(color = SlateBorder)
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (activeDestination) {
                        AppDestination.DASHBOARD -> HomeDashboardScreen(
                            uiState = uiState,
                            onOpenSeating = { activeDestination = AppDestination.SEATING },
                            onOpenNotices = { activeDestination = AppDestination.NOTICES },
                            onExportBackup = handleExportWorkspaceBackup,
                            onImportBackup = {
                                backupRestoreLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                            }
                        )

                        AppDestination.SEATING -> SeatingScreen(
                            config = uiState.seatingConfig,
                            plan = uiState.generatedPlan,
                            selectedSeat = uiState.selectedSeat,
                            examProfiles = uiState.examProfiles,
                            activeProfileName = uiState.activeProfileName,
                            onSaveExamProfile = viewModel::saveCurrentAsExamProfile,
                            onLoadExamProfile = viewModel::loadExamProfile,
                            onDeleteExamProfile = viewModel::deleteExamProfile,
                            onRoomCountChange = viewModel::updateRoomCount,
                            onAutoFitRooms = viewModel::autoFitRoomsToStudents,
                            onRoomNameChange = viewModel::updateRoomName,
                            onSaveRoom2dMap = viewModel::updateRoom2dMap,
                            onRowsChange = viewModel::updateRowsPerRoom,
                            onColsChange = viewModel::updateColsPerRoom,
                            onStudentsPerBenchChange = viewModel::updateStudentsPerBench,
                            onClearBlockedBenches = viewModel::clearAllBlockedBenches,
                            onAddBatch = viewModel::addStudentBatch,
                            onBulkAddBatches = viewModel::bulkAddStudentBatches,
                            onImportCsvClick = {
                                rosterPickerLauncher.launch(
                                    arrayOf("text/csv", "text/comma-separated-values", "text/plain", "text/*", "*/*")
                                )
                            },
                            onUpdateBatch = viewModel::updateStudentBatch,
                            onRemoveBatch = viewModel::removeStudentBatch,
                            onPatternChange = viewModel::updateSeatingPattern,
                            onInvigilatorsPerRoomChange = viewModel::updateInvigilatorsPerRoom,
                            onAddTeachers = viewModel::addTeachersFromInput,
                            onRemoveTeacher = viewModel::removeTeacher,
                            onGenerateArrangement = { viewModel.generateArrangement(shuffle = false) },
                            onGenerateRandom = { viewModel.generateArrangement(shuffle = true) },
                            onRandomizeAllSeats = viewModel::randomizeAllSeats,
                            onRandomizeRoom = viewModel::randomizeRoomSeats,
                            onShuffleRegenerate = { viewModel.generateArrangement(shuffle = true) },
                            onToggleBenchBlocked = viewModel::toggleBenchBlocked,
                            onSeatTap = viewModel::onSeatTapped,
                            onCancelSwap = viewModel::cancelSeatSwap,
                            onTeacherChange = viewModel::updateAssignedTeacher,
                            onPrintCharts = handlePrintSeating,
                            onSharePdfCharts = handleShareSeatingPdf,
                            onExport2dMapsPdf = handleExport2dMapsPdf,
                            onExportAttendancePdf = handleExportAttendancePdf,
                            onExportDutyRosterPdf = handleExportDutyRosterPdf,
                            onExportDeskSlipsPdf = handleExportDeskSlipsPdf,
                            onExportDoorChartsPdf = handleExportDoorChartsPdf
                        )

                        AppDestination.NOTICES -> NoticeScreen(
                            draft = uiState.activeNotice,
                            savedNotices = uiState.savedNotices,
                            isAiBusy = uiState.isAiBusy,
                            isAiPlaceholderMode = uiState.isAiPlaceholderMode,
                            lastAiNoticeStatus = uiState.lastAiNoticeStatus,
                            onDraftWithAi = viewModel::draftNoticeWithAi,
                            onTranslateWithAi = viewModel::translateNoticeWithAi,
                            onApplyTemplate = viewModel::applyNoticeTemplate,
                            onUpdateDraft = viewModel::updateNoticeDraft,
                            onPickLogoClick = {
                                logoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onRemoveLogoClick = viewModel::removeSchoolLogo,
                            onPickStampClick = {
                                stampPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onRemoveStampClick = viewModel::removeSchoolStamp,
                            onPickSignatureClick = {
                                signaturePickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onRemoveSignatureClick = viewModel::removePrincipalSignature,
                            onSaveCopyClick = { viewModel.saveActiveNoticeToArchive(showFeedback = true) },
                            onLoadSavedNotice = viewModel::loadSavedNotice,
                            onDuplicateSavedNotice = viewModel::duplicateSavedNotice,
                            onDeleteSavedNotice = viewModel::deleteSavedNotice,
                            onPrintNotice = handlePrintNotice,
                            onShareImage = handleShareNoticeImage,
                            onSharePdf = handleShareNoticePdf
                        )
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = SurfaceWhite,
            icon = {
                Icon(
                    imageVector = Icons.Outlined.DeleteSweep,
                    contentDescription = null,
                    tint = DangerRed
                )
            },
            title = {
                Text(
                    text = "Reset / Clear All?",
                    style = MaterialTheme.typography.headlineSmall,
                    color = InkPrimary
                )
            },
            text = {
                Text(
                    text = "This clears all saved room configurations, exam shift profiles, student lists, generated seating charts, and drafted or archived notices.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetAllData()
                        showResetDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                    modifier = Modifier.testTag("confirm_reset_button")
                ) {
                    Text("Clear Everything", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetDialog = false },
                    modifier = Modifier.testTag("cancel_reset_button")
                ) {
                    Text("Cancel", color = InkPrimary)
                }
            }
        )
    }
}
