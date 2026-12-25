package com.arboy.kertasgunitngbatu

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

    private val engine = GameEngine()

    @Test
    fun judgesEveryPair() {
        assertEquals(GameResult.WIN, engine.playRound(Choice.ROCK, Choice.SCISSORS))
        assertEquals(GameResult.WIN, engine.playRound(Choice.PAPER, Choice.ROCK))
        assertEquals(GameResult.WIN, engine.playRound(Choice.SCISSORS, Choice.PAPER))
        assertEquals(GameResult.LOSE, engine.playRound(Choice.SCISSORS, Choice.ROCK))
        assertEquals(GameResult.DRAW, engine.playRound(Choice.ROCK, Choice.ROCK))
    }

    @Test
    fun threeWinsEndTheMatch() {
        repeat(2) { engine.playRound(Choice.ROCK, Choice.PAPER) }
        assertFalse(engine.isMatchOver)
        engine.playRound(Choice.ROCK, Choice.PAPER)
        assertTrue(engine.isMatchOver)
        assertEquals(GameResult.LOSE, engine.matchResult)
        assertEquals(ScoreState(playerWins = 0, comWins = 3, round = 3), engine.score)
    }

    @Test
    fun fiveRoundsEndTheMatch() {
        repeat(5) { engine.playRound(Choice.ROCK, Choice.ROCK) }
        assertFalse(engine.hasRoundsLeft)
        assertTrue(engine.isMatchOver)
        assertEquals(5, engine.currentRound)
        assertEquals(GameResult.DRAW, engine.matchResult)
    }

    @Test
    fun resetStartsANewMatch() {
        engine.playRound(Choice.ROCK, Choice.SCISSORS)
        engine.reset()
        assertEquals(ScoreState(), engine.score)
        assertEquals(1, engine.currentRound)
    }

    @Test
    fun comChoiceFollowsTheRandomSource() {
        val first = GameEngine(Random(7))
        val second = GameEngine(Random(7))
        repeat(10) { assertEquals(first.chooseForCom(), second.chooseForCom()) }
    }
}
