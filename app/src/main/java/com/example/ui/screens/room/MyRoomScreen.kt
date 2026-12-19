package com.example.ui.screens.room

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.tr
import com.example.data.local.RobotColorTheme
import com.example.data.local.RobotHat
import com.example.data.local.RobotOutfit
import com.example.data.local.RoomTheme
import com.example.data.local.UserPreferences
import com.example.ui.components.GlassCard
import com.example.ui.components.MishmishRobot
import com.example.ui.components.RobotAction
import com.example.ui.components.SectionHeader
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.VividPurple
import com.example.ui.theme.WarmAmber
import kotlinx.coroutines.delay

@Composable
fun MyRoomScreen(
    prefs: UserPreferences,
    onToggleNight: (Boolean) -> Unit,
    onToggleLamp: (Boolean) -> Unit,
    onTogglePlant: (Boolean) -> Unit,
    onToggleSpeaker: (Boolean) -> Unit,
    onSelectColor: (RobotColorTheme) -> Unit,
    onSelectHat: (RobotHat) -> Unit,
    onSelectOutfit: (RobotOutfit) -> Unit,
    onToggleGlasses: (Boolean) -> Unit,
    onSelectRoomTheme: (RoomTheme) -> Unit,
    onSpeakReaction: (String) -> Unit,
) {
    var targetXFraction by remember { mutableFloatStateOf(0.5f) }
    var targetYFraction by remember { mutableFloatStateOf(0.70f) }
    var robotAction by remember { mutableStateOf(RobotAction.IDLE) }
    var roomTip by remember { mutableStateOf<String?>(null) }
    val walkingMsg = tr("بحب أوضتي دي أوي! دوس في أي مكان وأنا همشي ليه", "I love my room! Tap anywhere on the floor and I'll walk there")

    LaunchedEffect(targetXFraction, targetYFraction) {
        if (robotAction == RobotAction.WALKING) {
            delay(850)
            robotAction = RobotAction.IDLE
        }
    }

    val scroll = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SectionHeader(
            title = tr("أوضة مشمش الافتراضية", "Mishmish's Virtual Room"),
            subtitle = tr("مستوى ${prefs.level} • ${prefs.xpTotal} XP • دوس على الأرض عشان يتحرك", "Level ${prefs.level} • ${prefs.xpTotal} XP • Tap floor to move"),
            trailing = {
                Surface(
                    onClick = { onToggleNight(!prefs.roomIsNight) },
                    shape = CircleShape,
                    color = if (prefs.roomIsNight) Color(0xFF1E1B4B) else Color(0xFF78350F),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("room_day_night_toggle"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (prefs.roomIsNight) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            contentDescription = tr("وضع الليل والنهار", "Day/Night mode"),
                            tint = if (prefs.roomIsNight) ElectricCyan else WarmAmber,
                        )
                    }
                }
            },
        )

        // Interactive 3D-style room stage
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .clip(RoundedCornerShape(26.dp))
                .border(1.5.dp, ElectricCyan.copy(alpha = 0.45f), RoundedCornerShape(26.dp))
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        targetXFraction = (offset.x / size.width).coerceIn(0.18f, 0.82f)
                        targetYFraction = (offset.y / size.height).coerceIn(0.55f, 0.82f)
                        robotAction = RobotAction.WALKING
                    }
                }
                .testTag("interactive_room_stage"),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_room_backdrop),
                contentDescription = tr("خلفية أوضة مشمش", "Mishmish room backdrop"),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )

            // Day / Night + Room theme tint overlay
            val themeTint = when (prefs.roomTheme) {
                RoomTheme.CAIRO_NIGHT -> if (prefs.roomIsNight) DeepNavy.copy(alpha = 0.25f) else Color(0xFFFDE68A).copy(alpha = 0.20f)
                RoomTheme.NEON_LAB -> Color(0xFF06B6D4).copy(alpha = if (prefs.roomIsNight) 0.26f else 0.14f)
                RoomTheme.COSY_LOUNGE -> Color(0xFFA855F7).copy(alpha = if (prefs.roomIsNight) 0.22f else 0.12f)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(themeTint),
            )

            val lampOnMsg = tr("نورت الأوضة! الجو بقى رايق", "Lights on! So cozy")
            val lampOffMsg = tr("خففت الإضاءة عشان نرتاح", "Dimmed the lamp for chill vibes")
            val plantMsg = tr("الزرعة بتشكرك! الهواء هنا نضيف", "The plant says thanks! Fresh vibes")
            val speakerMsg = tr("شغلتلك أحلى مزيكا! يلا نرقص!", "Beats on! Let's dance!")

            // Lamp glow interactive object
            if (prefs.roomLampOn) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(18.dp)
                        .size(72.dp)
                        .background(
                            Brush.radialGradient(listOf(WarmAmber.copy(alpha = 0.55f), Color.Transparent))
                        ),
                )
            }
            Surface(
                onClick = {
                    val nextOn = !prefs.roomLampOn
                    onToggleLamp(nextOn)
                    val msg = if (nextOn) lampOnMsg else lampOffMsg
                    roomTip = msg
                    onSpeakReaction(msg)
                },
                shape = CircleShape,
                color = if (prefs.roomLampOn) WarmAmber.copy(alpha = 0.85f) else DeepNavy.copy(alpha = 0.7f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .size(48.dp)
                    .testTag("room_lamp_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Lightbulb, contentDescription = tr("الأباجورة", "Lamp"), tint = if (prefs.roomLampOn) DeepNavy else MutedSlate)
                }
            }

            // Plant interactive object
            if (prefs.roomPlantVisible) {
                Surface(
                    onClick = {
                        robotAction = RobotAction.LAUGHING
                        roomTip = plantMsg
                        onSpeakReaction(plantMsg)
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = DeepNavy.copy(alpha = 0.65f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                        .size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.LocalFlorist, contentDescription = tr("نبتة", "Plant"), tint = MintEmerald)
                    }
                }
            }

            // Speaker interactive object
            if (prefs.roomSpeakerVisible) {
                Surface(
                    onClick = {
                        robotAction = RobotAction.DANCING
                        roomTip = speakerMsg
                        onSpeakReaction(speakerMsg)
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = DeepNavy.copy(alpha = 0.65f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                        .size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Speaker, contentDescription = tr("سماعة", "Speaker"), tint = VividPurple)
                    }
                }
            }

            // Walking animated Mishmish character
            val density = LocalDensity.current
            val robotSize = 112.dp
            val rawX = with(density) { (constraints.maxWidth * targetXFraction).toDp() } - robotSize / 2
            val rawY = with(density) { (constraints.maxHeight * targetYFraction).toDp() } - robotSize * 0.78f
            val animX by animateDpAsState(
                targetValue = rawX,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 90f),
                label = "robotX",
            )
            val animY by animateDpAsState(
                targetValue = rawY,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 90f),
                label = "robotY",
            )
            MishmishRobot(
                action = robotAction,
                colorTheme = prefs.robotColor,
                hat = prefs.robotHat,
                outfit = prefs.robotOutfit,
                glasses = prefs.robotGlasses,
                batterySaver = prefs.batterySaverAnimations,
                modifier = Modifier
                    .offset(x = animX, y = animY)
                    .size(robotSize),
                onTap = {
                    robotAction = if (robotAction == RobotAction.LAUGHING) RobotAction.DANCING else RobotAction.LAUGHING
                    roomTip = walkingMsg
                    onSpeakReaction(walkingMsg)
                },
            )
        }

        if (roomTip != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ElectricCyan.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = roomTip!!,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ElectricCyan,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        // Room Decor Toggles
        GlassCard(glowColor = ElectricCyan) {
            Text(tr("عناصر الأوضة", "Room Decor"), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.LocalFlorist, contentDescription = null, tint = MintEmerald)
                    Text(tr("الزرعة الخضراء", "Green Plant"))
                }
                Switch(checked = prefs.roomPlantVisible, onCheckedChange = onTogglePlant)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = VividPurple)
                    Text(tr("السماعة الموسيقية", "Neon Speaker"))
                }
                Switch(checked = prefs.roomSpeakerVisible, onCheckedChange = onToggleSpeaker)
            }
            Spacer(Modifier.height(6.dp))
            Text(tr("ستايل الأوضة", "Room Theme"), style = MaterialTheme.typography.labelLarge, color = MutedSlate)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RoomTheme.entries.forEach { t ->
                    val unlocked = prefs.level >= t.minLevel
                    FilterChip(
                        selected = prefs.roomTheme == t,
                        onClick = { if (unlocked) onSelectRoomTheme(t) },
                        label = {
                            Text(
                                if (unlocked) tr(t.nameAr, t.nameEn)
                                else "${tr(t.nameAr, t.nameEn)} (Lv ${t.minLevel})"
                            )
                        },
                        leadingIcon = if (!unlocked) {
                            { Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
        }

        // Robot Appearance Customization
        GlassCard(glowColor = VividPurple) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = VividPurple)
                Text(tr("تخصيص شكل مشمش", "Customize Mishmish"), style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(10.dp))
            Text(tr("اللون", "Armor Color"), style = MaterialTheme.typography.labelLarge, color = MutedSlate)
            Row(
                modifier = Modifier
                    .padding(vertical = 8.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                RobotColorTheme.entries.forEach { c ->
                    val selected = prefs.robotColor == c
                    Surface(
                        onClick = { onSelectColor(c) },
                        shape = RoundedCornerShape(14.dp),
                        color = Color(c.hexBody),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) Color(c.hexGlow) else Color.White.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(14.dp),
                            ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(Modifier.size(12.dp).background(Color(c.hexGlow), CircleShape))
                            Text(tr(c.nameAr, c.nameEn), color = Color.White, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(tr("الطاقية والإكسسوارات", "Hat & Headgear"), style = MaterialTheme.typography.labelLarge, color = MutedSlate)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RobotHat.entries.forEach { h ->
                    val unlocked = prefs.level >= h.minLevel
                    FilterChip(
                        selected = prefs.robotHat == h,
                        onClick = { if (unlocked) onSelectHat(h) },
                        label = { Text(if (unlocked) tr(h.nameAr, h.nameEn) else "${tr(h.nameAr, h.nameEn)} Lv${h.minLevel}") },
                        leadingIcon = if (!unlocked) {
                            { Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(tr("اللبس", "Outfit"), style = MaterialTheme.typography.labelLarge, color = MutedSlate)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RobotOutfit.entries.forEach { o ->
                    val unlocked = prefs.level >= o.minLevel
                    FilterChip(
                        selected = prefs.robotOutfit == o,
                        onClick = { if (unlocked) onSelectOutfit(o) },
                        label = { Text(if (unlocked) tr(o.nameAr, o.nameEn) else "${tr(o.nameAr, o.nameEn)} Lv${o.minLevel}") },
                        leadingIcon = if (!unlocked) {
                            { Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Visibility, contentDescription = null, tint = WarmAmber)
                    Text(tr("نضارة مشمش الذكية", "Smart Glasses"))
                }
                Switch(checked = prefs.robotGlasses, onCheckedChange = onToggleGlasses)
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
