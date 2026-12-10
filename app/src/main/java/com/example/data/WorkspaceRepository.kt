package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class PersistedWorkspace(
    val seatingConfig: SeatingConfig = SeatingConfig(),
    val generatedPlan: GeneratedSeatingPlan? = null,
    val activeNotice: NoticeDraft = NoticeDraft()
)

class WorkspaceRepository(private val dao: WorkspaceDao) {

    val savedNotices: Flow<List<SavedNoticeSummary>> = dao.observeSavedNotices().map { list ->
        list.map { entity ->
            SavedNoticeSummary(
                id = entity.id,
                title = entity.title,
                templateType = runCatching { NoticeTemplateType.valueOf(entity.templateType) }
                    .getOrDefault(NoticeTemplateType.GENERAL),
                dateText = entity.dateText,
                savedAt = entity.savedAt,
                draft = WorkspaceSerializer.decodeNotice(entity.noticeJson)
            )
        }
    }

    val examProfiles: Flow<List<ExamProfileSummary>> = dao.observeExamProfiles().map { list ->
        list.map { entity ->
            ExamProfileSummary(
                id = entity.id,
                name = entity.name,
                shiftLabel = entity.shiftLabel,
                examDate = entity.examDate,
                seatingConfig = WorkspaceSerializer.decodeSeatingConfig(entity.seatingConfigJson),
                generatedPlan = WorkspaceSerializer.decodePlan(entity.generatedPlanJson),
                savedAt = entity.savedAt
            )
        }
    }

    suspend fun loadInitialWorkspace(): PersistedWorkspace {
        val entity = dao.getWorkspaceOnce() ?: return PersistedWorkspace()
        return PersistedWorkspace(
            seatingConfig = WorkspaceSerializer.decodeSeatingConfig(entity.seatingConfigJson),
            generatedPlan = WorkspaceSerializer.decodePlan(entity.generatedPlanJson),
            activeNotice = WorkspaceSerializer.decodeNotice(entity.activeNoticeJson)
        )
    }

    suspend fun saveWorkspace(
        seatingConfig: SeatingConfig,
        generatedPlan: GeneratedSeatingPlan?,
        activeNotice: NoticeDraft
    ) {
        dao.upsertWorkspace(
            WorkspaceEntity(
                id = 1,
                seatingConfigJson = WorkspaceSerializer.encodeSeatingConfig(seatingConfig),
                generatedPlanJson = WorkspaceSerializer.encodePlan(generatedPlan),
                activeNoticeJson = WorkspaceSerializer.encodeNotice(activeNotice),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveNoticeSnapshot(draft: NoticeDraft) {
        val cleanTitle = draft.displayTitleForArchive()
        dao.upsertSavedNotice(
            SavedNoticeEntity(
                id = draft.id,
                title = cleanTitle,
                templateType = draft.templateType.name,
                dateText = draft.dateText,
                noticeJson = WorkspaceSerializer.encodeNotice(draft),
                savedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteSavedNotice(id: String) {
        dao.deleteSavedNotice(id)
    }

    suspend fun saveExamProfile(profile: ExamProfileSummary) {
        dao.upsertExamProfile(
            ExamProfileEntity(
                id = profile.id,
                name = profile.name.trim().ifEmpty { "Exam Shift" },
                shiftLabel = profile.shiftLabel.trim().ifEmpty { "Morning Shift" },
                examDate = profile.examDate.trim().ifEmpty { defaultFormattedDate() },
                seatingConfigJson = WorkspaceSerializer.encodeSeatingConfig(profile.seatingConfig),
                generatedPlanJson = WorkspaceSerializer.encodePlan(profile.generatedPlan),
                savedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteExamProfile(id: String) {
        dao.deleteExamProfile(id)
    }

    suspend fun exportFullBackupJson(
        seatingConfig: SeatingConfig,
        generatedPlan: GeneratedSeatingPlan?,
        activeNotice: NoticeDraft
    ): String {
        val notices = dao.getSavedNoticesOnce().map { entity ->
            SavedNoticeSummary(
                id = entity.id,
                title = entity.title,
                templateType = runCatching { NoticeTemplateType.valueOf(entity.templateType) }
                    .getOrDefault(NoticeTemplateType.GENERAL),
                dateText = entity.dateText,
                savedAt = entity.savedAt,
                draft = WorkspaceSerializer.decodeNotice(entity.noticeJson)
            )
        }
        val profiles = dao.getExamProfilesOnce().map { entity ->
            ExamProfileSummary(
                id = entity.id,
                name = entity.name,
                shiftLabel = entity.shiftLabel,
                examDate = entity.examDate,
                seatingConfig = WorkspaceSerializer.decodeSeatingConfig(entity.seatingConfigJson),
                generatedPlan = WorkspaceSerializer.decodePlan(entity.generatedPlanJson),
                savedAt = entity.savedAt
            )
        }
        return WorkspaceSerializer.encodeFullBackup(
            seatingConfig = seatingConfig,
            generatedPlan = generatedPlan,
            activeNotice = activeNotice,
            savedNotices = notices,
            examProfiles = profiles
        )
    }

    suspend fun importFullBackupJson(json: String): WorkspaceBackupBundle? {
        val bundle = WorkspaceSerializer.decodeFullBackup(json) ?: return null
        saveWorkspace(
            seatingConfig = bundle.seatingConfig,
            generatedPlan = bundle.generatedPlan,
            activeNotice = bundle.activeNotice
        )
        bundle.savedNotices.forEach { notice ->
            saveNoticeSnapshot(notice.draft.copy(id = notice.id))
        }
        bundle.examProfiles.forEach { profile ->
            saveExamProfile(profile)
        }
        return bundle
    }

    suspend fun resetAll() {
        dao.clearWorkspace()
        dao.clearSavedNotices()
        dao.clearExamProfiles()
    }
}
