package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {
    @Query("SELECT * FROM conversations ORDER BY updatedAt DESC")
    fun getConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE isSaved = 1 ORDER BY updatedAt DESC")
    fun getSavedConversations(): Flow<List<ConversationEntity>>

    @Insert
    suspend fun insertConversation(conversation: ConversationEntity): Long

    @Update
    suspend fun updateConversation(conversation: ConversationEntity)

    @Query("DELETE FROM conversations WHERE id = :id")
    suspend fun deleteConversation(id: Long)

    @Query("SELECT * FROM chat_messages WHERE conversationId = :conversationId ORDER BY timestamp ASC")
    fun getMessages(conversationId: Long): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE conversationId = :conversationId ORDER BY timestamp ASC")
    suspend fun getMessagesSnapshot(conversationId: Long): List<ChatMessageEntity>

    @Insert
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages WHERE conversationId = :conversationId")
    suspend fun clearMessages(conversationId: Long)

    @Query("SELECT * FROM memory_facts ORDER BY createdAt DESC")
    fun getMemories(): Flow<List<MemoryFactEntity>>

    @Query("SELECT * FROM memory_facts WHERE enabled = 1 ORDER BY createdAt DESC")
    suspend fun getEnabledMemories(): List<MemoryFactEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(memory: MemoryFactEntity): Long

    @Update
    suspend fun updateMemory(memory: MemoryFactEntity)

    @Query("DELETE FROM memory_facts WHERE id = :id")
    suspend fun deleteMemory(id: Long)
}

@Dao
interface StoryDao {
    @Query("SELECT * FROM stories ORDER BY updatedAt DESC")
    fun getAllStories(): Flow<List<StoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStory(story: StoryEntity): Long

    @Update
    suspend fun updateStory(story: StoryEntity)

    @Query("DELETE FROM stories WHERE id = :id")
    suspend fun deleteStory(id: Long)
}

@Dao
interface CartoonDao {
    @Query("SELECT * FROM cartoon_projects ORDER BY createdAt DESC")
    fun getAllProjects(): Flow<List<CartoonProjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: CartoonProjectEntity): Long

    @Update
    suspend fun updateProject(project: CartoonProjectEntity)

    @Query("DELETE FROM cartoon_projects WHERE id = :id")
    suspend fun deleteProject(id: Long)

    @Query("SELECT * FROM cartoon_scenes WHERE projectId = :projectId ORDER BY sceneNumber ASC")
    fun getScenesForProject(projectId: Long): Flow<List<CartoonSceneEntity>>

    @Query("SELECT * FROM cartoon_scenes WHERE projectId = :projectId ORDER BY sceneNumber ASC")
    suspend fun getScenesSnapshot(projectId: Long): List<CartoonSceneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScenes(scenes: List<CartoonSceneEntity>)

    @Delete
    suspend fun deleteScene(scene: CartoonSceneEntity)
}

@Dao
interface AssistantDao {
    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    fun getAllNotes(): Flow<List<NoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity): Long

    @Update
    suspend fun updateNote(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNote(id: Long)

    @Query("SELECT * FROM task_reminders ORDER BY isCompleted ASC, COALESCE(dueTimeMillis, 9999999999999) ASC")
    fun getAllTasks(): Flow<List<TaskReminderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskReminderEntity): Long

    @Update
    suspend fun updateTask(task: TaskReminderEntity)

    @Query("DELETE FROM task_reminders WHERE id = :id")
    suspend fun deleteTask(id: Long)
}

@Dao
interface AudioDao {
    @Query("SELECT * FROM favorite_audio ORDER BY addedAt DESC")
    fun getAllAudio(): Flow<List<FavoriteAudioEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAudio(audio: FavoriteAudioEntity): Long

    @Update
    suspend fun updateAudio(audio: FavoriteAudioEntity)

    @Query("DELETE FROM favorite_audio WHERE id = :id")
    suspend fun deleteAudio(id: Long)
}

@Dao
interface ProgressDao {
    @Query("SELECT * FROM achievements ORDER BY unlocked DESC, xpReward DESC")
    fun getAchievements(): Flow<List<AchievementEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun seedAchievements(items: List<AchievementEntity>)

    @Query("UPDATE achievements SET unlocked = 1, unlockedAt = :time WHERE code = :code AND unlocked = 0")
    suspend fun unlockAchievement(code: String, time: Long = System.currentTimeMillis()): Int

    @Query("SELECT * FROM daily_missions WHERE dayKey = :dayKey ORDER BY completed ASC")
    fun getMissionsForDay(dayKey: String): Flow<List<DailyMissionEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun seedMissions(items: List<DailyMissionEntity>)

    @Query("SELECT * FROM daily_missions WHERE id = :id LIMIT 1")
    suspend fun getMission(id: String): DailyMissionEntity?

    @Update
    suspend fun updateMission(mission: DailyMissionEntity)
}
