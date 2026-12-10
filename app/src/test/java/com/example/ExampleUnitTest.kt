package com.example

import com.example.data.SeatSelectionRef
import com.example.data.SeatingConfig
import com.example.data.SeatingPattern
import com.example.data.StudentBatch
import com.example.data.StudentInputMode
import com.example.domain.SeatingGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ExampleUnitTest {

    @Test
    fun alternateMixedSeatingSeparatesAdjacentClassmatesOnSameBench() {
        val config = SeatingConfig(
            roomCount = 1,
            roomNames = listOf("Room 101"),
            rowsPerRoom = 4,
            colsPerRoom = 3,
            studentsPerBench = 2,
            studentBatches = listOf(
                StudentBatch(id = "a", className = "Class 8", rollStart = 1, rollEnd = 12, colorIndex = 0),
                StudentBatch(id = "b", className = "Class 9", rollStart = 13, rollEnd = 24, colorIndex = 1)
            ),
            seatingPattern = SeatingPattern.ALTERNATE_MIXED,
            invigilatorsPerRoom = 2,
            teachers = listOf("Ms. Sharma", "Mr. Verma")
        )

        val plan = SeatingGenerator.generate(config)
        assertEquals(1, plan.rooms.size)
        assertEquals(24, plan.totalSeated)
        assertTrue(plan.unassignedStudents.isEmpty())
        assertEquals(listOf("Ms. Sharma", "Mr. Verma"), plan.rooms.first().assignedTeachers)

        plan.rooms.first().benches.forEach { bench ->
            val left = bench.seats[0]
            val right = bench.seats[1]
            assertNotEquals(left?.className, right?.className)
        }
    }

    @Test
    fun swapSeatsAndTeacherUpdateWorkAcrossRooms() {
        val config = SeatingConfig(
            roomCount = 2,
            roomNames = listOf("Room 101", "Hall A"),
            rowsPerRoom = 1,
            colsPerRoom = 2,
            studentsPerBench = 2,
            studentBatches = listOf(
                StudentBatch(
                    id = "n1",
                    className = "Class 10",
                    inputMode = StudentInputMode.NAME_LIST,
                    namesText = "Aarav\nDiya\nKabir\nMeera\nNeha\nRohan",
                    colorIndex = 0
                )
            ),
            seatingPattern = SeatingPattern.SEQUENTIAL,
            teachers = listOf("Ms. Sharma", "Mr. Verma")
        )

        val plan = SeatingGenerator.generate(config)
        val firstBefore = plan.rooms[0].benches[0].seats[0]
        val secondBefore = plan.rooms[1].benches[0].seats[0]

        val swapped = SeatingGenerator.swapSeats(
            plan,
            SeatSelectionRef(0, 0, 0),
            SeatSelectionRef(1, 0, 0)
        )
        assertEquals(secondBefore, swapped.rooms[0].benches[0].seats[0])
        assertEquals(firstBefore, swapped.rooms[1].benches[0].seats[0])

        val reassigned = SeatingGenerator.updateRoomTeacher(swapped, 0, 0, "Mr. Verma")
        assertEquals("Mr. Verma", reassigned.rooms[0].assignedTeachers[0])
    }

    @Test
    fun randomizeAllSeatsAndSingleRoomRearrangeStudentsWithoutLosingAnyone() {
        val config = SeatingConfig(
            roomCount = 2,
            roomNames = listOf("Room 101", "Hall A"),
            rowsPerRoom = 2,
            colsPerRoom = 2,
            studentsPerBench = 2,
            studentBatches = listOf(
                StudentBatch(id = "a", className = "Class 8", rollStart = 1, rollEnd = 8, colorIndex = 0),
                StudentBatch(id = "b", className = "Class 9", rollStart = 9, rollEnd = 16, colorIndex = 1)
            ),
            seatingPattern = SeatingPattern.RANDOM_SHUFFLED
        )

        val initial = SeatingGenerator.generate(config, random = Random(42))
        val initialOrder = initial.rooms.flatMap { it.benches }.flatMap { it.seats }.filterNotNull()
        assertEquals(16, initialOrder.size)

        val randomizedAll = SeatingGenerator.randomizeAllSeats(initial, random = Random(99))
        val afterAllOrder = randomizedAll.rooms.flatMap { it.benches }.flatMap { it.seats }.filterNotNull()
        assertEquals(initialOrder.toSet(), afterAllOrder.toSet())
        assertNotEquals(initialOrder, afterAllOrder)

        val room0Before = randomizedAll.rooms[0].benches.flatMap { it.seats }.filterNotNull()
        val room1Before = randomizedAll.rooms[1].benches.flatMap { it.seats }.filterNotNull()

        val randomizedRoom0 = SeatingGenerator.randomizeRoomSeats(randomizedAll, roomIndex = 0, random = Random(123))
        val room0After = randomizedRoom0.rooms[0].benches.flatMap { it.seats }.filterNotNull()
        val room1After = randomizedRoom0.rooms[1].benches.flatMap { it.seats }.filterNotNull()

        assertEquals(room0Before.toSet(), room0After.toSet())
        assertNotEquals(room0Before, room0After)
        assertEquals(room1Before, room1After)
    }

    @Test
    fun bilingualTemplatesAndLabelsWorkCorrectly() {
        val base = com.example.data.NoticeDraft()
        com.example.data.NoticeTemplateType.entries.forEach { template ->
            val applied = com.example.data.NoticeTemplates.applyTemplate(base, template)
            assertTrue(applied.title.isNotBlank())
            assertTrue(applied.titleHindi.isNotBlank())
            assertTrue(applied.body.isNotBlank())
            assertTrue(applied.bodyHindi.isNotBlank())
            assertTrue(applied.signatoryDesignation.isNotBlank())
            assertTrue(applied.signatoryDesignationHindi.isNotBlank())
        }
        assertEquals("NOTICE / सूचना", com.example.data.NoticeBilingualLabels.noticeBadge(com.example.data.NoticeLanguageMode.BILINGUAL))
        assertEquals("दिनांक", com.example.data.NoticeBilingualLabels.datePrefix(com.example.data.NoticeLanguageMode.HINDI_ONLY))
        assertEquals("Ref. No. / पत्रांक", com.example.data.NoticeBilingualLabels.refPrefix(com.example.data.NoticeLanguageMode.BILINGUAL))
    }

    @Test
    fun blockedBenchesAreSkippedAndStudentSeatFinderMatchesAccurately() {
        val blockedKey = SeatingConfig.benchKey(roomIndex = 0, row = 0, col = 1)
        val config = SeatingConfig(
            roomCount = 1,
            roomNames = listOf("Room 101"),
            rowsPerRoom = 2,
            colsPerRoom = 2,
            studentsPerBench = 2,
            blockedBenches = setOf(blockedKey),
            studentBatches = listOf(
                StudentBatch(
                    id = "c1",
                    className = "Class 10",
                    inputMode = StudentInputMode.NAME_LIST,
                    namesText = "Aarav\nDiya\nKabir\nMeera\nNeha\nRohan\nSara",
                    colorIndex = 0
                )
            ),
            seatingPattern = SeatingPattern.SEQUENTIAL
        )

        val plan = SeatingGenerator.generate(config)
        // 4 benches - 1 blocked = 3 usable benches * 2 = 6 capacity; 1 unassigned
        assertEquals(6, plan.totalCapacity)
        assertEquals(6, plan.totalSeated)
        assertEquals(1, plan.unassignedStudents.size)
        assertTrue(plan.rooms[0].benches[1].isBlocked)
        assertTrue(plan.rooms[0].benches[1].seats.all { it == null })

        // Quick seat finder search
        val hits = SeatingGenerator.searchStudents(plan, "kabir")
        assertEquals(1, hits.size)
        assertEquals("Room 101", hits.first().roomName)
        assertEquals("Kabir", hits.first().student.displayLabel)

        // Toggle bench blocked clears seats on that bench
        val afterBlock = SeatingGenerator.toggleBenchBlocked(plan, roomIndex = 0, benchIndex = 0)
        assertTrue(afterBlock.rooms[0].benches[0].isBlocked)
        assertEquals(4, afterBlock.totalSeated)
    }

    @Test
    fun rosterCsvParserHandlesThreeColumnCsvAndPlainLists() {
        val csv = """
            Class,Roll,Name
            Class 8A,101,Aarav Mehta
            Class 8A,102,Diya Patel
            Class 9B,201,Rohan Singh
        """.trimIndent()

        val result = com.example.domain.RosterCsvParser.parse(csv, startingColorIndex = 2)
        assertEquals(2, result.batches.size)
        assertEquals(3, result.totalStudents)
        assertEquals("Class 8A", result.batches[0].className)
        assertEquals(2, result.batches[0].studentCount())
        assertEquals("Class 9B", result.batches[1].className)
        assertEquals(1, result.batches[1].studentCount())

        val plainNames = "Ananya\nVikram\nSanya"
        val plainResult = com.example.domain.RosterCsvParser.parse(plainNames, defaultClassName = "Class 11")
        assertEquals(1, plainResult.batches.size)
        assertEquals(3, plainResult.totalStudents)
        assertEquals("Class 11", plainResult.batches[0].className)
    }

    @Test
    fun noticeShareCaptionAndPlaceholderAiRepositoryWork() {
        val draft = com.example.data.NoticeDraft(
            schoolName = "Sunrise Public School",
            schoolNameHindi = "सनराइज पब्लिक स्कूल",
            title = "Annual Exam Schedule",
            titleHindi = "वार्षिक परीक्षा कार्यक्रम",
            languageMode = com.example.data.NoticeLanguageMode.BILINGUAL
        )
        val caption = draft.buildShareCaption()
        assertTrue(caption.contains("Sunrise Public School"))
        assertTrue(caption.contains("Annual Exam Schedule"))
        assertTrue(caption.contains("वार्षिक परीक्षा कार्यक्रम"))

        val aiRepo = com.example.domain.PlaceholderNoticeAiRepository()
        assertTrue(aiRepo.isPlaceholderMode)
        val drafted = kotlinx.coroutines.runBlocking {
            aiRepo.draftNotice("Tomorrow rain holiday for all classes", com.example.data.NoticeLanguageMode.BILINGUAL)
        }.getOrThrow()
        assertTrue(drafted.isSamplePlaceholder)
        assertTrue(drafted.titleEnglish.contains("Sample Draft"))
        assertTrue(drafted.titleHindi.contains("नमूना प्रारूप"))

        val translated = kotlinx.coroutines.runBlocking {
            aiRepo.translateNotice("Holiday Notice", "School closed tomorrow.", toHindi = true)
        }.getOrThrow()
        assertTrue(translated.isSamplePlaceholder)
        assertTrue(translated.translatedTitle.contains("नमूना अनुवाद"))
    }

    @Test
    fun bulkStudentShorthandAndMultiClassGeneratorProduceExpectedBatches() {
        val shorthand = """
            Class 8A: 1-30
            Class 9B, 31 to 60
            Class 10A: 10A-1-15
        """.trimIndent()

        val parsed = com.example.domain.RosterCsvParser.parse(shorthand, startingColorIndex = 0)
        assertEquals(3, parsed.batches.size)
        assertEquals(75, parsed.totalStudents)
        assertEquals("Class 8A", parsed.batches[0].className)
        assertEquals(1, parsed.batches[0].rollStart)
        assertEquals(30, parsed.batches[0].rollEnd)
        assertEquals("Class 9B", parsed.batches[1].className)
        assertEquals(31, parsed.batches[1].rollStart)
        assertEquals(60, parsed.batches[1].rollEnd)
        assertEquals("10A-", parsed.batches[2].rollPrefix)
        assertEquals(15, parsed.batches[2].studentCount())

        val multiContinuous = com.example.domain.RosterCsvParser.generateMultiClassBatches(
            classNames = listOf("Class 6", "Class 7", "Class 8"),
            studentsPerClass = 25,
            startingRoll = 101,
            continuousRolls = true,
            useClassPrefix = false,
            startingColorIndex = 1
        ).batches
        assertEquals(3, multiContinuous.size)
        assertEquals(101, multiContinuous[0].rollStart)
        assertEquals(125, multiContinuous[0].rollEnd)
        assertEquals(126, multiContinuous[1].rollStart)
        assertEquals(150, multiContinuous[1].rollEnd)
        assertEquals(151, multiContinuous[2].rollStart)
        assertEquals(175, multiContinuous[2].rollEnd)

        val multiPrefixed = com.example.domain.RosterCsvParser.generateMultiClassBatches(
            classNames = listOf("8A", "9B"),
            studentsPerClass = 20,
            startingRoll = 1,
            continuousRolls = false,
            useClassPrefix = true
        ).batches
        assertEquals(2, multiPrefixed.size)
        assertEquals("8A-", multiPrefixed[0].rollPrefix)
        assertEquals("9B-", multiPrefixed[1].rollPrefix)
        assertEquals(1, multiPrefixed[1].rollStart)
        assertEquals(20, multiPrefixed[1].rollEnd)
    }

    @Test
    fun perRoom2dMapDimensionsAndArchitecturalMetadataAreHonored() {
        val room0Map = com.example.data.RoomMapConfig(
            customRows = 3,
            customCols = 2,
            doorPosition = com.example.data.DoorPosition.FRONT_RIGHT,
            teacherDeskPosition = com.example.data.TeacherDeskPosition.TOP_LEFT,
            windowWall = com.example.data.WindowWall.LEFT,
            aisleAfterCols = setOf(0),
            aisleAfterRows = setOf(1)
        )
        val room1Map = com.example.data.RoomMapConfig(
            customRows = 2,
            customCols = 4,
            doorPosition = com.example.data.DoorPosition.BACK_LEFT,
            teacherDeskPosition = com.example.data.TeacherDeskPosition.TOP_CENTER,
            windowWall = com.example.data.WindowWall.BACK,
            aisleAfterCols = setOf(1)
        )
        val config = SeatingConfig(
            roomCount = 2,
            roomNames = listOf("Room 101", "Hall B"),
            rowsPerRoom = 5,
            colsPerRoom = 4,
            studentsPerBench = 2,
            roomMaps = mapOf(0 to room0Map, 1 to room1Map),
            blockedBenches = setOf(SeatingConfig.benchKey(1, 0, 0)),
            studentBatches = listOf(
                StudentBatch(id = "x", className = "Class 8", rollStart = 1, rollEnd = 30, colorIndex = 0)
            ),
            seatingPattern = SeatingPattern.SEQUENTIAL
        )

        // Room 0: 3*2 = 6 benches -> 12 seats. Room 1: (2*4 - 1 blocked) = 7 benches -> 14 seats. Total = 26.
        assertEquals(3, config.rowsForRoom(0))
        assertEquals(2, config.colsForRoom(0))
        assertEquals(2, config.rowsForRoom(1))
        assertEquals(4, config.colsForRoom(1))
        assertEquals(26, config.totalCapacity)

        val plan = SeatingGenerator.generate(config)
        assertEquals(2, plan.rooms.size)
        assertEquals(3, plan.rooms[0].rows)
        assertEquals(2, plan.rooms[0].cols)
        assertEquals(12, plan.rooms[0].capacity)
        assertEquals(com.example.data.DoorPosition.FRONT_RIGHT, plan.rooms[0].mapConfig.doorPosition)
        assertEquals(setOf(0), plan.rooms[0].mapConfig.aisleAfterCols)

        assertEquals(2, plan.rooms[1].rows)
        assertEquals(4, plan.rooms[1].cols)
        assertEquals(14, plan.rooms[1].capacity)
        assertEquals(com.example.data.WindowWall.BACK, plan.rooms[1].mapConfig.windowWall)
        assertEquals(26, plan.totalSeated)
        assertEquals(4, plan.unassignedStudents.size)
    }

    @Test
    fun highCapacityLargeSchoolSeatingWorksWithoutTruncation() {
        val batchA = StudentBatch(id = "big_a", className = "Class 10", rollStart = 100001, rollEnd = 101500, colorIndex = 0)
        val batchB = StudentBatch(id = "big_b", className = "Class 12", rollStart = 200001, rollEnd = 201500, colorIndex = 1)
        assertEquals(1500, batchA.studentCount())
        assertEquals(1500, batchB.studentCount())

        val config = SeatingConfig(
            roomCount = 50,
            roomNames = List(50) { "Hall ${it + 1}" },
            rowsPerRoom = 5,
            colsPerRoom = 3,
            studentsPerBench = 4, // 60 seats per hall * 50 halls = 3,000 seats
            studentBatches = listOf(batchA, batchB),
            seatingPattern = SeatingPattern.ALTERNATE_MIXED,
            invigilatorsPerRoom = 4,
            teachers = listOf("T1", "T2", "T3", "T4", "T5", "T6")
        )

        assertEquals(3000, config.totalCapacity)
        val plan = SeatingGenerator.generate(config)
        assertEquals(50, plan.rooms.size)
        assertEquals(3000, plan.totalSeated)
        assertTrue(plan.unassignedStudents.isEmpty())
        assertEquals(4, plan.rooms.first().studentsPerBench)
        assertEquals(4, plan.rooms.first().assignedTeachers.size)
        assertEquals(4, plan.rooms.first().benches.first().seats.size)

        val bulkLarge = com.example.domain.RosterCsvParser.generateMultiClassBatches(
            classNames = listOf("Science", "Commerce", "Arts"),
            studentsPerClass = 1000,
            startingRoll = 100001,
            continuousRolls = true
        )
        assertEquals(3000, bulkLarge.totalStudents)
    }
}



