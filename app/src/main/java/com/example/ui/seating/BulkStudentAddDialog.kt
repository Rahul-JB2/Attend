package com.example.ui.seating

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.SeatingConfig
import com.example.data.StudentBatch
import com.example.domain.RosterCsvParser
import com.example.ui.theme.EmeraldTeal
import com.example.ui.theme.EmeraldTealContainer
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnEmeraldTealContainer
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.RoyalIndigoContainer
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurfaceVariant
import com.example.ui.theme.SurfaceWhite

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BulkStudentAddDialog(
    startingColorIndex: Int,
    onDismiss: () -> Unit,
    onConfirmBulkAdd: (batches: List<StudentBatch>, replaceExisting: Boolean) -> Unit
) {
    var activeMode by remember { mutableIntStateOf(0) } // 0 = Paste / Shorthand, 1 = Multi-Class Generator
    var replaceExisting by remember { mutableStateOf(false) }

    // Mode 0 state: Paste text / CSV / TSV / Class Range shorthand
    var rawPasteText by remember { mutableStateOf("") }
    var defaultClassName by remember { mutableStateOf("Class 10") }

    // Mode 1 state: Quick Multi-Class Generator
    var classNamesInput by remember { mutableStateOf("Class 6, Class 7, Class 8, Class 9, Class 10") }
    var studentsPerClass by remember { mutableIntStateOf(30) }
    var startingRoll by remember { mutableStateOf("1") }
    var continuousRolls by remember { mutableStateOf(false) }
    var useClassPrefix by remember { mutableStateOf(true) }

    val previewResult = remember(
        activeMode,
        rawPasteText,
        defaultClassName,
        classNamesInput,
        studentsPerClass,
        startingRoll,
        continuousRolls,
        useClassPrefix,
        startingColorIndex
    ) {
        if (activeMode == 0) {
            RosterCsvParser.parse(
                rawText = rawPasteText,
                defaultClassName = defaultClassName.trim().ifEmpty { "Imported Class" },
                startingColorIndex = startingColorIndex
            )
        } else {
            val names = classNamesInput.split(",", "\n").map { it.trim() }.filter { it.isNotEmpty() }
            val startRollInt = startingRoll.filter { it.isDigit() }.toIntOrNull() ?: 1
            RosterCsvParser.generateMultiClassBatches(
                classNames = names,
                studentsPerClass = studentsPerClass,
                startingRoll = startRollInt,
                continuousRolls = continuousRolls,
                useClassPrefix = useClassPrefix,
                startingColorIndex = startingColorIndex
            )
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, SlateBorder),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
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
                            imageVector = Icons.Outlined.GroupAdd,
                            contentDescription = null,
                            tint = RoyalIndigo,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Bulk Add Students",
                            style = MaterialTheme.typography.titleLarge,
                            color = InkPrimary
                        )
                        Text(
                            text = "Paste from Excel/Sheets, enter class roll ranges, or generate multiple classes at once.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close bulk add dialog",
                            tint = InkMuted
                        )
                    }
                }

                // Mode Switcher
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SlateSurfaceVariant,
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            Triple(0, "Paste / Shorthand", Icons.Outlined.ContentPaste),
                            Triple(1, "Multi-Class Generator", Icons.Outlined.Layers)
                        ).forEach { (idx, title, icon) ->
                            val selected = activeMode == idx
                            Surface(
                                onClick = { activeMode = idx },
                                shape = RoundedCornerShape(9.dp),
                                color = if (selected) RoyalIndigo else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("bulk_mode_tab_$idx")
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (selected) Color.White else InkMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) Color.White else InkPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                if (activeMode == 0) {
                    // Paste Spreadsheet / CSV / Shorthand Ranges
                    OutlinedTextField(
                        value = defaultClassName,
                        onValueChange = { defaultClassName = it },
                        label = { Text("Default Class (if lines have only names)") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = cleanTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = rawPasteText,
                        onValueChange = { rawPasteText = it },
                        label = { Text("Paste Student List or Class Ranges") },
                        placeholder = {
                            Text(
                                "Examples:\nClass 8A: 1-35\nClass 9B: 36-70\n\nOR paste CSV / Excel rows:\nClass 10A, 101, Aarav Mehta\nClass 10A, 102, Diya Patel"
                            )
                        },
                        minLines = 6,
                        maxLines = 10,
                        shape = RoundedCornerShape(10.dp),
                        colors = cleanTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bulk_paste_input")
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                rawPasteText = "Class 8A: 1-30\nClass 8B: 31-60\nClass 9A: 1-30\nClass 9B: 31-60"
                            },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Sample Ranges", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = {
                                rawPasteText = "Class, Roll, Name\nClass 10A, 101, Aarav Mehta\nClass 10A, 102, Diya Patel\nClass 10A, 103, Rohan Singh\nClass 10B, 201, Ananya Verma\nClass 10B, 202, Kabir Nair"
                            },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Sample CSV", style = MaterialTheme.typography.labelSmall)
                        }
                        if (rawPasteText.isNotEmpty()) {
                            TextButton(onClick = { rawPasteText = "" }) {
                                Text("Clear", color = InkMuted)
                            }
                        }
                    }
                } else {
                    // Quick Multi-Class Generator
                    OutlinedTextField(
                        value = classNamesInput,
                        onValueChange = { classNamesInput = it },
                        label = { Text("Class / Section Names (comma-separated)") },
                        supportingText = { Text("e.g., Class 6, Class 7, Class 8, Class 9, Class 10 or 8A, 8B, 8C, 8D") },
                        minLines = 2,
                        maxLines = 3,
                        shape = RoundedCornerShape(10.dp),
                        colors = cleanTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bulk_multiclass_names_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Students per Class",
                                style = MaterialTheme.typography.labelLarge,
                                color = InkPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            CompactStepper(
                                value = studentsPerClass,
                                min = 1,
                                max = SeatingConfig.MAX_BULK_STUDENTS_PER_CLASS,
                                onValueChange = { studentsPerClass = it },
                                testTagPrefix = "bulk_students_per_class",
                                dialogLabel = "Students per Class"
                            )
                        }

                        OutlinedTextField(
                            value = startingRoll,
                            onValueChange = { startingRoll = it.filter { ch -> ch.isDigit() }.take(6) },
                            label = { Text("Start Roll #") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(10.dp),
                            colors = cleanTextFieldColors(),
                            modifier = Modifier.weight(0.85f)
                        )
                    }

                    // Quick batch size presets for large schools
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(30, 60, 100, 250, 500).forEach { preset ->
                            FilterChip(
                                selected = studentsPerClass == preset,
                                onClick = { studentsPerClass = preset },
                                label = { Text("$preset/class") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoyalIndigoContainer,
                                    selectedLabelColor = RoyalIndigo
                                )
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = continuousRolls,
                            onClick = { continuousRolls = !continuousRolls },
                            label = { Text(if (continuousRolls) "Continuous Roll Numbers" else "Reset Roll # Per Class") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalIndigoContainer,
                                selectedLabelColor = RoyalIndigo
                            )
                        )
                        FilterChip(
                            selected = useClassPrefix,
                            onClick = { useClassPrefix = !useClassPrefix },
                            label = { Text("Add Class Prefix (e.g. C8-1)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldTealContainer,
                                selectedLabelColor = OnEmeraldTealContainer
                            )
                        )
                    }
                }

                // Append vs Replace toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Replace existing class list",
                            style = MaterialTheme.typography.titleSmall,
                            color = InkPrimary
                        )
                        Text(
                            text = if (replaceExisting) "Replaces current classes with this bulk list." else "Appends these new classes below your existing classes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }
                    Switch(
                        checked = replaceExisting,
                        onCheckedChange = { replaceExisting = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = RoyalIndigo)
                    )
                }

                // Live Preview Summary Pill
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (previewResult.totalStudents > 0) EmeraldTealContainer.copy(alpha = 0.7f) else SlateSurfaceVariant,
                    border = BorderStroke(
                        1.dp,
                        if (previewResult.totalStudents > 0) EmeraldTeal.copy(alpha = 0.45f) else SlateBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (previewResult.totalStudents > 0) {
                                "Ready: ${previewResult.batches.size} class batch(es)"
                            } else {
                                "Enter or paste students above to preview"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (previewResult.totalStudents > 0) OnEmeraldTealContainer else InkMuted
                        )
                        if (previewResult.totalStudents > 0) {
                            Text(
                                text = "+${previewResult.totalStudents} students",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = EmeraldTeal
                            )
                        }
                    }
                }

                HorizontalDivider(color = SlateBorder.copy(alpha = 0.7f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = InkPrimary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (previewResult.batches.isNotEmpty()) {
                                onConfirmBulkAdd(previewResult.batches, replaceExisting)
                            }
                        },
                        enabled = previewResult.totalStudents > 0,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalIndigo),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("confirm_bulk_add_button")
                    ) {
                        Text(
                            text = if (replaceExisting) "Replace All (${previewResult.totalStudents})" else "Add ${previewResult.totalStudents} Students",
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
