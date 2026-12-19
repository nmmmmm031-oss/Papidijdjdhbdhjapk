package com.example.ui.screens.home

import android.Manifest
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.core.AppDestination
import com.example.core.tr
import com.example.data.local.DailyMissionEntity
import com.example.data.local.UserPreferences
import com.example.domain.AssistantActions
import com.example.domain.InstalledAppItem
import com.example.domain.PrayerTimeCalculator
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientBannerChip
import com.example.ui.components.MishmishRobot
import com.example.ui.components.RobotAction
import com.example.ui.theme.CoralRed
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.VividPurple
import com.example.ui.theme.WarmAmber

@Composable
fun HomeScreen(
    prefs: UserPreferences,
    missions: List<DailyMissionEntity>,
    overlayRunning: Boolean,
    isSpeaking: Boolean,
    speechAmplitude: Float,
    weatherResult: String?,
    onNavigate: (AppDestination) -> Unit,
    onQuickVoiceToChat: () -> Unit,
    onToggleOverlay: () -> Unit,
    onSpeakGreeting: (String) -> Unit,
    onFetchWeather: () -> Unit,
) {
    val context = LocalContext.current
    var robotAction by remember { mutableStateOf(RobotAction.IDLE) }
    var greetingBubble by remember { mutableStateOf<String?>(null) }
    var showAppsDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var confirmLaunchApp by remember { mutableStateOf<InstalledAppItem?>(null) }

    val prayer = remember(prefs.prayerLat, prefs.prayerLng, prefs.prayerMethod) {
        PrayerTimeCalculator.calculateToday(prefs.prayerLat, prefs.prayerLng, prefs.prayerMethod)
    }
    val completedMissions = missions.count { it.completed }

    val micPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) onQuickVoiceToChat()
    }

    val effectiveAction = if (isSpeaking) RobotAction.TALKING else robotAction
    val tapGreetings = listOf(
        tr("أهلاً يا صاحبي! أنا جاهز نعمل شغل جامد النهارده!", "Hey friend! Ready to build something awesome today!"),
        tr("تحداني في الليدو لو قدّها! 😎", "Challenge me in Ludo if you dare! 😎"),
        tr("تحب أحكيلك حكاية ولا نكتب فيلم كرتون؟", "Want a story or should we direct a cartoon movie?"),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        // Futuristic Hero Sanctuary Stage
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_home_backdrop),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(DeepNavy.copy(alpha = 0.25f), Color.Transparent, DeepNavy),
                        )
                    ),
            )

            // Top brand bar + level pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        tr("مشمش AI", "Mishmish AI"),
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White,
                    )
                    Text(
                        tr("رفيقك الذكي • Galaxy A06", "Smart Companion • Android 16"),
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                    )
                }
                GradientBannerChip(
                    text = "Lv ${prefs.level} • ${prefs.xpTotal} XP",
                    accent = ElectricCyan,
                )
            }

            // Center interactive 3D-style Mishmish character
            MishmishRobot(
                action = effectiveAction,
                colorTheme = prefs.robotColor,
                hat = prefs.robotHat,
                outfit = prefs.robotOutfit,
                glasses = prefs.robotGlasses,
                speechAmplitude = speechAmplitude,
                batterySaver = prefs.batterySaverAnimations,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(top = 26.dp)
                    .size(210.dp)
                    .testTag("home_mishmish_robot"),
                onTap = {
                    val msg = tapGreetings.random()
                    greetingBubble = msg
                    robotAction = if (robotAction == RobotAction.LAUGHING) RobotAction.DANCING else RobotAction.LAUGHING
                    onSpeakGreeting(msg)
                },
            )

            // Floating greeting bubble
            if (greetingBubble != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DeepNavy.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                ) {
                    Text(
                        greetingBubble!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = ElectricCyan,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Animation Mood Strip
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    RobotAction.IDLE to tr("عادي", "Idle"),
                    RobotAction.DANCING to tr("رقص", "Dance"),
                    RobotAction.LAUGHING to tr("ضحك", "Laugh"),
                    RobotAction.THINKING to tr("تفكير", "Think"),
                    RobotAction.SLEEPING to tr("نوم", "Sleep"),
                ).forEach { (act, label) ->
                    AssistChip(
                        onClick = { robotAction = act },
                        label = { Text(label) },
                        modifier = Modifier.heightIn(min = 42.dp),
                    )
                }
            }

            // Primary Action Pair: Voice Chat + Floating Robot Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                        if (ok) onQuickVoiceToChat() else micPerm.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = DeepNavy),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .testTag("home_voice_button"),
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(tr("كلم مشمش", "Talk to Mishmish"), fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        if (!Settings.canDrawOverlays(context)) {
                            AssistantActions.openOverlayPermissionSettings(context)
                        } else {
                            onToggleOverlay()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (overlayRunning) CoralRed else VividPurple,
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .testTag("home_overlay_button"),
                ) {
                    Icon(Icons.Rounded.Layers, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (overlayRunning) tr("إخفاء العائم", "Hide Overlay") else tr("الروبوت العائم", "Float Robot"))
                }
            }

            // Status Cards Row: Prayer + Daily Missions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GlassCard(
                    glowColor = MintEmerald,
                    onClick = { onNavigate(AppDestination.Radio) },
                    modifier = Modifier.weight(1f),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Mosque, contentDescription = null, tint = MintEmerald, modifier = Modifier.size(18.dp))
                        Text(tr(prayer.nextPrayerNameAr, prayer.nextPrayerNameEn), style = MaterialTheme.typography.titleSmall, color = MintEmerald)
                    }
                    Text(prayer.nextPrayerTime, fontFamily = SpaceGroteskFontFamily, style = MaterialTheme.typography.titleLarge)
                    Text(prefs.prayerCityName, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                }
                GlassCard(
                    glowColor = WarmAmber,
                    onClick = { onNavigate(AppDestination.Games) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(tr("مهام اليوم", "Daily Missions"), style = MaterialTheme.typography.titleSmall, color = WarmAmber)
                    Text("$completedMissions/${missions.size.coerceAtLeast(4)}", fontFamily = SpaceGroteskFontFamily, style = MaterialTheme.typography.titleLarge)
                    Text(tr("العب وحقق XP", "Complete for XP"), style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                }
            }

            // Quick Launcher Grid (All 8 secondary destinations in 1 tap!)
            Text(tr("الأقسام الكاملة", "All Modules"), style = MaterialTheme.typography.titleMedium)
            val tiles = listOf(
                Triple(AppDestination.Chat, Icons.Rounded.ChatBubble, ElectricCyan),
                Triple(AppDestination.Games, Icons.Rounded.Casino, WarmAmber),
                Triple(AppDestination.Stories, Icons.Rounded.AutoStories, VividPurple),
                Triple(AppDestination.CartoonStudio, Icons.Rounded.MovieCreation, Color(0xFFFF6B9D)),
                Triple(AppDestination.Radio, Icons.Rounded.Radio, MintEmerald),
                Triple(AppDestination.MyRoom, Icons.Rounded.Chair, Color(0xFF38BDF8)),
                Triple(AppDestination.Library, Icons.Rounded.LibraryBooks, Color(0xFF818CF8)),
                Triple(AppDestination.Settings, Icons.Rounded.Settings, MutedSlate),
            )
            tiles.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { (dest, icon, accent) ->
                        ModuleTile(
                            title = tr(dest.titleAr, dest.titleEn),
                            icon = icon,
                            accent = accent,
                            modifier = Modifier.weight(1f).testTag("home_tile_${dest.route}"),
                            onClick = { onNavigate(dest) },
                        )
                    }
                }
            }

            // Personal Assistant Card: Open Apps, Web Search & Weather Config Status
            GlassCard(glowColor = ElectricCyan) {
                Text(tr("المساعد الشخصي السريع", "Quick Personal Assistant"), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(tr("ابحث على الويب...", "Search web...")) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        onClick = {
                            if (searchQuery.isNotBlank()) {
                                AssistantActions.openWebSearch(context, searchQuery.trim())
                                searchQuery = ""
                            }
                        },
                        shape = CircleShape,
                        color = ElectricCyan,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Search, contentDescription = tr("بحث", "Search"), tint = DeepNavy)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { showAppsDialog = true },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Rounded.Apps, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(tr("فتح تطبيق", "Open App"))
                    }
                    Button(
                        onClick = {
                            if (prefs.weatherApiUrl.isBlank()) onNavigate(AppDestination.Settings)
                            else onFetchWeather()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VividPurple),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Rounded.Cloud, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (prefs.weatherApiUrl.isBlank()) tr("إعداد الطقس", "Weather Config") else tr("الطقس الآن", "Live Weather"))
                    }
                }
                if (weatherResult != null) {
                    Text(weatherResult, style = MaterialTheme.typography.bodySmall, color = ElectricCyan, modifier = Modifier.padding(top = 6.dp))
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }

    if (showAppsDialog) {
        val apps = remember { AssistantActions.listLaunchableApps(context) }
        AlertDialog(
            onDismissRequest = { showAppsDialog = false },
            title = { Text(tr("اختار تطبيق لفتحه", "Launch Installed App")) },
            text = {
                Column(modifier = Modifier.height(280.dp).verticalScroll(rememberScrollState())) {
                    apps.forEach { app ->
                        TextButton(
                            onClick = {
                                showAppsDialog = false
                                confirmLaunchApp = app
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Text(app.label, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAppsDialog = false }) { Text(tr("إغلاق", "Close")) } },
        )
    }

    confirmLaunchApp?.let { app ->
        AlertDialog(
            onDismissRequest = { confirmLaunchApp = null },
            title = { Text(tr("تأكيد فتح التطبيق", "Confirm Launch")) },
            text = { Text(tr("تحب أفتح تطبيق «${app.label}»؟", "Open '${app.label}'?")) },
            confirmButton = {
                TextButton(onClick = {
                    AssistantActions.launchApp(context, app.packageName)
                    confirmLaunchApp = null
                }) { Text(tr("فتح", "Open")) }
            },
            dismissButton = { TextButton(onClick = { confirmLaunchApp = null }) { Text(tr("إلغاء", "Cancel")) } },
        )
    }
}

@Composable
private fun ModuleTile(
    title: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    GlassCard(glowColor = accent, onClick = onClick, modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Text(title, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1)
        }
    }
}
