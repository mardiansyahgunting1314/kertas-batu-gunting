package com.arboy.kertasgunitngbatu

import com.arboy.kertasgunitngbatu.Choice.PAPER
import com.arboy.kertasgunitngbatu.Choice.ROCK
import com.arboy.kertasgunitngbatu.Choice.SCISSORS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MatchTest {

    private fun Match.win() = play(ROCK, SCISSORS)
    private fun Match.lose() = play(ROCK, PAPER)
    private fun Match.draw() = play(ROCK, ROCK)

    @Test
    fun everyCombinationFollowsTheRules() {
        val wins = setOf(ROCK to SCISSORS, PAPER to ROCK, SCISSORS to PAPER)
        for (player in Choice.values()) for (com in Choice.values()) {
            val expected = when {
                player == com -> GameResult.DRAW
                player to com in wins -> GameResult.WIN
                else -> GameResult.LOSE
            }
            assertEquals("$player vs $com", expected, Round(player, com).result)
        }
    }

    @Test
    fun matchEndsAtThreeWins() {
        assertFalse(Match().win().win().isOver)
        val won = Match().win().win().win()
        assertTrue(won.isOver)
        assertEquals(GameResult.WIN, won.result)
        assertEquals(GameResult.LOSE, Match().lose().lose().lose().result)
    }

    @Test
    fun matchEndsAfterFiveRoundsWithHigherScoreWinning() {
        val match = Match().draw().draw().win().draw().draw()
        assertTrue(match.isOver)
        assertEquals(GameResult.WIN, match.result)
        assertEquals(1, match.playerWins)
        assertEquals(0, match.comWins)
    }

    @Test
    fun equalScoreAfterFiveRoundsIsADraw() {
        val match = Match().win().lose().draw().win().lose()
        assertTrue(match.isOver)
        assertEquals(GameResult.DRAW, match.result)
    }

    @Test
    fun cannotPlayAfterMatchIsOver() {
        assertThrows(IllegalStateException::class.java) { Match().win().win().win().win() }
    }

    @Test
    fun survivesSaveAndRestore() {
        val match = Match().win().lose().draw()
        assertEquals(match, Match.fromIntArray(match.toIntArray()))
        assertEquals(Match(), Match.fromIntArray(Match().toIntArray()))
    }

    @Test
    fun randomChoiceFollowsTheRandomSource() {
        val expected = Random(7).let { random -> List(20) { Choice.values().random(random) } }
        val actual = Random(7).let { random -> List(20) { Choice.random(random) } }
        assertEquals(expected, actual)
        assertEquals(Choice.values().toSet(), actual.toSet())
    }
}
