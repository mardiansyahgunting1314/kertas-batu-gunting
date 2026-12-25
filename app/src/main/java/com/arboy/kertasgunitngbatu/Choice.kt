package com.arboy.kertasgunitngbatu

enum class Choice {
    ROCK,
    PAPER,
    SCISSORS;

    infix fun beats(other: Choice): Boolean = when (this) {
        ROCK -> other == SCISSORS
        PAPER -> other == ROCK
        SCISSORS -> other == PAPER
    }
}
