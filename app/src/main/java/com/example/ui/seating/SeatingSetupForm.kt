package com.example.ui.seating

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.Chair
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.outlined.Architecture
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import com.example.data.ExamProfileSummary
import com.example.data.RoomMapConfig
import com.example.data.SeatingConfig
import com.example.data.SeatingPattern
import com.example.data.StudentBatch
import com.example.data.StudentInputMode
import com.example.data.defaultFormattedDate
import com.example.ui.theme.DangerRed
import com.example.ui.theme.EmeraldTeal
import com.example.ui.theme.EmeraldTealContainer
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnEmeraldTealContainer
import com.example.ui.theme.OnWarmAmberContainer
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.RoyalIndigoContainer
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurfaceVariant
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WarmAmberContainer
import com.example.ui.theme.classTagColorFor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeatingSetupForm(
    config: SeatingConfig,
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
    onGenerateClick: () -> Unit,
    onGenerateRandomClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var newTeacherInput by remember { mutableStateOf("") }
    var showSaveProfileDialog by remember { mutableStateOf(false) }
    var showBulkAddDialog by remember { mutableStateOf(false) }
    var editingMapRoomIndex by remember { mutableStateOf<Int?>(null) }
    var showAllRooms by remember { mutableStateOf(false) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 0. Reusable Exam Shift Profiles Card
        SetupSectionCard(
            stepNumber = "PROFILES",
            title = "Saved Exam Shifts",
            subtitle = "Save and reuse Morning/Afternoon shift configurations, room lists, and teachers.",
            icon = Icons.Outlined.EventNote
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = activeProfileName?.let { "Active: $it" }
                            ?: "${examProfiles.size} saved shift profile(s)",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (activeProfileName != null) RoyalIndigo else InkMuted,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = { showSaveProfileDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, RoyalIndigo.copy(alpha = 0.5f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("save_exam_profile_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BookmarkAdd,
                            contentDescription = null,
                            tint = RoyalIndigo,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Shift", color = RoyalIndigo)
                    }
                }

                if (examProfiles.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        examProfiles.forEach { profile ->
                            val isCurrent = activeProfileName == profile.name
                            Surface(
                                onClick = { onLoadExamProfile(profile) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isCurrent) RoyalIndigoContainer else SlateSurfaceVariant.copy(alpha = 0.7f),
                                border = BorderStroke(
                                    width = if (isCurrent) 1.5.dp else 1.dp,
                                    color = if (isCurrent) RoyalIndigo else SlateBorder
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("exam_profile_chip_${profile.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Column {
                                        Text(
                                            text = profile.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (isCurrent) RoyalIndigo else InkPrimary
                                        )
                                        Text(
                                            text = "${profile.shiftLabel} • ${profile.examDate}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkMuted
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteExamProfile(profile.id) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "Delete ${profile.name}",
                                            tint = InkMuted,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "No shifts saved yet. Tap 'Save Shift' to store your current rooms & students for quick switching.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
            }
        }

        // 1. Rooms Configuration Card
        SetupSectionCard(
            stepNumber = "01",
            title = "Rooms & Hall Names",
            subtitle = "Configure up to ${SeatingConfig.MAX_ROOMS} exam rooms/halls. Tap any number to type directly.",
            icon = Icons.Outlined.MeetingRoom
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Number of Rooms",
                        style = MaterialTheme.typography.titleSmall,
                        color = InkPrimary
                    )
                    Text(
                        text = "Up to ${SeatingConfig.MAX_ROOMS} classrooms (tap number to type).",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
                CompactStepper(
                    value = config.roomCount,
                    min = 1,
                    max = SeatingConfig.MAX_ROOMS,
                    onValueChange = onRoomCountChange,
                    testTagPrefix = "room_count",
                    dialogLabel = "Number of Rooms"
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Editable Room Name fields with per-room 2D Floor Map designer button
            val visibleRoomCount = if (showAllRooms || config.roomCount <= 8) config.roomCount else 6
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (idx in 0 until visibleRoomCount) {
                    val customMap = config.roomMaps[idx]
                    val roomRows = config.rowsForRoom(idx)
                    val roomCols = config.colsForRoom(idx)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = config.roomNames.getOrElse(idx) { "Room ${101 + idx}" },
                            onValueChange = { onRoomNameChange(idx, it) },
                            label = { Text("Room ${idx + 1} (${roomRows}×${roomCols})") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("room_name_input_$idx"),
                            shape = RoundedCornerShape(10.dp),
                            colors = cleanTextFieldColors()
                        )
                        Surface(
                            onClick = { editingMapRoomIndex = idx },
                            shape = RoundedCornerShape(10.dp),
                            color = if (customMap != null) RoyalIndigoContainer else SlateSurfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (customMap != null) RoyalIndigo else SlateBorder
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("edit_room_2d_map_$idx")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Architecture,
                                    contentDescription = "Design 2D map for room ${idx + 1}",
                                    tint = if (customMap != null) RoyalIndigo else InkMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "2D Map",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (customMap != null) RoyalIndigo else InkPrimary
                                )
                            }
                        }
                    }
                }
                if (config.roomCount > 8) {
                    TextButton(
                        onClick = { showAllRooms = !showAllRooms },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("toggle_all_rooms_list")
                    ) {
                        Text(
                            text = if (showAllRooms) {
                                "Show fewer rooms"
                            } else {
                                "Show all ${config.roomCount} rooms (${config.roomCount - visibleRoomCount} more)"
                            },
                            color = RoyalIndigo
                        )
                    }
                }
            }
        }

        // 2. Benches & Seating Density Card
        SetupSectionCard(
            stepNumber = "02",
            title = "Benches per Room",
            subtitle = "Set desk grid size (up to ${SeatingConfig.MAX_ROWS_PER_ROOM}×${SeatingConfig.MAX_COLS_PER_ROOM}) and 1–${SeatingConfig.MAX_STUDENTS_PER_BENCH} students per bench.",
            icon = Icons.Outlined.Chair
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Rows (Front → Back)",
                        style = MaterialTheme.typography.labelLarge,
                        color = InkPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    CompactStepper(
                        value = config.rowsPerRoom,
                        min = 1,
                        max = SeatingConfig.MAX_ROWS_PER_ROOM,
                        onValueChange = onRowsChange,
                        testTagPrefix = "rows_count",
                        dialogLabel = "Rows per Room"
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Columns (Left → Right)",
                        style = MaterialTheme.typography.labelLarge,
                        color = InkPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    CompactStepper(
                        value = config.colsPerRoom,
                        min = 1,
                        max = SeatingConfig.MAX_COLS_PER_ROOM,
                        onValueChange = onColsChange,
                        testTagPrefix = "cols_count",
                        dialogLabel = "Columns per Room"
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Students per Bench",
                style = MaterialTheme.typography.titleSmall,
                color = InkPrimary
            )
            Text(
                text = "Select 1 for strict exams, 2 for standard desks, or 3–4 for long hall tables.",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                (1..SeatingConfig.MAX_STUDENTS_PER_BENCH).forEach { count ->
                    val selected = config.studentsPerBench == count
                    Surface(
                        onClick = { onStudentsPerBenchChange(count) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) RoyalIndigo else SlateSurfaceVariant,
                        border = BorderStroke(1.dp, if (selected) RoyalIndigo else SlateBorder),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("students_per_bench_$count")
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$count / Bench",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) Color.White else InkPrimary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Live Capacity Pill
            Surface(
                color = EmeraldTealContainer.copy(alpha = 0.65f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, EmeraldTeal.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${config.totalBenchesPerRoom} benches/room (${config.capacityPerRoom} seats)",
                        style = MaterialTheme.typography.labelLarge,
                        color = OnEmeraldTealContainer
                    )
                    Text(
                        text = "Total: ${config.totalCapacity} seats",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = EmeraldTeal
                    )
                }
            }

            if (config.validBlockedBenchesCount > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = Color(0xFFFEF2F2),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${config.validBlockedBenchesCount} broken bench(es) blocked (skipped during seating)",
                            style = MaterialTheme.typography.labelMedium,
                            color = DangerRed,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = onClearBlockedBenches,
                            modifier = Modifier.testTag("clear_blocked_benches_button")
                        ) {
                            Text("Clear", color = DangerRed)
                        }
                    }
                }
            }
        }

        // 3. Student Roll Numbers / Class Batches Card
        SetupSectionCard(
            stepNumber = "03",
            title = "Student Roll Numbers & Classes",
            subtitle = "Add classes using roll number ranges or paste a list of student names.",
            icon = Icons.Outlined.Groups
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                config.studentBatches.forEachIndexed { idx, batch ->
                    StudentBatchEditorCard(
                        batch = batch,
                        canDelete = config.studentBatches.size > 1,
                        onUpdate = onUpdateBatch,
                        onRemove = { onRemoveBatch(batch.id) },
                        index = idx
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { showBulkAddDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalIndigo),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("bulk_add_students_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.GroupAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Bulk Add Students", color = Color.White)
                    }

                    OutlinedButton(
                        onClick = onAddBatch,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, RoyalIndigo.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("add_class_batch_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = RoyalIndigo
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Class", color = RoyalIndigo)
                    }

                    OutlinedButton(
                        onClick = onImportCsvClick,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, EmeraldTeal.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("import_csv_roster_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.UploadFile,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = EmeraldTeal
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import File", color = EmeraldTeal)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Up to ${SeatingConfig.MAX_STUDENTS_PER_BATCH} students/class. CSV accepts 'Class, Roll, Name' or lists.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted,
                        modifier = Modifier.weight(1f)
                    )
                    val overflow = config.totalConfiguredStudents > config.totalCapacity
                    Text(
                        text = "${config.totalConfiguredStudents} / ${config.totalCapacity} students",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (overflow) MaterialTheme.colorScheme.error else EmeraldTeal
                    )
                }

                if (config.totalConfiguredStudents > config.totalCapacity) {
                    val shortage = config.totalConfiguredStudents - config.totalCapacity
                    Surface(
                        color = WarmAmberContainer.copy(alpha = 0.75f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "$shortage more seat(s) needed to fit all students.",
                                style = MaterialTheme.typography.labelMedium,
                                color = OnWarmAmberContainer,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = onAutoFitRooms,
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalIndigo),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("auto_fit_rooms_button")
                            ) {
                                Text("Auto-Add Rooms", color = Color.White, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        // 4. Seating Pattern Mode Card
        SetupSectionCard(
            stepNumber = "04",
            title = "Seating Pattern Mode",
            subtitle = "Choose anti-cheating mixing, full random seating, or sequential roll order.",
            icon = Icons.Outlined.Shuffle
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PatternOptionCard(
                    title = "Alternate / Mixed Classes",
                    description = "Places students from different classes next to each other to prevent cheating.",
                    icon = Icons.Outlined.Shuffle,
                    selected = config.seatingPattern == SeatingPattern.ALTERNATE_MIXED,
                    onClick = { onPatternChange(SeatingPattern.ALTERNATE_MIXED) },
                    testTag = "pattern_alternate_mixed"
                )
                PatternOptionCard(
                    title = "Random Seating",
                    description = "Randomly places all students across benches and rooms in a single click.",
                    icon = Icons.Outlined.Casino,
                    selected = config.seatingPattern == SeatingPattern.RANDOM_SHUFFLED,
                    onClick = { onPatternChange(SeatingPattern.RANDOM_SHUFFLED) },
                    testTag = "pattern_random_shuffled"
                )
                PatternOptionCard(
                    title = "Sequential Order",
                    description = "Assigns benches strictly in roll number order, one class after another.",
                    icon = Icons.Outlined.FormatListNumbered,
                    selected = config.seatingPattern == SeatingPattern.SEQUENTIAL,
                    onClick = { onPatternChange(SeatingPattern.SEQUENTIAL) },
                    testTag = "pattern_sequential"
                )
            }
        }

        // 5. Teacher / Invigilator Assignment Card
        SetupSectionCard(
            stepNumber = "05",
            title = "Teachers & Invigilators",
            subtitle = "Add teacher names to auto-assign 1 to ${SeatingConfig.MAX_INVIGILATORS_PER_ROOM} invigilators per exam hall.",
            icon = Icons.Outlined.Badge
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Invigilators per room:",
                    style = MaterialTheme.typography.labelLarge,
                    color = InkPrimary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (1..SeatingConfig.MAX_INVIGILATORS_PER_ROOM).forEach { count ->
                        val selected = config.invigilatorsPerRoom == count
                        FilterChip(
                            selected = selected,
                            onClick = { onInvigilatorsPerRoomChange(count) },
                            label = { Text("$count Teacher${if (count > 1) "s" else ""}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = WarmAmberContainer,
                                selectedLabelColor = OnWarmAmberContainer
                            ),
                            modifier = Modifier.testTag("invigilators_per_room_$count")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newTeacherInput,
                    onValueChange = { newTeacherInput = it },
                    placeholder = { Text("e.g., Mr. Kapoor, Ms. Sen") },
                    label = { Text("Add Teacher(s)") },
                    supportingText = { Text("Separate multiple names with commas.") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("teacher_name_input"),
                    shape = RoundedCornerShape(10.dp),
                    colors = cleanTextFieldColors()
                )
                Button(
                    onClick = {
                        if (newTeacherInput.isNotBlank()) {
                            onAddTeachers(newTeacherInput)
                            newTeacherInput = ""
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = WarmAmber),
                    modifier = Modifier
                        .padding(bottom = 16.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("add_teacher_button")
                ) {
                    Text("Add", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }

            if (config.teachers.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    config.teachers.forEach { teacher ->
                        InputChip(
                            selected = true,
                            onClick = { onRemoveTeacher(teacher) },
                            label = { Text(teacher, style = MaterialTheme.typography.labelMedium) },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Remove $teacher",
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            colors = InputChipDefaults.inputChipColors(
                                selectedContainerColor = WarmAmberContainer,
                                selectedLabelColor = OnWarmAmberContainer,
                                selectedTrailingIconColor = OnWarmAmberContainer
                            ),
                            border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.45f))
                        )
                    }
                }
            } else {
                Text(
                    text = "No teachers added yet. Rooms will be labeled 'Unassigned' until teachers are added.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            }
        }

        // Primary Generate & One-Tap Randomize CTAs
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onGenerateClick,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RoyalIndigo),
                contentPadding = PaddingValues(vertical = 16.dp, horizontal = 20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("generate_seating_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Generate Arrangement",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
            }

            OutlinedButton(
                onClick = onGenerateRandomClick,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, EmeraldTeal),
                contentPadding = PaddingValues(vertical = 14.dp, horizontal = 20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("generate_random_seating_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Casino,
                    contentDescription = null,
                    tint = EmeraldTeal,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Generate Random Arrangement",
                    style = MaterialTheme.typography.titleSmall,
                    color = EmeraldTeal
                )
            }
        }
    }

    if (showSaveProfileDialog) {
        SaveExamProfileDialog(
            onDismiss = { showSaveProfileDialog = false },
            onSave = { name, shift, date ->
                onSaveExamProfile(name, shift, date)
                showSaveProfileDialog = false
            }
        )
    }

    if (showBulkAddDialog) {
        BulkStudentAddDialog(
            startingColorIndex = config.studentBatches.size,
            onDismiss = { showBulkAddDialog = false },
            onConfirmBulkAdd = { batches, replaceExisting ->
                onBulkAddBatches(batches, replaceExisting)
                showBulkAddDialog = false
            }
        )
    }

    editingMapRoomIndex?.let { rIdx ->
        val rName = config.roomNames.getOrElse(rIdx) { "Room ${101 + rIdx}" }
        Room2dMapDesignerDialog(
            roomIndex = rIdx,
            roomName = rName,
            config = config,
            onDismiss = { editingMapRoomIndex = null },
            onSaveRoomMap = { idx, mapCfg, blockedCells, applyAll ->
                onSaveRoom2dMap(idx, mapCfg, blockedCells, applyAll)
                editingMapRoomIndex = null
            }
        )
    }
}

@Composable
private fun SaveExamProfileDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, shiftLabel: String, examDate: String) -> Unit
) {
    var name by remember { mutableStateOf("Term 1 Exam") }
    var shift by remember { mutableStateOf("Morning Shift") }
    var date by remember { mutableStateOf(defaultFormattedDate()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceWhite,
        title = {
            Text(
                text = "Save Exam Shift Profile",
                style = MaterialTheme.typography.titleLarge,
                color = InkPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Profile Name") },
                    placeholder = { Text("e.g., Term 1 — Science Shift") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = cleanTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Morning Shift", "Afternoon Shift").forEach { option ->
                        FilterChip(
                            selected = shift == option,
                            onClick = { shift = option },
                            label = { Text(option) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalIndigoContainer,
                                selectedLabelColor = RoyalIndigo
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Exam Date") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = cleanTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, shift, date) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = RoyalIndigo),
                modifier = Modifier.testTag("confirm_save_profile_button")
            ) {
                Text("Save Profile", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = InkPrimary)
            }
        }
    )
}

@Composable
private fun SetupSectionCard(
    stepNumber: String,
    title: String,
    subtitle: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, SlateBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(RoyalIndigoContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = RoyalIndigo,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stepNumber,
                            style = MaterialTheme.typography.labelSmall,
                            color = RoyalIndigo
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary
                        )
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = SlateBorder.copy(alpha = 0.7f))
            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun StudentBatchEditorCard(
    batch: StudentBatch,
    canDelete: Boolean,
    onUpdate: (StudentBatch) -> Unit,
    onRemove: () -> Unit,
    index: Int
) {
    val palette = classTagColorFor(batch.colorIndex)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SlateSurfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(palette.accent)
                )
                OutlinedTextField(
                    value = batch.className,
                    onValueChange = { onUpdate(batch.copy(className = it)) },
                    label = { Text("Class / Section") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("batch_class_name_$index"),
                    shape = RoundedCornerShape(10.dp),
                    colors = cleanTextFieldColors()
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.container,
                    border = BorderStroke(1.dp, palette.border)
                ) {
                    Text(
                        text = "${batch.studentCount()} std",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.onContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                if (canDelete) {
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("remove_batch_$index")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Remove ${batch.className}",
                            tint = InkMuted
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = batch.inputMode == StudentInputMode.ROLL_RANGE,
                    onClick = { onUpdate(batch.copy(inputMode = StudentInputMode.ROLL_RANGE)) },
                    label = { Text("Roll Number Range") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RoyalIndigoContainer,
                        selectedLabelColor = RoyalIndigo
                    )
                )
                FilterChip(
                    selected = batch.inputMode == StudentInputMode.NAME_LIST,
                    onClick = { onUpdate(batch.copy(inputMode = StudentInputMode.NAME_LIST)) },
                    label = { Text("Paste Name List") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RoyalIndigoContainer,
                        selectedLabelColor = RoyalIndigo
                    )
                )
            }

            if (batch.inputMode == StudentInputMode.ROLL_RANGE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = batch.rollPrefix,
                        onValueChange = { onUpdate(batch.copy(rollPrefix = it)) },
                        label = { Text("Prefix") },
                        placeholder = { Text("e.g. 8A-") },
                        singleLine = true,
                        modifier = Modifier.weight(0.9f),
                        shape = RoundedCornerShape(10.dp),
                        colors = cleanTextFieldColors()
                    )
                    OutlinedTextField(
                        value = batch.rollStart.toString(),
                        onValueChange = { text ->
                            val parsed = text.filter { it.isDigit() }.toIntOrNull()
                            if (parsed != null) {
                                onUpdate(batch.copy(rollStart = parsed.coerceIn(1, SeatingConfig.MAX_ROLL_NUMBER)))
                            }
                        },
                        label = { Text("From Roll") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("batch_roll_start_$index"),
                        shape = RoundedCornerShape(10.dp),
                        colors = cleanTextFieldColors()
                    )
                    OutlinedTextField(
                        value = batch.rollEnd.toString(),
                        onValueChange = { text ->
                            val parsed = text.filter { it.isDigit() }.toIntOrNull()
                            if (parsed != null) {
                                onUpdate(batch.copy(rollEnd = parsed.coerceIn(1, SeatingConfig.MAX_ROLL_NUMBER)))
                            }
                        },
                        label = { Text("To Roll") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("batch_roll_end_$index"),
                        shape = RoundedCornerShape(10.dp),
                        colors = cleanTextFieldColors()
                    )
                }
            } else {
                OutlinedTextField(
                    value = batch.namesText,
                    onValueChange = { onUpdate(batch.copy(namesText = it)) },
                    label = { Text("Student Names (one per line or comma-separated)") },
                    placeholder = { Text("Aarav Mehta\nDiya Patel\nRohan Singh...") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("batch_names_input_$index"),
                    shape = RoundedCornerShape(10.dp),
                    colors = cleanTextFieldColors()
                )
            }
        }
    }
}

@Composable
private fun PatternOptionCard(
    title: String,
    description: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) RoyalIndigoContainer.copy(alpha = 0.7f) else SurfaceWhite,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) RoyalIndigo else SlateBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) RoyalIndigo else SlateSurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) Color.White else InkMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) RoyalIndigo else InkPrimary
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            }
        }
    }
}

@Composable
fun CompactStepper(
    value: Int,
    min: Int,
    max: Int,
    onValueChange: (Int) -> Unit,
    testTagPrefix: String,
    dialogLabel: String = "Enter Value"
) {
    var showDirectInput by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = SlateSurfaceVariant,
        border = BorderStroke(1.dp, SlateBorder)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { if (value > min) onValueChange(value - 1) },
                enabled = value > min,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("${testTagPrefix}_dec")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Remove,
                    contentDescription = "Decrease"
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { showDirectInput = true }
                    .padding(horizontal = 10.dp, vertical = 10.dp)
                    .testTag("${testTagPrefix}_value"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = value.toString(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = RoyalIndigo
                )
            }
            IconButton(
                onClick = { if (value < max) onValueChange(value + 1) },
                enabled = value < max,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("${testTagPrefix}_inc")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "Increase"
                )
            }
        }
    }

    if (showDirectInput) {
        var textValue by remember(value) { mutableStateOf(value.toString()) }
        AlertDialog(
            onDismissRequest = { showDirectInput = false },
            containerColor = SurfaceWhite,
            title = {
                Text(
                    text = dialogLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPrimary
                )
            },
            text = {
                OutlinedTextField(
                    value = textValue,
                    onValueChange = { textValue = it.filter { ch -> ch.isDigit() }.take(6) },
                    label = { Text("Range: $min – $max") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(10.dp),
                    colors = cleanTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${testTagPrefix}_direct_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = textValue.toIntOrNull()
                        if (parsed != null) {
                            onValueChange(parsed.coerceIn(min, max))
                        }
                        showDirectInput = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalIndigo)
                ) {
                    Text("Set", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDirectInput = false }) {
                    Text("Cancel", color = InkPrimary)
                }
            }
        )
    }
}

@Composable
fun cleanTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = SurfaceWhite,
    unfocusedContainerColor = SurfaceWhite,
    focusedBorderColor = RoyalIndigo,
    unfocusedBorderColor = SlateBorder,
    focusedLabelColor = RoyalIndigo,
    unfocusedLabelColor = InkMuted
)
