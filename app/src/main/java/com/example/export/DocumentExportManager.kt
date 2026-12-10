package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import com.example.R
import com.example.data.BilingualLayoutStyle
import com.example.data.GeneratedSeatingPlan
import com.example.data.NoticeBilingualLabels
import com.example.data.NoticeCardStyle
import com.example.data.NoticeDraft
import com.example.data.NoticeFontStyle
import com.example.data.NoticeLanguageMode
import com.example.data.NoticeTextAlignment
import com.example.data.RoomAllocation
import com.example.ui.theme.classTagColorFor
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object DocumentExportManager {

    private fun exportsDir(context: Context): File {
        return File(context.cacheDir, "exports").apply { mkdirs() }
    }

    fun copyPickedLogoToInternalStorage(context: Context, uri: Uri): String? =
        copyPickedAssetToInternalStorage(context, uri, "school_logo_")

    fun copyPickedAssetToInternalStorage(context: Context, uri: Uri, prefix: String): String? {
        return try {
            val input = context.contentResolver.openInputStream(uri) ?: return null
            val bitmap = input.use { BitmapFactory.decodeStream(it) } ?: return null
            val maxDim = 512
            val scaled = if (bitmap.width > maxDim || bitmap.height > maxDim) {
                val scale = maxDim.toFloat() / maxOf(bitmap.width, bitmap.height)
                Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * scale).toInt().coerceAtLeast(1),
                    (bitmap.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                bitmap
            }
            val destFile = File(context.filesDir, "${prefix}${System.currentTimeMillis()}.png")
            context.filesDir.listFiles { f -> f.name.startsWith(prefix) }?.forEach { it.delete() }
            FileOutputStream(destFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            if (scaled !== bitmap) bitmap.recycle()
            scaled.recycle()
            destFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun writeBackupJsonFile(context: Context, jsonContent: String): File {
        val outFile = File(exportsDir(context), "ExamDesk_Workspace_Backup.json")
        outFile.writeText(jsonContent, Charsets.UTF_8)
        return outFile
    }

    // --- Seating Chart PDF (One Room Per Page) ---

    fun createSeatingChartsPdf(context: Context, plan: GeneratedSeatingPlan): File {
        val pdf = PdfDocument()
        val sansFont = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF
        val monoFont = ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE

        plan.rooms.forEachIndexed { idx, room ->
            val useLandscape = room.cols >= 4 || (room.cols >= 3 && room.studentsPerBench == 3)
            val pageWidth = if (useLandscape) 842 else 595
            val pageHeight = if (useLandscape) 595 else 842
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, idx + 1).create()
            val page = pdf.startPage(pageInfo)
            drawRoomPage(
                canvas = page.canvas,
                width = pageWidth.toFloat(),
                height = pageHeight.toFloat(),
                room = room,
                pageNum = idx + 1,
                totalPages = plan.rooms.size,
                patternLabel = when (plan.pattern) {
                    com.example.data.SeatingPattern.ALTERNATE_MIXED -> "Alternate / Mixed Classes"
                    com.example.data.SeatingPattern.RANDOM_SHUFFLED -> "Random Seating"
                    com.example.data.SeatingPattern.SEQUENTIAL -> "Sequential Order"
                },
                sansFont = sansFont,
                monoFont = monoFont
            )
            pdf.finishPage(page)
        }

        val outFile = File(exportsDir(context), "ExamDesk_Seating_Charts.pdf")
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()
        return outFile
    }

    private fun drawRoomPage(
        canvas: Canvas,
        width: Float,
        height: Float,
        room: RoomAllocation,
        pageNum: Int,
        totalPages: Int,
        patternLabel: String,
        sansFont: Typeface,
        monoFont: Typeface
    ) {
        val margin = 32f
        val contentWidth = width - margin * 2

        // Background
        canvas.drawColor(Color.WHITE)

        // Top Indigo Header Bar
        val headerHeight = 68f
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#4F46E5") }
        canvas.drawRoundRect(
            RectF(margin, margin, width - margin, margin + headerHeight),
            10f, 10f, headerPaint
        )

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.create(sansFont, Typeface.BOLD)
            textSize = 18f
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E0E7FF")
            typeface = sansFont
            textSize = 10.5f
        }
        canvas.drawText(
            "EXAMINATION SEATING CHART — ${room.roomName.uppercase()}",
            margin + 16f,
            margin + 28f,
            titlePaint
        )
        canvas.drawText(
            "Layout: ${room.rows} Rows × ${room.cols} Cols (${room.studentsPerBench}/bench)   •   Mode: $patternLabel   •   Seated: ${room.occupiedCount}/${room.capacity}",
            margin + 16f,
            margin + 50f,
            subtitlePaint
        )

        // Invigilator Bar
        val invTop = margin + headerHeight + 12f
        val invHeight = 30f
        val amberBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FEF3C7") }
        val amberStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F59E0B")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val invRect = RectF(margin, invTop, width - margin, invTop + invHeight)
        canvas.drawRoundRect(invRect, 6f, 6f, amberBg)
        canvas.drawRoundRect(invRect, 6f, 6f, amberStroke)

        val invText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#92400E")
            typeface = Typeface.create(sansFont, Typeface.BOLD)
            textSize = 10.5f
        }
        val teacherSummary = room.assignedTeachers.ifEmpty { listOf("Unassigned") }.joinToString("  |  ")
        canvas.drawText("Invigilator(s): $teacherSummary", margin + 12f, invTop + 19f, invText)

        // Teacher's Desk Box
        val deskTop = invTop + invHeight + 14f
        val deskHeight = 24f
        val deskWidth = contentWidth * 0.42f
        val deskLeft = margin + (contentWidth - deskWidth) / 2f
        val deskRect = RectF(deskLeft, deskTop, deskLeft + deskWidth, deskTop + deskHeight)
        val deskFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F1F5F9") }
        val deskBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        canvas.drawRoundRect(deskRect, 6f, 6f, deskFill)
        canvas.drawRoundRect(deskRect, 6f, 6f, deskBorder)

        val deskLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            typeface = Typeface.create(sansFont, Typeface.BOLD)
            textSize = 9.5f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("TEACHER'S DESK (FRONT)", width / 2f, deskTop + 15.5f, deskLabelPaint)

        // Bench Grid Area
        val gridTop = deskTop + deskHeight + 16f
        val footerHeight = 28f
        val availableHeight = (height - margin - footerHeight - gridTop).coerceAtLeast(120f)
        val gapX = when {
            room.cols > 12 -> 3f
            room.cols > 8 -> 6f
            else -> 10f
        }
        val gapY = when {
            room.rows > 20 -> 3f
            room.rows > 12 -> 6f
            else -> 10f
        }

        val benchW = ((contentWidth - gapX * (room.cols - 1)) / room.cols.coerceAtLeast(1)).coerceAtLeast(18f)
        val benchH = ((availableHeight - gapY * (room.rows - 1)) / room.rows.coerceAtLeast(1)).coerceIn(14f, 82f)

        val benchBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F8FAFC") }
        val benchBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val benchHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            typeface = monoFont
            textSize = 7.5f
        }
        val seatRollPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            typeface = Typeface.create(monoFont, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val seatClassPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansFont
            textAlign = Paint.Align.CENTER
        }

        for (r in 0 until room.rows) {
            for (c in 0 until room.cols) {
                val bench = room.benches.getOrNull(r * room.cols + c) ?: continue
                val bx = margin + c * (benchW + gapX)
                val by = gridTop + r * (benchH + gapY)
                val benchRect = RectF(bx, by, bx + benchW, by + benchH)
                if (bench.isBlocked) {
                    canvas.drawRoundRect(
                        benchRect, 6f, 6f,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FEF2F2") }
                    )
                    canvas.drawRoundRect(
                        benchRect, 6f, 6f,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.parseColor("#DC2626")
                            style = Paint.Style.STROKE
                            strokeWidth = 1f
                        }
                    )
                    canvas.drawText("B${bench.benchNumber}", bx + 6f, by + 10f, benchHeaderPaint)
                    val blockedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#B91C1C")
                        typeface = Typeface.create(sansFont, Typeface.BOLD)
                        textSize = 8.5f
                        textAlign = Paint.Align.CENTER
                    }
                    canvas.drawText("BLOCKED", bx + benchW / 2f, by + benchH * 0.62f, blockedPaint)
                    continue
                }
                canvas.drawRoundRect(benchRect, 6f, 6f, benchBgPaint)
                canvas.drawRoundRect(benchRect, 6f, 6f, benchBorderPaint)

                canvas.drawText("B${bench.benchNumber}", bx + 6f, by + 10f, benchHeaderPaint)

                val innerTop = by + 14f
                val innerBottom = by + benchH - 5f
                val seatGap = 4f
                val seatCount = bench.seats.size.coerceAtLeast(1)
                val seatW = (benchW - 10f - seatGap * (seatCount - 1)) / seatCount

                bench.seats.forEachIndexed { sIdx, student ->
                    val sx = bx + 5f + sIdx * (seatW + seatGap)
                    val seatRect = RectF(sx, innerTop, sx + seatW, innerBottom)
                    if (student != null) {
                        val tagColor = classTagColorFor(student.colorIndex)
                        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = ColorUtils.setAlphaComponent(tagColor.hexInt, 28)
                        }
                        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = ColorUtils.setAlphaComponent(tagColor.hexInt, 140)
                            style = Paint.Style.STROKE
                            strokeWidth = 0.8f
                        }
                        canvas.drawRoundRect(seatRect, 4f, 4f, fill)
                        canvas.drawRoundRect(seatRect, 4f, 4f, stroke)

                        val seatH = innerBottom - innerTop
                        seatRollPaint.textSize = (seatH * 0.30f).coerceIn(7f, 10.5f)
                        seatClassPaint.textSize = (seatH * 0.22f).coerceIn(6f, 8.5f)
                        seatClassPaint.color = tagColor.hexInt

                        val label = truncateForWidth(student.displayLabel, seatRollPaint, seatW - 6f)
                        val cls = truncateForWidth(student.className, seatClassPaint, seatW - 6f)

                        val cx = sx + seatW / 2f
                        canvas.drawText(label, cx, innerTop + seatH * 0.46f, seatRollPaint)
                        canvas.drawText(cls, cx, innerTop + seatH * 0.80f, seatClassPaint)
                    } else {
                        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.parseColor("#E2E8F0")
                            style = Paint.Style.STROKE
                            strokeWidth = 0.7f
                        }
                        canvas.drawRoundRect(seatRect, 4f, 4f, stroke)
                    }
                }
            }
        }

        // Footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            typeface = sansFont
            textSize = 9f
        }
        canvas.drawText(
            "Generated by ExamDesk • Page $pageNum of $totalPages",
            margin,
            height - margin + 6f,
            footerPaint
        )
    }

    private fun truncateForWidth(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var trimmed = text
        while (trimmed.length > 2 && paint.measureText("$trimmed…") > maxWidth) {
            trimmed = trimmed.dropLast(1)
        }
        return "$trimmed…"
    }

    // --- Notice A4 PDF & High-Res PNG Export ---

    fun createNoticePdf(context: Context, draft: NoticeDraft): File {
        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = pdf.startPage(pageInfo)
        drawNoticeCanvas(context, page.canvas, pageWidth.toFloat(), pageHeight.toFloat(), draft)
        pdf.finishPage(page)

        val outFile = File(exportsDir(context), "ExamDesk_School_Notice.pdf")
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()
        return outFile
    }

    fun createNoticePng(context: Context, draft: NoticeDraft): File {
        val width = 1240
        val height = 1754
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        // Scale from logical 595x842 A4 space to crisp 1240x1754 PNG
        canvas.save()
        canvas.scale(width / 595f, height / 842f)
        drawNoticeCanvas(context, canvas, 595f, 842f, draft)
        canvas.restore()

        val outFile = File(exportsDir(context), "ExamDesk_School_Notice.png")
        FileOutputStream(outFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()
        return outFile
    }

    private fun drawNoticeCanvas(
        context: Context,
        canvas: Canvas,
        width: Float,
        height: Float,
        draft: NoticeDraft
    ) {
        canvas.drawColor(Color.WHITE)

        val headingInt = draft.headingColorHex.toInt()
        val bodyInt = draft.bodyColorHex.toInt()
        val bannerInt = draft.bannerColorHex.toInt()
        val isLightBanner = ColorUtils.calculateLuminance(bannerInt) > 0.55
        val onBannerInt = if (isLightBanner) Color.parseColor("#0F172A") else Color.WHITE

        val serifEnFont = ResourcesCompat.getFont(context, R.font.playfair_display) ?: Typeface.SERIF
        val sansEnFont = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF
        val monoFont = ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE
        val serifHiFont = ResourcesCompat.getFont(context, R.font.noto_serif_devanagari) ?: Typeface.SERIF
        val sansHiFont = ResourcesCompat.getFont(context, R.font.noto_sans_devanagari) ?: Typeface.SANS_SERIF

        val englishFont = when (draft.fontStyle) {
            NoticeFontStyle.FORMAL_SERIF -> serifEnFont
            NoticeFontStyle.MODERN_SANS -> sansEnFont
        }
        val hindiFont = when (draft.fontStyle) {
            NoticeFontStyle.FORMAL_SERIF -> serifHiFont
            NoticeFontStyle.MODERN_SANS -> sansHiFont
        }

        val logoBitmap = draft.logoPath?.let { path ->
            val f = File(path)
            if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
        }

        val outerPad = 30f
        // Card Border Style Decoration
        when (draft.cardStyle) {
            NoticeCardStyle.CLASSIC_FORMAL -> {
                val outerStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = bannerInt
                    style = Paint.Style.STROKE
                    strokeWidth = 3f
                }
                val innerStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = ColorUtils.setAlphaComponent(bannerInt, 140)
                    style = Paint.Style.STROKE
                    strokeWidth = 1f
                }
                canvas.drawRect(outerPad, outerPad, width - outerPad, height - outerPad, outerStroke)
                canvas.drawRect(outerPad + 7f, outerPad + 7f, width - outerPad - 7f, height - outerPad - 7f, innerStroke)
            }
            NoticeCardStyle.FESTIVE_EVENT -> {
                val amberBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#F59E0B")
                    style = Paint.Style.STROKE
                    strokeWidth = 3f
                }
                canvas.drawRoundRect(
                    RectF(outerPad, outerPad, width - outerPad, height - outerPad),
                    14f, 14f, amberBorder
                )
            }
            else -> Unit
        }

        // Header Area
        var cursorY = when (draft.cardStyle) {
            NoticeCardStyle.MODERN_INDIGO -> {
                val bannerH = if (draft.languageMode == NoticeLanguageMode.BILINGUAL) 132f else 116f
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bannerInt }
                canvas.drawRect(0f, 0f, width, bannerH, bgPaint)
                drawHeaderBlock(
                    canvas = canvas,
                    left = 42f,
                    right = width - 42f,
                    top = 20f,
                    draft = draft,
                    logoBitmap = logoBitmap,
                    titleColor = onBannerInt,
                    taglineColor = ColorUtils.setAlphaComponent(onBannerInt, 215),
                    englishFont = englishFont,
                    hindiFont = hindiFont,
                    sansHiFont = sansHiFont,
                    centered = false
                )
                bannerH + 22f
            }

            NoticeCardStyle.FESTIVE_EVENT -> {
                val bandH = if (draft.languageMode == NoticeLanguageMode.BILINGUAL) 114f else 100f
                val topStrip = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bannerInt }
                canvas.drawRect(outerPad + 2f, outerPad + 2f, width - outerPad - 2f, outerPad + 14f, topStrip)
                val softBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = ColorUtils.setAlphaComponent(bannerInt, 22)
                }
                canvas.drawRect(outerPad + 2f, outerPad + 14f, width - outerPad - 2f, outerPad + 14f + bandH, softBg)
                drawHeaderBlock(
                    canvas = canvas,
                    left = outerPad + 22f,
                    right = width - outerPad - 22f,
                    top = outerPad + 22f,
                    draft = draft,
                    logoBitmap = logoBitmap,
                    titleColor = headingInt,
                    taglineColor = Color.parseColor("#475569"),
                    englishFont = englishFont,
                    hindiFont = hindiFont,
                    sansHiFont = sansHiFont,
                    centered = false
                )
                val divider = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#F59E0B")
                    strokeWidth = 2f
                }
                canvas.drawLine(outerPad + 2f, outerPad + 14f + bandH, width - outerPad - 2f, outerPad + 14f + bandH, divider)
                outerPad + 14f + bandH + 20f
            }

            NoticeCardStyle.CLASSIC_FORMAL -> {
                val endY = drawHeaderBlock(
                    canvas = canvas,
                    left = outerPad + 24f,
                    right = width - outerPad - 24f,
                    top = outerPad + 18f,
                    draft = draft,
                    logoBitmap = logoBitmap,
                    titleColor = headingInt,
                    taglineColor = Color.parseColor("#475569"),
                    englishFont = englishFont,
                    hindiFont = hindiFont,
                    sansHiFont = sansHiFont,
                    centered = true
                )
                val ruleThick = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = bannerInt
                    strokeWidth = 2f
                }
                val ruleThin = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = ColorUtils.setAlphaComponent(bannerInt, 130)
                    strokeWidth = 0.9f
                }
                canvas.drawLine(outerPad + 22f, endY + 10f, width - outerPad - 22f, endY + 10f, ruleThick)
                canvas.drawLine(outerPad + 22f, endY + 14f, width - outerPad - 22f, endY + 14f, ruleThin)
                endY + 32f
            }

            NoticeCardStyle.MINIMALIST_CLEAN -> {
                val barH = if (draft.languageMode == NoticeLanguageMode.BILINGUAL) 86f else 72f
                val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bannerInt }
                canvas.drawRoundRect(RectF(42f, 40f, 48f, 40f + barH), 3f, 3f, barPaint)
                val endY = drawHeaderBlock(
                    canvas = canvas,
                    left = 62f,
                    right = width - 42f,
                    top = 40f,
                    draft = draft,
                    logoBitmap = logoBitmap,
                    titleColor = headingInt,
                    taglineColor = Color.parseColor("#475569"),
                    englishFont = englishFont,
                    hindiFont = hindiFont,
                    sansHiFont = sansHiFont,
                    centered = false
                )
                val ruleY = maxOf(endY + 10f, 40f + barH + 10f)
                val rule = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#E2E8F0")
                    strokeWidth = 1.2f
                }
                canvas.drawLine(42f, ruleY, width - 42f, ruleY, rule)
                ruleY + 20f
            }
        }

        val bodyLeft = if (draft.cardStyle == NoticeCardStyle.CLASSIC_FORMAL || draft.cardStyle == NoticeCardStyle.FESTIVE_EVENT) {
            outerPad + 24f
        } else {
            42f
        }
        val bodyRight = width - bodyLeft
        val bodyWidth = (bodyRight - bodyLeft).toInt()

        // Metadata Row: Ref. No. / पत्रांक & Date / दिनांक
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            typeface = if (draft.languageMode == NoticeLanguageMode.ENGLISH_ONLY) monoFont else sansHiFont
            textSize = 9.5f
        }
        if (draft.referenceNumber.isNotBlank()) {
            canvas.drawText(
                "${NoticeBilingualLabels.refPrefix(draft.languageMode)}: ${draft.referenceNumber}",
                bodyLeft,
                cursorY,
                metaPaint
            )
        }
        if (draft.dateText.isNotBlank()) {
            metaPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(
                "${NoticeBilingualLabels.datePrefix(draft.languageMode)}: ${draft.dateText}",
                bodyRight,
                cursorY,
                metaPaint
            )
            metaPaint.textAlign = Paint.Align.LEFT
        }
        cursorY += 20f

        // NOTICE / सूचना Pill
        val badgeText = NoticeBilingualLabels.noticeBadge(draft.languageMode)
        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isLightBanner) Color.parseColor("#0F172A") else bannerInt
            typeface = Typeface.create(sansHiFont, Typeface.BOLD)
            textSize = 10f
            letterSpacing = if (draft.languageMode == NoticeLanguageMode.HINDI_ONLY) 0.03f else 0.1f
            textAlign = Paint.Align.CENTER
        }
        val pillW = maxOf(148f, pillTextPaint.measureText(badgeText) + 34f)
        val pillH = 26f
        val pillLeft = (width - pillW) / 2f
        val pillRect = RectF(pillLeft, cursorY, pillLeft + pillW, cursorY + pillH)
        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(bannerInt, if (isLightBanner) 140 else 28)
        }
        val pillStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(bannerInt, 110)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(pillRect, 13f, 13f, pillBg)
        canvas.drawRoundRect(pillRect, 13f, 13f, pillStroke)
        canvas.drawText(badgeText, width / 2f, cursorY + 17f, pillTextPaint)
        cursorY += 38f

        val bodyAlignment = when (draft.textAlignment) {
            NoticeTextAlignment.START -> Layout.Alignment.ALIGN_NORMAL
            NoticeTextAlignment.CENTER -> Layout.Alignment.ALIGN_CENTER
            NoticeTextAlignment.JUSTIFY -> Layout.Alignment.ALIGN_NORMAL
        }
        val useJustify = draft.textAlignment == NoticeTextAlignment.JUSTIFY

        val sigReserveTop = height - outerPad - 82f

        when (draft.languageMode) {
            NoticeLanguageMode.ENGLISH_ONLY -> {
                cursorY = drawStaticTextBlock(
                    canvas = canvas,
                    text = draft.title.ifBlank { "SCHOOL NOTICE" },
                    left = bodyLeft,
                    top = cursorY,
                    width = bodyWidth,
                    color = headingInt,
                    typeface = Typeface.create(englishFont, Typeface.BOLD),
                    textSize = 17.5f,
                    lineSpacingMult = 1.25f,
                    alignment = Layout.Alignment.ALIGN_CENTER,
                    justify = false
                ) + 18f

                drawStaticTextBlock(
                    canvas = canvas,
                    text = draft.body,
                    left = bodyLeft,
                    top = cursorY,
                    width = bodyWidth,
                    color = bodyInt,
                    typeface = englishFont,
                    textSize = 12.5f,
                    lineSpacingMult = 1.4f,
                    alignment = bodyAlignment,
                    justify = useJustify,
                    maxBottom = sigReserveTop
                )
            }

            NoticeLanguageMode.HINDI_ONLY -> {
                cursorY = drawStaticTextBlock(
                    canvas = canvas,
                    text = draft.titleHindi.ifBlank { "विद्यालय सूचना" },
                    left = bodyLeft,
                    top = cursorY,
                    width = bodyWidth,
                    color = headingInt,
                    typeface = Typeface.create(hindiFont, Typeface.BOLD),
                    textSize = 16.5f,
                    lineSpacingMult = 1.6f,
                    alignment = Layout.Alignment.ALIGN_CENTER,
                    justify = false,
                    letterSpacing = 0.015f
                ) + 16f

                drawStaticTextBlock(
                    canvas = canvas,
                    text = draft.bodyHindi,
                    left = bodyLeft,
                    top = cursorY,
                    width = bodyWidth,
                    color = bodyInt,
                    typeface = hindiFont,
                    textSize = 12f,
                    lineSpacingMult = 1.6f,
                    alignment = bodyAlignment,
                    justify = useJustify,
                    letterSpacing = 0.01f,
                    maxBottom = sigReserveTop
                )
            }

            NoticeLanguageMode.BILINGUAL -> {
                if (draft.bilingualLayout == BilingualLayoutStyle.SIDE_BY_SIDE) {
                    val colGap = 20f
                    val colW = ((bodyWidth - colGap) / 2f).toInt()
                    val leftColX = bodyLeft
                    val rightColX = bodyLeft + colW + colGap

                    // Column headers
                    val colHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = bannerInt
                        typeface = Typeface.create(sansHiFont, Typeface.BOLD)
                        textSize = 9f
                    }
                    canvas.drawText("ENGLISH", leftColX, cursorY + 10f, colHeaderPaint)
                    canvas.drawText("हिंदी", rightColX, cursorY + 10f, colHeaderPaint)
                    val colContentTop = cursorY + 18f

                    // Left Column (English)
                    val leftTitleEnd = drawStaticTextBlock(
                        canvas = canvas,
                        text = draft.title.ifBlank { "SCHOOL NOTICE" },
                        left = leftColX,
                        top = colContentTop,
                        width = colW,
                        color = headingInt,
                        typeface = Typeface.create(englishFont, Typeface.BOLD),
                        textSize = 11.5f,
                        lineSpacingMult = 1.28f,
                        alignment = Layout.Alignment.ALIGN_NORMAL,
                        justify = false
                    ) + 8f
                    val leftEnd = drawStaticTextBlock(
                        canvas = canvas,
                        text = draft.body,
                        left = leftColX,
                        top = leftTitleEnd,
                        width = colW,
                        color = bodyInt,
                        typeface = englishFont,
                        textSize = 9.8f,
                        lineSpacingMult = 1.38f,
                        alignment = bodyAlignment,
                        justify = useJustify,
                        maxBottom = sigReserveTop
                    )

                    // Right Column (Hindi with 1.6x line spacing for Devanagari matras)
                    val rightTitleEnd = drawStaticTextBlock(
                        canvas = canvas,
                        text = draft.titleHindi.ifBlank { "विद्यालय सूचना" },
                        left = rightColX,
                        top = colContentTop,
                        width = colW,
                        color = headingInt,
                        typeface = Typeface.create(hindiFont, Typeface.BOLD),
                        textSize = 11f,
                        lineSpacingMult = 1.6f,
                        alignment = Layout.Alignment.ALIGN_NORMAL,
                        justify = false,
                        letterSpacing = 0.01f
                    ) + 8f
                    val rightEnd = drawStaticTextBlock(
                        canvas = canvas,
                        text = draft.bodyHindi,
                        left = rightColX,
                        top = rightTitleEnd,
                        width = colW,
                        color = bodyInt,
                        typeface = hindiFont,
                        textSize = 9.8f,
                        lineSpacingMult = 1.6f,
                        alignment = bodyAlignment,
                        justify = useJustify,
                        letterSpacing = 0.01f,
                        maxBottom = sigReserveTop
                    )

                    // Center vertical hairline divider
                    val dividerX = leftColX + colW + colGap / 2f
                    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#CBD5E1")
                        strokeWidth = 0.9f
                    }
                    canvas.drawLine(
                        dividerX,
                        cursorY,
                        dividerX,
                        minOf(maxOf(leftEnd, rightEnd), sigReserveTop),
                        dividerPaint
                    )
                } else {
                    // Stacked Paragraph-by-Paragraph Bilingual Layout
                    cursorY = drawStaticTextBlock(
                        canvas = canvas,
                        text = draft.title.ifBlank { "SCHOOL NOTICE" },
                        left = bodyLeft,
                        top = cursorY,
                        width = bodyWidth,
                        color = headingInt,
                        typeface = Typeface.create(englishFont, Typeface.BOLD),
                        textSize = 13.5f,
                        lineSpacingMult = 1.25f,
                        alignment = Layout.Alignment.ALIGN_CENTER,
                        justify = false
                    ) + 3f

                    cursorY = drawStaticTextBlock(
                        canvas = canvas,
                        text = draft.titleHindi.ifBlank { "विद्यालय सूचना" },
                        left = bodyLeft,
                        top = cursorY,
                        width = bodyWidth,
                        color = ColorUtils.setAlphaComponent(headingInt, 230),
                        typeface = Typeface.create(hindiFont, Typeface.BOLD),
                        textSize = 12.5f,
                        lineSpacingMult = 1.6f,
                        alignment = Layout.Alignment.ALIGN_CENTER,
                        justify = false,
                        letterSpacing = 0.01f
                    ) + 12f

                    val enParas = draft.body.trim().split(Regex("\\n\\s*\\n")).map { it.trim() }.filter { it.isNotEmpty() }
                    val hiParas = draft.bodyHindi.trim().split(Regex("\\n\\s*\\n")).map { it.trim() }.filter { it.isNotEmpty() }
                    val pairCount = maxOf(enParas.size, hiParas.size)
                    val sepPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#E2E8F0")
                        strokeWidth = 0.7f
                    }

                    for (i in 0 until pairCount) {
                        if (cursorY >= sigReserveTop - 16f) break
                        val enP = enParas.getOrNull(i)
                        val hiP = hiParas.getOrNull(i)
                        if (!enP.isNullOrBlank()) {
                            cursorY = drawStaticTextBlock(
                                canvas = canvas,
                                text = enP,
                                left = bodyLeft,
                                top = cursorY,
                                width = bodyWidth,
                                color = bodyInt,
                                typeface = englishFont,
                                textSize = 9.6f,
                                lineSpacingMult = 1.35f,
                                alignment = bodyAlignment,
                                justify = useJustify,
                                maxBottom = sigReserveTop
                            ) + 3f
                        }
                        if (!hiP.isNullOrBlank() && cursorY < sigReserveTop - 10f) {
                            cursorY = drawStaticTextBlock(
                                canvas = canvas,
                                text = hiP,
                                left = bodyLeft,
                                top = cursorY,
                                width = bodyWidth,
                                color = ColorUtils.setAlphaComponent(bodyInt, 235),
                                typeface = hindiFont,
                                textSize = 9.6f,
                                lineSpacingMult = 1.6f,
                                alignment = bodyAlignment,
                                justify = useJustify,
                                letterSpacing = 0.01f,
                                maxBottom = sigReserveTop
                            ) + 5f
                        }
                        if (i < pairCount - 1 && cursorY < sigReserveTop - 10f) {
                            canvas.drawLine(bodyLeft, cursorY, bodyRight, cursorY, sepPaint)
                            cursorY += 6f
                        }
                    }
                }
            }
        }

        // Smart Bilingual Signatory Block anchored near bottom right
        val sigNameText = when (draft.languageMode) {
            NoticeLanguageMode.ENGLISH_ONLY -> draft.signatoryName.ifBlank { "Authorized Signatory" }
            NoticeLanguageMode.HINDI_ONLY -> draft.signatoryNameHindi.ifBlank { "अधिकृत हस्ताक्षरकर्ता" }
            NoticeLanguageMode.BILINGUAL -> listOf(
                draft.signatoryName.trim(),
                draft.signatoryNameHindi.trim()
            ).filter { it.isNotEmpty() }.joinToString(" / ").ifEmpty { "Authorized Signatory" }
        }
        val sigRoleText = when (draft.languageMode) {
            NoticeLanguageMode.ENGLISH_ONLY -> draft.signatoryDesignation
            NoticeLanguageMode.HINDI_ONLY -> draft.signatoryDesignationHindi
            NoticeLanguageMode.BILINGUAL -> listOf(
                draft.signatoryDesignation.trim(),
                draft.signatoryDesignationHindi.trim()
            ).filter { it.isNotEmpty() }.joinToString(" / ")
        }

        val sigBlockBottom = height - outerPad - 32f
        val sigHalfW = if (draft.languageMode == NoticeLanguageMode.BILINGUAL) 105f else 78f
        val sigCenterX = bodyRight - sigHalfW - 8f

        // Optional Digital School Stamp & Principal Signature bitmaps
        val stampBitmap = draft.stampPath?.let { path ->
            val f = File(path)
            if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
        }
        val signatureBitmap = draft.signaturePath?.let { path ->
            val f = File(path)
            if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
        }

        if (stampBitmap != null) {
            val stampSize = 62f
            val stampLeft = (sigCenterX - sigHalfW - stampSize - 10f).coerceAtLeast(bodyLeft)
            val stampTop = sigBlockBottom - 68f
            val stampPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = 215 }
            canvas.drawBitmap(
                stampBitmap,
                null,
                RectF(stampLeft, stampTop, stampLeft + stampSize, stampTop + stampSize),
                stampPaint
            )
            stampBitmap.recycle()
        }

        if (signatureBitmap != null) {
            val maxSigW = sigHalfW * 1.4f
            val maxSigH = 38f
            val ratio = signatureBitmap.width.toFloat() / signatureBitmap.height.coerceAtLeast(1)
            val drawW = minOf(maxSigW, maxSigH * ratio)
            val drawH = drawW / ratio.coerceAtLeast(0.1f)
            val sigRect = RectF(
                sigCenterX - drawW / 2f,
                sigBlockBottom - 44f - drawH,
                sigCenterX + drawW / 2f,
                sigBlockBottom - 44f
            )
            canvas.drawBitmap(signatureBitmap, null, sigRect, Paint(Paint.FILTER_BITMAP_FLAG))
            signatureBitmap.recycle()
        }

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            strokeWidth = 1f
        }
        canvas.drawLine(sigCenterX - sigHalfW, sigBlockBottom - 40f, sigCenterX + sigHalfW, sigBlockBottom - 40f, linePaint)

        val sigNamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = headingInt
            typeface = Typeface.create(
                if (draft.languageMode == NoticeLanguageMode.ENGLISH_ONLY) englishFont else hindiFont,
                Typeface.BOLD
            )
            textSize = if (draft.languageMode == NoticeLanguageMode.BILINGUAL) 11f else 12.5f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(sigNameText, sigCenterX, sigBlockBottom - 19f, sigNamePaint)

        if (sigRoleText.isNotBlank()) {
            val sigRolePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#64748B")
                typeface = sansHiFont
                textSize = 9.8f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(sigRoleText, sigCenterX, sigBlockBottom, sigRolePaint)
        }

        logoBitmap?.recycle()
    }

    private fun drawStaticTextBlock(
        canvas: Canvas,
        text: String,
        left: Float,
        top: Float,
        width: Int,
        color: Int,
        typeface: Typeface,
        textSize: Float,
        lineSpacingMult: Float,
        alignment: Layout.Alignment,
        justify: Boolean,
        letterSpacing: Float = 0f,
        maxBottom: Float? = null
    ): Float {
        if (text.isEmpty() || width <= 10) return top
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.typeface = typeface
            this.textSize = textSize
            this.letterSpacing = letterSpacing
        }
        val builder = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, width)
            .setAlignment(alignment)
            .setLineSpacing(0f, lineSpacingMult)
            .setIncludePad(true)
        if (justify && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder.setJustificationMode(Layout.JUSTIFICATION_MODE_INTER_WORD)
        }
        val layout = builder.build()
        canvas.save()
        if (maxBottom != null) {
            canvas.clipRect(left, top, left + width, maxBottom)
        }
        canvas.translate(left, top)
        layout.draw(canvas)
        canvas.restore()
        return top + layout.height
    }

    private fun drawHeaderBlock(
        canvas: Canvas,
        left: Float,
        right: Float,
        top: Float,
        draft: NoticeDraft,
        logoBitmap: Bitmap?,
        titleColor: Int,
        taglineColor: Int,
        englishFont: Typeface,
        hindiFont: Typeface,
        sansHiFont: Typeface,
        centered: Boolean
    ): Float {
        val isHindiOnly = draft.languageMode == NoticeLanguageMode.HINDI_ONLY
        val isBilingual = draft.languageMode == NoticeLanguageMode.BILINGUAL

        val primaryName = if (isHindiOnly) {
            draft.schoolNameHindi.ifBlank { "विद्यालय का नाम" }
        } else {
            draft.schoolName.ifBlank { "SCHOOL NAME" }.uppercase()
        }
        val secondaryHindiName = if (isBilingual) draft.schoolNameHindi.trim() else ""
        val tagline = if (isHindiOnly) {
            draft.schoolTaglineHindi
        } else {
            draft.schoolTagline.ifBlank { draft.schoolTaglineHindi }
        }

        val primaryTypeface = Typeface.create(if (isHindiOnly) hindiFont else englishFont, Typeface.BOLD)
        val align = if (centered) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL

        return if (centered) {
            var y = top
            if (logoBitmap != null) {
                val size = 44f
                val cx = (left + right) / 2f
                val dst = RectF(cx - size / 2f, y, cx + size / 2f, y + size)
                canvas.drawBitmap(logoBitmap, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
                y += size + 8f
            }
            val w = (right - left).toInt()
            y = drawStaticTextBlock(
                canvas = canvas,
                text = primaryName,
                left = left,
                top = y,
                width = w,
                color = titleColor,
                typeface = primaryTypeface,
                textSize = 15.5f,
                lineSpacingMult = if (isHindiOnly) 1.5f else 1.2f,
                alignment = align,
                justify = false
            ) + 2f

            if (secondaryHindiName.isNotBlank()) {
                y = drawStaticTextBlock(
                    canvas = canvas,
                    text = secondaryHindiName,
                    left = left,
                    top = y,
                    width = w,
                    color = ColorUtils.setAlphaComponent(titleColor, 235),
                    typeface = Typeface.create(hindiFont, Typeface.BOLD),
                    textSize = 13f,
                    lineSpacingMult = 1.5f,
                    alignment = align,
                    justify = false
                ) + 2f
            }

            if (tagline.isNotBlank()) {
                y = drawStaticTextBlock(
                    canvas = canvas,
                    text = tagline,
                    left = left,
                    top = y,
                    width = w,
                    color = taglineColor,
                    typeface = sansHiFont,
                    textSize = 9.5f,
                    lineSpacingMult = 1.35f,
                    alignment = align,
                    justify = false
                )
            }
            y
        } else {
            var textLeft = left
            if (logoBitmap != null) {
                val size = 54f
                val dst = RectF(left, top + 6f, left + size, top + 6f + size)
                canvas.drawBitmap(logoBitmap, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
                textLeft = left + size + 14f
            }
            val w = (right - textLeft).toInt().coerceAtLeast(100)
            var y = top + 4f
            y = drawStaticTextBlock(
                canvas = canvas,
                text = primaryName,
                left = textLeft,
                top = y,
                width = w,
                color = titleColor,
                typeface = primaryTypeface,
                textSize = 15.5f,
                lineSpacingMult = if (isHindiOnly) 1.5f else 1.2f,
                alignment = align,
                justify = false
            ) + 2f

            if (secondaryHindiName.isNotBlank()) {
                y = drawStaticTextBlock(
                    canvas = canvas,
                    text = secondaryHindiName,
                    left = textLeft,
                    top = y,
                    width = w,
                    color = ColorUtils.setAlphaComponent(titleColor, 235),
                    typeface = Typeface.create(hindiFont, Typeface.BOLD),
                    textSize = 13f,
                    lineSpacingMult = 1.5f,
                    alignment = align,
                    justify = false
                ) + 2f
            }

            if (tagline.isNotBlank()) {
                y = drawStaticTextBlock(
                    canvas = canvas,
                    text = tagline,
                    left = textLeft,
                    top = y,
                    width = w,
                    color = taglineColor,
                    typeface = sansHiFont,
                    textSize = 9.5f,
                    lineSpacingMult = 1.35f,
                    alignment = align,
                    justify = false
                )
            }
            maxOf(y, top + 62f)
        }
    }

    // --- System Print & Share Actions ---

    fun printPdfFile(context: Context, pdfFile: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        printManager.print(
            jobName,
            PdfFilePrintAdapter(pdfFile, jobName),
            PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .build()
        )
    }

    fun shareFile(
        context: Context,
        file: File,
        mimeType: String,
        chooserTitle: String,
        caption: String? = null,
        subject: String? = null
    ) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            if (!caption.isNullOrBlank()) {
                putExtra(Intent.EXTRA_TEXT, caption)
            }
            if (!subject.isNullOrBlank()) {
                putExtra(Intent.EXTRA_SUBJECT, subject)
            }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}

private class PdfFilePrintAdapter(
    private val file: File,
    private val documentName: String
) : PrintDocumentAdapter() {

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: Bundle?
    ) {
        if (cancellationSignal?.isCanceled == true) {
            callback.onLayoutCancelled()
            return
        }
        val info = PrintDocumentInfo.Builder("$documentName.pdf")
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
            .build()
        callback.onLayoutFinished(info, true)
    }

    override fun onWrite(
        pages: Array<out PageRange>?,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback
    ) {
        try {
            FileInputStream(file).use { input ->
                FileOutputStream(destination.fileDescriptor).use { output ->
                    input.copyTo(output)
                }
            }
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: Exception) {
            callback.onWriteFailed(e.message)
        }
    }
}
