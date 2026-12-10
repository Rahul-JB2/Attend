package com.example.ui.seating

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ExamProfileSummary
import com.example.data.GeneratedSeatingPlan
import com.example.data.RoomMapConfig
import com.example.data.SeatSelectionRef
import com.example.data.SeatingConfig
import com.example.data.SeatingPattern
import com.example.data.StudentBatch
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurfaceVariant

@Composable
fun SeatingScreen(
    config: SeatingConfig,
    plan: GeneratedSeatingPlan?,
    selectedSeat: SeatSelectionRef?,
    examProfiles: List<ExamProfileSummary>,
    activeProfileName: String?,
    onSaveExamProfile: (name: String, shiftLabel: String, examDate: String) -> Unit,
    onLoadExamProfile: (ExamProfileSummary) -> Unit,
    onDeleteExamProfile: (String) -> Unit,
    onRoomCountChange: (Int) -> Unit,
    onAutoFitRooms: () -> Unit,
    onRoomNameChange: (Int, String) -> Unit,
    onSaveRoom2dMap: (roomIndex: Int, mapConfig: RoomMapConfig, blockedCells: Set<Pair<Int, Int>>, applyAll: Boolean) -> Unit,
    onRowsChange: (Int) -> Unit,
    onColsChange: (Int) -> Unit,
    onStudentsPerBenchChange: (Int) -> Unit,
    onClearBlockedBenches: () -> Unit,
    onAddBatch: () -> Unit,
    onBulkAddBatches: (batches: List<StudentBatch>, replaceExisting: Boolean) -> Unit,
    onImportCsvClick: () -> Unit,
    onUpdateBatch: (StudentBatch) -> Unit,
    onRemoveBatch: (String) -> Unit,
    onPatternChange: (SeatingPattern) -> Unit,
    onInvigilatorsPerRoomChange: (Int) -> Unit,
    onAddTeachers: (String) -> Unit,
    onRemoveTeacher: (String) -> Unit,
    onGenerateArrangement: () -> Unit,
    onGenerateRandom: () -> Unit,
    onRandomizeAllSeats: () -> Unit,
    onRandomizeRoom: (Int) -> Unit,
    onShuffleRegenerate: () -> Unit,
    onToggleBenchBlocked: (roomIndex: Int, benchIndex: Int) -> Unit,
    onSeatTap: (SeatSelectionRef) -> Unit,
    onCancelSwap: () -> Unit,
    onTeacherChange: (Int, Int, String) -> Unit,
    onPrintCharts: () -> Unit,
    onSharePdfCharts: () -> Unit,
    onExport2dMapsPdf: () -> Unit,
    onExportAttendancePdf: () -> Unit,
    onExportDutyRosterPdf: () -> Unit,
    onExportDeskSlipsPdf: () -> Unit,
    onExportDoorChartsPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by rememberSaveable { mutableIntStateOf(0) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isSplitLayout = maxWidth >= 860.dp

        if (isSplitLayout) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .width(390.dp)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 24.dp)
                ) {
                    SeatingSetupForm(
                        config = config,
                        examProfiles = examProfiles,
                        activeProfileName = activeProfileName,
                        onSaveExamProfile = onSaveExamProfile,
                        onLoadExamProfile = onLoadExamProfile,
                        onDeleteExamProfile = onDeleteExamProfile,
                        onRoomCountChange = onRoomCountChange,
                        onAutoFitRooms = onAutoFitRooms,
                        onRoomNameChange = onRoomNameChange,
                        onSaveRoom2dMap = onSaveRoom2dMap,
                        onRowsChange = onRowsChange,
                        onColsChange = onColsChange,
                        onStudentsPerBenchChange = onStudentsPerBenchChange,
                        onClearBlockedBenches = onClearBlockedBenches,
                        onAddBatch = onAddBatch,
                        onBulkAddBatches = onBulkAddBatches,
                        onImportCsvClick = onImportCsvClick,
                        onUpdateBatch = onUpdateBatch,
                        onRemoveBatch = onRemoveBatch,
                        onPatternChange = onPatternChange,
                        onInvigilatorsPerRoomChange = onInvigilatorsPerRoomChange,
                        onAddTeachers = onAddTeachers,
                        onRemoveTeacher = onRemoveTeacher,
                        onGenerateClick = onGenerateArrangement,
                        onGenerateRandomClick = onGenerateRandom
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 24.dp)
                ) {
                    SeatingVisualChart(
                        config = config,
                        plan = plan,
                        availableTeachers = config.teachers,
                        selectedSeat = selectedSeat,
                        onSeatTap = onSeatTap,
                        onCancelSwap = onCancelSwap,
                        onToggleBenchBlocked = onToggleBenchBlocked,
                        onSaveRoom2dMap = onSaveRoom2dMap,
                        onTeacherChange = onTeacherChange,
                        onRandomizeAllSeats = onRandomizeAllSeats,
                        onRandomizeRoom = onRandomizeRoom,
                        onShuffleRegenerate = onShuffleRegenerate,
                        onGenerateNow = onGenerateArrangement,
                        onPrintCharts = onPrintCharts,
                        onSharePdfCharts = onSharePdfCharts,
                        onExport2dMapsPdf = onExport2dMapsPdf,
                        onExportAttendancePdf = onExportAttendancePdf,
                        onExportDutyRosterPdf = onExportDutyRosterPdf,
                        onExportDeskSlipsPdf = onExportDeskSlipsPdf,
                        onExportDoorChartsPdf = onExportDoorChartsPdf
                    )
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                // Compact Tab Switcher between Setup Form and Visual Chart
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SlateSurfaceVariant,
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val chartBadge = plan?.let { " (${it.rooms.size})" } ?: ""
                        listOf("Setup Form", "Visual Chart$chartBadge").forEachIndexed { idx, label ->
                            val selected = activeTab == idx
                            Surface(
                                onClick = { activeTab = idx },
                                shape = RoundedCornerShape(9.dp),
                                color = if (selected) RoyalIndigo else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("seating_subtab_$idx")
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) Color.White else InkPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 24.dp)
                ) {
                    if (activeTab == 0) {
                        SeatingSetupForm(
                            config = config,
                            examProfiles = examProfiles,
                            activeProfileName = activeProfileName,
                            onSaveExamProfile = onSaveExamProfile,
                            onLoadExamProfile = onLoadExamProfile,
                            onDeleteExamProfile = onDeleteExamProfile,
                            onRoomCountChange = onRoomCountChange,
                            onAutoFitRooms = onAutoFitRooms,
                            onRoomNameChange = onRoomNameChange,
                            onSaveRoom2dMap = onSaveRoom2dMap,
                            onRowsChange = onRowsChange,
                            onColsChange = onColsChange,
                            onStudentsPerBenchChange = onStudentsPerBenchChange,
                            onClearBlockedBenches = onClearBlockedBenches,
                            onAddBatch = onAddBatch,
                            onBulkAddBatches = onBulkAddBatches,
                            onImportCsvClick = onImportCsvClick,
                            onUpdateBatch = onUpdateBatch,
                            onRemoveBatch = onRemoveBatch,
                            onPatternChange = onPatternChange,
                            onInvigilatorsPerRoomChange = onInvigilatorsPerRoomChange,
                            onAddTeachers = onAddTeachers,
                            onRemoveTeacher = onRemoveTeacher,
                            onGenerateClick = {
                                onGenerateArrangement()
                                activeTab = 1
                            },
                            onGenerateRandomClick = {
                                onGenerateRandom()
                                activeTab = 1
                            }
                        )
                    } else {
                        SeatingVisualChart(
                            config = config,
                            plan = plan,
                            availableTeachers = config.teachers,
                            selectedSeat = selectedSeat,
                            onSeatTap = onSeatTap,
                            onCancelSwap = onCancelSwap,
                            onToggleBenchBlocked = onToggleBenchBlocked,
                            onSaveRoom2dMap = onSaveRoom2dMap,
                            onTeacherChange = onTeacherChange,
                            onRandomizeAllSeats = onRandomizeAllSeats,
                            onRandomizeRoom = onRandomizeRoom,
                            onShuffleRegenerate = onShuffleRegenerate,
                            onGenerateNow = onGenerateArrangement,
                            onPrintCharts = onPrintCharts,
                            onSharePdfCharts = onSharePdfCharts,
                            onExport2dMapsPdf = onExport2dMapsPdf,
                            onExportAttendancePdf = onExportAttendancePdf,
                            onExportDutyRosterPdf = onExportDutyRosterPdf,
                            onExportDeskSlipsPdf = onExportDeskSlipsPdf,
                            onExportDoorChartsPdf = onExportDoorChartsPdf
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}
