package com.example.ui.screens.radio

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.tr
import com.example.data.local.FavoriteAudioEntity
import com.example.data.local.UserPreferences
import com.example.domain.PrayerTimeCalculator
import com.example.service.RadioPlaybackState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CoralRed
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.VividPurple
import com.example.ui.theme.WarmAmber
import com.google.android.gms.location.LocationServices

@Composable
fun RadioScreen(
    prefs: UserPreferences,
    playback: RadioPlaybackState,
    audioLibrary: List<FavoriteAudioEntity>,
    onAddAudio: (title: String, uri: String, category: String, isStream: Boolean) -> Unit,
    onDeleteAudio: (FavoriteAudioEntity) -> Unit,
    onPlayAudio: (title: String, uri: String) -> Unit,
    onTogglePause: () -> Unit,
    onStop: () -> Unit,
    onSeek: (Int) -> Unit,
    onVolume: (Float) -> Unit,
    onSetCity: (String, Double, Double) -> Unit,
    onSetMethod: (String) -> Unit,
    onTogglePrayerReminders: (Boolean) -> Unit,
    onSetAdhanUri: (String) -> Unit,
) {
    val context = LocalContext.current
    var showStreamDialog by remember { mutableStateOf(false) }

    val prayerSchedule = remember(prefs.prayerLat, prefs.prayerLng, prefs.prayerMethod) {
        PrayerTimeCalculator.calculateToday(prefs.prayerLat, prefs.prayerLng, prefs.prayerMethod)
    }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val label = uri.lastPathSegment?.substringAfterLast("/") ?: "ملف صوتي"
            onAddAudio(label, uri.toString(), "قرآن", false)
        }
    }

    val adhanPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            onSetAdhanUri(uri.toString())
        }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            runCatching {
                val client = LocationServices.getFusedLocationProviderClient(context)
                client.lastLocation.addOnSuccessListener { loc ->
                    if (loc != null) {
                        onSetCity("موقعي الحالي", loc.latitude, loc.longitude)
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SectionHeader(
            title = tr("راديو مشمش ومواقيت الصلاة", "Mishmish Radio & Prayer"),
            subtitle = tr("اختر تلاوات أو صوتيات مصرح لك بها + حساب فلكي محلي", "Pick authorized Quran/audio files + on-device prayer math"),
        )

        // Now Playing Card
        GlassCard(glowColor = ElectricCyan) {
            Text(
                if (playback.title.isNotBlank()) playback.title else tr("لا يوجد ملف قيد التشغيل", "Nothing playing"),
                style = MaterialTheme.typography.titleMedium,
                color = ElectricCyan,
            )
            if (playback.error != null) {
                Text(playback.error, color = CoralRed, style = MaterialTheme.typography.bodySmall)
            }
            if (playback.durationMs > 0) {
                Slider(
                    value = playback.positionMs.toFloat().coerceIn(0f, playback.durationMs.toFloat()),
                    onValueChange = { onSeek(it.toInt()) },
                    valueRange = 0f..playback.durationMs.toFloat(),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                IconButton(onClick = onTogglePause, modifier = Modifier.size(52.dp).testTag("radio_play_pause")) {
                    Icon(
                        if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = tr("تشغيل/إيقاف", "Play/Pause"),
                        tint = ElectricCyan,
                        modifier = Modifier.size(32.dp),
                    )
                }
                IconButton(onClick = onStop, modifier = Modifier.size(52.dp)) {
                    Icon(Icons.Rounded.Stop, contentDescription = tr("إيقاف", "Stop"), tint = CoralRed, modifier = Modifier.size(30.dp))
                }
                Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = MutedSlate)
                Slider(
                    value = playback.volume,
                    onValueChange = onVolume,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { audioPicker.launch(arrayOf("audio/*")) },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = DeepNavy),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("radio_pick_file"),
                ) {
                    Icon(Icons.Rounded.AudioFile, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(tr("اختيار ملف صوتي", "Pick Audio"))
                }
                OutlinedButton(
                    onClick = { showStreamDialog = true },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Rounded.AddLink, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(tr("رابط بث", "Stream URL"))
                }
            }
        }

        // Saved / Favorite Audio Library
        GlassCard(glowColor = VividPurple) {
            Text(tr("المفضلة والتلاوات المضافة (${audioLibrary.size})", "Favorite Audio (${audioLibrary.size})"), style = MaterialTheme.typography.titleMedium)
            if (audioLibrary.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.Favorite,
                    title = tr("أضف تلاوتك المفضلة", "Add your favorite audio"),
                    subtitle = tr("اختر ملف قرآن أو أذان من جهازك أو أضف رابط بث موثوق.", "Pick an authorized audio file from device or add a stream URL."),
                )
            } else {
                audioLibrary.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { onPlayAudio(item.title, item.sourceUri) }) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = tr("تشغيل", "Play"), tint = MintEmerald)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall)
                            Text(item.category, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                        }
                        IconButton(onClick = { onDeleteAudio(item) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = tr("حذف", "Delete"), tint = CoralRed)
                        }
                    }
                }
            }
        }

        // Prayer Times Section (On-device Astronomical Math)
        GlassCard(glowColor = MintEmerald) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Mosque, contentDescription = null, tint = MintEmerald)
                    Text(tr("مواقيت الصلاة • ${prefs.prayerCityName}", "Prayer Times • ${prefs.prayerCityName}"), style = MaterialTheme.typography.titleMedium)
                }
                IconButton(onClick = {
                    val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    if (ok) {
                        LocationServices.getFusedLocationProviderClient(context).lastLocation.addOnSuccessListener { loc ->
                            if (loc != null) onSetCity("موقعي الحالي", loc.latitude, loc.longitude)
                        }
                    } else {
                        locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    }
                }) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = tr("موقعي", "Use Location"), tint = ElectricCyan)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MintEmerald.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, MintEmerald.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(tr("الصلاة القادمة: ${prayerSchedule.nextPrayerNameAr}", "Next: ${prayerSchedule.nextPrayerNameEn}"), color = MintEmerald, style = MaterialTheme.typography.titleSmall)
                    Text(prayerSchedule.nextPrayerTime, fontFamily = SpaceGroteskFontFamily, color = Color.White, style = MaterialTheme.typography.titleMedium)
                }
            }

            listOf(
                tr("الفجر", "Fajr") to prayerSchedule.fajr,
                tr("الشروق", "Sunrise") to prayerSchedule.sunrise,
                tr("الظهر", "Dhuhr") to prayerSchedule.dhuhr,
                tr("العصر", "Asr") to prayerSchedule.asr,
                tr("المغرب", "Maghrib") to prayerSchedule.maghrib,
                tr("العشاء", "Isha") to prayerSchedule.isha,
            ).forEach { (name, time) ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(name, style = MaterialTheme.typography.bodyMedium)
                    Text(time, fontFamily = SpaceGroteskFontFamily, color = ElectricCyan)
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(tr("اختار المدينة", "Select City"), style = MaterialTheme.typography.labelLarge, color = MutedSlate)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrayerTimeCalculator.presetCities.forEach { c ->
                    FilterChip(
                        selected = prefs.prayerCityName == c.nameAr,
                        onClick = { onSetCity(c.nameAr, c.lat, c.lng) },
                        label = { Text(tr(c.nameAr, c.nameEn)) },
                        modifier = Modifier.heightIn(min = 42.dp),
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(tr("طريقة الحساب", "Calculation Method"), style = MaterialTheme.typography.labelLarge, color = MutedSlate)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrayerTimeCalculator.methods.forEach { (id, labels) ->
                    FilterChip(
                        selected = prefs.prayerMethod == id,
                        onClick = { onSetMethod(id) },
                        label = { Text(tr(labels.first, labels.second)) },
                        modifier = Modifier.heightIn(min = 42.dp),
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(tr("تنبيهات الصلاة اليومية", "Daily Prayer Reminders"))
                Switch(checked = prefs.prayerRemindersEnabled, onCheckedChange = onTogglePrayerReminders)
            }
            OutlinedButton(
                onClick = { adhanPicker.launch(arrayOf("audio/*")) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
            ) {
                Text(
                    if (prefs.adhanAudioUri.isBlank()) tr("اختيار ملف أذان مصرح به (اختياري)", "Pick authorized adhan audio (optional)")
                    else tr("تم تعيين ملف الأذان ✓", "Adhan audio selected ✓")
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(tr(prayerSchedule.methodNoteAr, prayerSchedule.methodNoteEn), style = MaterialTheme.typography.labelSmall, color = WarmAmber)
        }
        Spacer(Modifier.height(14.dp))
    }

    if (showStreamDialog) {
        var name by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showStreamDialog = false },
            title = { Text(tr("إضافة رابط بث مصرح به", "Add Authorized Stream URL")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(tr("الاسم", "Title")) })
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("https://...") })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (url.startsWith("https://")) {
                        onAddAudio(name.ifBlank { "Stream" }, url.trim(), "بث", true)
                        showStreamDialog = false
                    }
                }) { Text(tr("إضافة", "Add")) }
            },
            dismissButton = { TextButton(onClick = { showStreamDialog = false }) { Text(tr("إلغاء", "Cancel")) } },
        )
    }
}
