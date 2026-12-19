package com.example

import android.app.Application
import com.example.data.ai.AiBrainRepository
import com.example.data.local.MishmishDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.local.ProgressRepository

class MishmishApp : Application() {
    val database by lazy { MishmishDatabase.getInstance(this) }
    val preferencesRepository by lazy { PreferencesRepository(this) }
    val aiBrainRepository by lazy { AiBrainRepository() }
    val progressRepository by lazy {
        ProgressRepository(database.progressDao(), preferencesRepository)
    }
}
