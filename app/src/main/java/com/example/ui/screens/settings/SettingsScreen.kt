package com.example.ui.screens.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.tr
import com.example.data.local.AiEngineMode
import com.example.data.local.MemoryFactEntity
import com.example.data.local.RobotMood
import com.example.data.local.UserPreferences
import com.example.domain.AssistantActions
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CoralRed
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.VividPurple
import com.example.ui.theme.WarmAmber

@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    memories: List<MemoryFactEntity>,
    overlayRunning: Boolean,
    onSetArabic: (Boolean) -> Unit,
    onSetAiEngine: (AiEngineMode) -> Unit,
    onSaveOpenAi: (String, String) -> Unit,
    onSaveWeather: (String, String) -> Unit,
    onSetWakeWord: (Boolean) -> Unit,
    onSetAutoSpeak: (Boolean) -> Unit,
    onSetBatterySaver: (Boolean) -> Unit,
    onSetMood: (RobotMood) -> Unit,
    onToggleOverlay: () -> Unit,
    onToggleMemory: (MemoryFactEntity) -> Unit,
    onDeleteMemory: (MemoryFactEntity) -> Unit,
    onExportBackupJson: () -> String,
) {
    val context = LocalContext.current
    var openAiUrl by remember(prefs.openAiBackendUrl) { mutableStateOf(prefs.openAiBackendUrl) }
    var openAiToken by remember(prefs.openAiAuthToken) { mutableStateOf(prefs.openAiAuthToken) }
    var weatherUrl by remember(prefs.weatherApiUrl) { mutableStateOf(prefs.weatherApiUrl) }
    var weatherKey by remember(prefs.weatherApiKey) { mutableStateOf(prefs.weatherApiKey) }
    var savedBanner by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SectionHeader(
            title = tr("الإعدادات والتحكم الكامل", "Settings & Controls"),
            subtitle = tr("محسّن لجهاز Samsung Galaxy A06 • Android 16", "Optimized for Samsung Galaxy A06 • Android 16"),
        )

        // Language & Personality
        GlassCard(glowColor = ElectricCyan) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Language, contentDescription = null, tint = ElectricCyan)
                Text(tr("اللغة واتجاه الواجهة", "Language & Layout Direction"), style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = prefs.isArabic,
                    onClick = { onSetArabic(true) },
                    label = { Text("مصري (RTL)") },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("settings_lang_ar"),
                )
                FilterChip(
                    selected = !prefs.isArabic,
                    onClick = { onSetArabic(false) },
                    label = { Text("English (LTR)") },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("settings_lang_en"),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(tr("شخصية ومزاج مشمش", "Mishmish Personality"), style = MaterialTheme.typography.labelLarge, color = MutedSlate)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                RobotMood.entries.take(3).forEach { m ->
                    FilterChip(
                        selected = prefs.robotMood == m,
                        onClick = { onSetMood(m) },
                        label = { Text(m.name.lowercase().replaceFirstChar(Char::uppercase)) },
                        modifier = Modifier.heightIn(min = 42.dp),
                    )
                }
            }
        }

        // AI Engine Configuration
        GlassCard(glowColor = VividPurple) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.SmartToy, contentDescription = null, tint = VividPurple)
                Text(tr("محرك الذكاء الاصطناعي", "AI Brain Engine"), style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = prefs.aiEngine == AiEngineMode.GEMINI,
                    onClick = { onSetAiEngine(AiEngineMode.GEMINI) },
                    label = { Text(tr("Gemini المدمج (مجاني بدون مفتاح)", "Built-in Gemini")) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
                FilterChip(
                    selected = prefs.aiEngine == AiEngineMode.OPENAI_BACKEND,
                    onClick = { onSetAiEngine(AiEngineMode.OPENAI_BACKEND) },
                    label = { Text(tr("خادم OpenAI مخصص", "Custom OpenAI")) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                tr("لا يتم وضع أي مفتاح API داخل ملف الـ APK. اربط خادم HTTPS آمن خاص بك هنا إذا رغبت باستخدام ChatGPT.", "No API key is embedded in the APK. Configure your own secure HTTPS backend URL if using ChatGPT."),
                style = MaterialTheme.typography.labelSmall,
                color = WarmAmber,
            )
            OutlinedTextField(
                value = openAiUrl,
                onValueChange = { openAiUrl = it },
                label = { Text("HTTPS Backend URL") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            )
            OutlinedTextField(
                value = openAiToken,
                onValueChange = { openAiToken = it },
                label = { Text("Bearer Token (Optional)") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            )
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = {
                    onSaveOpenAi(openAiUrl, openAiToken)
                    savedBanner = trSyncMsg(prefs.isArabic, "تم حفظ إعدادات المحرك", "Backend settings saved")
                },
                colors = ButtonDefaults.buttonColors(containerColor = VividPurple),
                modifier = Modifier.heightIn(min = 44.dp),
            ) {
                Text(tr("حفظ إعدادات الخادم", "Save Backend Config"))
            }
        }

        // Floating Robot & Voice Controls
        GlassCard(glowColor = ElectricCyan) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Layers, contentDescription = null, tint = ElectricCyan)
                Text(tr("الروبوت العائم والصوت", "Floating Robot & Voice"), style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(8.dp))
            val canOverlay = Settings.canDrawOverlays(context)
            Button(
                onClick = {
                    if (!canOverlay) AssistantActions.openOverlayPermissionSettings(context)
                    else onToggleOverlay()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (overlayRunning) CoralRed else ElectricCyan,
                    contentColor = if (overlayRunning) androidx.compose.ui.graphics.Color.White else DeepNavy,
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_overlay_toggle"),
            ) {
                Text(
                    when {
                        !canOverlay -> tr("منح إذن الظهور فوق التطبيقات", "Grant Overlay Permission")
                        overlayRunning -> tr("إيقاف مشمش العائم", "Stop Floating Mishmish")
                        else -> tr("تشغيل مشمش العائم", "Start Floating Mishmish")
                    }
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(tr("نطق الردود تلقائياً", "Auto-speak AI replies"))
                Switch(checked = prefs.autoSpeakReplies, onCheckedChange = onSetAutoSpeak)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, tint = VividPurple)
                    Text(tr("عبارة التنبيه «يا مشمش» (اختياري)", "Wake phrase 'Mishmish' (opt-in)"))
                }
                Switch(checked = prefs.wakeWordEnabled, onCheckedChange = onSetWakeWord)
            }
            Text(
                tr(
                    "ملاحظة للخصوصية والبطارية: أندرويد 16 يحدّ من المايكروفون في الخلفية لحماية بطارية Galaxy A06 وخصوصيتك. العبارة تعمل فقط عند فتح الاستماع النشط.",
                    "Privacy & battery note: Android 16 restricts always-on background mic to protect your Galaxy A06 battery. Wake phrase runs only during active listening.",
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MutedSlate,
            )
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.BatterySaver, contentDescription = null, tint = MintEmerald)
                    Text(tr("وضع توفير البطارية للحركات", "Battery-saver animations"))
                }
                Switch(checked = prefs.batterySaverAnimations, onCheckedChange = onSetBatterySaver)
            }
        }

        // Optional Weather API
        GlassCard(glowColor = WarmAmber) {
            Text(tr("واجهة الطقس (اختياري)", "Weather API (Optional Config)"), style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = weatherUrl,
                onValueChange = { weatherUrl = it },
                label = { Text("https://api.example.com/weather?q={city}&key={key}") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            )
            OutlinedTextField(
                value = weatherKey,
                onValueChange = { weatherKey = it },
                label = { Text("Weather API Key") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            )
            OutlinedButton(
                onClick = {
                    onSaveWeather(weatherUrl, weatherKey)
                    savedBanner = trSyncMsg(prefs.isArabic, "تم حفظ إعدادات الطقس", "Weather settings saved")
                },
                modifier = Modifier.padding(top = 6.dp).heightIn(min = 44.dp),
            ) {
                Text(tr("حفظ", "Save"))
            }
        }

        // User-Controlled Memory Manager
        GlassCard(glowColor = VividPurple) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Psychology, contentDescription = null, tint = VividPurple)
                Text(tr("ذاكرة مشمش (${memories.size})", "Mishmish Memory (${memories.size})"), style = MaterialTheme.typography.titleMedium)
            }
            if (memories.isEmpty()) {
                Text(tr("لا توجد ذكريات محفوظة حالياً. تقدر تحفظ أي معلومة من شاشة الدردشة.", "No memories saved yet. Save facts right from Chat."), style = MaterialTheme.typography.bodySmall, color = MutedSlate)
            } else {
                memories.forEach { m ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = m.enabled, onCheckedChange = { onToggleMemory(m) })
                        Spacer(Modifier.width(8.dp))
                        Text(m.fact, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onDeleteMemory(m) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = tr("حذف", "Delete"), tint = CoralRed)
                        }
                    }
                }
            }
        }

        // Local JSON Backup Export
        GlassCard(glowColor = MintEmerald) {
            Button(
                onClick = {
                    val json = onExportBackupJson()
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"
                        putExtra(Intent.EXTRA_SUBJECT, "Mishmish AI Local Backup")
                        putExtra(Intent.EXTRA_TEXT, json)
                    }
                    context.startActivity(Intent.createChooser(share, "Export Backup"))
                },
                colors = ButtonDefaults.buttonColors(containerColor = MintEmerald, contentColor = DeepNavy),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(tr("تصدير نسخة احتياطية محلية (JSON)", "Export Local JSON Backup"))
            }
            if (savedBanner != null) {
                Text(savedBanner!!, color = MintEmerald, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
            }
        }
        Spacer(Modifier.height(14.dp))
    }
}

private fun trSyncMsg(isAr: Boolean, ar: String, en: String) = if (isAr) ar else en
