package com.example.ui.seating

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Architecture
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DoorFront
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.BenchSlot
import com.example.data.DoorPosition
import com.example.data.RoomAllocation
import com.example.data.RoomMapConfig
import com.example.data.SeatSelectionRef
import com.example.data.SeatingConfig
import com.example.data.TeacherDeskPosition
import com.example.data.WindowWall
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

/**
 * Interactive architectural 2D top-down Floor Map for a single exam room.
 * Shows outer walls, swinging door arc, window glass wall, blackboard, teacher's desk,
 * labeled walking aisles, and tappable color-coded seated desks.
 */
@Composable
fun Room2dFloorMapView(
    room: RoomAllocation,
    roomIndex: Int,
    selectedSeat: SeatSelectionRef?,
    highlightedRefs: Set<SeatSelectionRef>,
    isBlockBenchMode: Boolean,
    onSeatTap: (SeatSelectionRef) -> Unit,
    onToggleBenchBlocked: (benchIndex: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val mapCfg = room.mapConfig
    val validColAisles = remember(mapCfg.aisleAfterCols, room.cols) {
        mapCfg.aisleAfterCols.filter { it in 0 until (room.cols - 1) }.toSet()
    }
    val validRowAisles = remember(mapCfg.aisleAfterRows, room.rows) {
        mapCfg.aisleAfterRows.filter { it in 0 until (room.rows - 1) }.toSet()
    }

    val deskWidthDp = when (room.studentsPerBench) {
        1 -> 86.dp
        2 -> 136.dp
        3 -> 186.dp
        else -> 236.dp
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Architectural Floor Plan Blueprint Container
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFF8FAFC))
                .border(2.5.dp, Color(0xFF1E293B), RoundedCornerShape(14.dp))
        ) {
            // Blueprint grid lines + Window Glass + Architectural Door Arc drawn behind floor content
            Canvas(modifier = Modifier.matchParentSize()) {
                val step = 22.dp.toPx()
                val gridColor = Color(0xFFE2E8F0)
                var x = step
                while (x < size.width) {
                    drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 0.8f)
                    x += step
                }
                var y = step
                while (y < size.height) {
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.8f)
                    y += step
                }

                // Window Wall double blue glass lines
                val winGlow = Color(0xFFBAE6FD)
                val winLine = Color(0xFF0284C7)
                when (mapCfg.windowWall) {
                    WindowWall.LEFT -> {
                        val y1 = size.height * 0.22f
                        val y2 = size.height * 0.78f
                        drawLine(winGlow, Offset(2f, y1), Offset(2f, y2), strokeWidth = 10f)
                        drawLine(winLine, Offset(4f, y1), Offset(4f, y2), strokeWidth = 2.5f)
                    }
                    WindowWall.RIGHT -> {
                        val y1 = size.height * 0.22f
                        val y2 = size.height * 0.78f
                        drawLine(winGlow, Offset(size.width - 2f, y1), Offset(size.width - 2f, y2), strokeWidth = 10f)
                        drawLine(winLine, Offset(size.width - 4f, y1), Offset(size.width - 4f, y2), strokeWidth = 2.5f)
                    }
                    WindowWall.BACK -> {
                        val x1 = size.width * 0.24f
                        val x2 = size.width * 0.76f
                        drawLine(winGlow, Offset(x1, size.height - 2f), Offset(x2, size.height - 2f), strokeWidth = 10f)
                        drawLine(winLine, Offset(x1, size.height - 4f), Offset(x2, size.height - 4f), strokeWidth = 2.5f)
                    }
                    WindowWall.NONE -> Unit
                }

                // Architectural Door Swing Arc
                val leaf = 26.dp.toPx()
                val arcStroke = Stroke(
                    width = 1.8.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                )
                val leafColor = EmeraldTeal
                when (mapCfg.doorPosition) {
                    DoorPosition.FRONT_LEFT -> {
                        val dx = 14.dp.toPx()
                        drawLine(leafColor, Offset(dx, 0f), Offset(dx, leaf), strokeWidth = 3.dp.toPx())
                        drawArc(leafColor, 0f, 90f, false, Offset(dx - leaf, -leaf), Size(leaf * 2, leaf * 2), style = arcStroke)
                    }
                    DoorPosition.FRONT_RIGHT -> {
                        val dx = size.width - 14.dp.toPx()
                        drawLine(leafColor, Offset(dx, 0f), Offset(dx, leaf), strokeWidth = 3.dp.toPx())
                        drawArc(leafColor, 90f, 90f, false, Offset(dx - leaf, -leaf), Size(leaf * 2, leaf * 2), style = arcStroke)
                    }
                    DoorPosition.BACK_LEFT -> {
                        val dx = 14.dp.toPx()
                        drawLine(leafColor, Offset(dx, size.height), Offset(dx, size.height - leaf), strokeWidth = 3.dp.toPx())
                        drawArc(leafColor, 270f, 90f, false, Offset(dx - leaf, size.height - leaf), Size(leaf * 2, leaf * 2), style = arcStroke)
                    }
                    DoorPosition.BACK_RIGHT -> {
                        val dx = size.width - 14.dp.toPx()
                        drawLine(leafColor, Offset(dx, size.height), Offset(dx, size.height - leaf), strokeWidth = 3.dp.toPx())
                        drawArc(leafColor, 180f, 90f, false, Offset(dx - leaf, size.height - leaf), Size(leaf * 2, leaf * 2), style = arcStroke)
                    }
                    DoorPosition.LEFT_WALL -> {
                        val dy = 48.dp.toPx()
                        drawLine(leafColor, Offset(0f, dy), Offset(leaf, dy), strokeWidth = 3.dp.toPx())
                        drawArc(leafColor, 0f, 90f, false, Offset(-leaf, dy - leaf), Size(leaf * 2, leaf * 2), style = arcStroke)
                    }
                    DoorPosition.RIGHT_WALL -> {
                        val dy = 48.dp.toPx()
                        drawLine(leafColor, Offset(size.width, dy), Offset(size.width - leaf, dy), strokeWidth = 3.dp.toPx())
                        drawArc(leafColor, 90f, 90f, false, Offset(size.width - leaf, dy - leaf), Size(leaf * 2, leaf * 2), style = arcStroke)
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Top Wall: Blackboard + Door badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (mapCfg.doorPosition == DoorPosition.FRONT_LEFT) {
                        DoorPillTag()
                    } else {
                        Spacer(modifier = Modifier.width(52.dp))
                    }

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF1E293B)
                    ) {
                        Text(
                            text = "BLACKBOARD / FRONT WALL",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                letterSpacing = 0.8.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }

                    if (mapCfg.doorPosition == DoorPosition.FRONT_RIGHT) {
                        DoorPillTag()
                    } else {
                        Spacer(modifier = Modifier.width(52.dp))
                    }
                }

                // Teacher's Desk positioned Left / Center / Right
                val deskAlignment = when (mapCfg.teacherDeskPosition) {
                    TeacherDeskPosition.TOP_LEFT -> Alignment.CenterStart
                    TeacherDeskPosition.TOP_CENTER -> Alignment.Center
                    TeacherDeskPosition.TOP_RIGHT -> Alignment.CenterEnd
                }
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = deskAlignment
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = WarmAmberContainer,
                        border = BorderStroke(1.5.dp, WarmAmber)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Badge,
                                contentDescription = null,
                                tint = OnWarmAmberContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "TEACHER'S DESK",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = OnWarmAmberContainer
                            )
                        }
                    }
                }

                // 2D Floor Plan Desk Grid with Walking Aisles
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (r in 0 until room.rows) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "R${r + 1}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 9.5.sp
                                ),
                                color = InkMuted,
                                modifier = Modifier.width(20.dp)
                            )
                            for (c in 0 until room.cols) {
                                val benchIndex = r * room.cols + c
                                val bench = room.benches.getOrNull(benchIndex)
                                if (bench != null) {
                                    FloorMapDeskNode(
                                        bench = bench,
                                        roomIndex = roomIndex,
                                        benchIndex = benchIndex,
                                        selectedSeat = selectedSeat,
                                        highlightedRefs = highlightedRefs,
                                        isBlockBenchMode = isBlockBenchMode,
                                        onSeatTap = onSeatTap,
                                        onToggleBlocked = { onToggleBenchBlocked(benchIndex) },
                                        modifier = Modifier.width(deskWidthDp)
                                    )
                                }
                                if (c in validColAisles) {
                                    // Vertical Walking Aisle Corridor
                                    Box(
                                        modifier = Modifier
                                            .width(26.dp)
                                            .height(54.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xFFEFF6FF).copy(alpha = 0.8f))
                                            .border(1.dp, Color(0xFFBFDBFE), RoundedCornerShape(6.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "↕",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RoyalIndigo
                                        )
                                    }
                                }
                            }
                        }

                        if (r in validRowAisles) {
                            // Horizontal Walking Aisle Corridor
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFFEFF6FF).copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 24.dp)
                            ) {
                                Text(
                                    text = "— WALKING AISLE —",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        letterSpacing = 1.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = RoyalIndigo,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 4.dp, horizontal = 16.dp)
                                )
                            }
                        }
                    }
                }

                // Bottom Wall Metadata Row (Back Door / Window Indicator)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (mapCfg.doorPosition == DoorPosition.BACK_LEFT) {
                        DoorPillTag()
                    } else if (mapCfg.doorPosition == DoorPosition.LEFT_WALL) {
                        Text("Door: Left Wall", style = MaterialTheme.typography.labelSmall, color = EmeraldTeal)
                    } else {
                        Spacer(modifier = Modifier.width(48.dp))
                    }

                    Text(
                        text = buildString {
                            append("Windows: ${mapCfg.windowWall.label}")
                            if (validColAisles.isNotEmpty() || validRowAisles.isNotEmpty()) {
                                append("  •  ${validColAisles.size + validRowAisles.size} aisle(s)")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = InkMuted
                    )

                    if (mapCfg.doorPosition == DoorPosition.BACK_RIGHT) {
                        DoorPillTag()
                    } else if (mapCfg.doorPosition == DoorPosition.RIGHT_WALL) {
                        Text("Door: Right Wall", style = MaterialTheme.typography.labelSmall, color = EmeraldTeal)
                    } else {
                        Spacer(modifier = Modifier.width(48.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun DoorPillTag() {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = EmeraldTealContainer,
        border = BorderStroke(1.dp, EmeraldTeal.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.DoorFront,
                contentDescription = null,
                tint = OnEmeraldTealContainer,
                modifier = Modifier.size(11.dp)
            )
            Text(
                text = "DOOR",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                color = OnEmeraldTealContainer
            )
        }
    }
}

@Composable
private fun FloorMapDeskNode(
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
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isBlocked) Color(0xFFFEF2F2) else SurfaceWhite,
        border = BorderStroke(
            width = if (isBlocked) 1.5.dp else 1.2.dp,
            color = if (isBlocked) DangerRed.copy(alpha = 0.7f) else Color(0xFF94A3B8)
        ),
        shadowElevation = if (isBlocked) 0.dp else 1.dp,
        modifier = modifier.then(
            if (isBlocked || isBlockBenchMode) {
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onToggleBlocked)
            } else Modifier
        )
    ) {
        Column(
            modifier = Modifier.padding(4.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "B${bench.benchNumber}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (isBlocked) DangerRed else InkMuted
                )
                if (isBlocked) {
                    Icon(
                        imageVector = Icons.Outlined.Block,
                        contentDescription = "Blocked desk",
                        tint = DangerRed,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }

            if (isBlocked) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "EMPTY / PILLAR",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                        color = DangerRed
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    bench.seats.forEachIndexed { seatIdx, student ->
                        val ref = SeatSelectionRef(roomIndex, benchIndex, seatIdx)
                        val isSelected = selectedSeat == ref
                        val isHighlighted = ref in highlightedRefs
                        val pal = student?.let { classTagColorFor(it.colorIndex) }
                        val bg = when {
                            isSelected -> RoyalIndigo
                            isHighlighted -> WarmAmberContainer
                            pal != null -> pal.container
                            else -> SlateSurfaceVariant
                        }
                        val bdr = when {
                            isSelected -> RoyalIndigoDark
                            isHighlighted -> WarmAmber
                            pal != null -> pal.border
                            else -> SlateBorder
                        }
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = bg,
                            border = BorderStroke(if (isSelected || isHighlighted) 1.8.dp else 0.8.dp, bdr),
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .clickable {
                                    if (isBlockBenchMode) onToggleBlocked() else onSeatTap(ref)
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 3.dp, vertical = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = student?.displayLabel ?: "—",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp
                                    ),
                                    color = if (isSelected) Color.White else InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (student != null) {
                                    Text(
                                        text = student.className,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp),
                                        color = when {
                                            isSelected -> Color.White.copy(alpha = 0.9f)
                                            isHighlighted -> OnWarmAmberContainer
                                            else -> pal!!.onContainer
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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

/**
 * Interactive 2D Room Floor Map Designer Dialog.
 * Lets staff customize this room's dimensions (rows × cols), door position, teacher desk position,
 * window wall, walking aisles between columns/rows, and tap cells on the 2D floor grid to block/unblock desks or pillars.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Room2dMapDesignerDialog(
    roomIndex: Int,
    roomName: String,
    config: SeatingConfig,
    onDismiss: () -> Unit,
    onSaveRoomMap: (
        roomIndex: Int,
        mapConfig: RoomMapConfig,
        roomBlockedCells: Set<Pair<Int, Int>>,
        applyLayoutToAllRooms: Boolean
    ) -> Unit
) {
    val existingMap = config.mapConfigFor(roomIndex)
    var rows by remember { mutableIntStateOf(config.rowsForRoom(roomIndex)) }
    var cols by remember { mutableIntStateOf(config.colsForRoom(roomIndex)) }
    var doorPos by remember { mutableStateOf(existingMap.doorPosition) }
    var deskPos by remember { mutableStateOf(existingMap.teacherDeskPosition) }
    var winWall by remember { mutableStateOf(existingMap.windowWall) }
    var aisleCols by remember { mutableStateOf(existingMap.aisleAfterCols) }
    var aisleRows by remember { mutableStateOf(existingMap.aisleAfterRows) }

    // Initial blocked cells for this room
    val initialBlocked = remember(config.blockedBenches, roomIndex) {
        config.blockedBenches.mapNotNull { key ->
            val p = key.split(":")
            if (p.getOrNull(0)?.toIntOrNull() == roomIndex) {
                val r = p.getOrNull(1)?.toIntOrNull()
                val c = p.getOrNull(2)?.toIntOrNull()
                if (r != null && c != null) r to c else null
            } else null
        }.toSet()
    }
    var blockedCells by remember { mutableStateOf(initialBlocked) }

    val activeDeskCount = (0 until rows).sumOf { r ->
        (0 until cols).count { c -> (r to c) !in blockedCells }
    }
    val roomSeatCapacity = activeDeskCount * config.studentsPerBench

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, SlateBorder),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(RoyalIndigoContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Architecture,
                            contentDescription = null,
                            tint = RoyalIndigo,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "2D Floor Map: $roomName",
                            style = MaterialTheme.typography.titleLarge,
                            color = InkPrimary
                        )
                        Text(
                            text = "$activeDeskCount active desks • $roomSeatCapacity seats (${config.studentsPerBench}/bench)",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldTeal
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close 2D map designer", tint = InkMuted)
                    }
                }

                // 1. Custom Room Grid Size (Rows x Cols)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Room Rows", style = MaterialTheme.typography.labelLarge, color = InkPrimary)
                        Spacer(modifier = Modifier.height(4.dp))
                        CompactStepper(
                            value = rows,
                            min = 1,
                            max = SeatingConfig.MAX_ROWS_PER_ROOM,
                            onValueChange = { rows = it },
                            testTagPrefix = "map_designer_rows",
                            dialogLabel = "Room Rows"
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Room Columns", style = MaterialTheme.typography.labelLarge, color = InkPrimary)
                        Spacer(modifier = Modifier.height(4.dp))
                        CompactStepper(
                            value = cols,
                            min = 1,
                            max = SeatingConfig.MAX_COLS_PER_ROOM,
                            onValueChange = { cols = it },
                            testTagPrefix = "map_designer_cols",
                            dialogLabel = "Room Columns"
                        )
                    }
                }

                // 2. Interactive Live 2D Floor Plan Blueprint Preview (Tap any desk to block/unblock)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Interactive 2D Blueprint (Tap any desk to toggle Pillar / Blocked)",
                            style = MaterialTheme.typography.labelLarge,
                            color = InkPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        if (blockedCells.isNotEmpty()) {
                            TextButton(onClick = { blockedCells = emptySet() }) {
                                Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Reset Desks")
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFF8FAFC))
                            .border(2.dp, Color(0xFF1E293B), RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Front Wall & Teacher Desk preview
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (doorPos == DoorPosition.FRONT_LEFT) DoorPillTag() else Spacer(modifier = Modifier.width(44.dp))
                                Surface(
                                    shape = RoundedCornerShape(5.dp),
                                    color = Color(0xFF1E293B)
                                ) {
                                    Text(
                                        text = "FRONT / BLACKBOARD",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                                if (doorPos == DoorPosition.FRONT_RIGHT) DoorPillTag() else Spacer(modifier = Modifier.width(44.dp))
                            }

                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = when (deskPos) {
                                    TeacherDeskPosition.TOP_LEFT -> Alignment.CenterStart
                                    TeacherDeskPosition.TOP_CENTER -> Alignment.Center
                                    TeacherDeskPosition.TOP_RIGHT -> Alignment.CenterEnd
                                }
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = WarmAmberContainer,
                                    border = BorderStroke(1.dp, WarmAmber)
                                ) {
                                    Text(
                                        text = "Teacher Desk",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = OnWarmAmberContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            // Interactive Tappable Desk Cells with Aisles
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                var benchCounter = 1
                                for (r in 0 until rows) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        for (c in 0 until cols) {
                                            val num = benchCounter++
                                            val isCellBlocked = (r to c) in blockedCells
                                            Surface(
                                                onClick = {
                                                    blockedCells = if (isCellBlocked) {
                                                        blockedCells - (r to c)
                                                    } else {
                                                        blockedCells + (r to c)
                                                    }
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (isCellBlocked) Color(0xFFFEF2F2) else EmeraldTealContainer.copy(alpha = 0.7f),
                                                border = BorderStroke(
                                                    1.2.dp,
                                                    if (isCellBlocked) DangerRed else EmeraldTeal
                                                ),
                                                modifier = Modifier
                                                    .size(width = 56.dp, height = 48.dp)
                                                    .testTag("map_cell_${r}_$c")
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center
                                                ) {
                                                    Text(
                                                        text = if (isCellBlocked) "✕" else "B$num",
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontFamily = JetBrainsMonoFontFamily,
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        color = if (isCellBlocked) DangerRed else OnEmeraldTealContainer
                                                    )
                                                    Text(
                                                        text = if (isCellBlocked) "Empty" else "${config.studentsPerBench}s",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                                        color = if (isCellBlocked) DangerRed else InkMuted
                                                    )
                                                }
                                            }
                                            if (c in aisleCols && c < cols - 1) {
                                                Box(
                                                    modifier = Modifier
                                                        .width(18.dp)
                                                        .height(44.dp)
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(Color(0xFFDBEAFE)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text("↕", fontSize = 10.sp, color = RoyalIndigo)
                                                }
                                            }
                                        }
                                    }
                                    if (r in aisleRows && r < rows - 1) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(16.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Color(0xFFDBEAFE)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "AISLE",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                                                color = RoyalIndigo
                                            )
                                        }
                                    }
                                }
                            }

                            // Bottom indicator
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Door: ${doorPos.label}", style = MaterialTheme.typography.labelSmall, color = EmeraldTeal)
                                Text("Windows: ${winWall.label}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF0284C7))
                            }
                        }
                    }
                }

                // 3. Walking Aisles Toggles
                if (cols > 1) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Column Walking Aisles", style = MaterialTheme.typography.labelLarge, color = InkPrimary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (c in 0 until (cols - 1)) {
                                val selected = c in aisleCols
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        aisleCols = if (selected) aisleCols - c else aisleCols + c
                                    },
                                    label = { Text("After Col ${c + 1}") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RoyalIndigoContainer,
                                        selectedLabelColor = RoyalIndigo
                                    ),
                                    modifier = Modifier.testTag("aisle_col_$c")
                                )
                            }
                        }
                    }
                }

                if (rows > 1) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Row Walking Aisles", style = MaterialTheme.typography.labelLarge, color = InkPrimary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (r in 0 until (rows - 1)) {
                                val selected = r in aisleRows
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        aisleRows = if (selected) aisleRows - r else aisleRows + r
                                    },
                                    label = { Text("After Row ${r + 1}") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RoyalIndigoContainer,
                                        selectedLabelColor = RoyalIndigo
                                    )
                                )
                            }
                        }
                    }
                }

                // 4. Door, Teacher Desk, and Window Wall selectors
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Entry Door Position", style = MaterialTheme.typography.labelLarge, color = InkPrimary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        DoorPosition.entries.forEach { pos ->
                            FilterChip(
                                selected = doorPos == pos,
                                onClick = { doorPos = pos },
                                label = { Text(pos.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldTealContainer,
                                    selectedLabelColor = OnEmeraldTealContainer
                                )
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Teacher's Desk Position", style = MaterialTheme.typography.labelLarge, color = InkPrimary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        TeacherDeskPosition.entries.forEach { pos ->
                            FilterChip(
                                selected = deskPos == pos,
                                onClick = { deskPos = pos },
                                label = { Text(pos.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = WarmAmberContainer,
                                    selectedLabelColor = OnWarmAmberContainer
                                )
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Window Wall", style = MaterialTheme.typography.labelLarge, color = InkPrimary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        WindowWall.entries.forEach { w ->
                            FilterChip(
                                selected = winWall == w,
                                onClick = { winWall = w },
                                label = { Text(w.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoyalIndigoContainer,
                                    selectedLabelColor = RoyalIndigo
                                )
                            )
                        }
                    }
                }

                HorizontalDivider(color = SlateBorder.copy(alpha = 0.7f))

                // Action Buttons
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = InkPrimary)
                    }

                    val builtMapConfig = RoomMapConfig(
                        customRows = rows,
                        customCols = cols,
                        doorPosition = doorPos,
                        teacherDeskPosition = deskPos,
                        windowWall = winWall,
                        aisleAfterCols = aisleCols.filter { it in 0 until (cols - 1) }.toSet(),
                        aisleAfterRows = aisleRows.filter { it in 0 until (rows - 1) }.toSet()
                    )

                    if (config.roomCount > 1) {
                        OutlinedButton(
                            onClick = {
                                onSaveRoomMap(roomIndex, builtMapConfig, blockedCells, true)
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, EmeraldTeal),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Outlined.MeetingRoom, contentDescription = null, tint = EmeraldTeal, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Apply to All Rooms", color = EmeraldTeal)
                        }
                    }

                    Button(
                        onClick = {
                            onSaveRoomMap(roomIndex, builtMapConfig, blockedCells, false)
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalIndigo),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("save_room_2d_map_button")
                    ) {
                        Text("Save 2D Map", color = Color.White)
                    }
                }
            }
        }
    }
}
