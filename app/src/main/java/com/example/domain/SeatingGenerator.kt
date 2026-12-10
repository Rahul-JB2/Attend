package com.example.domain

import com.example.data.BenchSlot
import com.example.data.GeneratedSeatingPlan
import com.example.data.RoomAllocation
import com.example.data.SeatSelectionRef
import com.example.data.SeatingConfig
import com.example.data.SeatingPattern
import com.example.data.StudentSearchHit
import com.example.data.StudentSeat
import kotlin.random.Random

object SeatingGenerator {

    fun generate(
        config: SeatingConfig,
        shuffle: Boolean = false,
        random: Random = Random(System.nanoTime())
    ): GeneratedSeatingPlan {
        val shouldShuffle = shuffle || config.seatingPattern == SeatingPattern.RANDOM_SHUFFLED

        val batchQueues: List<ArrayDeque<StudentSeat>> = config.studentBatches
            .map { batch ->
                val list = batch.buildStudents()
                ArrayDeque(if (shouldShuffle) list.shuffled(random) else list)
            }
            .filter { it.isNotEmpty() }
            .let { if (shouldShuffle && it.size > 1) it.shuffled(random) else it }

        val teacherPool = config.teachers
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .let { if (shouldShuffle && it.size > 1) it.shuffled(random) else it }

        val rooms = mutableListOf<RoomAllocation>()
        var teacherCursor = 0

        val linearQueue: ArrayDeque<StudentSeat> = when (config.seatingPattern) {
            SeatingPattern.SEQUENTIAL -> {
                val all = batchQueues.flatMap { it.toList() }
                ArrayDeque(if (shuffle) all.shuffled(random) else all)
            }
            SeatingPattern.RANDOM_SHUFFLED -> {
                val all = batchQueues.flatMap { it.toList() }.shuffled(random)
                ArrayDeque(all)
            }
            SeatingPattern.ALTERNATE_MIXED -> ArrayDeque()
        }

        for (roomIndex in 0 until config.roomCount) {
            val roomName = config.roomNames.getOrNull(roomIndex)?.trim()
                ?.takeIf { it.isNotEmpty() } ?: "Room ${101 + roomIndex}"

            val assignedTeachers = buildRoomTeachers(
                teacherPool = teacherPool,
                countNeeded = config.invigilatorsPerRoom,
                startCursor = teacherCursor
            )
            if (teacherPool.isNotEmpty()) {
                teacherCursor = (teacherCursor + config.invigilatorsPerRoom) % teacherPool.size
            }

            val roomMapCfg = config.mapConfigFor(roomIndex)
            val rows = config.rowsForRoom(roomIndex)
            val cols = config.colsForRoom(roomIndex)
            val perBench = config.studentsPerBench.coerceIn(1, SeatingConfig.MAX_STUDENTS_PER_BENCH)

            val grid = Array(rows) { Array(cols) { arrayOfNulls<StudentSeat>(perBench) } }

            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val key = SeatingConfig.benchKey(roomIndex, r, c)
                    if (key in config.blockedBenches) {
                        continue
                    }
                    for (s in 0 until perBench) {
                        val nextStudent = when (config.seatingPattern) {
                            SeatingPattern.SEQUENTIAL,
                            SeatingPattern.RANDOM_SHUFFLED -> linearQueue.removeFirstOrNull()
                            SeatingPattern.ALTERNATE_MIXED -> pickMixedStudent(
                                queues = batchQueues,
                                grid = grid,
                                row = r,
                                col = c,
                                seatIdx = s,
                                perBench = perBench,
                                randomizeTies = shouldShuffle,
                                random = random
                            )
                        }
                        grid[r][c][s] = nextStudent
                    }
                }
            }

            val benches = mutableListOf<BenchSlot>()
            var benchCounter = 1
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val isBlocked = SeatingConfig.benchKey(roomIndex, r, c) in config.blockedBenches
                    benches.add(
                        BenchSlot(
                            benchNumber = benchCounter++,
                            row = r,
                            col = c,
                            seats = if (isBlocked) List(perBench) { null } else grid[r][c].toList(),
                            isBlocked = isBlocked
                        )
                    )
                }
            }

            rooms.add(
                RoomAllocation(
                    roomId = "room_${roomIndex + 1}",
                    roomName = roomName,
                    rows = rows,
                    cols = cols,
                    studentsPerBench = perBench,
                    assignedTeachers = assignedTeachers,
                    benches = benches,
                    mapConfig = roomMapCfg
                )
            )
        }

        val remaining = when (config.seatingPattern) {
            SeatingPattern.SEQUENTIAL,
            SeatingPattern.RANDOM_SHUFFLED -> linearQueue.toList()
            SeatingPattern.ALTERNATE_MIXED -> batchQueues.flatMap { it.toList() }
        }

        return GeneratedSeatingPlan(
            generatedAt = System.currentTimeMillis(),
            pattern = config.seatingPattern,
            rooms = rooms,
            unassignedStudents = remaining
        )
    }

    /**
     * Randomly rearranges all seated students across all rooms in one step
     * without requiring the user to swap seats one by one, skipping blocked benches.
     */
    fun randomizeAllSeats(
        plan: GeneratedSeatingPlan,
        random: Random = Random(System.nanoTime())
    ): GeneratedSeatingPlan {
        val seatedStudents = plan.rooms
            .flatMap { it.benches }
            .filterNot { it.isBlocked }
            .flatMap { it.seats }
            .filterNotNull()
        if (seatedStudents.size <= 1) return plan

        val shuffled = shuffleGuaranteeingChange(seatedStudents, random)
        val queue = ArrayDeque(shuffled)

        val updatedRooms = plan.rooms.map { room ->
            val updatedBenches = room.benches.map { bench ->
                if (bench.isBlocked) {
                    bench.copy(seats = List(bench.seats.size) { null })
                } else {
                    val newSeats = bench.seats.map { existing ->
                        if (existing != null) queue.removeFirstOrNull() else null
                    }
                    bench.copy(seats = newSeats)
                }
            }
            room.copy(benches = updatedBenches)
        }

        return plan.copy(
            generatedAt = System.currentTimeMillis(),
            rooms = updatedRooms
        )
    }

    /**
     * Randomly rearranges all seated students within a single room in one step,
     * skipping blocked benches.
     */
    fun randomizeRoomSeats(
        plan: GeneratedSeatingPlan,
        roomIndex: Int,
        random: Random = Random(System.nanoTime())
    ): GeneratedSeatingPlan {
        val targetRoom = plan.rooms.getOrNull(roomIndex) ?: return plan
        val roomStudents = targetRoom.benches
            .filterNot { it.isBlocked }
            .flatMap { it.seats }
            .filterNotNull()
        if (roomStudents.size <= 1) return plan

        val shuffled = shuffleGuaranteeingChange(roomStudents, random)
        val queue = ArrayDeque(shuffled)

        val updatedRooms = plan.rooms.mapIndexed { idx, room ->
            if (idx != roomIndex) {
                room
            } else {
                val updatedBenches = room.benches.map { bench ->
                    if (bench.isBlocked) {
                        bench.copy(seats = List(bench.seats.size) { null })
                    } else {
                        val newSeats = bench.seats.map { existing ->
                            if (existing != null) queue.removeFirstOrNull() else null
                        }
                        bench.copy(seats = newSeats)
                    }
                }
                room.copy(benches = updatedBenches)
            }
        }

        return plan.copy(
            generatedAt = System.currentTimeMillis(),
            rooms = updatedRooms
        )
    }

    /**
     * Toggles whether a specific bench is marked broken/blocked.
     * When blocked, any students seated on that bench are moved to unassignedStudents.
     * When unblocked, up to studentsPerBench students from unassignedStudents are re-seated onto it.
     */
    fun toggleBenchBlocked(
        plan: GeneratedSeatingPlan,
        roomIndex: Int,
        benchIndex: Int
    ): GeneratedSeatingPlan {
        val targetRoom = plan.rooms.getOrNull(roomIndex) ?: return plan
        val targetBench = targetRoom.benches.getOrNull(benchIndex) ?: return plan
        val willBlock = !targetBench.isBlocked

        val unassignedMutable = plan.unassignedStudents.toMutableList()
        val updatedBench = if (willBlock) {
            val displaced = targetBench.seats.filterNotNull()
            unassignedMutable.addAll(0, displaced)
            targetBench.copy(
                isBlocked = true,
                seats = List(targetBench.seats.size) { null }
            )
        } else {
            val restoredSeats = List(targetBench.seats.size) {
                if (unassignedMutable.isNotEmpty()) unassignedMutable.removeAt(0) else null
            }
            targetBench.copy(
                isBlocked = false,
                seats = restoredSeats
            )
        }

        val updatedRooms = plan.rooms.mapIndexed { rIdx, room ->
            if (rIdx != roomIndex) room else {
                room.copy(
                    benches = room.benches.mapIndexed { bIdx, bench ->
                        if (bIdx == benchIndex) updatedBench else bench
                    }
                )
            }
        }
        return plan.copy(
            rooms = updatedRooms,
            unassignedStudents = unassignedMutable
        )
    }

    /**
     * Searches seated students by roll number, name/display label, or class name.
     */
    fun searchStudents(
        plan: GeneratedSeatingPlan?,
        query: String
    ): List<StudentSearchHit> {
        val trimmed = query.trim().lowercase()
        if (plan == null || trimmed.isEmpty()) return emptyList()
        val hits = mutableListOf<StudentSearchHit>()
        plan.rooms.forEachIndexed { rIdx, room ->
            room.benches.forEachIndexed { bIdx, bench ->
                if (bench.isBlocked) return@forEachIndexed
                bench.seats.forEachIndexed { sIdx, student ->
                    if (student != null) {
                        val match = student.displayLabel.lowercase().contains(trimmed) ||
                            student.rollNumber.lowercase().contains(trimmed) ||
                            student.className.lowercase().contains(trimmed)
                        if (match) {
                            hits.add(
                                StudentSearchHit(
                                    roomIndex = rIdx,
                                    roomName = room.roomName,
                                    benchIndex = bIdx,
                                    benchNumber = bench.benchNumber,
                                    row = bench.row,
                                    col = bench.col,
                                    seatIndex = sIdx,
                                    student = student
                                )
                            )
                        }
                    }
                }
            }
        }
        return hits
    }

    private fun shuffleGuaranteeingChange(
        original: List<StudentSeat>,
        random: Random
    ): List<StudentSeat> {
        if (original.size <= 1) return original
        var candidate = original.shuffled(random)
        var attempts = 0
        while (candidate == original && attempts < 5) {
            candidate = original.shuffled(random)
            attempts++
        }
        if (candidate == original) {
            candidate = original.drop(1) + original.first()
        }
        return candidate
    }

    private fun pickMixedStudent(
        queues: List<ArrayDeque<StudentSeat>>,
        grid: Array<Array<Array<StudentSeat?>>>,
        row: Int,
        col: Int,
        seatIdx: Int,
        perBench: Int,
        randomizeTies: Boolean,
        random: Random
    ): StudentSeat? {
        val activeQueues = queues.filter { it.isNotEmpty() }
        if (activeQueues.isEmpty()) return null
        if (activeQueues.size == 1) return activeQueues.first().removeFirst()

        val leftClass: String? = when {
            seatIdx > 0 -> grid[row][col][seatIdx - 1]?.className
            col > 0 -> grid[row][col - 1][perBench - 1]?.className
            else -> null
        }
        val frontClass: String? = if (row > 0) grid[row - 1][col][seatIdx]?.className else null

        fun pickBest(candidates: List<ArrayDeque<StudentSeat>>): ArrayDeque<StudentSeat>? {
            if (candidates.isEmpty()) return null
            val maxSize = candidates.maxOf { it.size }
            val top = candidates.filter { it.size == maxSize }
            return if (randomizeTies && top.size > 1) top.random(random) else top.first()
        }

        val bestBoth = pickBest(
            activeQueues.filter { q ->
                val cls = q.first().className
                cls != leftClass && cls != frontClass
            }
        )
        if (bestBoth != null) return bestBoth.removeFirst()

        val bestLeft = pickBest(activeQueues.filter { q -> q.first().className != leftClass })
        if (bestLeft != null) return bestLeft.removeFirst()

        val bestFront = pickBest(activeQueues.filter { q -> q.first().className != frontClass })
        if (bestFront != null) return bestFront.removeFirst()

        return pickBest(activeQueues)!!.removeFirst()
    }

    private fun buildRoomTeachers(
        teacherPool: List<String>,
        countNeeded: Int,
        startCursor: Int
    ): List<String> {
        if (teacherPool.isEmpty()) {
            return List(countNeeded) { "Unassigned" }
        }
        val result = mutableListOf<String>()
        for (i in 0 until countNeeded) {
            val candidate = teacherPool[(startCursor + i) % teacherPool.size]
            if (candidate !in result || teacherPool.size < countNeeded) {
                result.add(candidate)
            }
        }
        return result
    }

    fun swapSeats(
        plan: GeneratedSeatingPlan,
        first: SeatSelectionRef,
        second: SeatSelectionRef
    ): GeneratedSeatingPlan {
        if (first == second) return plan
        val firstRoom = plan.rooms.getOrNull(first.roomIndex) ?: return plan
        val secondRoom = plan.rooms.getOrNull(second.roomIndex) ?: return plan
        val firstBench = firstRoom.benches.getOrNull(first.benchIndex) ?: return plan
        val secondBench = secondRoom.benches.getOrNull(second.benchIndex) ?: return plan
        if (firstBench.isBlocked || secondBench.isBlocked) return plan
        if (first.seatIndex !in firstBench.seats.indices || second.seatIndex !in secondBench.seats.indices) {
            return plan
        }

        val firstSeat = firstBench.seats[first.seatIndex]
        val secondSeat = secondBench.seats[second.seatIndex]

        val updatedRooms = plan.rooms.mapIndexed { rIdx, room ->
            if (rIdx != first.roomIndex && rIdx != second.roomIndex) {
                room
            } else {
                val updatedBenches = room.benches.mapIndexed { bIdx, bench ->
                    val newSeats = bench.seats.toMutableList()
                    if (rIdx == first.roomIndex && bIdx == first.benchIndex) {
                        newSeats[first.seatIndex] = secondSeat
                    }
                    if (rIdx == second.roomIndex && bIdx == second.benchIndex) {
                        newSeats[second.seatIndex] = firstSeat
                    }
                    bench.copy(seats = newSeats)
                }
                room.copy(benches = updatedBenches)
            }
        }
        return plan.copy(rooms = updatedRooms)
    }

    fun updateRoomTeacher(
        plan: GeneratedSeatingPlan,
        roomIndex: Int,
        slotIndex: Int,
        teacherName: String
    ): GeneratedSeatingPlan {
        if (roomIndex !in plan.rooms.indices) return plan
        val updatedRooms = plan.rooms.mapIndexed { idx, room ->
            if (idx != roomIndex) {
                room
            } else {
                val list = room.assignedTeachers.toMutableList()
                while (list.size <= slotIndex) {
                    list.add("Unassigned")
                }
                list[slotIndex] = teacherName
                room.copy(assignedTeachers = list)
            }
        }
        return plan.copy(rooms = updatedRooms)
    }
}
