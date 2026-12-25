package com.arboy.kertasgunitngbatu

import kotlin.random.Random

enum class Choice {
    ROCK, PAPER, SCISSORS;

    fun beats(other: Choice): Boolean = when (this) {
        ROCK -> other == SCISSORS
        PAPER -> other == ROCK
        SCISSORS -> other == PAPER
    }

    companion object {
        fun random(random: Random = Random.Default): Choice = values().random(random)
    }
}

enum class GameResult { WIN, LOSE, DRAW }

/** One played round, seen from the player's side. */
data class Round(val player: Choice, val com: Choice) {
    val result: GameResult
        get() = when {
            player == com -> GameResult.DRAW
            player.beats(com) -> GameResult.WIN
            else -> GameResult.LOSE
        }
}

/**
 * Immutable state of a best-of-5 match. A draw uses up a round but gives no point.
 * Has no Android dependencies, so the rules can be unit tested on the JVM.
 */
data class Match(val rounds: List<Round> = emptyList()) {

    val playerWins: Int get() = rounds.count { it.result == GameResult.WIN }
    val comWins: Int get() = rounds.count { it.result == GameResult.LOSE }

    val isOver: Boolean
        get() = playerWins >= WINS_NEEDED || comWins >= WINS_NEEDED || rounds.size >= MAX_ROUNDS

    /** Result of the match so far; final once [isOver] is true. */
    val result: GameResult
        get() = when {
            playerWins > comWins -> GameResult.WIN
            playerWins < comWins -> GameResult.LOSE
            else -> GameResult.DRAW
        }

    fun play(player: Choice, com: Choice): Match {
        check(!isOver) { "Match is already over" }
        return copy(rounds = rounds + Round(player, com))
    }

    /** Flat form that fits in a Bundle. */
    fun toIntArray(): IntArray =
        rounds.flatMap { listOf(it.player.ordinal, it.com.ordinal) }.toIntArray()

    companion object {
        const val MAX_ROUNDS = 5
        const val WINS_NEEDED = 3

        fun fromIntArray(data: IntArray): Match {
            val choices = Choice.values()
            return Match(data.toList().chunked(2) { Round(choices[it[0]], choices[it[1]]) })
        }
    }
}
