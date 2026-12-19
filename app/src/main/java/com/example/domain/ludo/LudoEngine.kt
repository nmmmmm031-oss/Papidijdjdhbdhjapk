package com.example.domain.ludo

import kotlin.random.Random

enum class LudoColor(val startTrackIndex: Int, val labelAr: String, val labelEn: String) {
    RED(0, "مشمش (أحمر)", "Mishmish (Red)"),
    GREEN(13, "أخضر AI", "Green AI"),
    BLUE(26, "أزرق AI", "Blue AI"),
    YELLOW(39, "أنت (أصفر)", "You (Yellow)"),
}

data class GridPos(val row: Int, val col: Int)

data class LudoToken(
    val color: LudoColor,
    val id: Int, // 0..3
    val progress: Int = -1, // -1 yard, 0..50 main track, 51..55 home column, 56 home finished
) {
    val isInYard: Boolean get() = progress == -1
    val isFinished: Boolean get() = progress == 56
    val isOnMainTrack: Boolean get() = progress in 0..50

    fun globalTrackIndex(): Int? = if (isOnMainTrack) (color.startTrackIndex + progress) % 52 else null
}

data class LudoGameState(
    val tokens: List<LudoToken>,
    val activePlayers: List<LudoColor>,
    val currentTurnIndex: Int = 0,
    val diceValue: Int? = null,
    val hasRolled: Boolean = false,
    val consecutiveSixes: Int = 0,
    val legalTokenIds: List<Int> = emptyList(),
    val winner: LudoColor? = null,
    val commentaryAr: String = "يلا بينا يا بطل! دورك ترمي الزهر",
    val commentaryEn: String = "Let's go champion! Roll the dice!",
    val moveCount: Int = 0,
    val capturesByRed: Int = 0,
    val capturesByYellow: Int = 0,
) {
    val currentColor: LudoColor get() = activePlayers[currentTurnIndex]
}

data class AiDecision(
    val tokenId: Int,
    val score: Int,
    val commentAr: String,
    val commentEn: String,
)

object LudoBoardGeometry {
    // Exact 52-square clockwise Ludo main track on a 15x15 grid
    val mainTrack: List<GridPos> = listOf(
        // 0..4 (Red start going right)
        GridPos(6, 1), GridPos(6, 2), GridPos(6, 3), GridPos(6, 4), GridPos(6, 5),
        // 5..10 (up left edge of top arm)
        GridPos(5, 6), GridPos(4, 6), GridPos(3, 6), GridPos(2, 6), GridPos(1, 6), GridPos(0, 6),
        // 11 (top center)
        GridPos(0, 7),
        // 12..17 (down right edge of top arm; Green start = 13)
        GridPos(0, 8), GridPos(1, 8), GridPos(2, 8), GridPos(3, 8), GridPos(4, 8), GridPos(5, 8),
        // 18..23 (right along top edge of right arm)
        GridPos(6, 9), GridPos(6, 10), GridPos(6, 11), GridPos(6, 12), GridPos(6, 13), GridPos(6, 14),
        // 24 (right center)
        GridPos(7, 14),
        // 25..30 (left along bottom edge of right arm; Blue start = 26)
        GridPos(8, 14), GridPos(8, 13), GridPos(8, 12), GridPos(8, 11), GridPos(8, 10), GridPos(8, 9),
        // 31..36 (down right edge of bottom arm)
        GridPos(9, 8), GridPos(10, 8), GridPos(11, 8), GridPos(12, 8), GridPos(13, 8), GridPos(14, 8),
        // 37 (bottom center)
        GridPos(14, 7),
        // 38..43 (up left edge of bottom arm; Yellow start = 39)
        GridPos(14, 6), GridPos(13, 6), GridPos(12, 6), GridPos(11, 6), GridPos(10, 6), GridPos(9, 6),
        // 44..49 (left along bottom edge of left arm)
        GridPos(8, 5), GridPos(8, 4), GridPos(8, 3), GridPos(8, 2), GridPos(8, 1), GridPos(8, 0),
        // 50..51 (left center & corner closing loop back to 0)
        GridPos(7, 0), GridPos(6, 0),
    )

    val safeIndices: Set<Int> = setOf(0, 8, 13, 21, 26, 34, 39, 47)
    val starIndices: Set<Int> = setOf(8, 21, 34, 47)

    fun homeColumn(color: LudoColor): List<GridPos> = when (color) {
        LudoColor.RED -> listOf(GridPos(7, 1), GridPos(7, 2), GridPos(7, 3), GridPos(7, 4), GridPos(7, 5), GridPos(7, 6))
        LudoColor.GREEN -> listOf(GridPos(1, 7), GridPos(2, 7), GridPos(3, 7), GridPos(4, 7), GridPos(5, 7), GridPos(6, 7))
        LudoColor.BLUE -> listOf(GridPos(7, 13), GridPos(7, 12), GridPos(7, 11), GridPos(7, 10), GridPos(7, 9), GridPos(7, 8))
        LudoColor.YELLOW -> listOf(GridPos(13, 7), GridPos(12, 7), GridPos(11, 7), GridPos(10, 7), GridPos(9, 7), GridPos(8, 7))
    }

    fun yardSlot(color: LudoColor, tokenId: Int): GridPos {
        val baseRow = when (color) {
            LudoColor.RED, LudoColor.GREEN -> 1
            LudoColor.YELLOW, LudoColor.BLUE -> 10
        }
        val baseCol = when (color) {
            LudoColor.RED, LudoColor.YELLOW -> 1
            LudoColor.GREEN, LudoColor.BLUE -> 10
        }
        val dr = if (tokenId >= 2) 3 else 0
        val dc = if (tokenId % 2 == 1) 3 else 0
        return GridPos(baseRow + dr, baseCol + dc)
    }

    fun gridPosFor(token: LudoToken): GridPos {
        return when {
            token.isInYard -> yardSlot(token.color, token.id)
            token.progress in 0..50 -> mainTrack[(token.color.startTrackIndex + token.progress) % 52]
            else -> {
                val homeIdx = (token.progress - 51).coerceIn(0, 5)
                homeColumn(token.color)[homeIdx]
            }
        }
    }
}

object LudoEngine {
    const val FINISH_PROGRESS = 56
    const val LAST_TRACK_PROGRESS = 50

    fun newGame(includeBlue: Boolean = false, includeGreen: Boolean = false): LudoGameState {
        val players = buildList {
            add(LudoColor.YELLOW)
            add(LudoColor.RED)
            if (includeGreen) add(LudoColor.GREEN)
            if (includeBlue) add(LudoColor.BLUE)
        }
        val tokens = players.flatMap { c -> (0..3).map { id -> LudoToken(c, id, -1) } }
        return LudoGameState(
            tokens = tokens,
            activePlayers = players,
            currentTurnIndex = 0, // Human Yellow starts!
        )
    }

    fun legalMoves(state: LudoGameState, color: LudoColor, dice: Int): List<Int> {
        return state.tokens
            .filter { it.color == color && canMove(it, dice) }
            .map { it.id }
    }

    fun canMove(token: LudoToken, dice: Int): Boolean {
        if (token.isFinished) return false
        if (token.isInYard) return dice == 6
        return token.progress + dice <= FINISH_PROGRESS
    }

    fun applyRoll(state: LudoGameState, rolledDice: Int? = null, random: Random = Random.Default): LudoGameState {
        if (state.winner != null || state.hasRolled) return state
        val dice = rolledDice ?: random.nextInt(1, 7)
        val newSixes = if (dice == 6) state.consecutiveSixes + 1 else 0

        // Standard rule: 3 consecutive 6s forfeits turn
        if (newSixes >= 3) {
            val nextIdx = (state.currentTurnIndex + 1) % state.activePlayers.size
            return state.copy(
                diceValue = dice,
                hasRolled = false,
                consecutiveSixes = 0,
                currentTurnIndex = nextIdx,
                legalTokenIds = emptyList(),
                commentaryAr = "تلات ستات ورا بعض! قانون الليدو بيقول الدور يروح لغيرك",
                commentaryEn = "Three sixes in a row! Turn passes by standard rules.",
            )
        }

        val legal = legalMoves(state, state.currentColor, dice)
        if (legal.isEmpty()) {
            val nextIdx = (state.currentTurnIndex + 1) % state.activePlayers.size
            val nextColor = state.activePlayers[nextIdx]
            return state.copy(
                diceValue = dice,
                hasRolled = false,
                consecutiveSixes = 0,
                currentTurnIndex = nextIdx,
                legalTokenIds = emptyList(),
                commentaryAr = if (state.currentColor == LudoColor.RED) {
                    "حظي وحش المرة دي، جبت $dice ومفيش حركة! دورك يا بطل"
                } else {
                    "جبت $dice بس مفيش قطعة تتحرك، دلوقتي دور ${nextColor.labelAr}"
                },
                commentaryEn = "Rolled $dice with no legal moves. Turn passes to ${nextColor.labelEn}.",
            )
        }

        val commentAr = when {
            state.currentColor == LudoColor.YELLOW && dice == 6 -> "يا سلاااام! 6 يا معلم، اختار قطعتك"
            state.currentColor == LudoColor.YELLOW -> "جبت $dice، اختار القطعة اللي عايز تحركها"
            dice == 6 -> "أنا جبت 6! استعد للحركة الاحترافية"
            else -> "مشمش جاب $dice... بدرس البورد"
        }
        val commentEn = if (dice == 6) "Rolled a 6! Pick your strategic move." else "Rolled $dice. Choose a highlighted token."

        return state.copy(
            diceValue = dice,
            hasRolled = true,
            consecutiveSixes = newSixes,
            legalTokenIds = legal,
            commentaryAr = commentAr,
            commentaryEn = commentEn,
        )
    }

    fun applyMove(
        state: LudoGameState,
        tokenId: Int,
        customCommentAr: String? = null,
        customCommentEn: String? = null,
    ): LudoGameState {
        val dice = state.diceValue ?: return state
        if (state.winner != null || !state.hasRolled || tokenId !in state.legalTokenIds) return state
        val moverColor = state.currentColor

        val updatedTokens = state.tokens.toMutableList()
        val moverIdx = updatedTokens.indexOfFirst { it.color == moverColor && it.id == tokenId }
        val token = updatedTokens[moverIdx]
        val newProgress = if (token.isInYard) 0 else token.progress + dice
        val movedToken = token.copy(progress = newProgress)
        updatedTokens[moverIdx] = movedToken

        var captured = false
        val landedGlobal = movedToken.globalTrackIndex()
        if (landedGlobal != null && landedGlobal !in LudoBoardGeometry.safeIndices) {
            for (i in updatedTokens.indices) {
                val other = updatedTokens[i]
                if (other.color != moverColor && other.globalTrackIndex() == landedGlobal) {
                    updatedTokens[i] = other.copy(progress = -1)
                    captured = true
                }
            }
        }

        val finishedToken = newProgress == FINISH_PROGRESS
        val hasWon = updatedTokens.filter { it.color == moverColor }.all { it.isFinished }
        val bonusRoll = (dice == 6 || captured || finishedToken) && !hasWon
        val nextTurnIdx = if (bonusRoll) state.currentTurnIndex else (state.currentTurnIndex + 1) % state.activePlayers.size

        val commentAr = customCommentAr ?: when {
            hasWon && moverColor == LudoColor.YELLOW -> "مبروووك يا بطل!! كسبت مشمش بمهارة عالية!"
            hasWon && moverColor == LudoColor.RED -> "هاهاها! كسبت الماتش المرة دي، جاهز لريماتش؟"
            captured && moverColor == LudoColor.YELLOW -> "أوباا! أكلت قطعتي ورجعتها البيت! دور إضافي ليك"
            captured && moverColor == LudoColor.RED -> "تكتيك مشمش! أكلت قطعتك وأخدت دور زيادة"
            finishedToken -> "وصلت البيت بأمان! كمان رمية بونص"
            dice == 6 -> "طلعت 6 وليك كمان رمية!"
            else -> "حركة حلوة! دور ${state.activePlayers[nextTurnIdx].labelAr}"
        }
        val commentEn = customCommentEn ?: when {
            hasWon -> "${moverColor.labelEn} wins the match!"
            captured -> "Capture! Bonus roll granted."
            finishedToken -> "Token reached home! Bonus roll!"
            dice == 6 -> "Bonus roll for rolling 6!"
            else -> "Next turn: ${state.activePlayers[nextTurnIdx].labelEn}"
        }

        return state.copy(
            tokens = updatedTokens,
            currentTurnIndex = nextTurnIdx,
            diceValue = dice,
            hasRolled = false,
            consecutiveSixes = if (bonusRoll && dice == 6) state.consecutiveSixes else 0,
            legalTokenIds = emptyList(),
            winner = if (hasWon) moverColor else null,
            commentaryAr = commentAr,
            commentaryEn = commentEn,
            moveCount = state.moveCount + 1,
            capturesByRed = state.capturesByRed + if (captured && moverColor == LudoColor.RED) 1 else 0,
            capturesByYellow = state.capturesByYellow + if (captured && moverColor == LudoColor.YELLOW) 1 else 0,
        )
    }

    /**
     * Professional strategic AI evaluating captures, threats, safe zones, home entry, and yard deployment.
     */
    fun chooseProfessionalMove(state: LudoGameState): AiDecision? {
        val dice = state.diceValue ?: return null
        val color = state.currentColor
        val legal = state.legalTokenIds
        if (legal.isEmpty()) return null

        val enemies = state.tokens.filter { it.color != color && it.isOnMainTrack }

        fun threatCountAt(trackIdx: Int): Int {
            if (trackIdx in LudoBoardGeometry.safeIndices) return 0
            return enemies.count { enemy ->
                val eIdx = enemy.globalTrackIndex() ?: return@count false
                val distBehind = (trackIdx - eIdx + 52) % 52
                distBehind in 1..6
            }
        }

        return legal.map { tokenId ->
            val token = state.tokens.first { it.color == color && it.id == tokenId }
            val nextProgress = if (token.isInYard) 0 else token.progress + dice
            val oldGlobal = token.globalTrackIndex()
            val newGlobal = if (nextProgress in 0..LAST_TRACK_PROGRESS) (color.startTrackIndex + nextProgress) % 52 else null

            var score = 0
            var reasonAr = "بقدم القطعة دي للأمام بثبات"
            var reasonEn = "Advancing this piece steadily toward home."

            if (nextProgress == FINISH_PROGRESS) {
                score += 1200
                reasonAr = "وصلت قطعة للبيت وكسبت رمية بونص!"
                reasonEn = "Finishing a token for a bonus roll!"
            } else if (nextProgress > LAST_TRACK_PROGRESS) {
                score += 650 + nextProgress * 5
                reasonAr = "دخلت ممر الأمان، مفيش حد يقدر ياكلها!"
                reasonEn = "Entering the safe home column!"
            }

            if (newGlobal != null && newGlobal !in LudoBoardGeometry.safeIndices) {
                val victim = enemies.firstOrNull { it.globalTrackIndex() == newGlobal }
                if (victim != null) {
                    score += 950 + victim.progress * 10
                    reasonAr = "فرصة دهب! هاكل قطعة خصم وأرجّعها البداية"
                    reasonEn = "Strategic capture! Sending an opponent back to base."
                }
            }

            if (oldGlobal != null) {
                val oldThreats = threatCountAt(oldGlobal)
                if (oldThreats > 0) {
                    score += 360 + token.progress * 4
                    reasonAr = "بهرب من خطر الأكل في الخانة اللي فاتت"
                    reasonEn = "Escaping an enemy capture threat!"
                }
            }

            if (newGlobal != null) {
                if (newGlobal in LudoBoardGeometry.safeIndices) {
                    score += 290
                    if (score < 500) {
                        reasonAr = "واقفة في نجمة أمان، حركة مضمونة"
                        reasonEn = "Parking safely on a protected star square."
                    }
                } else {
                    val newThreats = threatCountAt(newGlobal)
                    score -= newThreats * 220
                }
            }

            if (token.isInYard && dice == 6) {
                val activeCount = state.tokens.count { it.color == color && !it.isInYard && !it.isFinished }
                score += if (activeCount < 2) 520 else 320
                reasonAr = "طلّعت قطعة جديدة على البورد عشان أزود خياراتي"
                reasonEn = "Deploying a fresh piece to expand board control."
            }

            // Favor advancing further pieces slowly when safe
            score += nextProgress * 3

            AiDecision(tokenId, score, reasonAr, reasonEn)
        }.maxByOrNull { it.score }
    }
}
