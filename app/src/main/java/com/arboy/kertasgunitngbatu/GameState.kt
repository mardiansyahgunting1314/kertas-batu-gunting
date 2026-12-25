package com.arboy.kertasgunitngbatu

sealed class GameState {
    object Idle : GameState()
    data class PlayerSelected(val choice: Choice) : GameState()
    data class Revealing(val playerChoice: Choice, val comChoice: Choice) : GameState()
    data class ShowingResult(
        val playerChoice: Choice,
        val comChoice: Choice,
        val result: GameResult
    ) : GameState()

    data class GameOver(val result: GameResult, val playerScore: Int, val comScore: Int) : GameState()
}
