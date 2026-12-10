package com.example.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EventSeat
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.EmeraldTeal
import com.example.ui.theme.EmeraldTealContainer
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnEmeraldTealContainer
import com.example.ui.theme.OnRoyalIndigoContainer
import com.example.ui.theme.OnWarmAmberContainer
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.RoyalIndigoContainer
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WarmAmberContainer
import com.example.viewmodel.ExamDeskUiState

@Composable
fun HomeDashboardScreen(
    uiState: ExamDeskUiState,
    onOpenSeating: () -> Unit,
    onOpenNotices: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 1040.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Hero Editorial Banner Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_dashboard_banner_1796811508683),
                        contentDescription = "Organized examination hall and notice board illustration",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Left-to-right readability veil keeping artwork bright on the right
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colorStops = arrayOf(
                                        0.0f to SurfaceWhite.copy(alpha = 0.96f),
                                        0.52f to SurfaceWhite.copy(alpha = 0.88f),
                                        0.80f to SurfaceWhite.copy(alpha = 0.25f),
                                        1.0f to Color.Transparent
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(0.72f)
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = EmeraldTealContainer,
                            border = BorderStroke(1.dp, EmeraldTeal.copy(alpha = 0.25f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldTeal,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Auto-saved on device",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = OnEmeraldTealContainer
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Exam Seating & Notice Hub",
                                style = MaterialTheme.typography.headlineMedium,
                                color = InkPrimary
                            )
                            Text(
                                text = "Organize exam rooms, mix classes against cheating, assign invigilators, and publish A4 school circulars.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSecondary,
                                maxLines = 3
                            )
                        }
                    }
                }
            }

            // Quick-Stat Summary Cards
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Workspace Overview",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPrimary
                )

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val isWide = maxWidth >= 660.dp
                    val stats = listOf(
                        StatCardData(
                            label = "Rooms Configured",
                            value = uiState.roomsConfiguredCount.toString(),
                            helper = "${uiState.seatingConfig.totalBenchesPerRoom} benches / room",
                            icon = Icons.Outlined.MeetingRoom,
                            accent = RoyalIndigo,
                            container = RoyalIndigoContainer,
                            onContainer = OnRoyalIndigoContainer
                        ),
                        StatCardData(
                            label = "Student Capacity",
                            value = uiState.totalStudentCapacity.toString(),
                            helper = "${uiState.seatingConfig.totalConfiguredStudents} students entered",
                            icon = Icons.Outlined.Groups,
                            accent = EmeraldTeal,
                            container = EmeraldTealContainer,
                            onContainer = OnEmeraldTealContainer
                        ),
                        StatCardData(
                            label = "Teachers Assigned",
                            value = uiState.teachersAssignedCount.toString(),
                            helper = if (uiState.generatedPlan != null) "Active on exam duty" else "${uiState.seatingConfig.teachers.size} in roster",
                            icon = Icons.Outlined.Badge,
                            accent = WarmAmber,
                            container = WarmAmberContainer,
                            onContainer = OnWarmAmberContainer
                        ),
                        StatCardData(
                            label = "Notices Created",
                            value = uiState.noticesCreatedCount.toString(),
                            helper = "Saved & exported copies",
                            icon = Icons.Outlined.Description,
                            accent = RoyalIndigo,
                            container = RoyalIndigoContainer,
                            onContainer = OnRoyalIndigoContainer
                        )
                    )

                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            stats.forEach { stat ->
                                StatSummaryCard(
                                    data = stat,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StatSummaryCard(data = stats[0], modifier = Modifier.weight(1f))
                                StatSummaryCard(data = stats[1], modifier = Modifier.weight(1f))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StatSummaryCard(data = stats[2], modifier = Modifier.weight(1f))
                                StatSummaryCard(data = stats[3], modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Two Prominent Action Cards
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Launch Module",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPrimary
                )

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val sideBySide = maxWidth >= 680.dp
                    val seatingStatus = uiState.generatedPlan?.let {
                        "${it.totalSeated} seated across ${it.rooms.size} rooms"
                    } ?: "Ready to generate ${uiState.roomsConfiguredCount} rooms"

                    val noticeStatus = "Drafting: ${uiState.activeNotice.templateType.shortLabel}"

                    if (sideBySide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ModuleActionCard(
                                badgeNumber = "MODULE 1",
                                title = "Seating Arrangement Generator",
                                subtitle = "Configure rooms, rows × columns, student roll ranges or name lists, anti-cheating mixing, live seat swapping, and 1-room-per-page print charts.",
                                statusPill = seatingStatus,
                                icon = Icons.Outlined.EventSeat,
                                accentColor = RoyalIndigo,
                                containerColor = RoyalIndigoContainer,
                                onClick = onOpenSeating,
                                testTag = "dashboard_open_seating_card",
                                modifier = Modifier.weight(1f)
                            )
                            ModuleActionCard(
                                badgeNumber = "MODULE 2",
                                title = "Notice Board Creator",
                                subtitle = "Start from exam, holiday, PTM, or general templates, upload your school logo, customize borders and colors, and export A4 images or PDFs.",
                                statusPill = noticeStatus,
                                icon = Icons.Outlined.Campaign,
                                accentColor = EmeraldTeal,
                                containerColor = EmeraldTealContainer,
                                onClick = onOpenNotices,
                                testTag = "dashboard_open_notice_card",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            ModuleActionCard(
                                badgeNumber = "MODULE 1",
                                title = "Seating Arrangement Generator",
                                subtitle = "Configure rooms, benches, roll numbers or name lists, anti-cheating mixing, live seat swapping, and print-ready room charts.",
                                statusPill = seatingStatus,
                                icon = Icons.Outlined.EventSeat,
                                accentColor = RoyalIndigo,
                                containerColor = RoyalIndigoContainer,
                                onClick = onOpenSeating,
                                testTag = "dashboard_open_seating_card",
                                modifier = Modifier.fillMaxWidth()
                            )
                            ModuleActionCard(
                                badgeNumber = "MODULE 2",
                                title = "Notice Board Creator",
                                subtitle = "Start from exam, holiday, PTM, or general templates, upload your school logo, customize styles, and export A4 images or PDFs.",
                                statusPill = noticeStatus,
                                icon = Icons.Outlined.Campaign,
                                accentColor = EmeraldTeal,
                                containerColor = EmeraldTealContainer,
                                onClick = onOpenNotices,
                                testTag = "dashboard_open_notice_card",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Local Workspace Backup & Multi-Device Transfer Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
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
                                imageVector = Icons.Outlined.CloudOff,
                                contentDescription = null,
                                tint = RoyalIndigo,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Offline Backup & Staff Transfer",
                                style = MaterialTheme.typography.titleMedium,
                                color = InkPrimary
                            )
                            Text(
                                text = "Export all rooms, exam profiles (${uiState.examProfiles.size}), seating charts, and notices (${uiState.savedNotices.size}) as a .json file to share or restore on another staff device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onExportBackup,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalIndigo),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("dashboard_export_backup_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export Backup", color = Color.White)
                        }

                        OutlinedButton(
                            onClick = onImportBackup,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, EmeraldTeal),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("dashboard_import_backup_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.UploadFile,
                                contentDescription = null,
                                tint = EmeraldTeal,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore Backup", color = EmeraldTeal)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

private data class StatCardData(
    val label: String,
    val value: String,
    val helper: String,
    val icon: ImageVector,
    val accent: Color,
    val container: Color,
    val onContainer: Color
)

@Composable
private fun StatSummaryCard(
    data: StatCardData,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, SlateBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = data.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = InkSecondary
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(data.container),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = data.icon,
                        contentDescription = null,
                        tint = data.onContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = data.value,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = InkPrimary
            )
            Text(
                text = data.helper,
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted
            )
        }
    }
}

@Composable
private fun ModuleActionCard(
    badgeNumber: String,
    title: String,
    subtitle: String,
    statusPill: String,
    icon: ImageVector,
    accentColor: Color,
    containerColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, SlateBorder),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(containerColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = containerColor
                    ) {
                        Text(
                            text = badgeNumber,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = "Open $title",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = containerColor.copy(alpha = 0.6f)
            ) {
                Text(
                    text = statusPill,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}
