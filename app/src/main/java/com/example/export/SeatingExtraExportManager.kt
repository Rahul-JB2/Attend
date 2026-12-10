package com.example.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import com.example.R
import com.example.data.BenchSlot
import com.example.data.DoorPosition
import com.example.data.GeneratedSeatingPlan
import com.example.data.RoomAllocation
import com.example.data.StudentSeat
import com.example.data.TeacherDeskPosition
import com.example.data.WindowWall
import com.example.data.defaultFormattedDate
import com.example.ui.theme.classTagColorFor
import java.io.File
import java.io.FileOutputStream

/**
 * Generates additional exam-day operational PDFs:
 * 1. Room-wise Student Attendance Sheets
 * 2. Master Invigilator Duty Roster
 * 3. Cut-out Bench Desk Slips
 * 4. Large-font Room Door Summary Charts
 */
object SeatingExtraExportManager {

    private fun exportsDir(context: Context): File =
        File(context.cacheDir, "exports").apply { mkdirs() }

    private fun fonts(context: Context): Triple<Typeface, Typeface, Typeface> {
        val sans = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF
        val mono = ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE
        val serif = ResourcesCompat.getFont(context, R.font.playfair_display) ?: Typeface.SERIF
        return Triple(sans, mono, serif)
    }

    // -------------------------------------------------------------------------
    // 1. Room-Wise Student Attendance Sheets PDF
    // -------------------------------------------------------------------------
    fun createAttendanceSheetsPdf(
        context: Context,
        plan: GeneratedSeatingPlan,
        schoolName: String,
        examTitle: String = "Examination Attendance Sheet"
    ): File {
        val pdf = PdfDocument()
        val (sans, mono, _) = fonts(context)
        val pageW = 595
        val pageH = 842
        val rowsPerPage = 24
        var pageNum = 1

        plan.rooms.forEach { room ->
            val studentsWithBench = mutableListOf<Pair<Int, StudentSeat>>()
            room.benches.filterNot { it.isBlocked }.forEach { bench ->
                bench.seats.filterNotNull().forEach { student ->
                    studentsWithBench.add(bench.benchNumber to student)
                }
            }
            val chunks = if (studentsWithBench.isEmpty()) {
                listOf(emptyList())
            } else {
                studentsWithBench.chunked(rowsPerPage)
            }

            chunks.forEachIndexed { chunkIdx, chunk ->
                val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create()
                val page = pdf.startPage(pageInfo)
                drawAttendancePage(
                    canvas = page.canvas,
                    width = pageW.toFloat(),
                    height = pageH.toFloat(),
                    room = room,
                    schoolName = schoolName,
                    examTitle = examTitle,
                    entries = chunk,
                    startSrNo = chunkIdx * rowsPerPage + 1,
                    sheetIndex = chunkIdx + 1,
                    totalRoomSheets = chunks.size,
                    sans = sans,
                    mono = mono
                )
                pdf.finishPage(page)
                pageNum++
            }
        }

        val outFile = File(exportsDir(context), "ExamDesk_Attendance_Sheets.pdf")
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()
        return outFile
    }

    private fun drawAttendancePage(
        canvas: Canvas,
        width: Float,
        height: Float,
        room: RoomAllocation,
        schoolName: String,
        examTitle: String,
        entries: List<Pair<Int, StudentSeat>>,
        startSrNo: Int,
        sheetIndex: Int,
        totalRoomSheets: Int,
        sans: Typeface,
        mono: Typeface
    ) {
        canvas.drawColor(Color.WHITE)
        val margin = 32f
        val contentW = width - margin * 2

        // Header Banner
        val bannerRect = RectF(margin, margin, width - margin, margin + 62f)
        canvas.drawRoundRect(bannerRect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F766E")
        })
        val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.create(sans, Typeface.BOLD)
            textSize = 14.5f
        }
        val subP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CCFBF1")
            typeface = sans
            textSize = 10f
        }
        canvas.drawText(schoolName.ifBlank { "EXAMDESK SCHOOL" }.uppercase(), margin + 14f, margin + 23f, titleP)
        canvas.drawText(
            "$examTitle  •  ${room.roomName} (Sheet $sheetIndex/$totalRoomSheets)",
            margin + 14f,
            margin + 44f,
            subP
        )

        // Room Info Strip
        val metaTop = margin + 72f
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            typeface = Typeface.create(sans, Typeface.BOLD)
            textSize = 9.5f
        }
        val invText = room.assignedTeachers.ifEmpty { listOf("Unassigned") }.joinToString(", ")
        canvas.drawText("Room: ${room.roomName}   |   Invigilator: $invText", margin, metaTop, metaPaint)
        metaPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("Date: ${defaultFormattedDate()}   |   Total Seated: ${room.occupiedCount}", width - margin, metaTop, metaPaint)
        metaPaint.textAlign = Paint.Align.LEFT

        // Table Header
        val tableTop = metaTop + 14f
        val rowH = 24.5f
        val colWidths = floatArrayOf(36f, 155f, 92f, 52f, 130f, contentW - 465f)
        val headers = listOf("Sr.", "Roll No. / Student", "Class", "Bench", "Student Signature", "Status")

        val headerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F1F5F9") }
        val borderP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val thText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            typeface = Typeface.create(sans, Typeface.BOLD)
            textSize = 9f
        }
        val tdText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            typeface = sans
            textSize = 9f
        }
        val tdMono = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            typeface = Typeface.create(mono, Typeface.BOLD)
            textSize = 9f
        }

        canvas.drawRect(margin, tableTop, width - margin, tableTop + rowH, headerBg)
        canvas.drawRect(margin, tableTop, width - margin, tableTop + rowH, borderP)
        var x = margin
        headers.forEachIndexed { idx, h ->
            canvas.drawText(h, x + 6f, tableTop + 15.5f, thText)
            x += colWidths[idx]
            if (idx < headers.lastIndex) {
                canvas.drawLine(x, tableTop, x, tableTop + rowH, borderP)
            }
        }

        // Table Rows
        var y = tableTop + rowH
        entries.forEachIndexed { idx, (benchNo, student) ->
            if (idx % 2 == 1) {
                canvas.drawRect(
                    margin, y, width - margin, y + rowH,
                    Paint().apply { color = Color.parseColor("#F8FAFC") }
                )
            }
            canvas.drawRect(margin, y, width - margin, y + rowH, borderP)
            var cx = margin
            val cells = listOf(
                "${startSrNo + idx}",
                student.displayLabel,
                student.className,
                "B$benchNo",
                "",
                "[ P ]  [ A ]"
            )
            cells.forEachIndexed { cIdx, text ->
                val paint = if (cIdx == 1 || cIdx == 3) tdMono else tdText
                canvas.drawText(truncate(text, paint, colWidths[cIdx] - 10f), cx + 6f, y + 15.5f, paint)
                cx += colWidths[cIdx]
                if (cIdx < cells.lastIndex) {
                    canvas.drawLine(cx, y, cx, y + rowH, borderP)
                }
            }
            y += rowH
        }

        // Tally & Invigilator Footer Box
        val footerTop = height - margin - 68f
        val footerBox = RectF(margin, footerTop, width - margin, height - margin - 14f)
        canvas.drawRoundRect(footerBox, 6f, 6f, Paint().apply { color = Color.parseColor("#F8FAFC") })
        canvas.drawRoundRect(footerBox, 6f, 6f, borderP)

        val tallyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            typeface = Typeface.create(sans, Typeface.BOLD)
            textSize = 9.5f
        }
        canvas.drawText("Total Assigned: ${room.occupiedCount}      Present: _______      Absent: _______", margin + 12f, footerTop + 21f, tallyPaint)
        canvas.drawText("Absentee Roll Nos.: _______________________________________________", margin + 12f, footerTop + 42f, tdText)

        tallyPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("Invigilator Signature: ___________________", width - margin - 12f, footerTop + 42f, tallyPaint)
    }

    // -------------------------------------------------------------------------
    // 2. Master Invigilator Duty Roster PDF
    // -------------------------------------------------------------------------
    fun createInvigilatorDutyRosterPdf(
        context: Context,
        plan: GeneratedSeatingPlan,
        schoolName: String,
        examTitle: String = "Invigilator Duty Roster"
    ): File {
        val pdf = PdfDocument()
        val (sans, mono, _) = fonts(context)
        val pageW = 842 // A4 Landscape for wide duty table
        val pageH = 595
        val rowsPerPage = 14
        val chunks = plan.rooms.chunked(rowsPerPage).ifEmpty { listOf(emptyList()) }

        chunks.forEachIndexed { pageIdx, roomChunk ->
            val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageIdx + 1).create()
            val page = pdf.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            val margin = 34f
            val contentW = pageW - margin * 2

            // Warm Amber / Indigo Header
            val headerRect = RectF(margin, margin, pageW - margin, margin + 62f)
            canvas.drawRoundRect(headerRect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#312E81")
            })
            val hTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                typeface = Typeface.create(sans, Typeface.BOLD)
                textSize = 16f
            }
            val hSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E0E7FF")
                typeface = sans
                textSize = 10f
            }
            canvas.drawText("${schoolName.ifBlank { "EXAMDESK SCHOOL" }.uppercase()} — MASTER INVIGILATOR DUTY CHART", margin + 16f, margin + 25f, hTitle)
            canvas.drawText(
                "$examTitle   •   Date: ${defaultFormattedDate()}   •   Total Rooms: ${plan.rooms.size}   •   Total Students: ${plan.totalSeated}",
                margin + 16f,
                margin + 46f,
                hSub
            )

            // Table
            val tableTop = margin + 78f
            val rowH = 28f
            val colW = floatArrayOf(38f, 110f, 82f, 185f, 195f, 76f, contentW - 686f)
            val headers = listOf("Sr.", "Exam Room", "Students", "Classes Seated", "Assigned Invigilator(s)", "Reporting", "Signature")

            val borderP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBD5E1")
                style = Paint.Style.STROKE
                strokeWidth = 0.8f
            }
            val headerBg = Paint().apply { color = Color.parseColor("#FEF3C7") }
            val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#92400E")
                typeface = Typeface.create(sans, Typeface.BOLD)
                textSize = 9.5f
            }
            val tdPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1E293B")
                typeface = sans
                textSize = 9.5f
            }
            val tdBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                typeface = Typeface.create(sans, Typeface.BOLD)
                textSize = 9.5f
            }
            val tdMono = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F766E")
                typeface = Typeface.create(mono, Typeface.BOLD)
                textSize = 9.5f
            }

            canvas.drawRect(margin, tableTop, pageW - margin, tableTop + rowH, headerBg)
            canvas.drawRect(margin, tableTop, pageW - margin, tableTop + rowH, borderP)
            var x = margin
            headers.forEachIndexed { i, h ->
                canvas.drawText(h, x + 6f, tableTop + 17.5f, thPaint)
                x += colW[i]
                if (i < headers.lastIndex) canvas.drawLine(x, tableTop, x, tableTop + rowH, borderP)
            }

            var y = tableTop + rowH
            roomChunk.forEachIndexed { idx, room ->
                if (idx % 2 == 1) {
                    canvas.drawRect(margin, y, pageW - margin, y + rowH, Paint().apply { color = Color.parseColor("#F8FAFC") })
                }
                canvas.drawRect(margin, y, pageW - margin, y + rowH, borderP)

                val classBreakdown = room.benches
                    .filterNot { it.isBlocked }
                    .flatMap { it.seats }
                    .filterNotNull()
                    .groupBy { it.className }
                    .entries
                    .joinToString(", ") { (cls, list) -> "$cls (${list.size})" }
                    .ifEmpty { "Empty" }

                val teachers = room.assignedTeachers.ifEmpty { listOf("Unassigned") }.joinToString(" & ")
                val cells = listOf(
                    "${pageIdx * rowsPerPage + idx + 1}",
                    room.roomName,
                    "${room.occupiedCount} / ${room.capacity}",
                    classBreakdown,
                    teachers,
                    "8:15 AM",
                    ""
                )

                var cx = margin
                cells.forEachIndexed { cIdx, text ->
                    val p = when (cIdx) {
                        1, 4 -> tdBold
                        2 -> tdMono
                        else -> tdPaint
                    }
                    canvas.drawText(truncate(text, p, colW[cIdx] - 10f), cx + 6f, y + 17.5f, p)
                    cx += colW[cIdx]
                    if (cIdx < cells.lastIndex) canvas.drawLine(cx, y, cx, y + rowH, borderP)
                }
                y += rowH
            }

            // Footer
            val footerY = pageH - margin - 14f
            canvas.drawText(
                "Note: Invigilators are requested to collect question paper packets from the Examination Control Room 15 minutes before reporting time.",
                margin,
                footerY - 12f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#64748B"); typeface = sans; textSize = 8.5f }
            )
            canvas.drawText(
                "Exam Controller Signature: ________________________",
                pageW - margin - 230f,
                footerY + 4f,
                tdBold
            )

            pdf.finishPage(page)
        }

        val outFile = File(exportsDir(context), "ExamDesk_Invigilator_Duty_Roster.pdf")
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()
        return outFile
    }

    // -------------------------------------------------------------------------
    // 3. Printable Cut-Out Bench Desk Slips PDF
    // -------------------------------------------------------------------------
    fun createDeskSlipsPdf(context: Context, plan: GeneratedSeatingPlan): File {
        val pdf = PdfDocument()
        val (sans, mono, _) = fonts(context)
        val pageW = 595
        val pageH = 842

        // Gather all active benches that have at least 1 seated student
        val slipItems = mutableListOf<Pair<RoomAllocation, BenchSlot>>()
        plan.rooms.forEach { room ->
            room.benches.filter { !it.isBlocked && it.seats.any { s -> s != null } }.forEach { bench ->
                slipItems.add(room to bench)
            }
        }

        val cols = 2
        val rows = 6
        val perPage = cols * rows
        val chunks = slipItems.chunked(perPage).ifEmpty { listOf(emptyList()) }

        val dashedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            style = Paint.Style.STROKE
            strokeWidth = 1f
            pathEffect = DashPathEffect(floatArrayOf(5f, 4f), 0f)
        }
        val headerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#4F46E5") }
        val roomLabelP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.create(sans, Typeface.BOLD)
            textSize = 9.5f
        }
        val benchLabelP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E0E7FF")
            typeface = Typeface.create(mono, Typeface.BOLD)
            textSize = 9f
            textAlign = Paint.Align.RIGHT
        }
        val rollP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            typeface = Typeface.create(mono, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val clsP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(sans, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            textSize = 8f
        }

        chunks.forEachIndexed { pageIdx, chunk ->
            val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageIdx + 1).create()
            val page = pdf.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            val margin = 26f
            val topHeaderH = 26f
            canvas.drawText(
                "CUT-OUT BENCH DESK SLIPS  •  Cut along dashed lines and paste on exam desks (Page ${pageIdx + 1}/${chunks.size})",
                margin,
                margin + 12f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#475569"); typeface = sans; textSize = 9f }
            )

            val gapX = 14f
            val gapY = 12f
            val slipW = (pageW - margin * 2 - gapX * (cols - 1)) / cols
            val slipH = (pageH - margin * 2 - topHeaderH - gapY * (rows - 1)) / rows

            chunk.forEachIndexed { idx, (room, bench) ->
                val r = idx / cols
                val c = idx % cols
                val x = margin + c * (slipW + gapX)
                val y = margin + topHeaderH + r * (slipH + gapY)
                val slipRect = RectF(x, y, x + slipW, y + slipH)

                canvas.drawRect(slipRect, dashedPaint)

                // Top slip bar
                val barH = 22f
                canvas.drawRect(x + 2f, y + 2f, x + slipW - 2f, y + barH, headerBg)
                canvas.drawText(room.roomName.uppercase(), x + 8f, y + 15.5f, roomLabelP)
                canvas.drawText("BENCH #${bench.benchNumber} (R${bench.row + 1} C${bench.col + 1})", x + slipW - 8f, y + 15.5f, benchLabelP)

                // Seats row inside slip
                val seatGap = 6f
                val innerTop = y + barH + 8f
                val innerBottom = y + slipH - 8f
                val seatCount = bench.seats.size.coerceAtLeast(1)
                val seatW = (slipW - 14f - seatGap * (seatCount - 1)) / seatCount

                bench.seats.forEachIndexed { sIdx, student ->
                    val sx = x + 7f + sIdx * (seatW + seatGap)
                    val sRect = RectF(sx, innerTop, sx + seatW, innerBottom)
                    if (student != null) {
                        val tagColor = classTagColorFor(student.colorIndex)
                        canvas.drawRoundRect(
                            sRect, 5f, 5f,
                            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ColorUtils.setAlphaComponent(tagColor.hexInt, 24) }
                        )
                        canvas.drawRoundRect(
                            sRect, 5f, 5f,
                            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = ColorUtils.setAlphaComponent(tagColor.hexInt, 160)
                                style = Paint.Style.STROKE
                                strokeWidth = 0.9f
                            }
                        )
                        val cx = sx + seatW / 2f
                        val sH = innerBottom - innerTop
                        rollP.textSize = if (seatCount == 3) 10f else 12.5f
                        clsP.color = tagColor.hexInt
                        canvas.drawText(truncate(student.displayLabel, rollP, seatW - 8f), cx, innerTop + sH * 0.48f, rollP)
                        canvas.drawText(truncate(student.className, clsP, seatW - 8f), cx, innerTop + sH * 0.78f, clsP)
                    } else {
                        canvas.drawRoundRect(
                            sRect, 5f, 5f,
                            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = Color.parseColor("#E2E8F0")
                                style = Paint.Style.STROKE
                                strokeWidth = 0.8f
                            }
                        )
                    }
                }
            }

            pdf.finishPage(page)
        }

        val outFile = File(exportsDir(context), "ExamDesk_Desk_Slips.pdf")
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()
        return outFile
    }

    // -------------------------------------------------------------------------
    // 4. Large-Font Room Door Summary Charts PDF (1 Room Per Page)
    // -------------------------------------------------------------------------
    fun createRoomDoorSummaryPdf(
        context: Context,
        plan: GeneratedSeatingPlan,
        schoolName: String,
        examTitle: String = "EXAMINATION ROOM DOOR CHART"
    ): File {
        val pdf = PdfDocument()
        val (sans, mono, serif) = fonts(context)
        val pageW = 595
        val pageH = 842

        plan.rooms.forEachIndexed { idx, room ->
            val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, idx + 1).create()
            val page = pdf.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            val margin = 36f
            val contentW = pageW - margin * 2

            // Outer Double Frame
            canvas.drawRect(
                margin - 8f, margin - 8f, pageW - margin + 8f, pageH - margin + 8f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#312E81")
                    style = Paint.Style.STROKE
                    strokeWidth = 3f
                }
            )
            canvas.drawRect(
                margin, margin, pageW - margin, pageH - margin,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#A5B4FC")
                    style = Paint.Style.STROKE
                    strokeWidth = 1f
                }
            )

            // School Title
            val schoolP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#334155")
                typeface = Typeface.create(serif, Typeface.BOLD)
                textSize = 15f
                textAlign = Paint.Align.CENTER
            }
            val examP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#4F46E5")
                typeface = Typeface.create(sans, Typeface.BOLD)
                textSize = 11f
                letterSpacing = 0.12f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(schoolName.ifBlank { "SCHOOL EXAMINATION HALL" }.uppercase(), pageW / 2f, margin + 36f, schoolP)
            canvas.drawText(examTitle.uppercase(), pageW / 2f, margin + 58f, examP)

            // Giant Room Name Box
            val roomBox = RectF(margin + 24f, margin + 76f, pageW - margin - 24f, margin + 178f)
            canvas.drawRoundRect(roomBox, 14f, 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#4F46E5")
            })
            val bigRoomP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                typeface = Typeface.create(sans, Typeface.BOLD)
                textSize = 44f
                textAlign = Paint.Align.CENTER
            }
            val roomSubP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E0E7FF")
                typeface = Typeface.create(sans, Typeface.BOLD)
                textSize = 12f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(room.roomName.uppercase(), pageW / 2f, margin + 136f, bigRoomP)
            canvas.drawText(
                "Total Students Seated: ${room.occupiedCount}   •   Benches: ${room.rows} × ${room.cols} (${room.studentsPerBench}/bench)",
                pageW / 2f,
                margin + 162f,
                roomSubP
            )

            // Class-wise Roll Ranges Section
            var y = margin + 216f
            val secTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                typeface = Typeface.create(sans, Typeface.BOLD)
                textSize = 14f
            }
            canvas.drawText("SEATING ROLL NUMBER RANGES", margin + 24f, y, secTitle)
            y += 16f

            val grouped = room.benches
                .filterNot { it.isBlocked }
                .flatMap { it.seats }
                .filterNotNull()
                .groupBy { it.className to it.colorIndex }

            val clsNameP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(sans, Typeface.BOLD)
                textSize = 16f
            }
            val rangeP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                typeface = Typeface.create(mono, Typeface.BOLD)
                textSize = 18f
            }
            val countP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#475569")
                typeface = Typeface.create(sans, Typeface.BOLD)
                textSize = 12f
                textAlign = Paint.Align.RIGHT
            }

            if (grouped.isEmpty()) {
                canvas.drawText("No students assigned to this room.", margin + 24f, y + 32f, secTitle)
            } else {
                grouped.entries.forEach { (key, students) ->
                    val (className, colorIdx) = key
                    val palette = classTagColorFor(colorIdx)
                    val cardH = 74f
                    val cardRect = RectF(margin + 24f, y, pageW - margin - 24f, y + cardH)
                    canvas.drawRoundRect(
                        cardRect, 10f, 10f,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ColorUtils.setAlphaComponent(palette.hexInt, 22) }
                    )
                    canvas.drawRoundRect(
                        cardRect, 10f, 10f,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = ColorUtils.setAlphaComponent(palette.hexInt, 140)
                            style = Paint.Style.STROKE
                            strokeWidth = 1.4f
                        }
                    )

                    clsNameP.color = palette.hexInt
                    canvas.drawText(className, margin + 40f, y + 26f, clsNameP)
                    canvas.drawText("${students.size} Students", pageW - margin - 40f, y + 26f, countP)

                    val sorted = students.sortedWith(compareBy({ it.rollNumber.filter { ch -> ch.isDigit() }.toIntOrNull() ?: Int.MAX_VALUE }, { it.displayLabel }))
                    val first = sorted.first().displayLabel
                    val last = sorted.last().displayLabel
                    val rangeText = if (first == last) first else "$first  to  $last"
                    canvas.drawText(truncate(rangeText, rangeP, contentW - 88f), margin + 40f, y + 56f, rangeP)

                    y += cardH + 14f
                }
            }

            // Bottom Invigilator & Instructions Box
            val bottomBoxTop = pageH - margin - 110f
            val invBox = RectF(margin + 24f, bottomBoxTop, pageW - margin - 24f, pageH - margin - 24f)
            canvas.drawRoundRect(invBox, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FEF3C7") })
            canvas.drawRoundRect(invBox, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F59E0B")
                style = Paint.Style.STROKE
                strokeWidth = 1.2f
            })
            val invTitleP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#92400E")
                typeface = Typeface.create(sans, Typeface.BOLD)
                textSize = 13f
            }
            val noteP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#78350F")
                typeface = sans
                textSize = 10.5f
            }
            val teachers = room.assignedTeachers.ifEmpty { listOf("Unassigned") }.joinToString("  |  ")
            canvas.drawText("Invigilator(s): $teachers", margin + 40f, bottomBoxTop + 28f, invTitleP)
            canvas.drawText("• Please verify your Roll Number & Bench on the room chart inside.", margin + 40f, bottomBoxTop + 52f, noteP)
            canvas.drawText("• Keep School ID Card & Admit Card ready on your desk. Mobile phones prohibited.", margin + 40f, bottomBoxTop + 70f, noteP)

            pdf.finishPage(page)
        }

        val outFile = File(exportsDir(context), "ExamDesk_Room_Door_Charts.pdf")
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()
        return outFile
    }

    // -------------------------------------------------------------------------
    // 5. Architectural 2D Room Floor Maps PDF (Landscape A4, 1 Room Per Page)
    // -------------------------------------------------------------------------
    fun createRoom2dFloorMapsPdf(
        context: Context,
        plan: GeneratedSeatingPlan,
        schoolName: String,
        examTitle: String = "2D ROOM FLOOR PLAN"
    ): File {
        val pdf = PdfDocument()
        val (sans, mono, _) = fonts(context)
        val pageW = 842
        val pageH = 595

        plan.rooms.forEachIndexed { idx, room ->
            val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, idx + 1).create()
            val page = pdf.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            val margin = 28f
            val headerH = 56f

            // Top Banner
            val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                typeface = Typeface.create(sans, Typeface.BOLD)
                textSize = 18f
            }
            val subP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#475569")
                typeface = sans
                textSize = 10f
            }
            val rightMetaP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#4F46E5")
                typeface = Typeface.create(mono, Typeface.BOLD)
                textSize = 10.5f
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText(
                "${room.roomName.uppercase()} — 2D ARCHITECTURAL FLOOR MAP",
                margin,
                margin + 18f,
                titleP
            )
            val teachers = room.assignedTeachers.ifEmpty { listOf("Unassigned") }.joinToString(", ")
            canvas.drawText(
                "${schoolName.ifBlank { "School Examination" }}  •  $examTitle  •  Invigilator(s): $teachers",
                margin,
                margin + 36f,
                subP
            )
            canvas.drawText(
                "${room.occupiedCount} / ${room.capacity} Seated  •  ${room.rows}R × ${room.cols}C  •  ${defaultFormattedDate()}",
                pageW - margin,
                margin + 18f,
                rightMetaP
            )

            // Blueprint Room Walls Rect
            val roomLeft = margin + 18f
            val roomTop = margin + headerH
            val roomRight = pageW - margin - 18f
            val roomBottom = pageH - margin - 34f
            val roomW = roomRight - roomLeft
            val roomH = roomBottom - roomTop

            // Blueprint subtle floor fill & grid lines
            canvas.drawRect(roomLeft, roomTop, roomRight, roomBottom, Paint().apply {
                color = Color.parseColor("#F8FAFC")
            })
            val gridLineP = Paint().apply {
                color = Color.parseColor("#E2E8F0")
                strokeWidth = 0.6f
            }
            var gx = roomLeft + 24f
            while (gx < roomRight) {
                canvas.drawLine(gx, roomTop, gx, roomBottom, gridLineP)
                gx += 24f
            }
            var gy = roomTop + 24f
            while (gy < roomBottom) {
                canvas.drawLine(roomLeft, gy, roomRight, gy, gridLineP)
                gy += 24f
            }

            // Thick Architectural Outer Walls
            val wallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1E293B")
                style = Paint.Style.STROKE
                strokeWidth = 4f
            }
            canvas.drawRect(roomLeft, roomTop, roomRight, roomBottom, wallPaint)

            val mapCfg = room.mapConfig

            // Window Wall Indicator (double sky-blue glass lines)
            val winBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#BAE6FD")
                style = Paint.Style.STROKE
                strokeWidth = 6f
            }
            val winLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0284C7")
                style = Paint.Style.STROKE
                strokeWidth = 1.6f
            }
            when (mapCfg.windowWall) {
                WindowWall.LEFT -> {
                    val y1 = roomTop + roomH * 0.22f
                    val y2 = roomBottom - roomH * 0.22f
                    canvas.drawLine(roomLeft, y1, roomLeft, y2, winBg)
                    canvas.drawLine(roomLeft - 1.5f, y1, roomLeft - 1.5f, y2, winLine)
                    canvas.drawLine(roomLeft + 1.5f, y1, roomLeft + 1.5f, y2, winLine)
                }
                WindowWall.RIGHT -> {
                    val y1 = roomTop + roomH * 0.22f
                    val y2 = roomBottom - roomH * 0.22f
                    canvas.drawLine(roomRight, y1, roomRight, y2, winBg)
                    canvas.drawLine(roomRight - 1.5f, y1, roomRight - 1.5f, y2, winLine)
                    canvas.drawLine(roomRight + 1.5f, y1, roomRight + 1.5f, y2, winLine)
                }
                WindowWall.BACK -> {
                    val x1 = roomLeft + roomW * 0.25f
                    val x2 = roomRight - roomW * 0.25f
                    canvas.drawLine(x1, roomBottom, x2, roomBottom, winBg)
                    canvas.drawLine(x1, roomBottom - 1.5f, x2, roomBottom - 1.5f, winLine)
                    canvas.drawLine(x1, roomBottom + 1.5f, x2, roomBottom + 1.5f, winLine)
                }
                WindowWall.NONE -> Unit
            }

            // Door Architectural Swing Arc
            val doorLeaf = 30f
            val doorClear = Paint().apply { color = Color.parseColor("#F8FAFC"); strokeWidth = 6f }
            val doorArcP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0D9488")
                style = Paint.Style.STROKE
                strokeWidth = 1.6f
                pathEffect = DashPathEffect(floatArrayOf(4f, 3f), 0f)
            }
            val doorLeafP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0D9488")
                strokeWidth = 2.6f
            }
            val doorLabelP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F766E")
                typeface = Typeface.create(sans, Typeface.BOLD)
                textSize = 8f
                textAlign = Paint.Align.CENTER
            }
            when (mapCfg.doorPosition) {
                DoorPosition.FRONT_LEFT -> {
                    val dx = roomLeft + 18f
                    canvas.drawLine(dx, roomTop, dx + doorLeaf, roomTop, doorClear)
                    canvas.drawLine(dx, roomTop, dx, roomTop + doorLeaf, doorLeafP)
                    canvas.drawArc(RectF(dx - doorLeaf, roomTop - doorLeaf, dx + doorLeaf, roomTop + doorLeaf), 0f, 90f, false, doorArcP)
                    canvas.drawText("DOOR", dx + doorLeaf / 2f, roomTop - 6f, doorLabelP)
                }
                DoorPosition.FRONT_RIGHT -> {
                    val dx = roomRight - 18f - doorLeaf
                    canvas.drawLine(dx, roomTop, dx + doorLeaf, roomTop, doorClear)
                    canvas.drawLine(dx + doorLeaf, roomTop, dx + doorLeaf, roomTop + doorLeaf, doorLeafP)
                    canvas.drawArc(RectF(dx, roomTop - doorLeaf, dx + doorLeaf * 2, roomTop + doorLeaf), 90f, 90f, false, doorArcP)
                    canvas.drawText("DOOR", dx + doorLeaf / 2f, roomTop - 6f, doorLabelP)
                }
                DoorPosition.BACK_LEFT -> {
                    val dx = roomLeft + 18f
                    canvas.drawLine(dx, roomBottom, dx + doorLeaf, roomBottom, doorClear)
                    canvas.drawLine(dx, roomBottom, dx, roomBottom - doorLeaf, doorLeafP)
                    canvas.drawArc(RectF(dx - doorLeaf, roomBottom - doorLeaf, dx + doorLeaf, roomBottom + doorLeaf), 270f, 90f, false, doorArcP)
                    canvas.drawText("DOOR", dx + doorLeaf / 2f, roomBottom + 12f, doorLabelP)
                }
                DoorPosition.BACK_RIGHT -> {
                    val dx = roomRight - 18f - doorLeaf
                    canvas.drawLine(dx, roomBottom, dx + doorLeaf, roomBottom, doorClear)
                    canvas.drawLine(dx + doorLeaf, roomBottom, dx + doorLeaf, roomBottom - doorLeaf, doorLeafP)
                    canvas.drawArc(RectF(dx, roomBottom - doorLeaf, dx + doorLeaf * 2, roomBottom + doorLeaf), 180f, 90f, false, doorArcP)
                    canvas.drawText("DOOR", dx + doorLeaf / 2f, roomBottom + 12f, doorLabelP)
                }
                DoorPosition.LEFT_WALL -> {
                    val dy = roomTop + 44f
                    canvas.drawLine(roomLeft, dy, roomLeft, dy + doorLeaf, doorClear)
                    canvas.drawLine(roomLeft, dy, roomLeft + doorLeaf, dy, doorLeafP)
                    canvas.drawArc(RectF(roomLeft - doorLeaf, dy - doorLeaf, roomLeft + doorLeaf, dy + doorLeaf), 0f, 90f, false, doorArcP)
                    canvas.drawText("DOOR", roomLeft - 14f, dy + 16f, doorLabelP)
                }
                DoorPosition.RIGHT_WALL -> {
                    val dy = roomTop + 44f
                    canvas.drawLine(roomRight, dy, roomRight, dy + doorLeaf, doorClear)
                    canvas.drawLine(roomRight, dy, roomRight - doorLeaf, dy, doorLeafP)
                    canvas.drawArc(RectF(roomRight - doorLeaf, dy - doorLeaf, roomRight + doorLeaf, dy + doorLeaf), 90f, 90f, false, doorArcP)
                    canvas.drawText("DOOR", roomRight + 14f, dy + 16f, doorLabelP)
                }
            }

            // Blackboard Strip at Top Wall
            val boardW = roomW * 0.36f
            val boardLeft = roomLeft + (roomW - boardW) / 2f
            canvas.drawRoundRect(
                RectF(boardLeft, roomTop + 4f, boardLeft + boardW, roomTop + 16f),
                3f, 3f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E293B") }
            )
            canvas.drawText(
                "BLACKBOARD / FRONT WALL",
                roomLeft + roomW / 2f,
                roomTop + 13f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    typeface = Typeface.create(sans, Typeface.BOLD)
                    textSize = 7.5f
                    textAlign = Paint.Align.CENTER
                }
            )

            // Teacher's Desk positioned per mapConfig
            val deskW = 148f
            val deskH = 26f
            val deskTop = roomTop + 24f
            val deskLeft = when (mapCfg.teacherDeskPosition) {
                TeacherDeskPosition.TOP_LEFT -> roomLeft + 62f
                TeacherDeskPosition.TOP_CENTER -> roomLeft + (roomW - deskW) / 2f
                TeacherDeskPosition.TOP_RIGHT -> roomRight - 62f - deskW
            }
            val deskRect = RectF(deskLeft, deskTop, deskLeft + deskW, deskTop + deskH)
            canvas.drawRoundRect(deskRect, 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FEF3C7") })
            canvas.drawRoundRect(deskRect, 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D97706")
                style = Paint.Style.STROKE
                strokeWidth = 1.4f
            })
            canvas.drawText(
                "TEACHER'S DESK",
                deskRect.centerX(),
                deskRect.centerY() + 3.5f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#92400E")
                    typeface = Typeface.create(sans, Typeface.BOLD)
                    textSize = 9f
                    textAlign = Paint.Align.CENTER
                }
            )

            // Seating Zone inside the Room Walls
            val zoneLeft = roomLeft + 24f
            val zoneRight = roomRight - 24f
            val zoneTop = deskTop + deskH + 18f
            val zoneBottom = roomBottom - 18f
            val zoneW = zoneRight - zoneLeft
            val zoneH = zoneBottom - zoneTop

            val validColAisles = mapCfg.aisleAfterCols.filter { it in 0 until (room.cols - 1) }.toSet()
            val validRowAisles = mapCfg.aisleAfterRows.filter { it in 0 until (room.rows - 1) }.toSet()

            val normalGapX = if (room.cols > 10) 4f else 10f
            val aisleGapX = if (room.cols > 10) 14f else 28f
            val normalGapY = if (room.rows > 14) 3.5f else 9f
            val aisleGapY = if (room.rows > 14) 12f else 24f

            val totalGapX = (0 until (room.cols - 1)).sumOf { c ->
                (if (c in validColAisles) aisleGapX else normalGapX).toDouble()
            }.toFloat()
            val totalGapY = (0 until (room.rows - 1)).sumOf { r ->
                (if (r in validRowAisles) aisleGapY else normalGapY).toDouble()
            }.toFloat()

            val cellW = ((zoneW - totalGapX) / room.cols.coerceAtLeast(1)).coerceAtLeast(16f)
            val cellH = ((zoneH - totalGapY) / room.rows.coerceAtLeast(1)).coerceAtLeast(11f)

            val aisleDashP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBD5E1")
                style = Paint.Style.STROKE
                strokeWidth = 1f
                pathEffect = DashPathEffect(floatArrayOf(4f, 4f), 0f)
            }
            val aisleTextP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#94A3B8")
                typeface = Typeface.create(sans, Typeface.BOLD)
                textSize = 7f
                textAlign = Paint.Align.CENTER
            }

            // Compute col X positions & draw vertical aisle walkways
            val colX = FloatArray(room.cols)
            var curX = zoneLeft
            for (c in 0 until room.cols) {
                colX[c] = curX
                curX += cellW
                if (c < room.cols - 1) {
                    if (c in validColAisles) {
                        val aisleCenter = curX + aisleGapX / 2f
                        canvas.drawLine(aisleCenter, zoneTop, aisleCenter, zoneBottom, aisleDashP)
                        canvas.drawText("AISLE", aisleCenter, zoneTop - 4f, aisleTextP)
                        curX += aisleGapX
                    } else {
                        curX += normalGapX
                    }
                }
            }

            // Compute row Y positions & draw horizontal aisle walkways
            val rowY = FloatArray(room.rows)
            var curY = zoneTop
            for (r in 0 until room.rows) {
                rowY[r] = curY
                curY += cellH
                if (r < room.rows - 1) {
                    if (r in validRowAisles) {
                        val aisleMid = curY + aisleGapY / 2f
                        canvas.drawLine(zoneLeft, aisleMid, zoneRight, aisleMid, aisleDashP)
                        canvas.drawText("WALKWAY", zoneLeft + 26f, aisleMid - 3f, aisleTextP)
                        curY += aisleGapY
                    } else {
                        curY += normalGapY
                    }
                }
            }

            // Draw Desks / Benches on the 2D Floor Map
            val benchNumP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#64748B")
                typeface = Typeface.create(mono, Typeface.BOLD)
                textSize = 7.5f
            }
            val rollTextP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                typeface = Typeface.create(mono, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val clsTextP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(sans, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }

            room.benches.forEach { bench ->
                if (bench.row !in 0 until room.rows || bench.col !in 0 until room.cols) return@forEach
                val bx = colX[bench.col]
                val by = rowY[bench.row]
                val rect = RectF(bx, by, bx + cellW, by + cellH)

                if (bench.isBlocked) {
                    canvas.drawRoundRect(rect, 5f, 5f, Paint().apply { color = Color.parseColor("#FEF2F2") })
                    canvas.drawRoundRect(rect, 5f, 5f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#DC2626")
                        style = Paint.Style.STROKE
                        strokeWidth = 1f
                        pathEffect = DashPathEffect(floatArrayOf(3f, 3f), 0f)
                    })
                    canvas.drawText(
                        "BLOCKED / EMPTY",
                        rect.centerX(),
                        rect.centerY() + 3f,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.parseColor("#DC2626")
                            typeface = Typeface.create(sans, Typeface.BOLD)
                            textSize = 7.5f
                            textAlign = Paint.Align.CENTER
                        }
                    )
                } else {
                    canvas.drawRoundRect(rect, 6f, 6f, Paint().apply { color = Color.WHITE })
                    canvas.drawRoundRect(rect, 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#CBD5E1")
                        style = Paint.Style.STROKE
                        strokeWidth = 1f
                    })
                    canvas.drawText("B${bench.benchNumber}", bx + 5f, by + 10f, benchNumP)

                    val seatCount = bench.seats.size.coerceAtLeast(1)
                    val sGap = 3f
                    val innerLeft = bx + 4f
                    val innerTop = by + 13f
                    val innerBottom = by + cellH - 4f
                    val seatW = (cellW - 8f - sGap * (seatCount - 1)) / seatCount
                    val seatH = (innerBottom - innerTop).coerceAtLeast(12f)

                    bench.seats.forEachIndexed { sIdx, student ->
                        val sx = innerLeft + sIdx * (seatW + sGap)
                        val sRect = RectF(sx, innerTop, sx + seatW, innerBottom)
                        if (student != null) {
                            val pal = classTagColorFor(student.colorIndex)
                            canvas.drawRoundRect(sRect, 4f, 4f, Paint().apply {
                                color = ColorUtils.setAlphaComponent(pal.hexInt, 28)
                            })
                            canvas.drawRoundRect(sRect, 4f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = ColorUtils.setAlphaComponent(pal.hexInt, 165)
                                style = Paint.Style.STROKE
                                strokeWidth = 0.8f
                            })
                            rollTextP.textSize = (seatH * 0.34f).coerceIn(6.5f, 10f)
                            clsTextP.textSize = (seatH * 0.25f).coerceIn(5.5f, 8f)
                            clsTextP.color = pal.hexInt
                            canvas.drawText(
                                truncate(student.displayLabel, rollTextP, seatW - 4f),
                                sRect.centerX(),
                                innerTop + seatH * 0.48f,
                                rollTextP
                            )
                            canvas.drawText(
                                truncate(student.className, clsTextP, seatW - 4f),
                                sRect.centerX(),
                                innerTop + seatH * 0.82f,
                                clsTextP
                            )
                        } else {
                            canvas.drawRoundRect(sRect, 4f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = Color.parseColor("#E2E8F0")
                                style = Paint.Style.STROKE
                                strokeWidth = 0.6f
                            })
                        }
                    }
                }
            }

            // Bottom Legend Footer
            val footerY = pageH - margin - 10f
            val legendP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#475569")
                typeface = sans
                textSize = 8.5f
            }
            canvas.drawText(
                "2D Map Legend:  [Dark Frame] Room Walls   •   [Teal Arc] Entry Door (${mapCfg.doorPosition.label})   •   [Sky Line] Windows (${mapCfg.windowWall.label})   •   [Dashed] Aisles",
                margin,
                footerY,
                legendP
            )

            pdf.finishPage(page)
        }

        val outFile = File(exportsDir(context), "ExamDesk_2D_Room_Floor_Maps.pdf")
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()
        return outFile
    }

    private fun truncate(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var trimmed = text
        while (trimmed.length > 2 && paint.measureText("$trimmed…") > maxWidth) {
            trimmed = trimmed.dropLast(1)
        }
        return "$trimmed…"
    }
}
