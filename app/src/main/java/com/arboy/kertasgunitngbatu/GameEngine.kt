package com.arboy.kertasgunitngbatu

import kotlin.random.Random

/** Rules, scoring and rounds of one match: best of five, first to three wins. */
class GameEngine(private val random: Random = Random.Default) {

    var score = ScoreState()
        private set

    /** Number of the round being played, from 1 to [MAX_ROUNDS]. */
    val currentRound: Int get() = minOf(score.round + 1, MAX_ROUNDS)

    val hasRoundsLeft: Boolean get() = score.round < MAX_ROUNDS

    val isMatchOver: Boolean
        get() = score.playerWins >= WINS_NEEDED || score.comWins >= WINS_NEEDED || !hasRoundsLeft

    val matchResult: GameResult
        get() = when {
            score.playerWins > score.comWins -> GameResult.WIN
            score.comWins > score.playerWins -> GameResult.LOSE
            else -> GameResult.DRAW
        }

    fun chooseForCom(): Choice = Choice.values().random(random)

    /** Judges one round from the player's side and records it in the score. */
    fun playRound(player: Choice, com: Choice): GameResult {
        val result = when {
            player == com -> GameResult.DRAW
            player beats com -> GameResult.WIN
            else -> GameResult.LOSE
        }
        score = score.copy(
            playerWins = score.playerWins + if (result == GameResult.WIN) 1 else 0,
            comWins = score.comWins + if (result == GameResult.LOSE) 1 else 0,
            round = score.round + 1
        )
        return result
    }

    fun reset() {
        score = ScoreState()
    }

    companion object {
        const val MAX_ROUNDS = 5
        const val WINS_NEEDED = 3
    }
}
