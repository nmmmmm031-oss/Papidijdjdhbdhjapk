package com.example.ui.screens.chat

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.core.LocalIsArabic
import com.example.core.tr
import com.example.data.local.AiEngineMode
import com.example.data.local.ChatMessageEntity
import com.example.data.local.UserPreferences
import com.example.ui.components.ConfigNeededBanner
import com.example.ui.components.GradientBannerChip
import com.example.ui.components.MishmishRobot
import com.example.ui.components.RobotAction
import com.example.ui.theme.CoralRed
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.SurfaceNavyHigh
import com.example.ui.theme.VividPurple
import java.io.File

@Composable
fun ChatScreen(
    prefs: UserPreferences,
    messages: List<ChatMessageEntity>,
    streamingText: String?,
    isLoading: Boolean,
    errorMessage: String?,
    isListening: Boolean,
    isSpeaking: Boolean,
    isMuted: Boolean,
    speechAmplitude: Float,
    partialTranscript: String,
    voiceError: String?,
    onSendMessage: (String, Bitmap?) -> Unit,
    onStartVoice: () -> Unit,
    onStopVoice: () -> Unit,
    onToggleMute: () -> Unit,
    onSaveConversation: () -> Unit,
    onClearChat: () -> Unit,
    onSaveMemory: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onDismissError: () -> Unit,
) {
    val context = LocalContext.current
    val isArabic = LocalIsArabic.current
    var draft by remember { mutableStateOf("") }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var showPhotoConsent by remember { mutableStateOf<(() -> Unit)?>(null) }
    var memoryDialogText by remember { mutableStateOf<String?>(null) }

    val listState = rememberLazyListState()
    LaunchedEffect(messages.size, streamingText) {
        if (messages.isNotEmpty() || !streamingText.isNullOrEmpty()) {
            listState.animateScrollToItem((messages.size + 1).coerceAtLeast(0))
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                attachedBitmap = scaleDownForAi(bmp)
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { ok ->
        val uri = pendingCameraUri
        if (ok && uri != null) {
            runCatching {
                val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                attachedBitmap = scaleDownForAi(bmp)
            }
        }
    }

    fun launchCameraFlow() {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(dir, "shot_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        pendingCameraUri = uri
        cameraLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCameraFlow()
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartVoice()
    }

    val robotAction = when {
        isListening -> RobotAction.LISTENING
        isSpeaking -> RobotAction.TALKING
        isLoading || streamingText != null -> RobotAction.THINKING
        else -> RobotAction.IDLE
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header with animated mini Mishmish + controls
        Surface(
            color = ElevatedNavy.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MishmishRobot(
                    action = robotAction,
                    colorTheme = prefs.robotColor,
                    hat = prefs.robotHat,
                    outfit = prefs.robotOutfit,
                    glasses = prefs.robotGlasses,
                    speechAmplitude = speechAmplitude,
                    batterySaver = prefs.batterySaverAnimations,
                    modifier = Modifier.size(56.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        tr("دردشة مشمش الذكية", "Mishmish AI Chat"),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    GradientBannerChip(
                        text = if (prefs.aiEngine == AiEngineMode.GEMINI) {
                            tr("Gemini المدمج جاهز", "Built-in Gemini Active")
                        } else {
                            tr("خادم OpenAI مخصص", "Custom OpenAI Backend")
                        },
                        accent = if (prefs.aiEngine == AiEngineMode.GEMINI) ElectricCyan else VividPurple,
                    )
                }
                IconButton(onClick = onToggleMute, modifier = Modifier.testTag("chat_mute_button")) {
                    Icon(
                        if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                        contentDescription = tr("كتم الصوت", "Mute"),
                        tint = if (isMuted) CoralRed else ElectricCyan,
                    )
                }
                IconButton(onClick = onSaveConversation, modifier = Modifier.testTag("chat_save_button")) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = tr("حفظ المحادثة", "Save chat"), tint = VividPurple)
                }
                IconButton(onClick = onClearChat, modifier = Modifier.testTag("chat_clear_button")) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = tr("مسح المحادثة", "Clear chat"), tint = MutedSlate)
                }
            }
        }

        if (prefs.aiEngine == AiEngineMode.OPENAI_BACKEND && prefs.openAiBackendUrl.isBlank()) {
            ConfigNeededBanner(
                title = tr("خادم OpenAI يحتاج إعداد", "OpenAI backend needs setup"),
                description = tr("أضف رابط HTTPS للخادم الآمن من الإعدادات أو بدّل إلى Gemini المدمج.", "Add your secure HTTPS backend URL in Settings or switch to built-in Gemini."),
                onOpenSettings = onOpenSettings,
                modifier = Modifier.padding(12.dp),
            )
        }

        // Messages list
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (messages.isEmpty() && streamingText == null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = ElevatedNavy.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, VividPurple.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                tr("أهلاً بيك يا صديقي! أنا مشمش 🤖", "Hey friend! I'm Mishmish 🤖"),
                                style = MaterialTheme.typography.titleMedium,
                                color = ElectricCyan,
                            )
                            Text(
                                tr(
                                    "اسألني بالمصري أو الإنجليزي: أشرحلك دروس، ألخصلك كلام، أترجم، أحكي نكتة، أو ابعتلي صورة وأحللها وأقرأ النص اللي فيها.",
                                    "Ask me anything in Egyptian Arabic or English: explain, summarize, translate, brainstorm, or attach a photo for analysis and OCR.",
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                val isUser = msg.role == "user"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                ) {
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 20.dp,
                            topEnd = 20.dp,
                            bottomStart = if (isUser) 20.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 20.dp,
                        ),
                        color = if (isUser) Color(0xFF133A63) else SurfaceNavyHigh,
                        border = BorderStroke(
                            1.dp,
                            if (isUser) ElectricCyan.copy(alpha = 0.45f) else VividPurple.copy(alpha = 0.32f),
                        ),
                        modifier = Modifier.widthIn(max = 310.dp),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = msg.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (!isUser) {
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(msg.engineUsed, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                                    TextButton(
                                        onClick = { memoryDialogText = msg.content.take(120) },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                        modifier = Modifier.heightIn(min = 36.dp),
                                    ) {
                                        Icon(Icons.Rounded.Psychology, contentDescription = null, modifier = Modifier.size(14.dp), tint = VividPurple)
                                        Spacer(Modifier.width(4.dp))
                                        Text(tr("افتكر دي", "Remember"), style = MaterialTheme.typography.labelSmall, color = VividPurple)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (streamingText != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceNavyHigh,
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
                        modifier = Modifier.widthIn(max = 310.dp),
                    ) {
                        Text(
                            text = streamingText,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }

            if (isLoading && streamingText == null) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(8.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = ElectricCyan)
                        Text(tr("مشمش بيفكرلك...", "Mishmish is thinking..."), color = ElectricCyan, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF420D1A),
                        border = BorderStroke(1.dp, CoralRed.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(errorMessage, color = CoralRed, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            IconButton(onClick = onDismissError) {
                                Icon(Icons.Rounded.Close, contentDescription = tr("إغلاق", "Dismiss"), tint = CoralRed)
                            }
                        }
                    }
                }
            }
        }

        // Voice status bar
        if (isListening || !voiceError.isNullOrBlank()) {
            Surface(
                color = PurpleContainer.copy(alpha = 0.8f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = when {
                            isListening && partialTranscript.isNotBlank() -> partialTranscript
                            isListening -> tr("بسمعك دلوقتي... اتكلم براحتك", "Listening... speak now")
                            else -> voiceError.orEmpty()
                        },
                        color = if (isListening) ElectricCyan else CoralRed,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                    if (isListening) {
                        IconButton(onClick = onStopVoice) {
                            Icon(Icons.Rounded.Stop, contentDescription = tr("إيقاف", "Stop"), tint = CoralRed)
                        }
                    }
                }
            }
        }

        // Quick prompts row
        val quickPrompts = if (isArabic) {
            listOf("اشرحلي الذكاء الاصطناعي ببساطة", "احكيلي نكتة مصرية", "لخّصلي فكرة مذاكرة", "ترجم: Good luck friend", "اقترح فكرة مشروع")
        } else {
            listOf("Explain AI simply", "Tell an Egyptian joke", "Study tips", "Translate: صباح الخير", "Project brainstorm")
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            quickPrompts.forEach { p ->
                AssistChip(
                    onClick = { onSendMessage(p, null) },
                    label = { Text(p, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.heightIn(min = 40.dp),
                )
            }
        }

        // Attached photo preview
        if (attachedBitmap != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    bitmap = attachedBitmap!!.asImageBitmap(),
                    contentDescription = tr("الصورة المرفقة", "Attached photo"),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    tr("جاهزة للتحليل وقراءة النص عند الإرسال", "Ready for analysis & OCR on send"),
                    style = MaterialTheme.typography.bodySmall,
                    color = ElectricCyan,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { attachedBitmap = null }) {
                    Icon(Icons.Rounded.Close, contentDescription = tr("إزالة الصورة", "Remove photo"), tint = CoralRed)
                }
            }
        }

        // Input Composer
        Surface(
            color = ElevatedNavy,
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        showPhotoConsent = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    },
                    modifier = Modifier.testTag("chat_photo_picker_button"),
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = tr("اختيار صورة", "Pick photo"), tint = ElectricCyan)
                }
                IconButton(
                    onClick = {
                        showPhotoConsent = {
                            val granted = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) launchCameraFlow()
                            else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    modifier = Modifier.testTag("chat_camera_button"),
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = tr("تصوير", "Camera"), tint = VividPurple)
                }

                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text(tr("اكتب لمشمش...", "Ask Mishmish..."), color = MutedSlate) },
                    singleLine = false,
                    maxLines = 3,
                    shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = MutedSlate.copy(alpha = 0.35f),
                        focusedContainerColor = DeepNavy,
                        unfocusedContainerColor = DeepNavy,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input"),
                )
                Spacer(Modifier.width(4.dp))
                IconButton(
                    onClick = {
                        if (isListening) {
                            onStopVoice()
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) onStartVoice()
                            else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            if (isListening) CoralRed else VividPurple.copy(alpha = 0.25f),
                            CircleShape,
                        )
                        .testTag("chat_mic_button"),
                ) {
                    Icon(
                        if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = tr("صوت", "Voice"),
                        tint = Color.White,
                    )
                }
                Spacer(Modifier.width(4.dp))
                IconButton(
                    onClick = {
                        if (draft.isNotBlank() || attachedBitmap != null) {
                            onSendMessage(draft.trim(), attachedBitmap)
                            draft = ""
                            attachedBitmap = null
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .background(ElectricCyan, CircleShape)
                        .testTag("chat_send_button"),
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Send,
                        contentDescription = tr("إرسال", "Send"),
                        tint = DeepNavy,
                    )
                }
            }
        }
    }

    // Explicit photo upload consent dialog
    showPhotoConsent?.let { proceed ->
        AlertDialog(
            onDismissRequest = { showPhotoConsent = null },
            title = { Text(tr("موافقة تحليل الصورة", "Photo Analysis Consent")) },
            text = {
                Text(
                    tr(
                        "الصورة التي ستختارها سيتم إرسالها فقط عند ضغطك على زر الإرسال لتحليلها وقراءة النص منها. لا يتم الوصول لأي صور تلقائياً.",
                        "Only the image you explicitly pick will be sent when you tap Send for description and OCR. No photos are ever accessed automatically.",
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val action = proceed
                    showPhotoConsent = null
                    action()
                }) { Text(tr("موافق", "Agree")) }
            },
            dismissButton = {
                TextButton(onClick = { showPhotoConsent = null }) { Text(tr("إلغاء", "Cancel")) }
            },
        )
    }

    // User-controlled memory save dialog
    memoryDialogText?.let { initial ->
        var editable by remember(initial) { mutableStateOf(initial) }
        AlertDialog(
            onDismissRequest = { memoryDialogText = null },
            title = { Text(tr("حفظ في ذاكرة مشمش", "Save to Mishmish Memory")) },
            text = {
                OutlinedTextField(
                    value = editable,
                    onValueChange = { editable = it },
                    label = { Text(tr("المعلومة اللي مشمش يفتكرها", "Fact to remember")) },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (editable.isNotBlank()) onSaveMemory(editable.trim())
                    memoryDialogText = null
                }) { Text(tr("حفظ", "Save")) }
            },
            dismissButton = {
                TextButton(onClick = { memoryDialogText = null }) { Text(tr("إلغاء", "Cancel")) }
            },
        )
    }
}

private fun scaleDownForAi(src: Bitmap, maxDim: Int = 1024): Bitmap {
    val maxSide = maxOf(src.width, src.height)
    if (maxSide <= maxDim) return src
    val ratio = maxDim.toFloat() / maxSide
    return Bitmap.createScaledBitmap(
        src,
        (src.width * ratio).toInt().coerceAtLeast(1),
        (src.height * ratio).toInt().coerceAtLeast(1),
        true,
    )
}
