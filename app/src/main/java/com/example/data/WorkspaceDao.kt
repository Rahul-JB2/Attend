package com.example.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "workspace_state")
data class WorkspaceEntity(
    @PrimaryKey val id: Int = 1,
    val seatingConfigJson: String,
    val generatedPlanJson: String?,
    val activeNoticeJson: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_notices")
data class SavedNoticeEntity(
    @PrimaryKey val id: String,
    val title: String,
    val templateType: String,
    val dateText: String,
    val noticeJson: String,
    val savedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "exam_profiles")
data class ExamProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val shiftLabel: String,
    val examDate: String,
    val seatingConfigJson: String,
    val generatedPlanJson: String?,
    val savedAt: Long = System.currentTimeMillis()
)

@Dao
interface WorkspaceDao {
    @Query("SELECT * FROM workspace_state WHERE id = 1")
    fun observeWorkspace(): Flow<WorkspaceEntity?>

    @Query("SELECT * FROM workspace_state WHERE id = 1")
    suspend fun getWorkspaceOnce(): WorkspaceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkspace(entity: WorkspaceEntity)

    @Query("DELETE FROM workspace_state")
    suspend fun clearWorkspace()

    @Query("SELECT * FROM saved_notices ORDER BY savedAt DESC")
    fun observeSavedNotices(): Flow<List<SavedNoticeEntity>>

    @Query("SELECT * FROM saved_notices ORDER BY savedAt DESC")
    suspend fun getSavedNoticesOnce(): List<SavedNoticeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedNotice(entity: SavedNoticeEntity)

    @Query("DELETE FROM saved_notices WHERE id = :id")
    suspend fun deleteSavedNotice(id: String)

    @Query("DELETE FROM saved_notices")
    suspend fun clearSavedNotices()

    @Query("SELECT * FROM exam_profiles ORDER BY savedAt DESC")
    fun observeExamProfiles(): Flow<List<ExamProfileEntity>>

    @Query("SELECT * FROM exam_profiles ORDER BY savedAt DESC")
    suspend fun getExamProfilesOnce(): List<ExamProfileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExamProfile(entity: ExamProfileEntity)

    @Query("DELETE FROM exam_profiles WHERE id = :id")
    suspend fun deleteExamProfile(id: String)

    @Query("DELETE FROM exam_profiles")
    suspend fun clearExamProfiles()
}
