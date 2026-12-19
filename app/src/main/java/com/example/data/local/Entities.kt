package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val isSaved: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "chat_messages",
    foreignKeys = [
        ForeignKey(
            entity = ConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("conversationId")],
)
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val conversationId: Long,
    val role: String, // "user" or "model"
    val content: String,
    val hasImage: Boolean = false,
    val engineUsed: String = "Gemini",
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "memory_facts")
data class MemoryFactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fact: String,
    val enabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "stories")
data class StoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val genre: String, // "adventure", "mystery", "fantasy", "historical"
    val chaptersJson: String, // JSON array of StoryChapter(text, choices, historicalFact, isFiction)
    val currentChapterIndex: Int = 0,
    val isFinished: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "cartoon_projects")
data class CartoonProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val idea: String,
    val charactersSummary: String, // Consistent visual lock across scenes
    val visualStyle: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "cartoon_scenes",
    foreignKeys = [
        ForeignKey(
            entity = CartoonProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("projectId")],
)
data class CartoonSceneEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val sceneNumber: Int,
    val heading: String,
    val actionDescription: String,
    val dialogue: String,
    val cameraShot: String,
    val imagePrompt: String,
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val tag: String = "عام",
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "task_reminders")
data class TaskReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val dueTimeMillis: Long? = null,
    val isCompleted: Boolean = false,
    val notifyEnabled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "favorite_audio")
data class FavoriteAudioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val sourceUri: String, // SAF content:// URI or user-added authorized https:// stream URL
    val category: String = "قرآن", // "قرآن", "صوتيات", "أذان"
    val isStream: Boolean = false,
    val playCount: Int = 0,
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val code: String,
    val titleAr: String,
    val titleEn: String,
    val descriptionAr: String,
    val descriptionEn: String,
    val xpReward: Int,
    val unlocked: Boolean = false,
    val unlockedAt: Long? = null,
)

@Entity(tableName = "daily_missions")
data class DailyMissionEntity(
    @PrimaryKey val id: String,
    val dayKey: String,
    val titleAr: String,
    val titleEn: String,
    val xpReward: Int,
    val progress: Int = 0,
    val target: Int = 1,
    val completed: Boolean = false,
)
