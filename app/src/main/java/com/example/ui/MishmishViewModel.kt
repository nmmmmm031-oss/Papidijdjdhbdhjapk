package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.MishmishApp
import com.example.data.ai.QuizQuestionData
import com.example.data.local.AiEngineMode
import com.example.data.local.CartoonProjectEntity
import com.example.data.local.CartoonSceneEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ConversationEntity
import com.example.data.local.FavoriteAudioEntity
import com.example.data.local.MemoryFactEntity
import com.example.data.local.NoteEntity
import com.example.data.local.RobotColorTheme
import com.example.data.local.RobotHat
import com.example.data.local.RobotMood
import com.example.data.local.RobotOutfit
import com.example.data.local.RoomTheme
import com.example.data.local.StoryEntity
import com.example.data.local.TaskReminderEntity
import com.example.data.local.UserPreferences
import com.example.domain.PrayerTimeCalculator
import com.example.domain.ludo.LudoColor
import com.example.domain.ludo.LudoEngine
import com.example.domain.ludo.LudoGameState
import com.example.service.ReminderReceiver
import com.example.service.VoiceController
import com.example.ui.screens.stories.parseChapters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "MishmishViewModel"

@OptIn(ExperimentalCoroutinesApi::class)
class MishmishViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as MishmishApp
    private val db = app.database
    val prefsRepo = app.preferencesRepository
    private val ai = app.aiBrainRepository
    private val progressRepo = app.progressRepository
    val voice = VoiceController(application)

    val prefs: StateFlow<UserPreferences> = prefsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    private val _activeConversationId = MutableStateFlow<Long?>(null)
    val chatMessages: StateFlow<List<ChatMessageEntity>> = _activeConversationId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else db.chatDao().getMessages(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedConversations = db.chatDao().getSavedConversations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val memories = db.chatDao().getMemories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val stories = db.storyDao().getAllStories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val cartoonProjects = db.cartoonDao().getAllProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val notes = db.assistantDao().getAllNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val tasks = db.assistantDao().getAllTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val audioLibrary = db.audioDao().getAllAudio()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val achievements = db.progressDao().getAchievements()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val dailyMissions = db.progressDao().getMissionsForDay(progressRepo.todayKey())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Chat UI state
    private val _streamingText = MutableStateFlow<String?>(null)
    val streamingText: StateFlow<String?> = _streamingText.asStateFlow()
    private val _chatLoading = MutableStateFlow(false)
    val chatLoading: StateFlow<Boolean> = _chatLoading.asStateFlow()
    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    // Stories UI state
    private val _activeStory = MutableStateFlow<StoryEntity?>(null)
    val activeStory: StateFlow<StoryEntity?> = _activeStory.asStateFlow()
    private val _storyLoading = MutableStateFlow(false)
    val storyLoading: StateFlow<Boolean> = _storyLoading.asStateFlow()
    private val _storyError = MutableStateFlow<String?>(null)
    val storyError: StateFlow<String?> = _storyError.asStateFlow()

    // Cartoon Studio UI state
    private val _activeProject = MutableStateFlow<CartoonProjectEntity?>(null)
    val activeProject: StateFlow<CartoonProjectEntity?> = _activeProject.asStateFlow()
    val activeScenes: StateFlow<List<CartoonSceneEntity>> = _activeProject
        .flatMapLatest { p -> if (p == null) flowOf(emptyList()) else db.cartoonDao().getScenesForProject(p.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    private val _cartoonLoading = MutableStateFlow(false)
    val cartoonLoading: StateFlow<Boolean> = _cartoonLoading.asStateFlow()
    private val _cartoonError = MutableStateFlow<String?>(null)
    val cartoonError: StateFlow<String?> = _cartoonError.asStateFlow()

    // Quiz UI state
    private val _quizQuestions = MutableStateFlow<List<QuizQuestionData>>(emptyList())
    val quizQuestions: StateFlow<List<QuizQuestionData>> = _quizQuestions.asStateFlow()
    private val _quizLoading = MutableStateFlow(false)
    val quizLoading: StateFlow<Boolean> = _quizLoading.asStateFlow()
    private val _quizError = MutableStateFlow<String?>(null)
    val quizError: StateFlow<String?> = _quizError.asStateFlow()

    // Ludo Pro Game state
    private val _ludoState = MutableStateFlow(LudoEngine.newGame())
    val ludoState: StateFlow<LudoGameState> = _ludoState.asStateFlow()

    // Weather state
    private val _weatherResult = MutableStateFlow<String?>(null)
    val weatherResult: StateFlow<String?> = _weatherResult.asStateFlow()

    init {
        viewModelScope.launch {
            progressRepo.ensureSeeded()
            val p = prefsRepo.preferencesFlow.first()
            _ludoState.value = LudoEngine.newGame(p.ludoBlueActive, p.ludoGreenActive)
            val convId = db.chatDao().insertConversation(ConversationEntity(title = "دردشة مشمش"))
            _activeConversationId.value = convId
        }
    }

    // --- Chat & Vision ---
    fun sendChatMessage(text: String, image: Bitmap? = null) {
        val convId = _activeConversationId.value ?: return
        val displayPrompt = text.ifBlank { if (prefs.value.isArabic) "حلل الصورة دي" else "Analyze this photo" }
        viewModelScope.launch {
            _chatError.value = null
            _chatLoading.value = true
            _streamingText.value = null
            val snapshot = db.chatDao().getMessagesSnapshot(convId)
            val currentPrefs = prefs.value
            val mems = db.chatDao().getEnabledMemories().map { it.fact }
            db.chatDao().insertMessage(
                ChatMessageEntity(
                    conversationId = convId,
                    role = "user",
                    content = displayPrompt,
                    hasImage = image != null,
                    engineUsed = if (currentPrefs.aiEngine == AiEngineMode.GEMINI) "Gemini" else "OpenAI",
                )
            )
            var finalReply = ""
            try {
                ai.streamChat(currentPrefs, snapshot, displayPrompt, mems, image).collect { partial ->
                    finalReply = partial
                    _streamingText.value = partial
                }
                if (finalReply.isNotBlank()) {
                    db.chatDao().insertMessage(
                        ChatMessageEntity(
                            conversationId = convId,
                            role = "model",
                            content = finalReply,
                            engineUsed = if (currentPrefs.aiEngine == AiEngineMode.GEMINI) "Gemini" else "OpenAI",
                        )
                    )
                    if (currentPrefs.autoSpeakReplies) {
                        voice.speak(finalReply, currentPrefs.isArabic)
                    }
                    progressRepo.awardAchievement("first_chat")
                    progressRepo.progressMission("m_chat")
                } else {
                    _chatError.value = "Model returned an empty response."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out", e)
                _chatError.value = if (currentPrefs.isArabic) "انتهى وقت الاستجابة، جرّب تاني." else "Request timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat failed", e)
                _chatError.value = e.localizedMessage ?: "AI request failed."
            } finally {
                _streamingText.value = null
                _chatLoading.value = false
            }
        }
    }

    fun startVoiceChat() {
        val current = prefs.value
        voice.startListening(current.isArabic, requireWakePhrase = current.wakeWordEnabled) { spoken ->
            sendChatMessage(spoken, null)
        }
    }

    fun dismissChatError() { _chatError.value = null }

    fun saveCurrentConversation() {
        val id = _activeConversationId.value ?: return
        viewModelScope.launch {
            val msgs = db.chatDao().getMessagesSnapshot(id)
            val title = msgs.firstOrNull { it.role == "user" }?.content?.take(36) ?: "محادثة مشمش"
            db.chatDao().updateConversation(ConversationEntity(id = id, title = title, isSaved = true))
        }
    }

    fun clearChat() {
        val id = _activeConversationId.value ?: return
        viewModelScope.launch { db.chatDao().clearMessages(id) }
    }

    fun saveMemory(fact: String) {
        viewModelScope.launch { db.chatDao().insertMemory(MemoryFactEntity(fact = fact)) }
    }

    fun toggleMemory(m: MemoryFactEntity) {
        viewModelScope.launch { db.chatDao().updateMemory(m.copy(enabled = !m.enabled)) }
    }

    fun deleteMemory(m: MemoryFactEntity) {
        viewModelScope.launch { db.chatDao().deleteMemory(m.id) }
    }

    // --- Ludo Pro Game & Strategic AI Loop ---
    fun rollDiceForHuman() {
        val s = _ludoState.value
        if (s.winner != null || s.currentColor != LudoColor.YELLOW || s.hasRolled) return
        val next = LudoEngine.applyRoll(s)
        _ludoState.value = next
        maybeRunAiTurn()
    }

    fun moveHumanToken(tokenId: Int) {
        val s = _ludoState.value
        if (s.winner != null || s.currentColor != LudoColor.YELLOW || !s.hasRolled) return
        val next = LudoEngine.applyMove(s, tokenId)
        _ludoState.value = next
        viewModelScope.launch {
            progressRepo.progressMission("m_ludo")
            if (next.winner == LudoColor.YELLOW) {
                prefsRepo.incrementLudoWins()
                progressRepo.awardAchievement("ludo_champ")
            }
        }
        maybeRunAiTurn()
    }

    fun restartLudo() {
        val p = prefs.value
        _ludoState.value = LudoEngine.newGame(p.ludoBlueActive, p.ludoGreenActive)
    }

    fun toggleLudoPlayers(blue: Boolean, green: Boolean) {
        viewModelScope.launch {
            prefsRepo.setLudoPlayers(blue, green)
            _ludoState.value = LudoEngine.newGame(blue, green)
        }
    }

    private fun maybeRunAiTurn() {
        viewModelScope.launch {
            while (_ludoState.value.winner == null && _ludoState.value.currentColor != LudoColor.YELLOW) {
                delay(700L)
                val rolled = LudoEngine.applyRoll(_ludoState.value)
                _ludoState.value = rolled
                if (!rolled.hasRolled) {
                    // No legal moves or 3 sixes; turn already advanced
                    if (prefs.value.autoSpeakReplies) {
                        voice.speak(if (prefs.value.isArabic) rolled.commentaryAr else rolled.commentaryEn, prefs.value.isArabic)
                    }
                    continue
                }
                delay(650L)
                val decision = LudoEngine.chooseProfessionalMove(rolled) ?: break
                val afterMove = LudoEngine.applyMove(
                    rolled,
                    decision.tokenId,
                    customCommentAr = decision.commentAr,
                    customCommentEn = decision.commentEn,
                )
                _ludoState.value = afterMove
                if (prefs.value.autoSpeakReplies && rolled.currentColor == LudoColor.RED) {
                    voice.speak(if (prefs.value.isArabic) afterMove.commentaryAr else afterMove.commentaryEn, prefs.value.isArabic)
                }
            }
        }
    }

    // --- Stories ---
    fun selectStory(story: StoryEntity?) { _activeStory.value = story }

    fun createStory(genre: String, topic: String) {
        viewModelScope.launch {
            _storyLoading.value = true
            _storyError.value = null
            try {
                val ch = ai.generateStoryChapter(genre, topic, null, null, prefs.value.isArabic)
                val jsonArr = JSONArray().put(
                    JSONObject()
                        .put("title", ch.title)
                        .put("text", ch.text)
                        .put("choices", JSONArray(ch.choices))
                        .put("historicalFactNote", ch.historicalFactNote)
                        .put("isFiction", ch.isFiction)
                )
                val entity = StoryEntity(title = ch.title, genre = genre, chaptersJson = jsonArr.toString())
                val id = db.storyDao().insertStory(entity)
                _activeStory.value = entity.copy(id = id)
                progressRepo.awardAchievement("story_teller")
                progressRepo.progressMission("m_story")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Story generation failed", e)
                _storyError.value = e.localizedMessage ?: "Failed to generate story."
            } finally {
                _storyLoading.value = false
            }
        }
    }

    fun continueStory(story: StoryEntity, choice: String) {
        viewModelScope.launch {
            _storyLoading.value = true
            _storyError.value = null
            try {
                val existing = parseChapters(story.chaptersJson)
                val summary = existing.joinToString("\n") { it.text }
                val next = ai.generateStoryChapter(story.genre, story.title, summary, choice, prefs.value.isArabic)
                val arr = JSONArray(story.chaptersJson).put(
                    JSONObject()
                        .put("title", next.title)
                        .put("text", next.text)
                        .put("choices", JSONArray(next.choices))
                        .put("historicalFactNote", next.historicalFactNote)
                        .put("isFiction", next.isFiction)
                )
                val updated = story.copy(
                    chaptersJson = arr.toString(),
                    currentChapterIndex = existing.size,
                    isFinished = next.choices.isEmpty(),
                    updatedAt = System.currentTimeMillis(),
                )
                db.storyDao().updateStory(updated)
                _activeStory.value = updated
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Story continuation failed", e)
                _storyError.value = e.localizedMessage ?: "Failed to continue story."
            } finally {
                _storyLoading.value = false
            }
        }
    }

    fun deleteStory(story: StoryEntity) {
        viewModelScope.launch {
            db.storyDao().deleteStory(story.id)
            if (_activeStory.value?.id == story.id) _activeStory.value = null
        }
    }

    // --- Cartoon Studio ---
    fun selectProject(project: CartoonProjectEntity?) { _activeProject.value = project }

    fun createCartoonProject(idea: String, characters: String, style: String) {
        viewModelScope.launch {
            _cartoonLoading.value = true
            _cartoonError.value = null
            try {
                val plan = ai.generateCartoonPlan(idea, characters, style, prefs.value.isArabic)
                val project = CartoonProjectEntity(
                    title = plan.title,
                    idea = idea,
                    charactersSummary = plan.charactersSummary,
                    visualStyle = plan.visualStyle,
                )
                val pid = db.cartoonDao().insertProject(project)
                val scenes = plan.scenes.map { s ->
                    CartoonSceneEntity(
                        projectId = pid,
                        sceneNumber = s.sceneNumber,
                        heading = s.heading,
                        actionDescription = s.actionDescription,
                        dialogue = s.dialogue,
                        cameraShot = s.cameraShot,
                        imagePrompt = s.imagePrompt,
                    )
                }
                db.cartoonDao().insertScenes(scenes)
                _activeProject.value = project.copy(id = pid)
                progressRepo.awardAchievement("movie_director")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Cartoon plan failed", e)
                _cartoonError.value = e.localizedMessage ?: "Failed to generate cartoon plan."
            } finally {
                _cartoonLoading.value = false
            }
        }
    }

    fun deleteCartoonProject(p: CartoonProjectEntity) {
        viewModelScope.launch {
            db.cartoonDao().deleteProject(p.id)
            if (_activeProject.value?.id == p.id) _activeProject.value = null
        }
    }

    // --- Challenges & Quizzes ---
    fun generateQuiz(topic: String) {
        viewModelScope.launch {
            _quizLoading.value = true
            _quizError.value = null
            try {
                _quizQuestions.value = ai.generateQuiz(topic, prefs.value.isArabic)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Quiz failed", e)
                _quizError.value = e.localizedMessage ?: "Failed to generate quiz."
            } finally {
                _quizLoading.value = false
            }
        }
    }

    fun completeQuiz(score: Int) {
        viewModelScope.launch {
            prefsRepo.addXp(score * 20)
            progressRepo.awardAchievement("quiz_master")
            progressRepo.progressMission("m_quiz")
        }
    }

    // --- Library & Assistant ---
    fun addNote(title: String, body: String) {
        viewModelScope.launch {
            db.assistantDao().insertNote(NoteEntity(title = title, body = body))
            progressRepo.awardAchievement("assistant_pro")
        }
    }
    fun renameNote(n: NoteEntity, newTitle: String) {
        viewModelScope.launch { db.assistantDao().updateNote(n.copy(title = newTitle, updatedAt = System.currentTimeMillis())) }
    }
    fun deleteNote(n: NoteEntity) { viewModelScope.launch { db.assistantDao().deleteNote(n.id) } }

    fun addTask(title: String, minutesFromNow: Int?) {
        viewModelScope.launch {
            val due = minutesFromNow?.takeIf { it > 0 }?.let { System.currentTimeMillis() + it * 60_000L }
            val id = db.assistantDao().insertTask(
                TaskReminderEntity(title = title, dueTimeMillis = due, notifyEnabled = due != null)
            )
            if (due != null) {
                ReminderReceiver.scheduleReminder(app, id.toInt(), due, "تذكير من مشمش", title)
            }
            progressRepo.awardAchievement("assistant_pro")
        }
    }
    fun toggleTask(t: TaskReminderEntity) {
        viewModelScope.launch { db.assistantDao().updateTask(t.copy(isCompleted = !t.isCompleted)) }
    }
    fun deleteTask(t: TaskReminderEntity) { viewModelScope.launch { db.assistantDao().deleteTask(t.id) } }
    fun deleteSavedChat(c: ConversationEntity) { viewModelScope.launch { db.chatDao().deleteConversation(c.id) } }

    // --- Radio & Audio ---
    fun addAudio(title: String, uri: String, category: String, isStream: Boolean) {
        viewModelScope.launch { db.audioDao().insertAudio(FavoriteAudioEntity(title = title, sourceUri = uri, category = category, isStream = isStream)) }
    }
    fun deleteAudio(a: FavoriteAudioEntity) { viewModelScope.launch { db.audioDao().deleteAudio(a.id) } }

    fun schedulePrayerRemindersIfEnabled() {
        val p = prefs.value
        if (!p.prayerRemindersEnabled) return
        val sched = PrayerTimeCalculator.calculateToday(p.prayerLat, p.prayerLng, p.prayerMethod)
        listOf(
            1001 to ("الفجر" to sched.fajrMillis),
            1002 to ("الظهر" to sched.dhuhrMillis),
            1003 to ("العصر" to sched.asrMillis),
            1004 to ("المغرب" to sched.maghribMillis),
            1005 to ("العشاء" to sched.ishaMillis),
        ).forEach { (id, pair) ->
            ReminderReceiver.scheduleReminder(app, id, pair.second, "حان وقت صلاة ${pair.first}", "${p.prayerCityName} • راديو مشمش")
        }
    }

    // --- Weather ---
    fun fetchWeather() {
        viewModelScope.launch {
            runCatching {
                val res = ai.fetchLiveWeatherIfConfigured(prefs.value, prefs.value.prayerCityName)
                _weatherResult.value = res ?: if (prefs.value.isArabic) "واجهة الطقس غير مهيأة في الإعدادات." else "Weather API not configured."
            }.onFailure {
                _weatherResult.value = "Weather error: ${it.localizedMessage}"
            }
        }
    }

    // --- Preferences / Room / Customization ---
    fun setArabic(enabled: Boolean) { viewModelScope.launch { prefsRepo.setArabic(enabled) } }
    fun setAiEngine(mode: AiEngineMode) { viewModelScope.launch { prefsRepo.setAiEngine(mode) } }
    fun saveOpenAi(url: String, token: String) { viewModelScope.launch { prefsRepo.setOpenAiConfig(url, token) } }
    fun saveWeather(url: String, key: String) { viewModelScope.launch { prefsRepo.setWeatherConfig(url, key) } }
    fun setWakeWord(enabled: Boolean) { viewModelScope.launch { prefsRepo.setWakeWord(enabled) } }
    fun setAutoSpeak(enabled: Boolean) { viewModelScope.launch { prefsRepo.setAutoSpeak(enabled) } }
    fun setBatterySaver(enabled: Boolean) { viewModelScope.launch { prefsRepo.setBatterySaver(enabled) } }
    fun setMood(m: RobotMood) { viewModelScope.launch { prefsRepo.setRobotMood(m) } }
    fun setRobotColor(c: RobotColorTheme) { viewModelScope.launch { prefsRepo.setRobotColor(c); progressRepo.awardAchievement("room_designer") } }
    fun setRobotHat(h: RobotHat) { viewModelScope.launch { prefsRepo.setRobotHat(h); progressRepo.awardAchievement("room_designer") } }
    fun setRobotOutfit(o: RobotOutfit) { viewModelScope.launch { prefsRepo.setRobotOutfit(o); progressRepo.awardAchievement("room_designer") } }
    fun setRobotGlasses(on: Boolean) { viewModelScope.launch { prefsRepo.setRobotGlasses(on) } }
    fun setRoomTheme(t: RoomTheme) { viewModelScope.launch { prefsRepo.setRoomTheme(t); progressRepo.awardAchievement("room_designer") } }
    fun setRoomNight(n: Boolean) { viewModelScope.launch { prefsRepo.setRoomNight(n) } }
    fun setRoomLamp(on: Boolean) { viewModelScope.launch { prefsRepo.setRoomLamp(on) } }
    fun setRoomPlant(v: Boolean) { viewModelScope.launch { prefsRepo.setRoomPlant(v) } }
    fun setRoomSpeaker(v: Boolean) { viewModelScope.launch { prefsRepo.setRoomSpeaker(v) } }
    fun setPrayerLocation(city: String, lat: Double, lng: Double) {
        viewModelScope.launch { prefsRepo.setPrayerLocation(city, lat, lng); schedulePrayerRemindersIfEnabled() }
    }
    fun setPrayerMethod(m: String) {
        viewModelScope.launch { prefsRepo.setPrayerMethod(m); schedulePrayerRemindersIfEnabled() }
    }
    fun setPrayerReminders(on: Boolean) {
        viewModelScope.launch { prefsRepo.setPrayerReminders(on); if (on) schedulePrayerRemindersIfEnabled() }
    }
    fun setAdhanUri(uri: String) { viewModelScope.launch { prefsRepo.setAdhanUri(uri) } }

    fun exportBackupJson(): String {
        val root = JSONObject()
        root.put("xpTotal", prefs.value.xpTotal)
        root.put("ludoWins", prefs.value.ludoWins)
        root.put("storiesCount", stories.value.size)
        root.put("notesCount", notes.value.size)
        root.put("tasksCount", tasks.value.size)
        root.put("memories", JSONArray(memories.value.map { it.fact }))
        root.put("notes", JSONArray(notes.value.map { JSONObject().put("title", it.title).put("body", it.body) }))
        root.put("tasks", JSONArray(tasks.value.map { JSONObject().put("title", it.title).put("done", it.isCompleted) }))
        return root.toString(2)
    }

    override fun onCleared() {
        voice.release()
        super.onCleared()
    }
}
