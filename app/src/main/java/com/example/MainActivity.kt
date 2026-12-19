package com.example

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.AppDestination
import com.example.core.LocalIsArabic
import com.example.core.configureAppCheck
import com.example.core.tr
import com.example.service.FloatingRobotService
import com.example.service.RadioPlaybackService
import com.example.service.RadioPlaybackState
import com.example.ui.MishmishViewModel
import com.example.ui.components.GlassCard
import com.example.ui.screens.cartoon.CartoonStudioScreen
import com.example.ui.screens.chat.ChatScreen
import com.example.ui.screens.games.GamesScreen
import com.example.ui.screens.home.HomeScreen
import com.example.ui.screens.library.LibraryScreen
import com.example.ui.screens.radio.RadioScreen
import com.example.ui.screens.room.MyRoomScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.stories.StoriesScreen
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.MishmishTheme
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.VividPurple
import com.example.ui.theme.WarmAmber
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    private var radioService: RadioPlaybackService? = null
    private var radioBound = false
    private val fallbackRadioState = MutableStateFlow(RadioPlaybackState())

    private val radioConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as? RadioPlaybackService.LocalBinder
            radioService = binder?.getService()
            radioBound = true
        }
        override fun onServiceDisconnected(name: ComponentName?) {
            radioService = null
            radioBound = false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Mandatory Firebase App Check initialization with launch intent BEFORE UI/ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val radioIntent = Intent(this, RadioPlaybackService::class.java)
        bindService(radioIntent, radioConnection, Context.BIND_AUTO_CREATE)

        setContent {
            val vm: MishmishViewModel = viewModel()
            val prefs by vm.prefs.collectAsStateWithLifecycle()
            var overlayRunning by remember { mutableStateOf(false) }

            val notifLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { }

            MishmishTheme(isArabic = prefs.isArabic) {
                CompositionLocalProvider(LocalIsArabic provides prefs.isArabic) {
                    MishmishRootShell(
                        vm = vm,
                        overlayRunning = overlayRunning,
                        radioStateFlow = radioService?.state ?: fallbackRadioState,
                        onToggleOverlay = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            ) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            val svcIntent = Intent(this, FloatingRobotService::class.java)
                            if (overlayRunning) {
                                svcIntent.action = FloatingRobotService.ACTION_STOP
                                startService(svcIntent)
                                overlayRunning = false
                            } else {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    startForegroundService(svcIntent)
                                } else {
                                    startService(svcIntent)
                                }
                                overlayRunning = true
                            }
                        },
                        onPlayRadio = { title, uri ->
                            val svcIntent = Intent(this, RadioPlaybackService::class.java)
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                startForegroundService(svcIntent)
                            } else {
                                startService(svcIntent)
                            }
                            radioService?.playSource(title, uri)
                        },
                        onRadioTogglePause = { radioService?.togglePauseResume() },
                        onRadioStop = { radioService?.stopPlayback() },
                        onRadioSeek = { radioService?.seekTo(it) },
                        onRadioVolume = { radioService?.setVolume(it) },
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        if (radioBound) {
            runCatching { unbindService(radioConnection) }
            radioBound = false
        }
        super.onDestroy()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MishmishRootShell(
    vm: MishmishViewModel,
    overlayRunning: Boolean,
    radioStateFlow: kotlinx.coroutines.flow.StateFlow<RadioPlaybackState>,
    onToggleOverlay: () -> Unit,
    onPlayRadio: (String, String) -> Unit,
    onRadioTogglePause: () -> Unit,
    onRadioStop: () -> Unit,
    onRadioSeek: (Int) -> Unit,
    onRadioVolume: (Float) -> Unit,
) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val messages by vm.chatMessages.collectAsStateWithLifecycle()
    val streamingText by vm.streamingText.collectAsStateWithLifecycle()
    val chatLoading by vm.chatLoading.collectAsStateWithLifecycle()
    val chatError by vm.chatError.collectAsStateWithLifecycle()
    val isListening by vm.voice.isListening.collectAsStateWithLifecycle()
    val isSpeaking by vm.voice.isSpeaking.collectAsStateWithLifecycle()
    val isMuted by vm.voice.isMuted.collectAsStateWithLifecycle()
    val amplitude by vm.voice.amplitude.collectAsStateWithLifecycle()
    val partialTranscript by vm.voice.partialTranscript.collectAsStateWithLifecycle()
    val voiceError by vm.voice.voiceError.collectAsStateWithLifecycle()
    val stories by vm.stories.collectAsStateWithLifecycle()
    val activeStory by vm.activeStory.collectAsStateWithLifecycle()
    val storyLoading by vm.storyLoading.collectAsStateWithLifecycle()
    val storyError by vm.storyError.collectAsStateWithLifecycle()
    val projects by vm.cartoonProjects.collectAsStateWithLifecycle()
    val activeProject by vm.activeProject.collectAsStateWithLifecycle()
    val activeScenes by vm.activeScenes.collectAsStateWithLifecycle()
    val cartoonLoading by vm.cartoonLoading.collectAsStateWithLifecycle()
    val cartoonError by vm.cartoonError.collectAsStateWithLifecycle()
    val notes by vm.notes.collectAsStateWithLifecycle()
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val savedChats by vm.savedConversations.collectAsStateWithLifecycle()
    val memories by vm.memories.collectAsStateWithLifecycle()
    val audioLibrary by vm.audioLibrary.collectAsStateWithLifecycle()
    val achievements by vm.achievements.collectAsStateWithLifecycle()
    val missions by vm.dailyMissions.collectAsStateWithLifecycle()
    val ludoState by vm.ludoState.collectAsStateWithLifecycle()
    val quizQuestions by vm.quizQuestions.collectAsStateWithLifecycle()
    val quizLoading by vm.quizLoading.collectAsStateWithLifecycle()
    val quizError by vm.quizError.collectAsStateWithLifecycle()
    val weatherResult by vm.weatherResult.collectAsStateWithLifecycle()
    val playback by radioStateFlow.collectAsStateWithLifecycle()

    var current by remember { mutableStateOf(AppDestination.Home) }
    var showAllSheet by remember { mutableStateOf(false) }

    BackHandler(enabled = current != AppDestination.Home) {
        current = AppDestination.Home
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = DeepNavy,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            Surface(color = ElevatedNavy, tonalElevation = 8.dp) {
                NavigationBar(
                    containerColor = ElevatedNavy,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                ) {
                    val primaryItems = listOf(
                        Triple(AppDestination.Home, Icons.Rounded.Home, "nav_home"),
                        Triple(AppDestination.Chat, Icons.Rounded.ChatBubble, "nav_chat"),
                        Triple(AppDestination.Games, Icons.Rounded.Casino, "nav_games"),
                        Triple(AppDestination.Stories, Icons.Rounded.AutoStories, "nav_stories"),
                    )
                    primaryItems.forEach { (dest, icon, tag) ->
                        val selected = current == dest
                        NavigationBarItem(
                            selected = selected,
                            onClick = { current = dest },
                            icon = { Icon(icon, contentDescription = tr(dest.titleAr, dest.titleEn)) },
                            label = { Text(tr(dest.titleAr, dest.titleEn), maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = DeepNavy,
                                selectedTextColor = ElectricCyan,
                                indicatorColor = ElectricCyan,
                                unselectedIconColor = MutedSlate,
                                unselectedTextColor = MutedSlate,
                            ),
                            modifier = Modifier.testTag(tag),
                        )
                    }
                    NavigationBarItem(
                        selected = current !in primaryItems.map { it.first },
                        onClick = { showAllSheet = true },
                        icon = { Icon(Icons.Rounded.GridView, contentDescription = tr("المزيد", "More")) },
                        label = { Text(tr("المزيد", "More"), maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = DeepNavy,
                            selectedTextColor = VividPurple,
                            indicatorColor = VividPurple,
                            unselectedIconColor = MutedSlate,
                            unselectedTextColor = MutedSlate,
                        ),
                        modifier = Modifier.testTag("nav_more"),
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(DeepNavy),
        ) {
            Crossfade(targetState = current, label = "screen_crossfade") { dest ->
                when (dest) {
                    AppDestination.Home -> HomeScreen(
                        prefs = prefs,
                        missions = missions,
                        overlayRunning = overlayRunning,
                        isSpeaking = isSpeaking,
                        speechAmplitude = amplitude,
                        weatherResult = weatherResult,
                        onNavigate = { current = it },
                        onQuickVoiceToChat = {
                            current = AppDestination.Chat
                            vm.startVoiceChat()
                        },
                        onToggleOverlay = onToggleOverlay,
                        onSpeakGreeting = { vm.voice.speak(it, prefs.isArabic) },
                        onFetchWeather = vm::fetchWeather,
                    )
                    AppDestination.Chat -> ChatScreen(
                        prefs = prefs,
                        messages = messages,
                        streamingText = streamingText,
                        isLoading = chatLoading,
                        errorMessage = chatError,
                        isListening = isListening,
                        isSpeaking = isSpeaking,
                        isMuted = isMuted,
                        speechAmplitude = amplitude,
                        partialTranscript = partialTranscript,
                        voiceError = voiceError,
                        onSendMessage = vm::sendChatMessage,
                        onStartVoice = vm::startVoiceChat,
                        onStopVoice = vm.voice::stopListening,
                        onToggleMute = vm.voice::toggleMute,
                        onSaveConversation = vm::saveCurrentConversation,
                        onClearChat = vm::clearChat,
                        onSaveMemory = vm::saveMemory,
                        onOpenSettings = { current = AppDestination.Settings },
                        onDismissError = vm::dismissChatError,
                    )
                    AppDestination.Games -> GamesScreen(
                        prefs = prefs,
                        ludoState = ludoState,
                        missions = missions,
                        achievements = achievements,
                        quizQuestions = quizQuestions,
                        quizLoading = quizLoading,
                        quizError = quizError,
                        onRollDice = vm::rollDiceForHuman,
                        onMoveToken = vm::moveHumanToken,
                        onRestartLudo = vm::restartLudo,
                        onToggleExtraPlayers = vm::toggleLudoPlayers,
                        onGenerateQuiz = vm::generateQuiz,
                        onQuizCompleted = vm::completeQuiz,
                    )
                    AppDestination.Stories -> StoriesScreen(
                        stories = stories,
                        activeStory = activeStory,
                        isLoading = storyLoading,
                        errorMessage = storyError,
                        isSpeaking = isSpeaking,
                        onSelectStory = vm::selectStory,
                        onCreateStory = vm::createStory,
                        onContinueChoice = vm::continueStory,
                        onDeleteStory = vm::deleteStory,
                        onSpeakChapter = { vm.voice.speak(it, prefs.isArabic) },
                        onStopSpeech = vm.voice::stopSpeaking,
                    )
                    AppDestination.CartoonStudio -> CartoonStudioScreen(
                        projects = projects,
                        activeProject = activeProject,
                        activeScenes = activeScenes,
                        isLoading = cartoonLoading,
                        errorMessage = cartoonError,
                        onSelectProject = vm::selectProject,
                        onCreateProject = vm::createCartoonProject,
                        onDeleteProject = vm::deleteCartoonProject,
                    )
                    AppDestination.Radio -> RadioScreen(
                        prefs = prefs,
                        playback = playback,
                        audioLibrary = audioLibrary,
                        onAddAudio = vm::addAudio,
                        onDeleteAudio = vm::deleteAudio,
                        onPlayAudio = onPlayRadio,
                        onTogglePause = onRadioTogglePause,
                        onStop = onRadioStop,
                        onSeek = onRadioSeek,
                        onVolume = onRadioVolume,
                        onSetCity = vm::setPrayerLocation,
                        onSetMethod = vm::setPrayerMethod,
                        onTogglePrayerReminders = vm::setPrayerReminders,
                        onSetAdhanUri = vm::setAdhanUri,
                    )
                    AppDestination.MyRoom -> MyRoomScreen(
                        prefs = prefs,
                        onToggleNight = vm::setRoomNight,
                        onToggleLamp = vm::setRoomLamp,
                        onTogglePlant = vm::setRoomPlant,
                        onToggleSpeaker = vm::setRoomSpeaker,
                        onSelectColor = vm::setRobotColor,
                        onSelectHat = vm::setRobotHat,
                        onSelectOutfit = vm::setRobotOutfit,
                        onToggleGlasses = vm::setRobotGlasses,
                        onSelectRoomTheme = vm::setRoomTheme,
                        onSpeakReaction = { vm.voice.speak(it, prefs.isArabic) },
                    )
                    AppDestination.Library -> LibraryScreen(
                        stories = stories,
                        projects = projects,
                        notes = notes,
                        tasks = tasks,
                        savedChats = savedChats,
                        audio = audioLibrary,
                        achievements = achievements,
                        onAddNote = vm::addNote,
                        onRenameNote = vm::renameNote,
                        onDeleteNote = vm::deleteNote,
                        onAddTask = vm::addTask,
                        onToggleTask = vm::toggleTask,
                        onDeleteTask = vm::deleteTask,
                        onDeleteStory = vm::deleteStory,
                        onDeleteProject = vm::deleteCartoonProject,
                        onDeleteChat = vm::deleteSavedChat,
                        onDeleteAudio = vm::deleteAudio,
                        onOpenStory = { vm.selectStory(it); current = AppDestination.Stories },
                        onOpenProject = { vm.selectProject(it); current = AppDestination.CartoonStudio },
                    )
                    AppDestination.Settings -> SettingsScreen(
                        prefs = prefs,
                        memories = memories,
                        overlayRunning = overlayRunning,
                        onSetArabic = vm::setArabic,
                        onSetAiEngine = vm::setAiEngine,
                        onSaveOpenAi = vm::saveOpenAi,
                        onSaveWeather = vm::saveWeather,
                        onSetWakeWord = vm::setWakeWord,
                        onSetAutoSpeak = vm::setAutoSpeak,
                        onSetBatterySaver = vm::setBatterySaver,
                        onSetMood = vm::setMood,
                        onToggleOverlay = onToggleOverlay,
                        onToggleMemory = vm::toggleMemory,
                        onDeleteMemory = vm::deleteMemory,
                        onExportBackupJson = vm::exportBackupJson,
                    )
                }
            }
        }
    }

    if (showAllSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAllSheet = false },
            containerColor = ElevatedNavy,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(tr("كل أقسام مشمش AI", "All Mishmish AI Sections"), style = MaterialTheme.typography.titleLarge, color = ElectricCyan)
                val sheetItems = listOf(
                    Triple(AppDestination.CartoonStudio, Icons.Rounded.MovieCreation, VividPurple),
                    Triple(AppDestination.Radio, Icons.Rounded.Radio, MintEmerald),
                    Triple(AppDestination.MyRoom, Icons.Rounded.Chair, Color(0xFF38BDF8)),
                    Triple(AppDestination.Library, Icons.Rounded.LibraryBooks, WarmAmber),
                    Triple(AppDestination.Settings, Icons.Rounded.Settings, ElectricCyan),
                )
                sheetItems.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { (dest, icon, accent) ->
                            GlassCard(
                                glowColor = accent,
                                onClick = {
                                    current = dest
                                    showAllSheet = false
                                },
                                modifier = Modifier.weight(1f).testTag("sheet_${dest.route}"),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Box(
                                        modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(accent.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(icon, contentDescription = null, tint = accent)
                                    }
                                    Text(tr(dest.titleAr, dest.titleEn), style = MaterialTheme.typography.titleSmall)
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(22.dp))
            }
        }
    }
}
