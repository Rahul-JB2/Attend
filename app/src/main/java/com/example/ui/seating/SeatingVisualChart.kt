package com.example.ui.seating

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Architecture
import androidx.compose.material.icons.outlined.AssignmentInd
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.DoorFront
import androidx.compose.material.icons.outlined.EventSeat
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BenchSlot
import com.example.data.GeneratedSeatingPlan
import com.example.data.RoomAllocation
import com.example.data.RoomMapConfig
import com.example.data.SeatSelectionRef
import com.example.data.SeatingConfig
import com.example.data.StudentSeat
import com.example.domain.SeatingGenerator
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
import com.example.ui.theme.RoyalIndigoDark
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurfaceVariant
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WarmAmberContainer
import com.example.ui.theme.classTagColorFor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeatingVisualChart(
    config: SeatingConfig,
    plan: GeneratedSeatingPlan?,
    availableTeachers: List<String>,
    selectedSeat: SeatSelectionRef?,
    onSeatTap: (SeatSelectionRef) -> Unit,
    onCancelSwap: () -> Unit,
    onToggleBenchBlocked: (roomIndex: Int, benchIndex: Int) -> Unit,
    onSaveRoom2dMap: (roomIndex: Int, mapConfig: RoomMapConfig, blockedCells: Set<Pair<Int, Int>>, applyAll: Boolean) -> Unit,
    onTeacherChange: (roomIndex: Int, slotIndex: Int, newTeacher: String) -> Unit,
    onRandomizeAllSeats: () -> Unit,
    onRandomizeRoom: (roomIndex: Int) -> Unit,
    onShuffleRegenerate: () -> Unit,
    onGenerateNow: () -> Unit,
    onPrintCharts: () -> Unit,
    onSharePdfCharts: () -> Unit,
    onExport2dMapsPdf: () -> Unit,
    onExportAttendancePdf: () -> Unit,
    onExportDutyRosterPdf: () -> Unit,
    onExportDeskSlipsPdf: () -> Unit,
    onExportDoorChartsPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (plan == null || plan.rooms.isEmpty()) {
        EmptySeatingState(
            onGenerateNow = onGenerateNow,
            modifier = modifier
        )
        return
    }

    var filterRoomIndex by remember(plan.rooms.size) {
        mutableStateOf<Int?>(if (plan.rooms.size > 8) 0 else null)
    }
    var searchQuery by remember { mutableStateOf("") }
    var isBlockBenchMode by remember { mutableStateOf(false) }
    var use2dMapView by rememberSaveable { mutableStateOf(true) }
    var editingMapRoomIndex by remember { mutableStateOf<Int?>(null) }

    val searchHits = remember(plan, searchQuery) {
        if (searchQuery.isBlank()) emptyList() else SeatingGenerator.searchStudents(plan, searchQuery)
    }
    val highlightedRefs = remember(searchHits) {
        searchHits.map { SeatSelectionRef(it.roomIndex, it.benchIndex, it.seatIndex) }.toSet()
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Action Toolbar + Exam-Day Export Pack
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, SlateBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Interactive Classroom Charts",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary
                        )
                        val blockedTotal = plan.rooms.sumOf { it.blockedBenchesCount }
                        val blockedSuffix = if (blockedTotal > 0) " • $blockedTotal blocked" else ""
                        Text(
                            text = "${plan.totalSeated} of ${plan.totalCapacity} seats filled across ${plan.rooms.size} room${if (plan.rooms.size > 1) "s" else ""}$blockedSuffix",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = EmeraldTealContainer
                    ) {
                        Text(
                            text = when (plan.pattern) {
                                com.example.data.SeatingPattern.ALTERNATE_MIXED -> "Mixed"
                                com.example.data.SeatingPattern.RANDOM_SHUFFLED -> "Random"
                                com.example.data.SeatingPattern.SEQUENTIAL -> "Sequential"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = OnEmeraldTealContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // View Mode Toggle: 2D Floor Map vs Bench Grid
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SlateSurfaceVariant,
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            onClick = { use2dMapView = true },
                            shape = RoundedCornerShape(8.dp),
                            color = if (use2dMapView) RoyalIndigo else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("view_mode_2d_map")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Map,
                                    contentDescription = null,
                                    tint = if (use2dMapView) Color.White else InkPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "2D Floor Map",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (use2dMapView) Color.White else InkPrimary
                                )
                            }
                        }
                        Surface(
                            onClick = { use2dMapView = false },
                            shape = RoundedCornerShape(8.dp),
                            color = if (!use2dMapView) RoyalIndigo else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("view_mode_bench_grid")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.GridView,
                                    contentDescription = null,
                                    tint = if (!use2dMapView) Color.White else InkPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Bench Grid",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (!use2dMapView) Color.White else InkPrimary
                                )
                            }
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onRandomizeAllSeats,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldTeal),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("randomize_all_seats_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Casino,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Randomize All Seats", color = Color.White)
                    }

                    OutlinedButton(
                        onClick = onShuffleRegenerate,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, RoyalIndigo.copy(alpha = 0.45f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("shuffle_seating_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            tint = RoyalIndigo,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Regenerate Plan", color = RoyalIndigo)
                    }

                    FilterChip(
                        selected = isBlockBenchMode,
                        onClick = {
                            isBlockBenchMode = !isBlockBenchMode
                            if (isBlockBenchMode && selectedSeat != null) onCancelSwap()
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Block,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(if (isBlockBenchMode) "Done Blocking" else "Block Benches") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFFEF2F2),
                            selectedLabelColor = DangerRed,
                            selectedLeadingIconColor = DangerRed
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isBlockBenchMode,
                            selectedBorderColor = DangerRed
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("toggle_block_bench_mode")
                    )

                    Button(
                        onClick = onPrintCharts,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalIndigo),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("print_seating_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Print,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Print Charts", color = Color.White)
                    }

                    OutlinedButton(
                        onClick = onSharePdfCharts,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, EmeraldTeal.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("export_seating_pdf_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PictureAsPdf,
                            contentDescription = null,
                            tint = EmeraldTeal,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Room Charts PDF", color = EmeraldTeal)
                    }
                }

                HorizontalDivider(color = SlateBorder.copy(alpha = 0.7f))

                // Exam-Day Extra Print & Export Pack
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Exam-Day Print & Export Pack (PDF)",
                        style = MaterialTheme.typography.labelLarge,
                        color = InkPrimary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExportPackChip(
                            label = "2D Room Maps",
                            icon = Icons.Outlined.Architecture,
                            tint = RoyalIndigo,
                            onClick = onExport2dMapsPdf,
                            testTag = "export_2d_maps_pdf_button"
                        )
                        ExportPackChip(
                            label = "Attendance Sheets",
                            icon = Icons.Outlined.FactCheck,
                            tint = RoyalIndigo,
                            onClick = onExportAttendancePdf,
                            testTag = "export_attendance_pdf_button"
                        )
                        ExportPackChip(
                            label = "Duty Roster",
                            icon = Icons.Outlined.AssignmentInd,
                            tint = OnWarmAmberContainer,
                            onClick = onExportDutyRosterPdf,
                            testTag = "export_duty_roster_pdf_button"
                        )
                        ExportPackChip(
                            label = "Bench Desk Slips",
                            icon = Icons.Outlined.ConfirmationNumber,
                            tint = EmeraldTeal,
                            onClick = onExportDeskSlipsPdf,
                            testTag = "export_desk_slips_pdf_button"
                        )
                        ExportPackChip(
                            label = "Room Door Charts",
                            icon = Icons.Outlined.DoorFront,
                            tint = RoyalIndigoDark,
                            onClick = onExportDoorChartsPdf,
                            testTag = "export_door_charts_pdf_button"
                        )
                    }
                }
            }
        }

        // Quick Student Seat Finder Search Bar
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, SlateBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Find student by Roll No., Name, or Class (e.g. Roll 14, Class 9)...") },
                    label = { Text("Quick Student Seat Finder") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Search student seat",
                            tint = RoyalIndigo
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear search",
                                    tint = InkMuted
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = cleanTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("seat_finder_search_input")
                )

                if (searchQuery.isNotBlank()) {
                    if (searchHits.isEmpty()) {
                        Text(
                            text = "No seated student matched \"$searchQuery\".",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    } else {
                        Text(
                            text = "Found ${searchHits.size} match${if (searchHits.size > 1) "es" else ""} — tap a result to jump to that room:",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldTeal
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            searchHits.take(12).forEach { hit ->
                                Surface(
                                    onClick = { filterRoomIndex = hit.roomIndex },
                                    shape = RoundedCornerShape(8.dp),
                                    color = WarmAmberContainer,
                                    border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.6f)),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(
                                        text = "${hit.student.displayLabel} (${hit.student.className}) → ${hit.roomName} • B${hit.benchNumber} (R${hit.row + 1}, C${hit.col + 1})",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = OnWarmAmberContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Mode Status Banner (Block Bench Mode OR Swap Status)
        if (isBlockBenchMode) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFFEF2F2),
                border = BorderStroke(1.5.dp, DangerRed.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Block,
                        contentDescription = null,
                        tint = DangerRed,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Block Bench Mode active — tap any bench below to mark it broken/unavailable (generator will automatically skip it) or tap again to restore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DangerRed,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            val activeStudentLabel = selectedSeat?.let { sel ->
                val seat = plan.rooms.getOrNull(sel.roomIndex)
                    ?.benches?.getOrNull(sel.benchIndex)
                    ?.seats?.getOrNull(sel.seatIndex)
                val roomTitle = plan.rooms.getOrNull(sel.roomIndex)?.roomName ?: "Room"
                if (seat != null) "${seat.displayLabel} (${seat.className}, $roomTitle)" else "Empty seat ($roomTitle)"
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (selectedSeat != null) RoyalIndigo else RoyalIndigoContainer.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, if (selectedSeat != null) RoyalIndigoDark else RoyalIndigo.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SwapHoriz,
                        contentDescription = null,
                        tint = if (selectedSeat != null) Color.White else RoyalIndigo,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (activeStudentLabel != null) {
                            "Swapping $activeStudentLabel — tap any target seat to complete."
                        } else {
                            "Tap two seats to swap manually, toggle 'Block Benches' to skip broken desks, or randomize instantly."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (selectedSeat != null) Color.White else RoyalIndigoDark,
                        modifier = Modifier.weight(1f)
                    )
                    AnimatedVisibility(visible = selectedSeat != null) {
                        IconButton(
                            onClick = onCancelSwap,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Cancel swap",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Unassigned Students Overflow Warning
        if (plan.unassignedStudents.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = WarmAmberContainer,
                border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = OnWarmAmberContainer
                    )
                    Text(
                        text = "${plan.unassignedStudents.size} student(s) could not fit in the current room capacity. Increase rooms, benches, or unblock desks.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OnWarmAmberContainer
                    )
                }
            }
        }

        // Class Color Legend
        val classSummary = remember(plan) {
            plan.rooms
                .flatMap { it.benches }
                .filterNot { it.isBlocked }
                .flatMap { it.seats }
                .filterNotNull()
                .groupBy { it.className to it.colorIndex }
                .map { (key, list) -> Triple(key.first, key.second, list.size) }
        }
        if (classSummary.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                classSummary.forEach { (className, colorIdx, count) ->
                    val palette = classTagColorFor(colorIdx)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = palette.container,
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent)
                            )
                            Text(
                                text = "$className ($count)",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.onContainer
                            )
                        }
                    }
                }
            }
        }

        // Room Filter Chips when multiple rooms exist
        if (plan.rooms.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filterRoomIndex == null,
                    onClick = { filterRoomIndex = null },
                    label = { Text("All Rooms (${plan.rooms.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RoyalIndigo,
                        selectedLabelColor = Color.White
                    )
                )
                plan.rooms.forEachIndexed { idx, room ->
                    FilterChip(
                        selected = filterRoomIndex == idx,
                        onClick = { filterRoomIndex = idx },
                        label = { Text(room.roomName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RoyalIndigo,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        // Room Layout Cards
        plan.rooms.forEachIndexed { roomIndex, room ->
            if (filterRoomIndex == null || filterRoomIndex == roomIndex) {
                RoomLayoutCard(
                    room = room,
                    roomIndex = roomIndex,
                    use2dMapView = use2dMapView,
                    availableTeachers = availableTeachers,
                    selectedSeat = selectedSeat,
                    highlightedRefs = highlightedRefs,
                    isBlockBenchMode = isBlockBenchMode,
                    onSeatTap = onSeatTap,
                    onToggleBenchBlocked = { benchIdx -> onToggleBenchBlocked(roomIndex, benchIdx) },
                    onEdit2dMap = { editingMapRoomIndex = roomIndex },
                    onRandomizeRoom = { onRandomizeRoom(roomIndex) },
                    onTeacherChange = { slotIdx, teacher ->
                        onTeacherChange(roomIndex, slotIdx, teacher)
                    }
                )
            }
        }
    }

    val mapRoomIdx = editingMapRoomIndex
    if (mapRoomIdx != null) {
        val roomLabel = plan.rooms.getOrNull(mapRoomIdx)?.roomName
            ?: config.roomNames.getOrNull(mapRoomIdx)
            ?: "Room ${101 + mapRoomIdx}"
        Room2dMapDesignerDialog(
            roomIndex = mapRoomIdx,
            roomName = roomLabel,
            config = config,
            onDismiss = { editingMapRoomIndex = null },
            onSaveRoomMap = { idx, mapCfg, blocked, applyAll ->
                onSaveRoom2dMap(idx, mapCfg, blocked, applyAll)
                editingMapRoomIndex = null
            }
        )
    }
}

@Composable
private fun ExportPackChip(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = SlateSurfaceVariant.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, SlateBorder),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = InkPrimary
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoomLayoutCard(
    room: RoomAllocation,
    roomIndex: Int,
    use2dMapView: Boolean,
    availableTeachers: List<String>,
    selectedSeat: SeatSelectionRef?,
    highlightedRefs: Set<SeatSelectionRef>,
    isBlockBenchMode: Boolean,
    onSeatTap: (SeatSelectionRef) -> Unit,
    onToggleBenchBlocked: (benchIndex: Int) -> Unit,
    onEdit2dMap: () -> Unit,
    onRandomizeRoom: () -> Unit,
    onTeacherChange: (slotIndex: Int, newTeacher: String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, SlateBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("room_card_$roomIndex")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Room Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = room.roomName,
                        style = MaterialTheme.typography.headlineSmall,
                        color = InkPrimary
                    )
                    val blockedText = if (room.blockedBenchesCount > 0) " • ${room.blockedBenchesCount} blocked" else ""
                    Text(
                        text = "${room.rows} rows × ${room.cols} cols • ${room.studentsPerBench} per bench$blockedText",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = EmeraldTealContainer
                ) {
                    Text(
                        text = "${room.occupiedCount} / ${room.capacity}",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = OnEmeraldTealContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Room Quick Actions: Edit 2D Map & Shuffle Room
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onEdit2dMap,
                    shape = RoundedCornerShape(10.dp),
                    color = EmeraldTealContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, EmeraldTeal.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("chart_edit_2d_map_$roomIndex")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Architecture,
                            contentDescription = "Edit 2D floor map for ${room.roomName}",
                            tint = OnEmeraldTealContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Edit 2D Map",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = OnEmeraldTealContainer
                        )
                    }
                }

                Surface(
                    onClick = onRandomizeRoom,
                    shape = RoundedCornerShape(10.dp),
                    color = RoyalIndigoContainer,
                    border = BorderStroke(1.dp, RoyalIndigo.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("randomize_room_$roomIndex")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Shuffle,
                            contentDescription = "Randomize seats in ${room.roomName}",
                            tint = RoyalIndigo,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Shuffle Room",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = RoyalIndigo
                        )
                    }
                }
            }

            // Teacher / Invigilator Dropdown Badges
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val teacherSlots = room.assignedTeachers.ifEmpty { listOf("Unassigned") }
                teacherSlots.forEachIndexed { slotIdx, assigned ->
                    TeacherSelectorBadge(
                        slotLabel = if (teacherSlots.size > 1) "Invigilator ${slotIdx + 1}" else "Invigilator",
                        currentTeacher = assigned,
                        availableTeachers = availableTeachers,
                        onSelectTeacher = { onTeacherChange(slotIdx, it) },
                        testTag = "room_${roomIndex}_teacher_dropdown_$slotIdx"
                    )
                }
            }

            if (use2dMapView) {
                Room2dFloorMapView(
                    room = room,
                    roomIndex = roomIndex,
                    selectedSeat = selectedSeat,
                    highlightedRefs = highlightedRefs,
                    isBlockBenchMode = isBlockBenchMode,
                    onSeatTap = onSeatTap,
                    onToggleBenchBlocked = onToggleBenchBlocked,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                // Front of Classroom: TEACHER'S DESK
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = WarmAmberContainer.copy(alpha = 0.7f),
                        border = BorderStroke(1.5.dp, WarmAmber.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth(0.65f)
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 14.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Badge,
                                contentDescription = null,
                                tint = OnWarmAmberContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "TEACHER'S DESK • FRONT",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    letterSpacing = 1.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = OnWarmAmberContainer
                            )
                        }
                    }
                }

                // Bench Grid (Horizontally scrollable when wide so text stays crisp)
                val benchWidthDp = when (room.studentsPerBench) {
                    1 -> 112.dp
                    2 -> 176.dp
                    3 -> 244.dp
                    else -> 308.dp
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (r in 0 until room.rows) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Row number indicator
                            Text(
                                text = "R${r + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted,
                                modifier = Modifier.width(24.dp)
                            )
                            for (c in 0 until room.cols) {
                                val benchIndex = r * room.cols + c
                                val bench = room.benches.getOrNull(benchIndex)
                                if (bench != null) {
                                    BenchCard(
                                        bench = bench,
                                        roomIndex = roomIndex,
                                        benchIndex = benchIndex,
                                        selectedSeat = selectedSeat,
                                        highlightedRefs = highlightedRefs,
                                        isBlockBenchMode = isBlockBenchMode,
                                        onSeatTap = onSeatTap,
                                        onToggleBlocked = { onToggleBenchBlocked(benchIndex) },
                                        modifier = Modifier.width(benchWidthDp)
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
private fun TeacherSelectorBadge(
    slotLabel: String,
    currentTeacher: String,
    availableTeachers: List<String>,
    onSelectTeacher: (String) -> Unit,
    testTag: String
) {
    var expanded by remember { mutableStateOf(false) }
    val options = remember(availableTeachers, currentTeacher) {
        (listOf("Unassigned") + availableTeachers + currentTeacher)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    Box {
        Surface(
            onClick = { expanded = true },
            shape = RoundedCornerShape(10.dp),
            color = WarmAmberContainer,
            border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.55f)),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag(testTag)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Badge,
                    contentDescription = null,
                    tint = OnWarmAmberContainer,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "$slotLabel: $currentTeacher",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = OnWarmAmberContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowDown,
                    contentDescription = "Change invigilator",
                    tint = OnWarmAmberContainer,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { teacher ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = teacher,
                            fontWeight = if (teacher == currentTeacher) FontWeight.Bold else FontWeight.Normal,
                            color = if (teacher == currentTeacher) RoyalIndigo else InkPrimary
                        )
                    },
                    onClick = {
                        onSelectTeacher(teacher)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun BenchCard(
    bench: BenchSlot,
    roomIndex: Int,
    benchIndex: Int,
    selectedSeat: SeatSelectionRef?,
    highlightedRefs: Set<SeatSelectionRef>,
    isBlockBenchMode: Boolean,
    onSeatTap: (SeatSelectionRef) -> Unit,
    onToggleBlocked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isBlocked = bench.isBlocked
    val cardColor = when {
        isBlocked -> Color(0xFFFEF2F2)
        isBlockBenchMode -> SurfaceWhite
        else -> SlateSurfaceVariant.copy(alpha = 0.7f)
    }
    val borderColor = when {
        isBlocked -> DangerRed.copy(alpha = 0.7f)
        isBlockBenchMode -> DangerRed.copy(alpha = 0.35f)
        else -> SlateBorder
    }

    val cardModifier = if (isBlocked || isBlockBenchMode) {
        modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onToggleBlocked)
            .testTag("bench_${roomIndex}_$benchIndex")
    } else {
        modifier.testTag("bench_${roomIndex}_$benchIndex")
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = cardColor,
        border = BorderStroke(if (isBlocked) 1.5.dp else 1.dp, borderColor),
        modifier = cardModifier
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Bench ${bench.benchNumber}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (isBlocked) DangerRed else InkMuted
                )
                Text(
                    text = if (isBlocked) "BLOCKED" else if (isBlockBenchMode) "Tap to Block" else "C${bench.col + 1}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        fontWeight = if (isBlocked || isBlockBenchMode) FontWeight.Bold else FontWeight.Normal
                    ),
                    color = if (isBlocked || isBlockBenchMode) DangerRed else InkMuted
                )
            }

            if (isBlocked) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Block,
                        contentDescription = "Blocked bench",
                        tint = DangerRed,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Unavailable (Tap to restore)",
                        style = MaterialTheme.typography.labelSmall,
                        color = DangerRed,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    bench.seats.forEachIndexed { seatIdx, student ->
                        val ref = SeatSelectionRef(roomIndex, benchIndex, seatIdx)
                        val isSelected = selectedSeat == ref
                        val isHighlighted = ref in highlightedRefs
                        SeatTile(
                            student = student,
                            isSelected = isSelected,
                            isHighlighted = isHighlighted,
                            onClick = {
                                if (isBlockBenchMode) onToggleBlocked() else onSeatTap(ref)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("seat_${roomIndex}_${benchIndex}_$seatIdx")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SeatTile(
    student: StudentSeat?,
    isSelected: Boolean,
    isHighlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = student?.let { classTagColorFor(it.colorIndex) }
    val bgColor = when {
        isSelected -> RoyalIndigo
        isHighlighted -> WarmAmberContainer
        palette != null -> palette.container
        else -> SurfaceWhite
    }
    val borderColor = when {
        isSelected -> RoyalIndigoDark
        isHighlighted -> WarmAmber
        palette != null -> palette.border
        else -> SlateBorder
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bgColor,
        border = BorderStroke(if (isSelected || isHighlighted) 2.2.dp else 1.dp, borderColor),
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (student != null) {
                Text(
                    text = student.displayLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    ),
                    color = if (isSelected) Color.White else InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            when {
                                isSelected -> Color.White.copy(alpha = 0.22f)
                                isHighlighted -> WarmAmber.copy(alpha = 0.25f)
                                else -> palette!!.accent.copy(alpha = 0.16f)
                            }
                        )
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = student.className,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = when {
                            isSelected -> Color.White
                            isHighlighted -> OnWarmAmberContainer
                            else -> palette!!.onContainer
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Text(
                    text = "Empty",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (isSelected) Color.White else InkMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun EmptySeatingState(
    onGenerateNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, SlateBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(RoyalIndigoContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.EventSeat,
                    contentDescription = null,
                    tint = RoyalIndigo,
                    modifier = Modifier.size(32.dp)
                )
            }
            Text(
                text = "No Seating Chart Generated Yet",
                style = MaterialTheme.typography.titleLarge,
                color = InkPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Configure your rooms, benches, student batches, and invigilators, then generate a visual layout ready for live seat swapping, seat finding, and printing.",
                style = MaterialTheme.typography.bodyMedium,
                color = InkMuted,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onGenerateNow,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RoyalIndigo),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("empty_state_generate_seating")
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Generate Arrangement Now", color = Color.White)
            }
        }
    }
}
