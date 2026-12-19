package com.example

import com.example.domain.PrayerTimeCalculator
import com.example.domain.ludo.LudoBoardGeometry
import com.example.domain.ludo.LudoColor
import com.example.domain.ludo.LudoEngine
import com.example.domain.ludo.LudoToken
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class MishmishCoreTests {

    @Test
    fun ludoTrackHas52UniqueCells() {
        assertEquals(52, LudoBoardGeometry.mainTrack.size)
        assertEquals(52, LudoBoardGeometry.mainTrack.toSet().size)
    }

    @Test
    fun ludoNeedsSixToExitYard() {
        val state = LudoEngine.newGame()
        val afterFive = LudoEngine.applyRoll(state, rolledDice = 5)
        assertEquals(LudoColor.RED, afterFive.currentColor) // No legal moves, turn passed
        assertFalse(afterFive.hasRolled)

        val state2 = LudoEngine.newGame()
        val afterSix = LudoEngine.applyRoll(state2, rolledDice = 6)
        assertTrue(afterSix.hasRolled)
        assertEquals(listOf(0, 1, 2, 3), afterSix.legalTokenIds)
    }

    @Test
    fun ludoThreeConsecutiveSixesForfeitsTurn() {
        var state = LudoEngine.newGame()
        state = state.copy(consecutiveSixes = 2)
        val afterThird = LudoEngine.applyRoll(state, rolledDice = 6)
        assertEquals(LudoColor.RED, afterThird.currentColor)
        assertEquals(0, afterThird.consecutiveSixes)
        assertFalse(afterThird.hasRolled)
    }

    @Test
    fun ludoCaptureSendsOpponentBackAndGrantsBonusTurn() {
        val yellow = LudoToken(LudoColor.YELLOW, 0, progress = 5) // global index (39+5)%52 = 44
        val red = LudoToken(LudoColor.RED, 0, progress = 47)      // global index (0+47)%52 = 47? Wait 47 is safe star!
        // Put red at progress 46 (global 46, non-safe) and roll 2 with yellow at 44 -> lands on 46!
        val redVictim = LudoToken(LudoColor.RED, 0, progress = 46)
        val base = LudoEngine.newGame().copy(
            tokens = listOf(
                yellow,
                LudoToken(LudoColor.YELLOW, 1, -1),
                LudoToken(LudoColor.YELLOW, 2, -1),
                LudoToken(LudoColor.YELLOW, 3, -1),
                redVictim,
                LudoToken(LudoColor.RED, 1, -1),
                LudoToken(LudoColor.RED, 2, -1),
                LudoToken(LudoColor.RED, 3, -1),
            ),
            currentTurnIndex = 0,
        )
        val rolled = LudoEngine.applyRoll(base, rolledDice = 2)
        val moved = LudoEngine.applyMove(rolled, 0)
        assertEquals(LudoColor.YELLOW, moved.currentColor) // Bonus turn
        val victimAfter = moved.tokens.first { it.color == LudoColor.RED && it.id == 0 }
        assertTrue(victimAfter.isInYard)
    }

    @Test
    fun ludoProfessionalAiPrefersCapture() {
        val redHunter = LudoToken(LudoColor.RED, 0, progress = 10)   // global 10, +4 -> 14 (non-safe)
        val redOther = LudoToken(LudoColor.RED, 1, progress = 2)
        // Yellow at global 14 => progress = (14 - 39 + 52) % 52 = 27
        val yellowPrey = LudoToken(LudoColor.YELLOW, 0, progress = 27)
        val base = LudoEngine.newGame().copy(
            tokens = listOf(
                yellowPrey,
                LudoToken(LudoColor.YELLOW, 1, -1),
                LudoToken(LudoColor.YELLOW, 2, -1),
                LudoToken(LudoColor.YELLOW, 3, -1),
                redHunter,
                redOther,
                LudoToken(LudoColor.RED, 2, -1),
                LudoToken(LudoColor.RED, 3, -1),
            ),
            currentTurnIndex = 1, // Red turn
        )
        val rolled = LudoEngine.applyRoll(base, rolledDice = 4)
        val choice = LudoEngine.chooseProfessionalMove(rolled)
        assertNotNull(choice)
        assertEquals(0, choice!!.tokenId)
    }

    @Test
    fun ludoWinDetectionTriggersOnLastTokenHome() {
        val base = LudoEngine.newGame().copy(
            tokens = listOf(
                LudoToken(LudoColor.YELLOW, 0, 56),
                LudoToken(LudoColor.YELLOW, 1, 56),
                LudoToken(LudoColor.YELLOW, 2, 56),
                LudoToken(LudoColor.YELLOW, 3, 54),
                LudoToken(LudoColor.RED, 0, -1),
                LudoToken(LudoColor.RED, 1, -1),
                LudoToken(LudoColor.RED, 2, -1),
                LudoToken(LudoColor.RED, 3, -1),
            ),
            currentTurnIndex = 0,
        )
        val overRoll = LudoEngine.applyRoll(base, rolledDice = 3)
        assertNull(overRoll.winner)
        val exactRoll = LudoEngine.applyRoll(base, rolledDice = 2)
        val winState = LudoEngine.applyMove(exactRoll, 3)
        assertEquals(LudoColor.YELLOW, winState.winner)
    }

    @Test
    fun cairoPrayerTimesAreChronologicallyOrdered() {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Africa/Cairo")).apply {
            set(2026, Calendar.MARCH, 20, 4, 0, 0)
        }
        val sched = PrayerTimeCalculator.calculateToday(30.0444, 31.2357, "EGYPT", cal, 2.0)
        assertTrue(sched.fajrMillis < sched.dhuhrMillis)
        assertTrue(sched.dhuhrMillis < sched.asrMillis)
        assertTrue(sched.asrMillis < sched.maghribMillis)
        assertTrue(sched.maghribMillis < sched.ishaMillis)
    }
}
