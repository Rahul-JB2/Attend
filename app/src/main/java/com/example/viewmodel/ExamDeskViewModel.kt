package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.ExamProfileSummary
import com.example.data.GeneratedSeatingPlan
import com.example.data.NoticeDraft
import com.example.data.NoticeLanguageMode
import com.example.data.NoticeTemplateType
import com.example.data.NoticeTemplates
import com.example.data.RoomMapConfig
import com.example.data.SavedNoticeSummary
import com.example.data.SeatSelectionRef
import com.example.data.SeatingConfig
import com.example.data.SeatingPattern
import com.example.data.StudentBatch
import com.example.data.WorkspaceRepository
import com.example.data.defaultFormattedDate
import com.example.domain.NoticeAiRepository
import com.example.domain.PlaceholderNoticeAiRepository
import com.example.domain.RosterCsvParser
import com.example.domain.SeatingGenerator
import com.example.export.DocumentExportManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class ExamDeskUiState(
    val isLoaded: Boolean = false,
    val seatingConfig: SeatingConfig = SeatingConfig(),
    val generatedPlan: GeneratedSeatingPlan? = null,
    val selectedSeat: SeatSelectionRef? = null,
    val activeNotice: NoticeDraft = NoticeDraft(),
    val savedNotices: List<SavedNoticeSummary> = emptyList(),
    val examProfiles: List<ExamProfileSummary> = emptyList(),
    val activeProfileName: String? = null,
    val isAiBusy: Boolean = false,
    val isAiPlaceholderMode: Boolean = true,
    val lastAiNoticeStatus: String? = null,
    val snackbarMessage: String? = null
) {
    val roomsConfiguredCount: Int get() = seatingConfig.roomCount
    val totalStudentCapacity: Int get() = seatingConfig.totalCapacity
    val teachersAssignedCount: Int
        get() = generatedPlan?.uniqueAssignedTeachersCount ?: seatingConfig.teachers.size
    val noticesCreatedCount: Int get() = savedNotices.size
}

class ExamDeskViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = WorkspaceRepository(
        AppDatabase.getInstance(application).workspaceDao()
    )

    private val noticeAiRepository: NoticeAiRepository = PlaceholderNoticeAiRepository()

    private val _uiState = MutableStateFlow(
        ExamDeskUiState(isAiPlaceholderMode = noticeAiRepository.isPlaceholderMode)
    )
    val uiState: StateFlow<ExamDeskUiState> = _uiState.asStateFlow()

    private var saveJob: Job? = null

    init {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                repository.loadInitialWorkspace()
            }
            _uiState.update {
                it.copy(
                    isLoaded = true,
                    seatingConfig = loaded.seatingConfig,
                    generatedPlan = loaded.generatedPlan,
                    activeNotice = loaded.activeNotice
                )
            }
        }

        viewModelScope.launch {
            repository.savedNotices.collect { list ->
                _uiState.update { it.copy(savedNotices = list) }
            }
        }

        viewModelScope.launch {
            repository.examProfiles.collect { profiles ->
                _uiState.update { it.copy(examProfiles = profiles) }
            }
        }
    }

    private fun scheduleAutoSave() {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(250)
            val snapshot = _uiState.value
            withContext(Dispatchers.IO) {
                repository.saveWorkspace(
                    seatingConfig = snapshot.seatingConfig,
                    generatedPlan = snapshot.generatedPlan,
                    activeNotice = snapshot.activeNotice
                )
            }
        }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    // --- Seating Configuration Updates ---

    fun updateRoomCount(newCount: Int) {
        val count = newCount.coerceIn(1, SeatingConfig.MAX_ROOMS)
        _uiState.update { state ->
            val currentNames = state.seatingConfig.roomNames
            val updatedNames = List(count) { idx ->
                currentNames.getOrNull(idx)?.takeIf { it.isNotBlank() } ?: "Room ${101 + idx}"
            }
            state.copy(
                seatingConfig = state.seatingConfig.copy(
                    roomCount = count,
                    roomNames = updatedNames
                )
            )
        }
        scheduleAutoSave()
    }

    fun autoFitRoomsToStudents() {
        _uiState.update { state ->
            val cfg = state.seatingConfig
            val deficit = cfg.totalConfiguredStudents - cfg.totalCapacity
            if (deficit <= 0) {
                return@update state.copy(snackbarMessage = "Current room capacity already fits all ${cfg.totalConfiguredStudents} students.")
            }
            val seatsPerNewRoom = cfg.capacityPerRoom.coerceAtLeast(1)
            val roomsNeeded = (deficit + seatsPerNewRoom - 1) / seatsPerNewRoom
            val targetRooms = (cfg.roomCount + roomsNeeded).coerceIn(1, SeatingConfig.MAX_ROOMS)
            val updatedNames = List(targetRooms) { idx ->
                cfg.roomNames.getOrNull(idx)?.takeIf { it.isNotBlank() } ?: "Room ${101 + idx}"
            }
            val updatedConfig = cfg.copy(
                roomCount = targetRooms,
                roomNames = updatedNames
            )
            state.copy(
                seatingConfig = updatedConfig,
                snackbarMessage = "Expanded to $targetRooms rooms (${updatedConfig.totalCapacity} seats capacity)."
            )
        }
        scheduleAutoSave()
    }

    fun updateRoomName(index: Int, name: String) {
        _uiState.update { state ->
            val updated = state.seatingConfig.roomNames.toMutableList()
            if (index in updated.indices) {
                updated[index] = name
            }
            state.copy(seatingConfig = state.seatingConfig.copy(roomNames = updated))
        }
        scheduleAutoSave()
    }

    fun updateRowsPerRoom(rows: Int) {
        _uiState.update { state ->
            state.copy(seatingConfig = state.seatingConfig.copy(rowsPerRoom = rows.coerceIn(1, SeatingConfig.MAX_ROWS_PER_ROOM)))
        }
        scheduleAutoSave()
    }

    fun updateColsPerRoom(cols: Int) {
        _uiState.update { state ->
            state.copy(seatingConfig = state.seatingConfig.copy(colsPerRoom = cols.coerceIn(1, SeatingConfig.MAX_COLS_PER_ROOM)))
        }
        scheduleAutoSave()
    }

    fun updateStudentsPerBench(count: Int) {
        _uiState.update { state ->
            state.copy(seatingConfig = state.seatingConfig.copy(studentsPerBench = count.coerceIn(1, SeatingConfig.MAX_STUDENTS_PER_BENCH)))
        }
        scheduleAutoSave()
    }

    fun clearAllBlockedBenches() {
        _uiState.update { state ->
            val updatedPlan = state.generatedPlan?.let { plan ->
                plan.copy(
                    rooms = plan.rooms.map { room ->
                        room.copy(benches = room.benches.map { it.copy(isBlocked = false) })
                    }
                )
            }
            state.copy(
                seatingConfig = state.seatingConfig.copy(blockedBenches = emptySet()),
                generatedPlan = updatedPlan,
                snackbarMessage = "All blocked benches cleared."
            )
        }
        scheduleAutoSave()
    }

    fun addStudentBatch() {
        _uiState.update { state ->
            val existing = state.seatingConfig.studentBatches
            val nextIdx = existing.size
            val lastEnd = existing.lastOrNull()?.rollEnd ?: 0
            val newBatch = StudentBatch(
                id = UUID.randomUUID().toString(),
                className = "Class ${8 + nextIdx}",
                rollStart = lastEnd + 1,
                rollEnd = lastEnd + 20,
                colorIndex = nextIdx
            )
            state.copy(
                seatingConfig = state.seatingConfig.copy(
                    studentBatches = existing + newBatch
                )
            )
        }
        scheduleAutoSave()
    }

    fun updateStudentBatch(updatedBatch: StudentBatch) {
        _uiState.update { state ->
            val updatedList = state.seatingConfig.studentBatches.map {
                if (it.id == updatedBatch.id) updatedBatch else it
            }
            state.copy(seatingConfig = state.seatingConfig.copy(studentBatches = updatedList))
        }
        scheduleAutoSave()
    }

    fun removeStudentBatch(batchId: String) {
        _uiState.update { state ->
            if (state.seatingConfig.studentBatches.size <= 1) return@update state
            val updatedList = state.seatingConfig.studentBatches.filterNot { it.id == batchId }
            state.copy(seatingConfig = state.seatingConfig.copy(studentBatches = updatedList))
        }
        scheduleAutoSave()
    }

    fun bulkAddStudentBatches(batches: List<StudentBatch>, replaceExisting: Boolean) {
        if (batches.isEmpty()) return
        val totalAdded = batches.sumOf { it.studentCount() }
        _uiState.update { state ->
            val merged = if (replaceExisting) {
                batches.mapIndexed { idx, batch -> batch.copy(colorIndex = idx) }
            } else {
                val baseSize = state.seatingConfig.studentBatches.size
                state.seatingConfig.studentBatches + batches.mapIndexed { idx, batch ->
                    batch.copy(colorIndex = baseSize + idx)
                }
            }
            state.copy(
                seatingConfig = state.seatingConfig.copy(studentBatches = merged),
                snackbarMessage = if (replaceExisting) {
                    "Replaced roster with $totalAdded student(s) in ${batches.size} class(es)."
                } else {
                    "Bulk-added $totalAdded student(s) across ${batches.size} class(es)."
                }
            )
        }
        scheduleAutoSave()
    }

    fun updateRoom2dMap(
        roomIndex: Int,
        mapConfig: RoomMapConfig,
        roomBlockedCells: Set<Pair<Int, Int>>,
        applyLayoutToAllRooms: Boolean
    ) {
        val current = _uiState.value
        val cfg = current.seatingConfig
        val targetIndices = if (applyLayoutToAllRooms) {
            (0 until cfg.roomCount).toList()
        } else {
            listOf(roomIndex)
        }

        val updatedRoomMaps = cfg.roomMaps.toMutableMap()
        val updatedBlocked = cfg.blockedBenches.toMutableSet()

        targetIndices.forEach { idx ->
            updatedRoomMaps[idx] = mapConfig
            // Remove existing blocked keys for this room, then add updated blocked cells
            val prefix = "$idx:"
            updatedBlocked.removeAll { it.startsWith(prefix) }
            roomBlockedCells.forEach { (r, c) ->
                updatedBlocked.add(SeatingConfig.benchKey(idx, r, c))
            }
        }

        val updatedConfig = cfg.copy(
            roomMaps = updatedRoomMaps,
            blockedBenches = updatedBlocked
        )

        val currentPlan = current.generatedPlan
        val updatedPlan = if (currentPlan == null) {
            null
        } else {
            val dimensionsOrBlocksChanged = targetIndices.any { idx ->
                val oldRoom = currentPlan.rooms.getOrNull(idx) ?: return@any true
                val newRows = updatedConfig.rowsForRoom(idx)
                val newCols = updatedConfig.colsForRoom(idx)
                if (oldRoom.rows != newRows || oldRoom.cols != newCols) return@any true
                val oldBlocked = oldRoom.benches.filter { it.isBlocked }.map { it.row to it.col }.toSet()
                oldBlocked != roomBlockedCells
            }

            if (dimensionsOrBlocksChanged) {
                SeatingGenerator.generate(updatedConfig, shuffle = false)
            } else {
                // Only architectural elements (door, teacher desk, windows, aisles) changed — keep live seats intact!
                currentPlan.copy(
                    rooms = currentPlan.rooms.mapIndexed { idx, room ->
                        if (idx in targetIndices) room.copy(mapConfig = mapConfig) else room
                    }
                )
            }
        }

        val roomLabel = cfg.roomNames.getOrNull(roomIndex)?.ifBlank { "Room ${roomIndex + 1}" } ?: "Room"
        _uiState.update {
            it.copy(
                seatingConfig = updatedConfig,
                generatedPlan = updatedPlan,
                selectedSeat = null,
                snackbarMessage = if (applyLayoutToAllRooms) {
                    "Applied 2D floor map layout to all ${cfg.roomCount} rooms."
                } else {
                    "Updated 2D floor map for $roomLabel."
                }
            )
        }
        scheduleAutoSave()
    }

    fun importRosterFromUri(uri: Uri) {
        viewModelScope.launch {
            val rawText = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { stream ->
                        stream.bufferedReader(Charsets.UTF_8).readText()
                    }
                }.getOrNull()
            }
            if (rawText.isNullOrBlank()) {
                showMessage("Could not read the selected CSV/TXT roster file.")
                return@launch
            }
            val currentBatches = _uiState.value.seatingConfig.studentBatches
            val parsed = RosterCsvParser.parse(
                rawText = rawText,
                startingColorIndex = currentBatches.size
            )
            if (parsed.batches.isEmpty() || parsed.totalStudents == 0) {
                showMessage("No student rows found in that file. Expected 'Class, Roll, Name' or one name per line.")
                return@launch
            }
            _uiState.update { state ->
                state.copy(
                    seatingConfig = state.seatingConfig.copy(
                        studentBatches = state.seatingConfig.studentBatches + parsed.batches
                    ),
                    snackbarMessage = "Imported ${parsed.totalStudents} student(s) in ${parsed.batches.size} class batch(es)."
                )
            }
            scheduleAutoSave()
        }
    }

    fun updateSeatingPattern(pattern: SeatingPattern) {
        _uiState.update { state ->
            state.copy(seatingConfig = state.seatingConfig.copy(seatingPattern = pattern))
        }
        scheduleAutoSave()
    }

    fun updateInvigilatorsPerRoom(count: Int) {
        _uiState.update { state ->
            state.copy(seatingConfig = state.seatingConfig.copy(invigilatorsPerRoom = count.coerceIn(1, SeatingConfig.MAX_INVIGILATORS_PER_ROOM)))
        }
        scheduleAutoSave()
    }

    fun addTeachersFromInput(rawInput: String) {
        val parsed = rawInput.split(",", "\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (parsed.isEmpty()) return
        _uiState.update { state ->
            val merged = (state.seatingConfig.teachers + parsed).distinct()
            state.copy(seatingConfig = state.seatingConfig.copy(teachers = merged))
        }
        scheduleAutoSave()
    }

    fun removeTeacher(name: String) {
        _uiState.update { state ->
            state.copy(
                seatingConfig = state.seatingConfig.copy(
                    teachers = state.seatingConfig.teachers.filterNot { it == name }
                )
            )
        }
        scheduleAutoSave()
    }

    // --- Exam Shift Profiles ---

    fun saveCurrentAsExamProfile(name: String, shiftLabel: String, examDate: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            showMessage("Enter a profile name to save this exam shift.")
            return
        }
        val state = _uiState.value
        val profile = ExamProfileSummary(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            shiftLabel = shiftLabel.trim().ifEmpty { "Morning Shift" },
            examDate = examDate.trim().ifEmpty { defaultFormattedDate() },
            seatingConfig = state.seatingConfig,
            generatedPlan = state.generatedPlan,
            savedAt = System.currentTimeMillis()
        )
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.saveExamProfile(profile)
            }
            _uiState.update {
                it.copy(
                    activeProfileName = profile.name,
                    snackbarMessage = "Saved exam profile '${profile.name}'."
                )
            }
        }
    }

    fun loadExamProfile(profile: ExamProfileSummary) {
        _uiState.update {
            it.copy(
                seatingConfig = profile.seatingConfig,
                generatedPlan = profile.generatedPlan,
                selectedSeat = null,
                activeProfileName = profile.name,
                snackbarMessage = "Switched to '${profile.name}' (${profile.shiftLabel})."
            )
        }
        scheduleAutoSave()
    }

    fun deleteExamProfile(id: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.deleteExamProfile(id)
            }
            showMessage("Deleted exam profile.")
        }
    }

    // --- Seating Generation & Live Editing ---

    fun generateArrangement(shuffle: Boolean = false) {
        val config = _uiState.value.seatingConfig
        val plan = SeatingGenerator.generate(config = config, shuffle = shuffle)
        _uiState.update {
            it.copy(
                generatedPlan = plan,
                selectedSeat = null,
                snackbarMessage = if (shuffle || config.seatingPattern == SeatingPattern.RANDOM_SHUFFLED) {
                    "Randomized seating for ${plan.totalSeated} students across ${plan.rooms.size} room(s)."
                } else {
                    "Generated seating for ${plan.totalSeated} students across ${plan.rooms.size} room(s)."
                }
            )
        }
        scheduleAutoSave()
    }

    fun randomizeAllSeats() {
        val currentPlan = _uiState.value.generatedPlan
        if (currentPlan == null) {
            generateArrangement(shuffle = true)
            return
        }
        val randomized = SeatingGenerator.randomizeAllSeats(currentPlan)
        _uiState.update {
            it.copy(
                generatedPlan = randomized,
                selectedSeat = null,
                snackbarMessage = "All ${randomized.totalSeated} seats randomly rearranged."
            )
        }
        scheduleAutoSave()
    }

    fun randomizeRoomSeats(roomIndex: Int) {
        val currentPlan = _uiState.value.generatedPlan ?: return
        val roomName = currentPlan.rooms.getOrNull(roomIndex)?.roomName ?: "Room"
        val randomized = SeatingGenerator.randomizeRoomSeats(currentPlan, roomIndex)
        _uiState.update {
            it.copy(
                generatedPlan = randomized,
                selectedSeat = null,
                snackbarMessage = "Randomly rearranged all seats in $roomName."
            )
        }
        scheduleAutoSave()
    }

    fun toggleBenchBlocked(roomIndex: Int, benchIndex: Int) {
        val current = _uiState.value
        val plan = current.generatedPlan ?: return
        val room = plan.rooms.getOrNull(roomIndex) ?: return
        val bench = room.benches.getOrNull(benchIndex) ?: return

        val key = SeatingConfig.benchKey(roomIndex, bench.row, bench.col)
        val nowBlocked = !bench.isBlocked
        val updatedBlockedKeys = if (nowBlocked) {
            current.seatingConfig.blockedBenches + key
        } else {
            current.seatingConfig.blockedBenches - key
        }
        val updatedPlan = SeatingGenerator.toggleBenchBlocked(plan, roomIndex, benchIndex)

        _uiState.update {
            it.copy(
                seatingConfig = it.seatingConfig.copy(blockedBenches = updatedBlockedKeys),
                generatedPlan = updatedPlan,
                selectedSeat = null,
                snackbarMessage = if (nowBlocked) {
                    "Bench ${bench.benchNumber} in ${room.roomName} marked broken/blocked."
                } else {
                    "Bench ${bench.benchNumber} in ${room.roomName} restored for seating."
                }
            )
        }
        scheduleAutoSave()
    }

    fun onSeatTapped(ref: SeatSelectionRef) {
        val current = _uiState.value
        val plan = current.generatedPlan ?: return
        val bench = plan.rooms.getOrNull(ref.roomIndex)?.benches?.getOrNull(ref.benchIndex)
        if (bench?.isBlocked == true) {
            showMessage("Bench ${bench.benchNumber} is blocked. Unblock it first to place students.")
            return
        }
        val first = current.selectedSeat
        if (first == null) {
            _uiState.update { it.copy(selectedSeat = ref) }
        } else if (first == ref) {
            _uiState.update { it.copy(selectedSeat = null) }
        } else {
            val swapped = SeatingGenerator.swapSeats(plan, first, ref)
            _uiState.update {
                it.copy(
                    generatedPlan = swapped,
                    selectedSeat = null,
                    snackbarMessage = "Seats swapped successfully."
                )
            }
            scheduleAutoSave()
        }
    }

    fun cancelSeatSwap() {
        _uiState.update { it.copy(selectedSeat = null) }
    }

    fun updateAssignedTeacher(roomIndex: Int, slotIndex: Int, teacherName: String) {
        val plan = _uiState.value.generatedPlan ?: return
        val updated = SeatingGenerator.updateRoomTeacher(plan, roomIndex, slotIndex, teacherName)
        _uiState.update { it.copy(generatedPlan = updated) }
        scheduleAutoSave()
    }

    // --- Notice Creator Updates ---

    fun applyNoticeTemplate(type: NoticeTemplateType) {
        _uiState.update { state ->
            val updated = NoticeTemplates.applyTemplate(state.activeNotice, type)
                .copy(id = UUID.randomUUID().toString())
            state.copy(
                activeNotice = updated,
                snackbarMessage = "Loaded ${type.label} template."
            )
        }
        scheduleAutoSave()
    }

    fun updateNoticeDraft(updated: NoticeDraft) {
        _uiState.update { it.copy(activeNotice = updated) }
        scheduleAutoSave()
    }

    fun attachSchoolLogo(uri: Uri) {
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                DocumentExportManager.copyPickedLogoToInternalStorage(getApplication(), uri)
            }
            if (savedPath != null) {
                _uiState.update { state ->
                    state.copy(
                        activeNotice = state.activeNotice.copy(logoPath = savedPath),
                        snackbarMessage = "School logo updated."
                    )
                }
                scheduleAutoSave()
            } else {
                showMessage("Could not load selected logo image.")
            }
        }
    }

    fun removeSchoolLogo() {
        val oldPath = _uiState.value.activeNotice.logoPath
        _uiState.update { state ->
            state.copy(
                activeNotice = state.activeNotice.copy(logoPath = null),
                snackbarMessage = "School logo removed."
            )
        }
        if (oldPath != null) {
            viewModelScope.launch(Dispatchers.IO) {
                runCatching { File(oldPath).delete() }
            }
        }
        scheduleAutoSave()
    }

    fun attachSchoolStamp(uri: Uri) {
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                DocumentExportManager.copyPickedAssetToInternalStorage(
                    context = getApplication(),
                    uri = uri,
                    prefix = "school_stamp_"
                )
            }
            if (savedPath != null) {
                _uiState.update { state ->
                    state.copy(
                        activeNotice = state.activeNotice.copy(stampPath = savedPath),
                        snackbarMessage = "School digital stamp attached."
                    )
                }
                scheduleAutoSave()
            } else {
                showMessage("Could not load selected stamp image.")
            }
        }
    }

    fun removeSchoolStamp() {
        val oldPath = _uiState.value.activeNotice.stampPath
        _uiState.update { state ->
            state.copy(
                activeNotice = state.activeNotice.copy(stampPath = null),
                snackbarMessage = "School stamp removed."
            )
        }
        if (oldPath != null) {
            viewModelScope.launch(Dispatchers.IO) {
                runCatching { File(oldPath).delete() }
            }
        }
        scheduleAutoSave()
    }

    fun attachPrincipalSignature(uri: Uri) {
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                DocumentExportManager.copyPickedAssetToInternalStorage(
                    context = getApplication(),
                    uri = uri,
                    prefix = "principal_sig_"
                )
            }
            if (savedPath != null) {
                _uiState.update { state ->
                    state.copy(
                        activeNotice = state.activeNotice.copy(signaturePath = savedPath),
                        snackbarMessage = "Principal signature attached."
                    )
                }
                scheduleAutoSave()
            } else {
                showMessage("Could not load selected signature image.")
            }
        }
    }

    fun removePrincipalSignature() {
        val oldPath = _uiState.value.activeNotice.signaturePath
        _uiState.update { state ->
            state.copy(
                activeNotice = state.activeNotice.copy(signaturePath = null),
                snackbarMessage = "Principal signature removed."
            )
        }
        if (oldPath != null) {
            viewModelScope.launch(Dispatchers.IO) {
                runCatching { File(oldPath).delete() }
            }
        }
        scheduleAutoSave()
    }

    // --- AI Notice Writer & Translator (Placeholder boundary when Firebase is disabled) ---

    fun draftNoticeWithAi(prompt: String) {
        if (_uiState.value.isAiBusy) return
        val mode = _uiState.value.activeNotice.languageMode
        viewModelScope.launch {
            _uiState.update { it.copy(isAiBusy = true, lastAiNoticeStatus = null) }
            val result = noticeAiRepository.draftNotice(prompt = prompt, languageMode = mode)
            result.onSuccess { drafted ->
                _uiState.update { state ->
                    state.copy(
                        isAiBusy = false,
                        activeNotice = state.activeNotice.copy(
                            title = drafted.titleEnglish,
                            titleHindi = drafted.titleHindi,
                            body = drafted.bodyEnglish,
                            bodyHindi = drafted.bodyHindi
                        ),
                        lastAiNoticeStatus = if (drafted.isSamplePlaceholder) {
                            "Sample placeholder draft applied. Enable Firebase AI Logic for live Gemini drafting."
                        } else {
                            "Drafted notice with Gemini."
                        },
                        snackbarMessage = if (drafted.isSamplePlaceholder) {
                            "Applied sample AI draft (enable Firebase for live Gemini)."
                        } else {
                            "Notice drafted successfully."
                        }
                    )
                }
                scheduleAutoSave()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isAiBusy = false,
                        snackbarMessage = err.message ?: "Unable to draft notice."
                    )
                }
            }
        }
    }

    fun translateNoticeWithAi(toHindi: Boolean) {
        if (_uiState.value.isAiBusy) return
        val current = _uiState.value.activeNotice
        val sourceTitle = if (toHindi) current.title else current.titleHindi
        val sourceBody = if (toHindi) current.body else current.bodyHindi

        viewModelScope.launch {
            _uiState.update { it.copy(isAiBusy = true, lastAiNoticeStatus = null) }
            val result = noticeAiRepository.translateNotice(
                title = sourceTitle,
                body = sourceBody,
                toHindi = toHindi
            )
            result.onSuccess { translated ->
                _uiState.update { state ->
                    val updatedNotice = if (toHindi) {
                        state.activeNotice.copy(
                            titleHindi = translated.translatedTitle,
                            bodyHindi = translated.translatedBody,
                            languageMode = NoticeLanguageMode.BILINGUAL
                        )
                    } else {
                        state.activeNotice.copy(
                            title = translated.translatedTitle,
                            body = translated.translatedBody,
                            languageMode = NoticeLanguageMode.BILINGUAL
                        )
                    }
                    state.copy(
                        isAiBusy = false,
                        activeNotice = updatedNotice,
                        lastAiNoticeStatus = if (translated.isSamplePlaceholder) {
                            "Sample translation applied & switched to Bilingual mode. Enable Firebase AI Logic for live Gemini translation."
                        } else {
                            "Translated notice successfully."
                        },
                        snackbarMessage = if (translated.isSamplePlaceholder) {
                            "Applied sample translation (enable Firebase for live Gemini)."
                        } else {
                            "Translated notice."
                        }
                    )
                }
                scheduleAutoSave()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isAiBusy = false,
                        snackbarMessage = err.message ?: "Unable to translate notice."
                    )
                }
            }
        }
    }

    fun saveActiveNoticeToArchive(showFeedback: Boolean = true) {
        val draft = _uiState.value.activeNotice
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.saveNoticeSnapshot(draft)
            }
            if (showFeedback) {
                showMessage("Notice saved to archive.")
            }
        }
    }

    fun loadSavedNotice(draft: NoticeDraft) {
        _uiState.update {
            it.copy(
                activeNotice = draft,
                snackbarMessage = "Loaded '${draft.displayTitleForArchive()}'."
            )
        }
        scheduleAutoSave()
    }

    fun duplicateSavedNotice(draft: NoticeDraft) {
        val duplicated = draft.copy(
            id = UUID.randomUUID().toString(),
            dateText = defaultFormattedDate()
        )
        _uiState.update {
            it.copy(
                activeNotice = duplicated,
                snackbarMessage = "Duplicated notice with today's date for editing."
            )
        }
        scheduleAutoSave()
    }

    fun deleteSavedNotice(id: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.deleteSavedNotice(id)
            }
            showMessage("Removed saved notice.")
        }
    }

    // --- Local Workspace Backup & Restore ---

    suspend fun exportBackupJson(): String {
        val snapshot = _uiState.value
        return withContext(Dispatchers.IO) {
            repository.exportFullBackupJson(
                seatingConfig = snapshot.seatingConfig,
                generatedPlan = snapshot.generatedPlan,
                activeNotice = snapshot.activeNotice
            )
        }
    }

    fun importBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            val rawJson = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { stream ->
                        stream.bufferedReader(Charsets.UTF_8).readText()
                    }
                }.getOrNull()
            }
            if (rawJson.isNullOrBlank()) {
                showMessage("Could not read selected backup file.")
                return@launch
            }
            val bundle = withContext(Dispatchers.IO) {
                repository.importFullBackupJson(rawJson)
            }
            if (bundle == null) {
                showMessage("Invalid backup file. Please choose an ExamDesk .json backup.")
                return@launch
            }
            _uiState.update {
                it.copy(
                    seatingConfig = bundle.seatingConfig,
                    generatedPlan = bundle.generatedPlan,
                    activeNotice = bundle.activeNotice,
                    selectedSeat = null,
                    snackbarMessage = "Restored backup: ${bundle.examProfiles.size} profile(s), ${bundle.savedNotices.size} notice(s)."
                )
            }
        }
    }

    // --- Reset / Clear All ---

    fun resetAllData() {
        saveJob?.cancel()
        val oldNotice = _uiState.value.activeNotice
        val assetPaths = listOfNotNull(oldNotice.logoPath, oldNotice.stampPath, oldNotice.signaturePath)
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.resetAll()
                assetPaths.forEach { path ->
                    runCatching { File(path).delete() }
                }
            }
            _uiState.update {
                ExamDeskUiState(
                    isLoaded = true,
                    seatingConfig = SeatingConfig(),
                    generatedPlan = null,
                    selectedSeat = null,
                    activeNotice = NoticeDraft(),
                    savedNotices = emptyList(),
                    examProfiles = emptyList(),
                    activeProfileName = null,
                    isAiPlaceholderMode = noticeAiRepository.isPlaceholderMode,
                    snackbarMessage = "All rooms, profiles, seating plans, and notices have been reset."
                )
            }
        }
    }
}
