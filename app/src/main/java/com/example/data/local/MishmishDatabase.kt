package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ConversationEntity::class,
        ChatMessageEntity::class,
        MemoryFactEntity::class,
        StoryEntity::class,
        CartoonProjectEntity::class,
        CartoonSceneEntity::class,
        NoteEntity::class,
        TaskReminderEntity::class,
        FavoriteAudioEntity::class,
        AchievementEntity::class,
        DailyMissionEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class MishmishDatabase : RoomDatabase() {
    abstract fun chatDao(): ChatDao
    abstract fun storyDao(): StoryDao
    abstract fun cartoonDao(): CartoonDao
    abstract fun assistantDao(): AssistantDao
    abstract fun audioDao(): AudioDao
    abstract fun progressDao(): ProgressDao

    companion object {
        @Volatile
        private var instance: MishmishDatabase? = null

        fun getInstance(context: Context): MishmishDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MishmishDatabase::class.java,
                    "mishmish_local.db",
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
