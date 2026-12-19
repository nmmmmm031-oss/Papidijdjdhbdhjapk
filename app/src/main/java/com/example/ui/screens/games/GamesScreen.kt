package com.example.ui.screens.games

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.LocalIsArabic
import com.example.core.tr
import com.example.data.ai.QuizQuestionData
import com.example.data.local.AchievementEntity
import com.example.data.local.DailyMissionEntity
import com.example.data.local.UserPreferences
import com.example.domain.ludo.LudoBoardGeometry
import com.example.domain.ludo.LudoColor
import com.example.domain.ludo.LudoGameState
import com.example.ui.components.GlassCard
import com.example.ui.components.MishmishRobot
import com.example.ui.components.RobotAction
import com.example.ui.theme.CoralRed
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoBlueDark
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoGreenDark
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoRedDark
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.LudoYellowDark
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.VividPurple
import com.example.ui.theme.WarmAmber
import kotlin.math.hypot

@Composable
fun GamesScreen(
    prefs: UserPreferences,
    ludoState: LudoGameState,
    missions: List<DailyMissionEntity>,
    achievements: List<AchievementEntity>,
    quizQuestions: List<QuizQuestionData>,
    quizLoading: Boolean,
    quizError: String?,
    onRollDice: () -> Unit,
    onMoveToken: (Int) -> Unit,
    onRestartLudo: () -> Unit,
    onToggleExtraPlayers: (blue: Boolean, green: Boolean) -> Unit,
    onGenerateQuiz: (String) -> Unit,
    onQuizCompleted: (score: Int) -> Unit,
) {
    val isArabic = LocalIsArabic.current
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = ElevatedNavy,
            contentColor = ElectricCyan,
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(tr("ليدو برو", "Ludo Pro")) },
                icon = { Icon(Icons.Rounded.Casino, contentDescription = null) },
                modifier = Modifier.testTag("games_tab_ludo"),
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(tr("التحديات والمكافآت", "Challenges")) },
                icon = { Icon(Icons.Rounded.EmojiEvents, contentDescription = null) },
                modifier = Modifier.testTag("games_tab_challenges"),
            )
        }

        if (selectedTab == 0) {
            LudoProView(
                prefs = prefs,
                state = ludoState,
                isArabic = isArabic,
                onRollDice = onRollDice,
                onMoveToken = onMoveToken,
                onRestart = onRestartLudo,
                onToggleExtraPlayers = onToggleExtraPlayers,
            )
        } else {
            ChallengesView(
                prefs = prefs,
                missions = missions,
                achievements = achievements,
                quizQuestions = quizQuestions,
                quizLoading = quizLoading,
                quizError = quizError,
                onGenerateQuiz = onGenerateQuiz,
                onQuizCompleted = onQuizCompleted,
            )
        }
    }
}

@Composable
private fun LudoProView(
    prefs: UserPreferences,
    state: LudoGameState,
    isArabic: Boolean,
    onRollDice: () -> Unit,
    onMoveToken: (Int) -> Unit,
    onRestart: () -> Unit,
    onToggleExtraPlayers: (Boolean, Boolean) -> Unit,
) {
    val scroll = rememberScrollState()
    var diceSpinTarget by remember { mutableFloatStateOf(0f) }
    val diceAngle by animateFloatAsState(
        targetValue = diceSpinTarget,
        animationSpec = tween(durationMillis = 360),
        label = "diceSpin",
    )

    LaunchedEffect(state.diceValue, state.moveCount) {
        diceSpinTarget += 360f
    }

    val isHumanTurn = state.currentColor == LudoColor.YELLOW && state.winner == null
    val robotAction = when {
        state.winner == LudoColor.RED -> RobotAction.DANCING
        state.winner == LudoColor.YELLOW -> RobotAction.LAUGHING
        state.currentColor != LudoColor.YELLOW -> RobotAction.THINKING
        else -> RobotAction.IDLE
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Mishmish commentary strip
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ElevatedNavy,
            border = BorderStroke(1.dp, if (state.currentColor == LudoColor.RED) LudoRed.copy(alpha = 0.6f) else ElectricCyan.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MishmishRobot(
                    action = robotAction,
                    colorTheme = prefs.robotColor,
                    hat = prefs.robotHat,
                    outfit = prefs.robotOutfit,
                    glasses = prefs.robotGlasses,
                    batterySaver = prefs.batterySaverAnimations,
                    modifier = Modifier.size(54.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            tr(state.currentColor.labelAr, state.currentColor.labelEn),
                            style = MaterialTheme.typography.labelLarge,
                            color = ludoColor(state.currentColor),
                        )
                        Text("• PRO AI", style = MaterialTheme.typography.labelSmall, color = VividPurple)
                    }
                    Text(
                        if (isArabic) state.commentaryAr else state.commentaryEn,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Surface(
                    onClick = onRestart,
                    shape = CircleShape,
                    color = DeepNavy,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("ludo_restart_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Refresh, contentDescription = tr("إعادة اللعبة", "Restart"), tint = ElectricCyan)
                    }
                }
            }
        }

        // Original 15x15 Futuristic Ludo Board
        LudoBoardCanvas(
            state = state,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(18.dp))
                .testTag("ludo_board_canvas"),
            onTokenTapped = { id ->
                if (isHumanTurn && state.hasRolled && id in state.legalTokenIds) {
                    onMoveToken(id)
                }
            },
        )

        // Controls row: 3D-style animated Dice + Roll button + Move hint
        GlassCard(glowColor = if (isHumanTurn) LudoYellow else ElectricCyan) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Animated 3D-style Dice Box
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFFF8FAFC),
                    shadowElevation = 8.dp,
                    border = BorderStroke(2.5.dp, if (isHumanTurn) LudoYellow else ElectricCyan),
                    modifier = Modifier
                        .size(64.dp)
                        .rotate(diceAngle)
                        .clickable(enabled = isHumanTurn && !state.hasRolled) {
                            diceSpinTarget += 360f
                            onRollDice()
                        }
                        .testTag("ludo_dice_box"),
                ) {
                    DiceFaceCanvas(value = state.diceValue ?: 6)
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        when {
                            state.winner != null -> tr("انتهت المباراة!", "Match Finished!")
                            isHumanTurn && !state.hasRolled -> tr("دورك! ارمي الزهر", "Your turn! Roll dice")
                            isHumanTurn && state.hasRolled -> tr("اضغط على قطعة صفراء منوّرة", "Tap a glowing yellow token")
                            else -> tr("دور ${state.currentColor.labelAr}...", "${state.currentColor.labelEn} is playing...")
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isHumanTurn) LudoYellow else ElectricCyan,
                    )
                    Text(
                        tr("انتصاراتك: ${prefs.ludoWins} • حركات: ${state.moveCount}", "Wins: ${prefs.ludoWins} • Moves: ${state.moveCount}"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlate,
                    )
                }

                Button(
                    onClick = {
                        diceSpinTarget += 360f
                        onRollDice()
                    },
                    enabled = isHumanTurn && !state.hasRolled,
                    colors = ButtonDefaults.buttonColors(containerColor = LudoYellow, contentColor = DeepNavy),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("ludo_roll_button"),
                ) {
                    Text(tr("ارمي", "Roll"), fontWeight = FontWeight.Bold)
                }
            }
        }

        // Optional extra AI players (Green & Blue)
        GlassCard(glowColor = VividPurple) {
            Text(tr("اللاعبون الاختياريون", "Optional AI Players"), style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(tr("تفعيل اللاعب الأخضر (AI)", "Enable Green AI"), style = MaterialTheme.typography.bodySmall, color = LudoGreen)
                Switch(
                    checked = prefs.ludoGreenActive,
                    onCheckedChange = { onToggleExtraPlayers(prefs.ludoBlueActive, it) },
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(tr("تفعيل اللاعب الأزرق (AI)", "Enable Blue AI"), style = MaterialTheme.typography.bodySmall, color = LudoBlue)
                Switch(
                    checked = prefs.ludoBlueActive,
                    onCheckedChange = { onToggleExtraPlayers(it, prefs.ludoGreenActive) },
                )
            }
        }
        Spacer(Modifier.height(14.dp))
    }

    if (state.winner != null) {
        val youWon = state.winner == LudoColor.YELLOW
        AlertDialog(
            onDismissRequest = onRestart,
            icon = { Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = if (youWon) LudoYellow else LudoRed, modifier = Modifier.size(40.dp)) },
            title = {
                Text(if (youWon) tr("ألف مبروك يا بطل! كسبت!", "Champion! You won!") else tr("${state.winner.labelAr} كسب!", "${state.winner.labelEn} won!"))
            },
            text = {
                Text(
                    if (youWon) tr("أداء أسطوري ضد مشمش المحترف! +150 XP", "Incredible play against Mishmish Pro AI! +150 XP")
                    else tr("ماتش حماسى جداً! تحب تعيد؟", "What an intense match! Ready for a rematch?")
                )
            },
            confirmButton = {
                Button(onClick = onRestart) { Text(tr("ماتش جديد", "Rematch")) }
            },
        )
    }
}

@Composable
private fun LudoBoardCanvas(
    state: LudoGameState,
    modifier: Modifier = Modifier,
    onTokenTapped: (Int) -> Unit,
) {
    Box(
        modifier = modifier
            .pointerInput(state) {
                detectTapGestures { offset ->
                    val cell = size.width / 15f
                    val yellowLegal = state.tokens.filter {
                        it.color == LudoColor.YELLOW && it.id in state.legalTokenIds
                    }
                    val nearest = yellowLegal.minByOrNull { tok ->
                        val gp = LudoBoardGeometry.gridPosFor(tok)
                        val cx = (gp.col + 0.5f) * cell
                        val cy = (gp.row + 0.5f) * cell
                        hypot(offset.x - cx, offset.y - cy)
                    }
                    if (nearest != null) {
                        val gp = LudoBoardGeometry.gridPosFor(nearest)
                        val cx = (gp.col + 0.5f) * cell
                        val cy = (gp.row + 0.5f) * cell
                        if (hypot(offset.x - cx, offset.y - cy) <= cell * 1.45f) {
                            onTokenTapped(nearest.id)
                        }
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cell = size.width / 15f

            // Board dark navy frame
            drawRect(color = Color(0xFF0C152B))

            // 4 Yard Zones (6x6 each)
            drawYard(0, 0, cell, LudoRed, LudoRedDark)
            drawYard(0, 9, cell, LudoGreen, LudoGreenDark)
            drawYard(9, 0, cell, LudoYellow, LudoYellowDark)
            drawYard(9, 9, cell, LudoBlue, LudoBlueDark)

            // Main 52-track squares
            LudoBoardGeometry.mainTrack.forEachIndexed { idx, pos ->
                val isSafe = idx in LudoBoardGeometry.safeIndices
                val isStar = idx in LudoBoardGeometry.starIndices
                val fill = when (idx) {
                    0 -> LudoRed.copy(alpha = 0.65f)
                    13 -> LudoGreen.copy(alpha = 0.65f)
                    26 -> LudoBlue.copy(alpha = 0.65f)
                    39 -> LudoYellow.copy(alpha = 0.65f)
                    else -> if (isSafe) Color(0xFF1B2E52) else Color(0xFF121F3B)
                }
                val topLeft = Offset(pos.col * cell, pos.row * cell)
                drawRect(color = fill, topLeft = topLeft, size = Size(cell, cell))
                drawRect(color = Color(0xFF284170), topLeft = topLeft, size = Size(cell, cell), style = Stroke(width = 1.2f))
                if (isStar) {
                    drawCircle(
                        color = ElectricCyan.copy(alpha = 0.78f),
                        radius = cell * 0.24f,
                        center = Offset(topLeft.x + cell / 2f, topLeft.y + cell / 2f),
                        style = Stroke(width = 2.5f),
                    )
                    drawCircle(
                        color = ElectricCyan.copy(alpha = 0.35f),
                        radius = cell * 0.12f,
                        center = Offset(topLeft.x + cell / 2f, topLeft.y + cell / 2f),
                    )
                }
            }

            // Home Columns (colored paths)
            LudoColor.entries.forEach { color ->
                val tint = ludoColor(color)
                LudoBoardGeometry.homeColumn(color).take(5).forEach { pos ->
                    val topLeft = Offset(pos.col * cell, pos.row * cell)
                    drawRect(color = tint.copy(alpha = 0.55f), topLeft = topLeft, size = Size(cell, cell))
                    drawRect(color = tint.copy(alpha = 0.8f), topLeft = topLeft, size = Size(cell, cell), style = Stroke(1.2f))
                }
            }

            // Center 3x3 Home Triangle Sanctuary
            val cx = 7.5f * cell
            val cy = 7.5f * cell
            val left = 6f * cell
            val right = 9f * cell
            val top = 6f * cell
            val bottom = 9f * cell

            drawTriangle(Offset(left, top), Offset(left, bottom), Offset(cx, cy), LudoRed)
            drawTriangle(Offset(left, top), Offset(right, top), Offset(cx, cy), LudoGreen)
            drawTriangle(Offset(right, top), Offset(right, bottom), Offset(cx, cy), LudoBlue)
            drawTriangle(Offset(left, bottom), Offset(right, bottom), Offset(cx, cy), LudoYellow)
            drawCircle(Color(0xFF0A1228), radius = cell * 0.5f, center = Offset(cx, cy))
            drawCircle(ElectricCyan, radius = cell * 0.45f, center = Offset(cx, cy), style = Stroke(2.5f))

            // Draw tokens grouped slightly when sharing a tile
            val grouped = state.tokens.groupBy { LudoBoardGeometry.gridPosFor(it) }
            grouped.forEach { (pos, tokensHere) ->
                tokensHere.forEachIndexed { i, tok ->
                    val shift = if (tokensHere.size > 1) {
                        val angle = (i * 2 * Math.PI / tokensHere.size).toFloat()
                        Offset(kotlin.math.cos(angle) * cell * 0.16f, kotlin.math.sin(angle) * cell * 0.16f)
                    } else Offset.Zero
                    val center = Offset((pos.col + 0.5f) * cell, (pos.row + 0.5f) * cell) + shift
                    val isLegal = tok.color == state.currentColor && state.hasRolled && tok.id in state.legalTokenIds
                    val radius = cell * (if (tokensHere.size > 1) 0.30f else 0.36f)
                    val mainColor = ludoColor(tok.color)
                    val darkColor = ludoColorDark(tok.color)

                    if (isLegal) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.72f),
                            radius = radius * 1.38f,
                            center = center,
                            style = Stroke(width = 3.5f),
                        )
                    }
                    // Token shadow
                    drawCircle(Color.Black.copy(alpha = 0.42f), radius = radius, center = Offset(center.x, center.y + 2.5f))
                    // 3D glossy token sphere
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.85f), mainColor, darkColor),
                            center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
                            radius = radius * 1.3f,
                        ),
                        radius = radius,
                        center = center,
                    )
                    drawCircle(Color.White.copy(alpha = 0.85f), radius = radius * 0.32f, center = center)
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawYard(
    startRow: Int,
    startCol: Int,
    cell: Float,
    color: Color,
    dark: Color,
) {
    val tl = Offset(startCol * cell, startRow * cell)
    val sz = Size(6 * cell, 6 * cell)
    drawRect(brush = Brush.linearGradient(listOf(color.copy(alpha = 0.32f), dark.copy(alpha = 0.45f))), topLeft = tl, size = sz)
    drawRect(color = color.copy(alpha = 0.8f), topLeft = tl, size = sz, style = Stroke(2.5f))
    drawRoundRect(
        color = Color(0xFF0A142B),
        topLeft = Offset((startCol + 0.8f) * cell, (startRow + 0.8f) * cell),
        size = Size(4.4f * cell, 4.4f * cell),
        cornerRadius = CornerRadius(cell * 0.6f, cell * 0.6f),
    )
    val slots = listOf(0, 1, 2, 3)
    slots.forEach { i ->
        val r = startRow + 1 + if (i >= 2) 3 else 0
        val c = startCol + 1 + if (i % 2 == 1) 3 else 0
        drawCircle(
            color = color.copy(alpha = 0.32f),
            radius = cell * 0.56f,
            center = Offset((c + 0.5f) * cell, (r + 0.5f) * cell),
        )
        drawCircle(
            color = color,
            radius = cell * 0.56f,
            center = Offset((c + 0.5f) * cell, (r + 0.5f) * cell),
            style = Stroke(2f),
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTriangle(
    a: Offset,
    b: Offset,
    c: Offset,
    color: Color,
) {
    val p = Path().apply {
        moveTo(a.x, a.y)
        lineTo(b.x, b.y)
        lineTo(c.x, c.y)
        close()
    }
    drawPath(p, color = color.copy(alpha = 0.78f))
    drawPath(p, color = Color(0xFF050914), style = Stroke(1.5f))
}

@Composable
private fun DiceFaceCanvas(value: Int) {
    Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
        val pipColor = Color(0xFF0F172A)
        val r = size.minDimension * 0.11f
        val l = size.width * 0.2f
        val m = size.width * 0.5f
        val ri = size.width * 0.8f
        val t = size.height * 0.2f
        val b = size.height * 0.8f
        val midY = size.height * 0.5f

        val pips = when (value) {
            1 -> listOf(Offset(m, midY))
            2 -> listOf(Offset(l, t), Offset(ri, b))
            3 -> listOf(Offset(l, t), Offset(m, midY), Offset(ri, b))
            4 -> listOf(Offset(l, t), Offset(ri, t), Offset(l, b), Offset(ri, b))
            5 -> listOf(Offset(l, t), Offset(ri, t), Offset(m, midY), Offset(l, b), Offset(ri, b))
            else -> listOf(Offset(l, t), Offset(ri, t), Offset(l, midY), Offset(ri, midY), Offset(l, b), Offset(ri, b))
        }
        pips.forEach { drawCircle(pipColor, radius = r, center = it) }
    }
}

private fun ludoColor(c: LudoColor): Color = when (c) {
    LudoColor.RED -> LudoRed
    LudoColor.GREEN -> LudoGreen
    LudoColor.BLUE -> LudoBlue
    LudoColor.YELLOW -> LudoYellow
}

private fun ludoColorDark(c: LudoColor): Color = when (c) {
    LudoColor.RED -> LudoRedDark
    LudoColor.GREEN -> LudoGreenDark
    LudoColor.BLUE -> LudoBlueDark
    LudoColor.YELLOW -> LudoYellowDark
}

@Composable
private fun ChallengesView(
    prefs: UserPreferences,
    missions: List<DailyMissionEntity>,
    achievements: List<AchievementEntity>,
    quizQuestions: List<QuizQuestionData>,
    quizLoading: Boolean,
    quizError: String?,
    onGenerateQuiz: (String) -> Unit,
    onQuizCompleted: (Int) -> Unit,
) {
    var quizIdx by remember(quizQuestions) { mutableIntStateOf(0) }
    var score by remember(quizQuestions) { mutableIntStateOf(0) }
    var picked by remember(quizQuestions, quizIdx) { mutableStateOf<Int?>(null) }
    var finished by remember(quizQuestions) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Level & XP Progress Card
        GlassCard(glowColor = ElectricCyan) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text(tr("المستوى ${prefs.level}", "Level ${prefs.level}"), style = MaterialTheme.typography.headlineMedium, color = ElectricCyan)
                    Text(tr("خبرتك الكلية: ${prefs.xpTotal} XP", "Total XP: ${prefs.xpTotal}"), style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                }
                Text(
                    "${prefs.xpInCurrentLevel}/200 XP",
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 14.sp,
                    color = VividPurple,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { prefs.xpInCurrentLevel / 200f },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                color = ElectricCyan,
                trackColor = DeepNavy,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                tr("اجمع XP عشان تفتح طواقي وألبسة وستايلات أوضة جديدة (بدون أي أموال حقيقية).", "Earn XP to unlock new hats, outfits, and room themes (no gambling or real money)."),
                style = MaterialTheme.typography.labelSmall,
                color = MutedSlate,
            )
        }

        // Daily Missions
        GlassCard(glowColor = MintEmerald) {
            Text(tr("مهام اليوم", "Daily Missions"), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            missions.forEach { m ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (m.completed) MintEmerald else MutedSlate.copy(alpha = 0.4f),
                        )
                        Text(tr(m.titleAr, m.titleEn), style = MaterialTheme.typography.bodyMedium)
                    }
                    Text("+${m.xpReward} XP", color = WarmAmber, fontFamily = SpaceGroteskFontFamily, fontSize = 12.sp)
                }
            }
        }

        // AI Brain Quiz Challenge
        GlassCard(glowColor = VividPurple) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Psychology, contentDescription = null, tint = VividPurple)
                Text(tr("تحدي الذكاء مع مشمش", "AI Brain Quiz"), style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    tr("تاريخ مصر", "Egyptian History"),
                    tr("علوم وفضاء", "Science & Space"),
                    tr("معلومات عامة", "General Trivia"),
                ).forEach { topic ->
                    FilterChip(
                        selected = false,
                        onClick = { onGenerateQuiz(topic) },
                        label = { Text(topic) },
                        modifier = Modifier.heightIn(min = 42.dp),
                    )
                }
            }

            if (quizLoading) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = ElectricCyan)
                    Text(tr("بجهزلك الأسئلة...", "Generating quiz..."), color = ElectricCyan)
                }
            } else if (!quizError.isNullOrBlank()) {
                Text(quizError, color = CoralRed, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
            } else if (quizQuestions.isNotEmpty() && !finished) {
                val q = quizQuestions[quizIdx]
                Spacer(Modifier.height(10.dp))
                Text("${quizIdx + 1}/${quizQuestions.size} • ${q.question}", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                q.options.forEachIndexed { idx, opt ->
                    val isPicked = picked == idx
                    val isCorrect = idx == q.correctIndex
                    val borderColor = when {
                        picked == null -> ElectricCyan.copy(alpha = 0.35f)
                        isCorrect -> MintEmerald
                        isPicked -> CoralRed
                        else -> MutedSlate.copy(alpha = 0.2f)
                    }
                    Surface(
                        onClick = {
                            if (picked == null) {
                                picked = idx
                                if (isCorrect) score += 1
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = DeepNavy,
                        border = BorderStroke(1.5.dp, borderColor),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).heightIn(min = 48.dp),
                    ) {
                        Box(modifier = Modifier.padding(12.dp), contentAlignment = Alignment.CenterStart) {
                            Text(opt, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                if (picked != null) {
                    Text(q.explanation, style = MaterialTheme.typography.bodySmall, color = ElectricCyan, modifier = Modifier.padding(top = 6.dp))
                    TextButton(onClick = {
                        if (quizIdx + 1 < quizQuestions.size) {
                            quizIdx += 1
                            picked = null
                        } else {
                            finished = true
                            onQuizCompleted(score)
                        }
                    }) {
                        Text(if (quizIdx + 1 < quizQuestions.size) tr("السؤال التالي", "Next Question") else tr("شوف نتيجتك", "See Score"))
                    }
                }
            } else if (finished) {
                Text(
                    tr("أحسنت! نتيجتك $score من ${quizQuestions.size} (+${score * 20} XP)", "Awesome! Score: $score/${quizQuestions.size} (+${score * 20} XP)"),
                    color = MintEmerald,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }

        // Achievements List
        GlassCard(glowColor = WarmAmber) {
            Text(tr("الإنجازات", "Achievements"), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            achievements.forEach { a ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        if (a.unlocked) Icons.Rounded.EmojiEvents else Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = if (a.unlocked) WarmAmber else MutedSlate.copy(alpha = 0.4f),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr(a.titleAr, a.titleEn), style = MaterialTheme.typography.titleSmall, color = if (a.unlocked) Color.White else MutedSlate)
                        Text(tr(a.descriptionAr, a.descriptionEn), style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                    }
                    Text("+${a.xpReward}", color = if (a.unlocked) MintEmerald else MutedSlate, fontFamily = SpaceGroteskFontFamily)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
    }
}
