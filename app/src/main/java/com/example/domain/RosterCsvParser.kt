package com.example.domain

import com.example.data.SeatingConfig
import com.example.data.StudentBatch
import com.example.data.StudentInputMode
import java.util.UUID

data class RosterImportResult(
    val batches: List<StudentBatch>,
    val totalStudents: Int
)

/**
 * Parses CSV, TSV (Excel/Sheets paste), bulk class-range shorthand, or plain-text student lists
 * into structured StudentBatch items.
 *
 * Supported formats:
 *  - Bulk Class Range shorthand:
 *      "Class 8A: 1-40"
 *      "Class 9B: 41 to 80"
 *      "Class 10A, 101-130"
 *  - 3+ columns (CSV/TSV): Class, Roll, Name (e.g. "Class 10A, 101, Aarav Mehta")
 *  - 2 columns (CSV/TSV):  Roll, Name  OR  Class, Name
 *  - 1 column:             One student name / roll per line
 */
object RosterCsvParser {

    private val rangeShorthandRegex = Regex(
        """^([^:,;\t]+?)\s*[:,\t;-]\s*([A-Za-z0-9_-]*?)(\d+)\s*(?:-|to|–|—)\s*([A-Za-z0-9_-]*?)(\d+)\s*$""",
        RegexOption.IGNORE_CASE
    )

    fun parse(
        rawText: String,
        defaultClassName: String = "Imported Class",
        startingColorIndex: Int = 0
    ): RosterImportResult {
        val rawLines = rawText
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .split("\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        if (rawLines.isEmpty()) {
            return RosterImportResult(emptyList(), 0)
        }

        val rangeBatches = mutableListOf<StudentBatch>()
        val remainingLines = mutableListOf<String>()

        for (line in rawLines) {
            val match = rangeShorthandRegex.matchEntire(line)
            if (match != null) {
                val cls = match.groupValues[1].trim().ifEmpty { defaultClassName }
                val prefix = match.groupValues[2].trim()
                val startNum = match.groupValues[3].toIntOrNull()
                val endNum = match.groupValues[5].toIntOrNull()
                if (startNum != null && endNum != null) {
                    val safeStart = minOf(startNum, endNum).coerceIn(1, SeatingConfig.MAX_ROLL_NUMBER)
                    val safeEnd = maxOf(startNum, endNum).coerceIn(
                        safeStart,
                        (safeStart + SeatingConfig.MAX_STUDENTS_PER_BATCH - 1).coerceAtMost(SeatingConfig.MAX_ROLL_NUMBER)
                    )
                    rangeBatches.add(
                        StudentBatch(
                            id = UUID.randomUUID().toString(),
                            className = cls,
                            inputMode = StudentInputMode.ROLL_RANGE,
                            rollPrefix = prefix,
                            rollStart = safeStart,
                            rollEnd = safeEnd,
                            colorIndex = startingColorIndex + rangeBatches.size
                        )
                    )
                    continue
                }
            }
            remainingLines.add(line)
        }

        val nameListBatches = if (remainingLines.isNotEmpty()) {
            parseTabularOrPlainLines(
                rawLines = remainingLines,
                defaultClassName = defaultClassName,
                startingColorIndex = startingColorIndex + rangeBatches.size
            )
        } else {
            emptyList()
        }

        val allBatches = rangeBatches + nameListBatches
        val total = allBatches.sumOf { it.studentCount() }
        return RosterImportResult(batches = allBatches, totalStudents = total)
    }

    /**
     * Generates multiple class batches in one click for bulk school setup
     * (e.g. Class 6 through Class 10, or Sections A, B, C, D with N students each).
     */
    fun generateMultiClassBatches(
        classNames: List<String>,
        studentsPerClass: Int,
        startingRoll: Int = 1,
        continuousRolls: Boolean = false,
        useClassPrefix: Boolean = false,
        startingColorIndex: Int = 0
    ): RosterImportResult {
        val cleanNames = classNames.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (cleanNames.isEmpty()) return RosterImportResult(emptyList(), 0)
        val safePerClass = studentsPerClass.coerceIn(1, SeatingConfig.MAX_BULK_STUDENTS_PER_CLASS)
        var cursorRoll = startingRoll.coerceIn(1, SeatingConfig.MAX_ROLL_NUMBER)

        val batches = cleanNames.mapIndexed { idx, name ->
            val start = if (continuousRolls) cursorRoll else startingRoll.coerceIn(1, SeatingConfig.MAX_ROLL_NUMBER)
            val end = (start + safePerClass - 1).coerceAtMost(SeatingConfig.MAX_ROLL_NUMBER)
            if (continuousRolls) {
                cursorRoll = (end + 1).coerceAtMost(SeatingConfig.MAX_ROLL_NUMBER)
            }
            val prefix = if (useClassPrefix) {
                name.replace(Regex("[^A-Za-z0-9]"), "").take(4).uppercase() + "-"
            } else {
                ""
            }
            StudentBatch(
                id = UUID.randomUUID().toString(),
                className = name,
                inputMode = StudentInputMode.ROLL_RANGE,
                rollPrefix = prefix,
                rollStart = start,
                rollEnd = end,
                colorIndex = startingColorIndex + idx
            )
        }
        return RosterImportResult(
            batches = batches,
            totalStudents = batches.sumOf { it.studentCount() }
        )
    }

    private fun parseTabularOrPlainLines(
        rawLines: List<String>,
        defaultClassName: String,
        startingColorIndex: Int
    ): List<StudentBatch> {
        val firstCells = splitCsvRow(rawLines.first()).map { it.lowercase() }
        val looksLikeHeader = firstCells.any { cell ->
            cell in setOf("name", "student", "student name", "roll", "roll no", "roll number", "class", "section", "grade")
        }

        val dataLines = if (looksLikeHeader && rawLines.size > 1) rawLines.drop(1) else rawLines
        val headerCols = if (looksLikeHeader) firstCells else emptyList()

        val classColIdx = headerCols.indexOfFirst { it.contains("class") || it.contains("grade") || it.contains("section") }
        val rollColIdx = headerCols.indexOfFirst { it.contains("roll") || it == "id" || it == "no" }
        val nameColIdx = headerCols.indexOfFirst { it.contains("name") || it.contains("student") }

        val grouped = linkedMapOf<String, MutableList<String>>()

        for (line in dataLines) {
            val cols = splitCsvRow(line)
            if (cols.isEmpty()) continue

            val (className, displayEntry) = when {
                looksLikeHeader && cols.size >= 2 -> {
                    val cls = cols.getOrNull(classColIdx)?.takeIf { it.isNotBlank() } ?: defaultClassName
                    val roll = cols.getOrNull(rollColIdx)?.takeIf { it.isNotBlank() }
                    val name = cols.getOrNull(nameColIdx)?.takeIf { it.isNotBlank() }
                    val label = when {
                        roll != null && name != null -> "$roll - $name"
                        name != null -> name
                        roll != null -> "Roll $roll"
                        else -> cols.joinToString(" - ")
                    }
                    cls to label
                }
                cols.size >= 3 -> {
                    val cls = cols[0].ifBlank { defaultClassName }
                    val roll = cols[1].trim()
                    val name = cols[2].trim()
                    val label = if (roll.isNotEmpty() && name.isNotEmpty()) "$roll - $name" else (name.ifEmpty { roll })
                    cls to label
                }
                cols.size == 2 -> {
                    val first = cols[0].trim()
                    val second = cols[1].trim()
                    if (first.startsWith("class", ignoreCase = true) || first.startsWith("grade", ignoreCase = true)) {
                        first to second
                    } else {
                        defaultClassName to "$first - $second"
                    }
                }
                else -> defaultClassName to cols[0]
            }

            if (displayEntry.isNotBlank()) {
                grouped.getOrPut(className) { mutableListOf() }.add(displayEntry)
            }
        }

        return grouped.entries.mapIndexed { idx, (className, entries) ->
            StudentBatch(
                id = UUID.randomUUID().toString(),
                className = className,
                inputMode = StudentInputMode.NAME_LIST,
                namesText = entries.joinToString("\n"),
                colorIndex = startingColorIndex + idx
            )
        }
    }

    private fun splitCsvRow(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                (ch == ',' || ch == '\t' || ch == ';') && !inQuotes -> {
                    result.add(current.toString().trim())
                    current.clear()
                }
                else -> current.append(ch)
            }
        }
        result.add(current.toString().trim())
        return result.filterIndexed { i, v -> v.isNotEmpty() || i < result.lastIndex }
    }
}
