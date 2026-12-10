package com.example.data

import org.json.JSONArray
import org.json.JSONObject

object WorkspaceSerializer {

    fun encodeSeatingConfig(config: SeatingConfig): String {
        val root = JSONObject()
        root.put("roomCount", config.roomCount)
        root.put("roomNames", JSONArray(config.roomNames))
        root.put("rowsPerRoom", config.rowsPerRoom)
        root.put("colsPerRoom", config.colsPerRoom)
        root.put("studentsPerBench", config.studentsPerBench)
        root.put("seatingPattern", config.seatingPattern.name)
        root.put("invigilatorsPerRoom", config.invigilatorsPerRoom)
        root.put("teachers", JSONArray(config.teachers))
        root.put("blockedBenches", JSONArray(config.blockedBenches.toList()))
        val roomMapsObj = JSONObject()
        config.roomMaps.forEach { (idx, mapCfg) ->
            roomMapsObj.put(idx.toString(), encodeRoomMapConfig(mapCfg))
        }
        root.put("roomMaps", roomMapsObj)

        val batchesArr = JSONArray()
        config.studentBatches.forEach { batch ->
            val obj = JSONObject()
            obj.put("id", batch.id)
            obj.put("className", batch.className)
            obj.put("inputMode", batch.inputMode.name)
            obj.put("rollPrefix", batch.rollPrefix)
            obj.put("rollStart", batch.rollStart)
            obj.put("rollEnd", batch.rollEnd)
            obj.put("namesText", batch.namesText)
            obj.put("colorIndex", batch.colorIndex)
            batchesArr.put(obj)
        }
        root.put("studentBatches", batchesArr)
        return root.toString()
    }

    fun decodeSeatingConfig(json: String?): SeatingConfig {
        if (json.isNullOrBlank()) return SeatingConfig()
        return try {
            val root = JSONObject(json)
            val roomNamesArr = root.optJSONArray("roomNames")
            val roomNames = mutableListOf<String>()
            if (roomNamesArr != null) {
                for (i in 0 until roomNamesArr.length()) {
                    roomNames.add(roomNamesArr.optString(i, "Room ${101 + i}"))
                }
            }
            val teachersArr = root.optJSONArray("teachers")
            val teachers = mutableListOf<String>()
            if (teachersArr != null) {
                for (i in 0 until teachersArr.length()) {
                    val t = teachersArr.optString(i, "").trim()
                    if (t.isNotEmpty()) teachers.add(t)
                }
            }
            val batchesArr = root.optJSONArray("studentBatches")
            val batches = mutableListOf<StudentBatch>()
            if (batchesArr != null) {
                for (i in 0 until batchesArr.length()) {
                    val obj = batchesArr.getJSONObject(i)
                    batches.add(
                        StudentBatch(
                            id = obj.optString("id", "batch_$i"),
                            className = obj.optString("className", "Class ${i + 1}"),
                            inputMode = runCatching {
                                StudentInputMode.valueOf(obj.optString("inputMode"))
                            }.getOrDefault(StudentInputMode.ROLL_RANGE),
                            rollPrefix = obj.optString("rollPrefix", ""),
                            rollStart = obj.optInt("rollStart", 1),
                            rollEnd = obj.optInt("rollEnd", 20),
                            namesText = obj.optString("namesText", ""),
                            colorIndex = obj.optInt("colorIndex", i)
                        )
                    )
                }
            }
            val blockedArr = root.optJSONArray("blockedBenches")
            val blockedBenches = mutableSetOf<String>()
            if (blockedArr != null) {
                for (i in 0 until blockedArr.length()) {
                    val key = blockedArr.optString(i, "").trim()
                    if (key.isNotEmpty()) blockedBenches.add(key)
                }
            }
            val roomMapsObj = root.optJSONObject("roomMaps")
            val roomMaps = mutableMapOf<Int, RoomMapConfig>()
            if (roomMapsObj != null) {
                val keys = roomMapsObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val rIdx = key.toIntOrNull() ?: continue
                    val mObj = roomMapsObj.optJSONObject(key) ?: continue
                    roomMaps[rIdx] = decodeRoomMapConfig(mObj)
                }
            }
            val roomCount = root.optInt("roomCount", 2).coerceIn(1, SeatingConfig.MAX_ROOMS)
            val normalizedNames = List(roomCount) { idx ->
                roomNames.getOrNull(idx)?.takeIf { it.isNotBlank() } ?: "Room ${101 + idx}"
            }
            SeatingConfig(
                roomCount = roomCount,
                roomNames = normalizedNames,
                rowsPerRoom = root.optInt("rowsPerRoom", 4).coerceIn(1, SeatingConfig.MAX_ROWS_PER_ROOM),
                colsPerRoom = root.optInt("colsPerRoom", 3).coerceIn(1, SeatingConfig.MAX_COLS_PER_ROOM),
                studentsPerBench = root.optInt("studentsPerBench", 2).coerceIn(1, SeatingConfig.MAX_STUDENTS_PER_BENCH),
                blockedBenches = blockedBenches,
                roomMaps = roomMaps,
                studentBatches = batches.ifEmpty { SeatingConfig().studentBatches },
                seatingPattern = runCatching {
                    SeatingPattern.valueOf(root.optString("seatingPattern"))
                }.getOrDefault(SeatingPattern.ALTERNATE_MIXED),
                invigilatorsPerRoom = root.optInt("invigilatorsPerRoom", 1).coerceIn(1, SeatingConfig.MAX_INVIGILATORS_PER_ROOM),
                teachers = teachers
            )
        } catch (_: Exception) {
            SeatingConfig()
        }
    }

    fun encodePlan(plan: GeneratedSeatingPlan?): String? {
        if (plan == null) return null
        val root = JSONObject()
        root.put("generatedAt", plan.generatedAt)
        root.put("pattern", plan.pattern.name)

        val roomsArr = JSONArray()
        plan.rooms.forEach { room ->
            val rObj = JSONObject()
            rObj.put("roomId", room.roomId)
            rObj.put("roomName", room.roomName)
            rObj.put("rows", room.rows)
            rObj.put("cols", room.cols)
            rObj.put("studentsPerBench", room.studentsPerBench)
            rObj.put("assignedTeachers", JSONArray(room.assignedTeachers))
            rObj.put("mapConfig", encodeRoomMapConfig(room.mapConfig))
            val benchesArr = JSONArray()
            room.benches.forEach { bench ->
                val bObj = JSONObject()
                bObj.put("benchNumber", bench.benchNumber)
                bObj.put("row", bench.row)
                bObj.put("col", bench.col)
                bObj.put("isBlocked", bench.isBlocked)
                val seatsArr = JSONArray()
                bench.seats.forEach { seat ->
                    if (seat == null) {
                        seatsArr.put(JSONObject.NULL)
                    } else {
                        seatsArr.put(encodeSeat(seat))
                    }
                }
                bObj.put("seats", seatsArr)
                benchesArr.put(bObj)
            }
            rObj.put("benches", benchesArr)
            roomsArr.put(rObj)
        }
        root.put("rooms", roomsArr)

        val unassignedArr = JSONArray()
        plan.unassignedStudents.forEach { unassignedArr.put(encodeSeat(it)) }
        root.put("unassignedStudents", unassignedArr)
        return root.toString()
    }

    fun decodePlan(json: String?): GeneratedSeatingPlan? {
        if (json.isNullOrBlank()) return null
        return try {
            val root = JSONObject(json)
            val roomsArr = root.optJSONArray("rooms") ?: return null
            val rooms = mutableListOf<RoomAllocation>()
            for (i in 0 until roomsArr.length()) {
                val rObj = roomsArr.getJSONObject(i)
                val teachersArr = rObj.optJSONArray("assignedTeachers")
                val teachers = mutableListOf<String>()
                if (teachersArr != null) {
                    for (t in 0 until teachersArr.length()) {
                        teachers.add(teachersArr.optString(t, ""))
                    }
                }
                val benchesArr = rObj.optJSONArray("benches") ?: JSONArray()
                val benches = mutableListOf<BenchSlot>()
                for (b in 0 until benchesArr.length()) {
                    val bObj = benchesArr.getJSONObject(b)
                    val seatsArr = bObj.optJSONArray("seats") ?: JSONArray()
                    val seats = mutableListOf<StudentSeat?>()
                    for (s in 0 until seatsArr.length()) {
                        if (seatsArr.isNull(s)) {
                            seats.add(null)
                        } else {
                            seats.add(decodeSeat(seatsArr.getJSONObject(s)))
                        }
                    }
                    benches.add(
                        BenchSlot(
                            benchNumber = bObj.optInt("benchNumber", b + 1),
                            row = bObj.optInt("row", 0),
                            col = bObj.optInt("col", 0),
                            seats = seats,
                            isBlocked = bObj.optBoolean("isBlocked", false)
                        )
                    )
                }
                val mapCfgObj = rObj.optJSONObject("mapConfig")
                rooms.add(
                    RoomAllocation(
                        roomId = rObj.optString("roomId", "room_$i"),
                        roomName = rObj.optString("roomName", "Room ${101 + i}"),
                        rows = rObj.optInt("rows", 4),
                        cols = rObj.optInt("cols", 3),
                        studentsPerBench = rObj.optInt("studentsPerBench", 2),
                        assignedTeachers = teachers,
                        benches = benches,
                        mapConfig = if (mapCfgObj != null) decodeRoomMapConfig(mapCfgObj) else RoomMapConfig()
                    )
                )
            }
            val unassignedArr = root.optJSONArray("unassignedStudents") ?: JSONArray()
            val unassigned = mutableListOf<StudentSeat>()
            for (u in 0 until unassignedArr.length()) {
                unassigned.add(decodeSeat(unassignedArr.getJSONObject(u)))
            }
            GeneratedSeatingPlan(
                generatedAt = root.optLong("generatedAt", System.currentTimeMillis()),
                pattern = runCatching {
                    SeatingPattern.valueOf(root.optString("pattern"))
                }.getOrDefault(SeatingPattern.ALTERNATE_MIXED),
                rooms = rooms,
                unassignedStudents = unassigned
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun encodeSeat(seat: StudentSeat): JSONObject {
        return JSONObject().apply {
            put("id", seat.id)
            put("displayLabel", seat.displayLabel)
            put("rollNumber", seat.rollNumber)
            put("className", seat.className)
            put("colorIndex", seat.colorIndex)
        }
    }

    private fun encodeRoomMapConfig(cfg: RoomMapConfig): JSONObject {
        return JSONObject().apply {
            put("customRows", cfg.customRows ?: JSONObject.NULL)
            put("customCols", cfg.customCols ?: JSONObject.NULL)
            put("doorPosition", cfg.doorPosition.name)
            put("teacherDeskPosition", cfg.teacherDeskPosition.name)
            put("windowWall", cfg.windowWall.name)
            put("aisleAfterCols", JSONArray(cfg.aisleAfterCols.toList()))
            put("aisleAfterRows", JSONArray(cfg.aisleAfterRows.toList()))
        }
    }

    private fun decodeRoomMapConfig(obj: JSONObject): RoomMapConfig {
        val customRows = if (obj.isNull("customRows")) null else obj.optInt("customRows").takeIf { it in 1..15 }
        val customCols = if (obj.isNull("customCols")) null else obj.optInt("customCols").takeIf { it in 1..8 }
        val aisleCols = mutableSetOf<Int>()
        obj.optJSONArray("aisleAfterCols")?.let { arr ->
            for (i in 0 until arr.length()) aisleCols.add(arr.optInt(i))
        }
        val aisleRows = mutableSetOf<Int>()
        obj.optJSONArray("aisleAfterRows")?.let { arr ->
            for (i in 0 until arr.length()) aisleRows.add(arr.optInt(i))
        }
        return RoomMapConfig(
            customRows = customRows,
            customCols = customCols,
            doorPosition = runCatching { DoorPosition.valueOf(obj.optString("doorPosition")) }
                .getOrDefault(DoorPosition.FRONT_LEFT),
            teacherDeskPosition = runCatching { TeacherDeskPosition.valueOf(obj.optString("teacherDeskPosition")) }
                .getOrDefault(TeacherDeskPosition.TOP_CENTER),
            windowWall = runCatching { WindowWall.valueOf(obj.optString("windowWall")) }
                .getOrDefault(WindowWall.RIGHT),
            aisleAfterCols = aisleCols,
            aisleAfterRows = aisleRows
        )
    }

    private fun decodeSeat(obj: JSONObject): StudentSeat {
        return StudentSeat(
            id = obj.optString("id"),
            displayLabel = obj.optString("displayLabel"),
            rollNumber = obj.optString("rollNumber"),
            className = obj.optString("className"),
            colorIndex = obj.optInt("colorIndex", 0)
        )
    }

    fun encodeNotice(notice: NoticeDraft): String {
        return JSONObject().apply {
            put("id", notice.id)
            put("languageMode", notice.languageMode.name)
            put("bilingualLayout", notice.bilingualLayout.name)
            put("templateType", notice.templateType.name)
            put("schoolName", notice.schoolName)
            put("schoolNameHindi", notice.schoolNameHindi)
            put("schoolTagline", notice.schoolTagline)
            put("schoolTaglineHindi", notice.schoolTaglineHindi)
            put("dateText", notice.dateText)
            put("referenceNumber", notice.referenceNumber)
            put("logoPath", notice.logoPath ?: JSONObject.NULL)
            put("stampPath", notice.stampPath ?: JSONObject.NULL)
            put("signaturePath", notice.signaturePath ?: JSONObject.NULL)
            put("title", notice.title)
            put("titleHindi", notice.titleHindi)
            put("body", notice.body)
            put("bodyHindi", notice.bodyHindi)
            put("signatoryName", notice.signatoryName)
            put("signatoryNameHindi", notice.signatoryNameHindi)
            put("signatoryDesignation", notice.signatoryDesignation)
            put("signatoryDesignationHindi", notice.signatoryDesignationHindi)
            put("cardStyle", notice.cardStyle.name)
            put("headingColorHex", notice.headingColorHex)
            put("bodyColorHex", notice.bodyColorHex)
            put("bannerColorHex", notice.bannerColorHex)
            put("fontStyle", notice.fontStyle.name)
            put("textAlignment", notice.textAlignment.name)
        }.toString()
    }

    fun decodeNotice(json: String?): NoticeDraft {
        if (json.isNullOrBlank()) return NoticeDraft()
        return try {
            val obj = JSONObject(json)
            val defaults = NoticeDraft()
            val logoPath = if (obj.isNull("logoPath")) null else obj.optString("logoPath").takeIf { it.isNotBlank() }
            val stampPath = if (obj.isNull("stampPath")) null else obj.optString("stampPath").takeIf { it.isNotBlank() }
            val signaturePath = if (obj.isNull("signaturePath")) null else obj.optString("signaturePath").takeIf { it.isNotBlank() }
            NoticeDraft(
                id = obj.optString("id", defaults.id),
                languageMode = runCatching { NoticeLanguageMode.valueOf(obj.optString("languageMode")) }
                    .getOrDefault(NoticeLanguageMode.ENGLISH_ONLY),
                bilingualLayout = runCatching { BilingualLayoutStyle.valueOf(obj.optString("bilingualLayout")) }
                    .getOrDefault(BilingualLayoutStyle.STACKED),
                templateType = runCatching { NoticeTemplateType.valueOf(obj.optString("templateType")) }
                    .getOrDefault(NoticeTemplateType.EXAM_SCHEDULE),
                schoolName = obj.optString("schoolName", defaults.schoolName),
                schoolNameHindi = obj.optString("schoolNameHindi", defaults.schoolNameHindi),
                schoolTagline = obj.optString("schoolTagline", defaults.schoolTagline),
                schoolTaglineHindi = obj.optString("schoolTaglineHindi", defaults.schoolTaglineHindi),
                dateText = obj.optString("dateText", defaultFormattedDate()),
                referenceNumber = obj.optString("referenceNumber", defaults.referenceNumber),
                logoPath = logoPath,
                stampPath = stampPath,
                signaturePath = signaturePath,
                title = obj.optString("title", defaults.title),
                titleHindi = obj.optString("titleHindi", defaults.titleHindi),
                body = obj.optString("body", defaults.body),
                bodyHindi = obj.optString("bodyHindi", defaults.bodyHindi),
                signatoryName = obj.optString("signatoryName", defaults.signatoryName),
                signatoryNameHindi = obj.optString("signatoryNameHindi", defaults.signatoryNameHindi),
                signatoryDesignation = obj.optString("signatoryDesignation", defaults.signatoryDesignation),
                signatoryDesignationHindi = obj.optString("signatoryDesignationHindi", defaults.signatoryDesignationHindi),
                cardStyle = runCatching { NoticeCardStyle.valueOf(obj.optString("cardStyle")) }
                    .getOrDefault(NoticeCardStyle.MODERN_INDIGO),
                headingColorHex = obj.optLong("headingColorHex", defaults.headingColorHex),
                bodyColorHex = obj.optLong("bodyColorHex", defaults.bodyColorHex),
                bannerColorHex = obj.optLong("bannerColorHex", defaults.bannerColorHex),
                fontStyle = runCatching { NoticeFontStyle.valueOf(obj.optString("fontStyle")) }
                    .getOrDefault(NoticeFontStyle.FORMAL_SERIF),
                textAlignment = runCatching { NoticeTextAlignment.valueOf(obj.optString("textAlignment")) }
                    .getOrDefault(NoticeTextAlignment.START)
            )
        } catch (_: Exception) {
            NoticeDraft()
        }
    }

    fun encodeFullBackup(
        seatingConfig: SeatingConfig,
        generatedPlan: GeneratedSeatingPlan?,
        activeNotice: NoticeDraft,
        savedNotices: List<SavedNoticeSummary>,
        examProfiles: List<ExamProfileSummary>
    ): String {
        val root = JSONObject()
        root.put("format", "examdesk_backup_v1")
        root.put("exportedAt", System.currentTimeMillis())
        root.put("seatingConfig", JSONObject(encodeSeatingConfig(seatingConfig)))
        val planJson = encodePlan(generatedPlan)
        if (planJson != null) {
            root.put("generatedPlan", JSONObject(planJson))
        }
        root.put("activeNotice", JSONObject(encodeNotice(activeNotice)))

        val noticesArr = JSONArray()
        savedNotices.forEach { item ->
            noticesArr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("templateType", item.templateType.name)
                    put("dateText", item.dateText)
                    put("savedAt", item.savedAt)
                    put("draft", JSONObject(encodeNotice(item.draft)))
                }
            )
        }
        root.put("savedNotices", noticesArr)

        val profilesArr = JSONArray()
        examProfiles.forEach { profile ->
            profilesArr.put(
                JSONObject().apply {
                    put("id", profile.id)
                    put("name", profile.name)
                    put("shiftLabel", profile.shiftLabel)
                    put("examDate", profile.examDate)
                    put("savedAt", profile.savedAt)
                    put("seatingConfig", JSONObject(encodeSeatingConfig(profile.seatingConfig)))
                    val pJson = encodePlan(profile.generatedPlan)
                    if (pJson != null) {
                        put("generatedPlan", JSONObject(pJson))
                    }
                }
            )
        }
        root.put("examProfiles", profilesArr)
        return root.toString(2)
    }

    fun decodeFullBackup(json: String?): WorkspaceBackupBundle? {
        if (json.isNullOrBlank()) return null
        return try {
            val root = JSONObject(json)
            if (root.optString("format") != "examdesk_backup_v1") return null
            val configObj = root.optJSONObject("seatingConfig") ?: return null
            val config = decodeSeatingConfig(configObj.toString())
            val planObj = root.optJSONObject("generatedPlan")
            val plan = planObj?.let { decodePlan(it.toString()) }
            val noticeObj = root.optJSONObject("activeNotice")
            val activeNotice = noticeObj?.let { decodeNotice(it.toString()) } ?: NoticeDraft()

            val savedNotices = mutableListOf<SavedNoticeSummary>()
            val noticesArr = root.optJSONArray("savedNotices")
            if (noticesArr != null) {
                for (i in 0 until noticesArr.length()) {
                    val obj = noticesArr.optJSONObject(i) ?: continue
                    val draftObj = obj.optJSONObject("draft") ?: continue
                    val draft = decodeNotice(draftObj.toString())
                    savedNotices.add(
                        SavedNoticeSummary(
                            id = obj.optString("id", draft.id),
                            title = obj.optString("title", draft.displayTitleForArchive()),
                            templateType = runCatching {
                                NoticeTemplateType.valueOf(obj.optString("templateType"))
                            }.getOrDefault(draft.templateType),
                            dateText = obj.optString("dateText", draft.dateText),
                            savedAt = obj.optLong("savedAt", System.currentTimeMillis()),
                            draft = draft
                        )
                    )
                }
            }

            val examProfiles = mutableListOf<ExamProfileSummary>()
            val profilesArr = root.optJSONArray("examProfiles")
            if (profilesArr != null) {
                for (i in 0 until profilesArr.length()) {
                    val obj = profilesArr.optJSONObject(i) ?: continue
                    val pConfigObj = obj.optJSONObject("seatingConfig") ?: continue
                    val pPlanObj = obj.optJSONObject("generatedPlan")
                    examProfiles.add(
                        ExamProfileSummary(
                            id = obj.optString("id", "profile_$i"),
                            name = obj.optString("name", "Exam Shift ${i + 1}"),
                            shiftLabel = obj.optString("shiftLabel", "Morning Shift"),
                            examDate = obj.optString("examDate", defaultFormattedDate()),
                            seatingConfig = decodeSeatingConfig(pConfigObj.toString()),
                            generatedPlan = pPlanObj?.let { decodePlan(it.toString()) },
                            savedAt = obj.optLong("savedAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            WorkspaceBackupBundle(
                seatingConfig = config,
                generatedPlan = plan,
                activeNotice = activeNotice,
                savedNotices = savedNotices,
                examProfiles = examProfiles
            )
        } catch (_: Exception) {
            null
        }
    }
}

data class WorkspaceBackupBundle(
    val seatingConfig: SeatingConfig,
    val generatedPlan: GeneratedSeatingPlan?,
    val activeNotice: NoticeDraft,
    val savedNotices: List<SavedNoticeSummary>,
    val examProfiles: List<ExamProfileSummary>
)
