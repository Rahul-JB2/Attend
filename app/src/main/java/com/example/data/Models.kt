package com.example.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class StudentInputMode {
    ROLL_RANGE,
    NAME_LIST
}

enum class SeatingPattern {
    ALTERNATE_MIXED,
    RANDOM_SHUFFLED,
    SEQUENTIAL
}

data class StudentBatch(
    val id: String = UUID.randomUUID().toString(),
    val className: String = "Class 8",
    val inputMode: StudentInputMode = StudentInputMode.ROLL_RANGE,
    val rollPrefix: String = "",
    val rollStart: Int = 1,
    val rollEnd: Int = 24,
    val namesText: String = "",
    val colorIndex: Int = 0
) {
    fun buildStudents(): List<StudentSeat> {
        val cleanClass = className.trim().ifEmpty { "Class" }
        return when (inputMode) {
            StudentInputMode.ROLL_RANGE -> {
                val start = minOf(rollStart, rollEnd).coerceAtLeast(1)
                val end = maxOf(rollStart, rollEnd).coerceAtMost(start + SeatingConfig.MAX_STUDENTS_PER_BATCH - 1)
                (start..end).map { roll ->
                    val prefix = rollPrefix.trim()
                    val code = if (prefix.isNotEmpty()) "$prefix$roll" else "Roll $roll"
                    StudentSeat(
                        id = "${id}_$roll",
                        displayLabel = code,
                        rollNumber = "$prefix$roll",
                        className = cleanClass,
                        colorIndex = colorIndex
                    )
                }
            }
            StudentInputMode.NAME_LIST -> {
                namesText
                    .split("\n", ",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .mapIndexed { idx, name ->
                        StudentSeat(
                            id = "${id}_name_$idx",
                            displayLabel = name,
                            rollNumber = "${idx + 1}",
                            className = cleanClass,
                            colorIndex = colorIndex
                        )
                    }
            }
        }
    }

    fun studentCount(): Int = when (inputMode) {
        StudentInputMode.ROLL_RANGE -> {
            val start = minOf(rollStart, rollEnd).coerceAtLeast(1)
            val end = maxOf(rollStart, rollEnd).coerceAtMost(start + SeatingConfig.MAX_STUDENTS_PER_BATCH - 1)
            (end - start + 1).coerceAtLeast(0)
        }
        StudentInputMode.NAME_LIST -> {
            namesText.split("\n", ",").count { it.trim().isNotEmpty() }
        }
    }
}

data class StudentSeat(
    val id: String,
    val displayLabel: String,
    val rollNumber: String,
    val className: String,
    val colorIndex: Int
)

data class BenchSlot(
    val benchNumber: Int,
    val row: Int,
    val col: Int,
    val seats: List<StudentSeat?>,
    val isBlocked: Boolean = false
)

enum class DoorPosition(val label: String) {
    FRONT_LEFT("Front Left"),
    FRONT_RIGHT("Front Right"),
    BACK_LEFT("Back Left"),
    BACK_RIGHT("Back Right"),
    LEFT_WALL("Left Wall"),
    RIGHT_WALL("Right Wall")
}

enum class TeacherDeskPosition(val label: String) {
    TOP_CENTER("Front Center"),
    TOP_LEFT("Front Left"),
    TOP_RIGHT("Front Right")
}

enum class WindowWall(val label: String) {
    LEFT("Left Wall"),
    RIGHT("Right Wall"),
    BACK("Back Wall"),
    NONE("None")
}

data class RoomMapConfig(
    val customRows: Int? = null,
    val customCols: Int? = null,
    val doorPosition: DoorPosition = DoorPosition.FRONT_LEFT,
    val teacherDeskPosition: TeacherDeskPosition = TeacherDeskPosition.TOP_CENTER,
    val windowWall: WindowWall = WindowWall.RIGHT,
    val aisleAfterCols: Set<Int> = emptySet(),
    val aisleAfterRows: Set<Int> = emptySet()
)

data class RoomAllocation(
    val roomId: String,
    val roomName: String,
    val rows: Int,
    val cols: Int,
    val studentsPerBench: Int,
    val assignedTeachers: List<String>,
    val benches: List<BenchSlot>,
    val mapConfig: RoomMapConfig = RoomMapConfig()
) {
    val capacity: Int
        get() {
            val blockedCount = benches.count { it.isBlocked }
            return ((rows * cols) - blockedCount).coerceAtLeast(0) * studentsPerBench
        }
    val blockedBenchesCount: Int get() = benches.count { it.isBlocked }
    val occupiedCount: Int get() = benches.sumOf { bench ->
        if (bench.isBlocked) 0 else bench.seats.count { it != null }
    }
}

data class StudentSearchHit(
    val roomIndex: Int,
    val roomName: String,
    val benchIndex: Int,
    val benchNumber: Int,
    val row: Int,
    val col: Int,
    val seatIndex: Int,
    val student: StudentSeat
)

data class GeneratedSeatingPlan(
    val generatedAt: Long = System.currentTimeMillis(),
    val pattern: SeatingPattern = SeatingPattern.ALTERNATE_MIXED,
    val rooms: List<RoomAllocation> = emptyList(),
    val unassignedStudents: List<StudentSeat> = emptyList()
) {
    val totalSeated: Int get() = rooms.sumOf { it.occupiedCount }
    val totalCapacity: Int get() = rooms.sumOf { it.capacity }
    val uniqueAssignedTeachersCount: Int
        get() = rooms.flatMap { it.assignedTeachers }.map { it.trim() }.filter { it.isNotEmpty() }.distinct().size
}

data class SeatingConfig(
    val roomCount: Int = 2,
    val roomNames: List<String> = listOf("Room 101", "Hall A"),
    val rowsPerRoom: Int = 4,
    val colsPerRoom: Int = 3,
    val studentsPerBench: Int = 2,
    val blockedBenches: Set<String> = emptySet(),
    val roomMaps: Map<Int, RoomMapConfig> = emptyMap(),
    val studentBatches: List<StudentBatch> = listOf(
        StudentBatch(
            id = "batch_default_1",
            className = "Class 8",
            inputMode = StudentInputMode.ROLL_RANGE,
            rollPrefix = "",
            rollStart = 1,
            rollEnd = 24,
            colorIndex = 0
        ),
        StudentBatch(
            id = "batch_default_2",
            className = "Class 9",
            inputMode = StudentInputMode.ROLL_RANGE,
            rollPrefix = "",
            rollStart = 25,
            rollEnd = 48,
            colorIndex = 1
        )
    ),
    val seatingPattern: SeatingPattern = SeatingPattern.ALTERNATE_MIXED,
    val invigilatorsPerRoom: Int = 1,
    val teachers: List<String> = listOf(
        "Mrs. Ananya Sharma",
        "Mr. Rajesh Verma",
        "Ms. Priya Nair",
        "Mr. David Thomas"
    )
) {
    fun mapConfigFor(roomIndex: Int): RoomMapConfig = roomMaps[roomIndex] ?: RoomMapConfig()

    fun rowsForRoom(roomIndex: Int): Int =
        (roomMaps[roomIndex]?.customRows ?: rowsPerRoom).coerceIn(1, MAX_ROWS_PER_ROOM)

    fun colsForRoom(roomIndex: Int): Int =
        (roomMaps[roomIndex]?.customCols ?: colsPerRoom).coerceIn(1, MAX_COLS_PER_ROOM)

    val totalBenchesPerRoom: Int get() = rowsPerRoom * colsPerRoom
    val capacityPerRoom: Int get() = totalBenchesPerRoom * studentsPerBench
    val validBlockedBenchesCount: Int
        get() = blockedBenches.count { key ->
            val parts = key.split(":")
            val rIdx = parts.getOrNull(0)?.toIntOrNull() ?: return@count false
            val row = parts.getOrNull(1)?.toIntOrNull() ?: return@count false
            val col = parts.getOrNull(2)?.toIntOrNull() ?: return@count false
            rIdx in 0 until roomCount && row in 0 until rowsForRoom(rIdx) && col in 0 until colsForRoom(rIdx)
        }
    val totalCapacity: Int
        get() {
            var totalBenches = 0
            for (rIdx in 0 until roomCount) {
                totalBenches += rowsForRoom(rIdx) * colsForRoom(rIdx)
            }
            return (totalBenches - validBlockedBenchesCount).coerceAtLeast(0) * studentsPerBench
        }
    val totalConfiguredStudents: Int get() = studentBatches.sumOf { it.studentCount() }

    companion object {
        const val MAX_ROOMS = 100
        const val MAX_ROWS_PER_ROOM = 40
        const val MAX_COLS_PER_ROOM = 20
        const val MAX_STUDENTS_PER_BENCH = 4
        const val MAX_INVIGILATORS_PER_ROOM = 4
        const val MAX_STUDENTS_PER_BATCH = 5000
        const val MAX_BULK_STUDENTS_PER_CLASS = 2000
        const val MAX_ROLL_NUMBER = 999999

        fun benchKey(roomIndex: Int, row: Int, col: Int): String = "$roomIndex:$row:$col"
    }
}

data class ExamProfileSummary(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val shiftLabel: String = "Morning Shift",
    val examDate: String = defaultFormattedDate(),
    val seatingConfig: SeatingConfig,
    val generatedPlan: GeneratedSeatingPlan? = null,
    val savedAt: Long = System.currentTimeMillis()
)

// --- Notice Generator Models ---

enum class NoticeLanguageMode(val label: String, val shortLabel: String) {
    ENGLISH_ONLY("English Only", "English"),
    HINDI_ONLY("Hindi Only (हिंदी)", "हिंदी"),
    BILINGUAL("Bilingual (English + हिंदी)", "EN + हिंदी")
}

enum class BilingualLayoutStyle(val label: String, val description: String) {
    STACKED("Stacked", "English & Hindi paired paragraph by paragraph"),
    SIDE_BY_SIDE("Side-by-Side", "Clean two-column English & हिंदी layout")
}

enum class NoticeTemplateType(
    val label: String,
    val hindiLabel: String,
    val shortLabel: String
) {
    EXAM_SCHEDULE("Exam Schedule", "परीक्षा कार्यक्रम सूचना", "Exam Schedule"),
    HOLIDAY("Holiday Announcement", "अवकाश सूचना", "Holiday"),
    PTM("Parent-Teacher Meeting (PTM)", "अभिभावक-शिक्षक बैठक (PTM)", "PTM"),
    FEE_DOCUMENT("Fee & Document Reminder", "शुल्क एवं दस्तावेज़ सूचना", "Fee & Docs"),
    GENERAL("General Circular", "सामान्य परिपत्र", "General")
}

enum class NoticeCardStyle(val label: String, val description: String) {
    CLASSIC_FORMAL("Classic Formal Border", "Double academic frame with crisp crest seal"),
    MODERN_INDIGO("Modern Indigo Header", "Bold colored header band with structured badge"),
    FESTIVE_EVENT("Festive / Event Accent", "Warm amber celebratory accent ribbon & corners"),
    MINIMALIST_CLEAN("Minimalist Clean", "Editorial typographic layout with fine rule")
}

enum class NoticeFontStyle(val label: String, val pairedHint: String) {
    FORMAL_SERIF("Formal Serif", "Playfair Display + Noto Serif Devanagari"),
    MODERN_SANS("Modern Sans-Serif", "Plus Jakarta Sans + Noto Sans Devanagari")
}

enum class NoticeTextAlignment(val label: String) {
    START("Left"),
    CENTER("Center"),
    JUSTIFY("Justify")
}

object NoticeBilingualLabels {
    fun noticeBadge(mode: NoticeLanguageMode): String = when (mode) {
        NoticeLanguageMode.ENGLISH_ONLY -> "OFFICIAL NOTICE"
        NoticeLanguageMode.HINDI_ONLY -> "आधिकारिक सूचना"
        NoticeLanguageMode.BILINGUAL -> "NOTICE / सूचना"
    }

    fun datePrefix(mode: NoticeLanguageMode): String = when (mode) {
        NoticeLanguageMode.ENGLISH_ONLY -> "Date"
        NoticeLanguageMode.HINDI_ONLY -> "दिनांक"
        NoticeLanguageMode.BILINGUAL -> "Date / दिनांक"
    }

    fun refPrefix(mode: NoticeLanguageMode): String = when (mode) {
        NoticeLanguageMode.ENGLISH_ONLY -> "Ref. No."
        NoticeLanguageMode.HINDI_ONLY -> "पत्रांक"
        NoticeLanguageMode.BILINGUAL -> "Ref. No. / पत्रांक"
    }

    val designationPresets: List<Pair<String, String>> = listOf(
        "Principal" to "प्रधानाचार्य",
        "Exam Controller" to "परीक्षा नियंत्रक",
        "Vice Principal" to "उप-प्रधानाचार्य",
        "Accounts & Exam Office" to "लेखा एवं परीक्षा कार्यालय"
    )
}

data class NoticeDraft(
    val id: String = UUID.randomUUID().toString(),
    val languageMode: NoticeLanguageMode = NoticeLanguageMode.ENGLISH_ONLY,
    val bilingualLayout: BilingualLayoutStyle = BilingualLayoutStyle.STACKED,
    val templateType: NoticeTemplateType = NoticeTemplateType.EXAM_SCHEDULE,
    val schoolName: String = "St. Xavier's Senior Secondary School",
    val schoolNameHindi: String = "सेंट ज़ेवियर्स सीनियर सेकेंडरी स्कूल",
    val schoolTagline: String = "Affiliated to CBSE • Excellence in Education • Sector 14, Knowledge Park",
    val schoolTaglineHindi: String = "सीबीएसई से संबद्ध • शिक्षा में उत्कृष्टता • सेक्टर 14, नॉलेज पार्क",
    val dateText: String = defaultFormattedDate(),
    val referenceNumber: String = "REF/EXAM/2026-042",
    val logoPath: String? = null,
    val stampPath: String? = null,
    val signaturePath: String? = null,
    val title: String = "HALF-YEARLY EXAMINATION SCHEDULE & GUIDELINES",
    val titleHindi: String = "अर्द्धवार्षिक परीक्षा कार्यक्रम एवं आवश्यक दिशा-निर्देश",
    val body: String = "All students of Classes VI to XII are hereby informed that the Half-Yearly Examinations will commence from Monday, 15th December 2026.\n\n1. Reporting time to the respective examination halls is 8:30 AM sharp.\n2. Seating charts are displayed on the main notice board and classroom doors.\n3. Students must carry their School ID Card, Admit Card, and transparent stationery pouch.\n4. Electronic gadgets and smartwatches are strictly prohibited inside the exam hall.\n\nWe wish all students the very best for their examinations.",
    val bodyHindi: String = "कक्षा 6 से 12 तक के समस्त विद्यार्थियों को सूचित किया जाता है कि अर्द्धवार्षिक परीक्षाएँ सोमवार, 15 दिसम्बर 2026 से प्रारंभ होने जा रही हैं।\n\n1. सभी विद्यार्थियों को प्रातः 8:30 बजे तक अपने निर्धारित परीक्षा कक्ष में उपस्थित होना अनिवार्य है।\n2. बैठक व्यवस्था (Seating Chart) मुख्य सूचना पट्ट एवं कक्षा के द्वार पर प्रदर्शित कर दी गई है।\n3. परीक्षा में विद्यालय पहचान पत्र (ID Card), प्रवेश पत्र (Admit Card) एवं पारदर्शी लेखन सामग्री लाना आवश्यक है।\n4. परीक्षा कक्ष में मोबाइल फोन, स्मार्टवॉच अथवा किसी भी इलेक्ट्रॉनिक उपकरण का प्रयोग पूर्णतः वर्जित है।\n\nसमस्त विद्यार्थियों को परीक्षा के लिए हार्दिक शुभकामनाएँ।",
    val signatoryName: String = "Dr. Meera Kulkarni",
    val signatoryNameHindi: String = "डॉ. मीरा कुलकर्णी",
    val signatoryDesignation: String = "Exam Controller",
    val signatoryDesignationHindi: String = "परीक्षा नियंत्रक",
    val cardStyle: NoticeCardStyle = NoticeCardStyle.MODERN_INDIGO,
    val headingColorHex: Long = 0xFF312E81,
    val bodyColorHex: Long = 0xFF1E293B,
    val bannerColorHex: Long = 0xFF4F46E5,
    val fontStyle: NoticeFontStyle = NoticeFontStyle.FORMAL_SERIF,
    val textAlignment: NoticeTextAlignment = NoticeTextAlignment.START
) {
    fun displayTitleForArchive(): String = when (languageMode) {
        NoticeLanguageMode.ENGLISH_ONLY -> title.trim().ifEmpty { templateType.label }
        NoticeLanguageMode.HINDI_ONLY -> titleHindi.trim().ifEmpty { templateType.hindiLabel }
        NoticeLanguageMode.BILINGUAL -> title.trim().ifEmpty { titleHindi.trim() }.ifEmpty { templateType.label }
    }

    fun buildShareCaption(): String {
        val parts = mutableListOf<String>()
        when (languageMode) {
            NoticeLanguageMode.ENGLISH_ONLY -> {
                if (schoolName.isNotBlank()) parts.add(schoolName.trim())
                if (title.isNotBlank()) parts.add("Notice: ${title.trim()}")
                if (dateText.isNotBlank()) parts.add("Date: $dateText")
                if (referenceNumber.isNotBlank()) parts.add("Ref. No.: $referenceNumber")
            }
            NoticeLanguageMode.HINDI_ONLY -> {
                if (schoolNameHindi.isNotBlank()) parts.add(schoolNameHindi.trim())
                if (titleHindi.isNotBlank()) parts.add("सूचना: ${titleHindi.trim()}")
                if (dateText.isNotBlank()) parts.add("दिनांक: $dateText")
                if (referenceNumber.isNotBlank()) parts.add("पत्रांक: $referenceNumber")
            }
            NoticeLanguageMode.BILINGUAL -> {
                val schoolLine = listOf(schoolName.trim(), schoolNameHindi.trim())
                    .filter { it.isNotEmpty() }.joinToString(" | ")
                if (schoolLine.isNotEmpty()) parts.add(schoolLine)
                if (title.isNotBlank()) parts.add("Notice: ${title.trim()}")
                if (titleHindi.isNotBlank()) parts.add("सूचना: ${titleHindi.trim()}")
                if (dateText.isNotBlank()) parts.add("Date / दिनांक: $dateText")
                if (referenceNumber.isNotBlank()) parts.add("Ref. No. / पत्रांक: $referenceNumber")
            }
        }
        return parts.joinToString("\n")
    }
}

data class SavedNoticeSummary(
    val id: String,
    val title: String,
    val templateType: NoticeTemplateType,
    val dateText: String,
    val savedAt: Long,
    val draft: NoticeDraft
)

data class SeatSelectionRef(
    val roomIndex: Int,
    val benchIndex: Int,
    val seatIndex: Int
)

fun defaultFormattedDate(): String {
    return SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
}

object NoticeTemplates {
    fun applyTemplate(current: NoticeDraft, type: NoticeTemplateType): NoticeDraft {
        return when (type) {
            NoticeTemplateType.EXAM_SCHEDULE -> current.copy(
                templateType = type,
                referenceNumber = "REF/EXAM/2026-042",
                title = "HALF-YEARLY EXAMINATION SCHEDULE & GUIDELINES",
                titleHindi = "अर्द्धवार्षिक परीक्षा कार्यक्रम एवं आवश्यक दिशा-निर्देश",
                body = "All students of Classes VI to XII are hereby informed that the Half-Yearly Examinations will commence from Monday, 15th December 2026.\n\n1. Reporting time to the respective examination halls is 8:30 AM sharp.\n2. Seating charts are displayed on the main notice board and classroom doors.\n3. Students must carry their School ID Card, Admit Card, and transparent stationery pouch.\n4. Electronic gadgets and smartwatches are strictly prohibited inside the exam hall.\n\nWe wish all students the very best for their examinations.",
                bodyHindi = "कक्षा 6 से 12 तक के समस्त विद्यार्थियों को सूचित किया जाता है कि अर्द्धवार्षिक परीक्षाएँ सोमवार, 15 दिसम्बर 2026 से प्रारंभ होने जा रही हैं।\n\n1. सभी विद्यार्थियों को प्रातः 8:30 बजे तक अपने निर्धारित परीक्षा कक्ष में उपस्थित होना अनिवार्य है।\n2. बैठक व्यवस्था (Seating Chart) मुख्य सूचना पट्ट एवं कक्षा के द्वार पर प्रदर्शित कर दी गई है।\n3. परीक्षा में विद्यालय पहचान पत्र (ID Card), प्रवेश पत्र (Admit Card) एवं पारदर्शी लेखन सामग्री लाना आवश्यक है।\n4. परीक्षा कक्ष में मोबाइल फोन, स्मार्टवॉच अथवा किसी भी इलेक्ट्रॉनिक उपकरण का प्रयोग पूर्णतः वर्जित है।\n\nसमस्त विद्यार्थियों को परीक्षा के लिए हार्दिक शुभकामनाएँ।",
                signatoryDesignation = "Exam Controller",
                signatoryDesignationHindi = "परीक्षा नियंत्रक",
                cardStyle = NoticeCardStyle.MODERN_INDIGO,
                bannerColorHex = 0xFF4F46E5,
                headingColorHex = 0xFF312E81
            )

            NoticeTemplateType.HOLIDAY -> current.copy(
                templateType = type,
                referenceNumber = "REF/HOL/2026-018",
                title = "HOLIDAY ANNOUNCEMENT — WINTER BREAK & WEATHER CLOSURE",
                titleHindi = "अवकाश सूचना — शीतकालीन अवकाश एवं विद्यालय बंदी",
                body = "This is to inform all students, parents, and faculty members that the school will remain closed from 24th December 2026 to 2nd January 2027 on account of Winter Vacation and prevailing cold-wave conditions.\n\nRegular classes will resume on Monday, 4th January 2027 at the usual winter school timing (8:30 AM to 2:30 PM).\n\nThe administrative office will remain open on working weekdays between 9:30 AM and 1:00 PM for urgent queries. Wishing every family a safe and pleasant break!",
                bodyHindi = "समस्त विद्यार्थियों, अभिभावकों एवं शिक्षकगण को सूचित किया जाता है कि शीतकालीन अवकाश एवं अत्यधिक ठंड के कारण विद्यालय दिनांक 24 दिसम्बर 2026 से 2 जनवरी 2027 तक बंद रहेगा।\n\nविद्यालय में नियमित कक्षाएँ सोमवार, 4 जनवरी 2027 से प्रातः 8:30 बजे से दोपहर 2:30 बजे तक पूर्ववत संचालित होंगी।\n\nआवश्यक कार्यों हेतु विद्यालय कार्यालय कार्यदिवसों में प्रातः 9:30 बजे से दोपहर 1:00 बजे तक खुला रहेगा। सभी परिवारों को सुरक्षित एवं सुखद अवकाश की शुभकामनाएँ।",
                signatoryDesignation = "Principal",
                signatoryDesignationHindi = "प्रधानाचार्य",
                cardStyle = NoticeCardStyle.FESTIVE_EVENT,
                bannerColorHex = 0xFFD97706,
                headingColorHex = 0xFFB45309
            )

            NoticeTemplateType.PTM -> current.copy(
                templateType = type,
                referenceNumber = "REF/PTM/2026-029",
                title = "PARENT-TEACHER MEETING (PTM) INVITATION",
                titleHindi = "अभिभावक-शिक्षक बैठक (PTM) हेतु सादर आमंत्रण",
                body = "Dear Parents & Guardians,\n\nA Parent-Teacher Meeting has been scheduled on Saturday, 19th December 2026 to review student academic progress, attendance, and examination preparation.\n\n• Classes I to V: 9:00 AM – 11:00 AM (Junior Wing)\n• Classes VI to XII: 11:00 AM – 1:00 PM (Senior Block)\n\nParents are kindly requested to accompany their ward in proper school uniform and adhere to the allotted time slot.",
                bodyHindi = "प्रिय अभिभावकगण,\n\nविद्यार्थियों की शैक्षणिक प्रगति, उपस्थिति एवं आगामी परीक्षाओं की तैयारी पर चर्चा हेतु शनिवार, 19 दिसम्बर 2026 को अभिभावक-शिक्षक बैठक (PTM) का आयोजन किया गया है।\n\n• कक्षा 1 से 5: प्रातः 9:00 बजे से 11:00 बजे तक (जूनियर विंग)\n• कक्षा 6 से 12: प्रातः 11:00 बजे से दोपहर 1:00 बजे तक (सीनियर ब्लॉक)\n\nआपसे विनम्र अनुरोध है कि अपने पाल्य के साथ विद्यालय की निर्धारित गणवेश (Uniform) में समय पर पधारें।",
                signatoryDesignation = "Principal",
                signatoryDesignationHindi = "प्रधानाचार्य",
                cardStyle = NoticeCardStyle.CLASSIC_FORMAL,
                bannerColorHex = 0xFF0D9488,
                headingColorHex = 0xFF0F766E
            )

            NoticeTemplateType.FEE_DOCUMENT -> current.copy(
                templateType = type,
                referenceNumber = "REF/ACC/2026-064",
                title = "POLITE REMINDER — SCHOOL FEES & EXAM FORM VERIFICATION",
                titleHindi = "शुल्क जमा एवं परीक्षा आवेदन दस्तावेज़ सत्यापन सूचना",
                body = "Dear Parents & Guardians,\n\nThis is a polite reminder to deposit any pending quarterly school fees and complete the verification of examination registration documents (Aadhaar copy, 2 passport photos, and previous marksheet) on or before Friday, 18th December 2026.\n\nTimely completion will ensure smooth issuance of Examination Admit Cards without delay.\n\nPlease ignore this reminder if you have already completed the fee payment and document verification.",
                bodyHindi = "प्रिय अभिभावकगण,\n\nआपको सादर स्मरण कराया जाता है कि यदि किसी विद्यार्थी का त्रैमासिक विद्यालय शुल्क बकाया है अथवा परीक्षा पंजीकरण दस्तावेज़ों (आधार प्रति, 2 पासपोर्ट फोटो एवं पूर्व अंकतालिका) का सत्यापन शेष है, तो कृपया शुक्रवार, 18 दिसम्बर 2026 तक कार्यालय में पूर्ण करवा लें।\n\nसमय पर प्रक्रिया पूर्ण होने से विद्यार्थियों को परीक्षा प्रवेश पत्र (Admit Card) बिना किसी असुविधा के वितरित किए जा सकेंगे।\n\nयदि आपने शुल्क एवं दस्तावेज़ पहले ही जमा कर दिए हैं, तो कृपया इस सूचना को अनदेखा करें।",
                signatoryDesignation = "Accounts & Exam Office",
                signatoryDesignationHindi = "लेखा एवं परीक्षा कार्यालय",
                cardStyle = NoticeCardStyle.CLASSIC_FORMAL,
                bannerColorHex = 0xFF4F46E5,
                headingColorHex = 0xFF312E81
            )

            NoticeTemplateType.GENERAL -> current.copy(
                templateType = type,
                referenceNumber = "REF/CIR/2026-051",
                title = "GENERAL SCHOOL CIRCULAR — ASSEMBLY & LIBRARY HOURS",
                titleHindi = "सामान्य विद्यालय परिपत्र — प्रार्थना सभा एवं पुस्तकालय समय",
                body = "All students and staff members are requested to note the updated school assembly and library hours effective from next Monday.\n\nMorning assembly will begin promptly at 8:15 AM in the central quadrangle. The school library will remain open until 3:30 PM on Tuesdays and Thursdays for exam preparation and reading club activities.\n\nCooperation from all students and parents is appreciated.",
                bodyHindi = "समस्त विद्यार्थियों एवं शिक्षकों को सूचित किया जाता है कि आगामी सोमवार से विद्यालय की प्रार्थना सभा एवं पुस्तकालय के समय में आंशिक संशोधन किया गया है।\n\nप्रातःकालीन प्रार्थना सभा ठीक 8:15 बजे मुख्य प्रांगण में प्रारंभ होगी। परीक्षा तैयारी एवं अध्ययन हेतु विद्यालय पुस्तकालय प्रत्येक मंगलवार एवं गुरुवार को दोपहर 3:30 बजे तक खुला रहेगा।\n\nसभी विद्यार्थियों एवं अभिभावकों से सहयोग की अपेक्षा है।",
                signatoryDesignation = "Principal",
                signatoryDesignationHindi = "प्रधानाचार्य",
                cardStyle = NoticeCardStyle.MINIMALIST_CLEAN,
                bannerColorHex = 0xFF1E293B,
                headingColorHex = 0xFF0F172A
            )
        }
    }
}
