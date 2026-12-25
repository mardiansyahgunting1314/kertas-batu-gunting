package com.arboy.kertasgunitngbatu

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.animation.AccelerateInterpolator
import android.view.animation.BounceInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var scorePlayer: TextView
    private lateinit var scoreCom: TextView
    private lateinit var ivPlayerChoice: ImageView
    private lateinit var ivComChoice: ImageView
    private lateinit var resultText: TextView
    private lateinit var btnRock: LinearLayout
    private lateinit var btnPaper: LinearLayout
    private lateinit var btnScissor: LinearLayout
    private lateinit var roundLabel: TextView
    private lateinit var roundProgress: ProgressBar
    private lateinit var resetBtn: ImageView
    private lateinit var gameOverOverlay: ConstraintLayout
    private lateinit var gameOverText: TextView
    private lateinit var finalScoreText: TextView
    private lateinit var playAgainBtn: TextView
    private lateinit var tvPlayerLabel: TextView
    private lateinit var tvComLabel: TextView
    private lateinit var chooseLabel: TextView
    private lateinit var btnEn: TextView
    private lateinit var btnId: TextView
    private lateinit var btnZh: TextView

    private var currentState: GameState = GameState.Idle
    private val engine = GameEngine()
    private var isAnimating = false
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        bindViews()
        setupClickListeners()
        updateLanguageButtonStyles()
        updateUI()
    }

    private fun bindViews() {
        scorePlayer = findViewById(R.id.score_player)
        scoreCom = findViewById(R.id.score_com)
        ivPlayerChoice = findViewById(R.id.iv_player_choice)
        ivComChoice = findViewById(R.id.iv_com_choice)
        resultText = findViewById(R.id.result_text)
        btnRock = findViewById(R.id.btn_rock)
        btnPaper = findViewById(R.id.btn_paper)
        btnScissor = findViewById(R.id.btn_scissor)
        roundLabel = findViewById(R.id.round_label)
        roundProgress = findViewById(R.id.round_progress)
        resetBtn = findViewById(R.id.reset_btn)
        gameOverOverlay = findViewById(R.id.game_over_overlay)
        gameOverText = findViewById(R.id.game_over_text)
        finalScoreText = findViewById(R.id.final_score_text)
        playAgainBtn = findViewById(R.id.play_again_btn)
        tvPlayerLabel = findViewById(R.id.tv_player_label)
        tvComLabel = findViewById(R.id.tv_com_label)
        chooseLabel = findViewById(R.id.choose_label)
        btnEn = findViewById(R.id.btn_en)
        btnId = findViewById(R.id.btn_id)
        btnZh = findViewById(R.id.btn_zh)
    }

    private fun setupClickListeners() {
        btnRock.setOnClickListener { onPlayerChoice(Choice.ROCK) }
        btnPaper.setOnClickListener { onPlayerChoice(Choice.PAPER) }
        btnScissor.setOnClickListener { onPlayerChoice(Choice.SCISSORS) }
        resetBtn.setOnClickListener { resetGame() }
        playAgainBtn.setOnClickListener { resetGame() }

        btnEn.setOnClickListener { setAppLocale("en") }
        btnId.setOnClickListener { setAppLocale("id") }
        btnZh.setOnClickListener { setAppLocale("zh") }
    }

    private fun onPlayerChoice(choice: Choice) {
        if (isAnimating) return
        if (currentState is GameState.GameOver) return
        if (!engine.hasRoundsLeft) return

        isAnimating = true

        currentState = GameState.PlayerSelected(choice)
        playBounceAnimation(
            when (choice) {
                Choice.ROCK -> btnRock
                Choice.PAPER -> btnPaper
                Choice.SCISSORS -> btnScissor
            }
        )

        ivPlayerChoice.setImageResource(choice.drawableId)

        handler.postDelayed({
            val comChoice = engine.chooseForCom()
            currentState = GameState.Revealing(choice, comChoice)
            revealComChoice(comChoice)
        }, 300)
    }

    private fun revealComChoice(comChoice: Choice) {
        ivComChoice.rotationY = 0f
        ivComChoice.animate()
            .rotationY(360f)
            .setDuration(500)
            .setInterpolator(DecelerateInterpolator())
            .withEndAction {
                ivComChoice.setImageResource(comChoice.drawableId)
                evaluateGame()
            }
            .start()
    }

    private fun evaluateGame() {
        val state = currentState
        if (state !is GameState.Revealing) return

        val result = engine.playRound(state.playerChoice, state.comChoice)

        currentState = GameState.ShowingResult(state.playerChoice, state.comChoice, result)

        when (result) {
            GameResult.WIN -> {
                resultText.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.win_green))
                resultText.text = getString(R.string.win)
            }
            GameResult.LOSE -> {
                resultText.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.player_red))
                resultText.text = getString(R.string.lose)
            }
            GameResult.DRAW -> {
                resultText.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.draw_gold))
                resultText.text = getString(R.string.draw)
            }
        }

        slideInResult(result)
    }

    private fun slideInResult(result: GameResult) {
        resultText.translationY = 100f
        resultText.alpha = 0f
        resultText.animate()
            .translationY(0f)
            .alpha(1f)
            .setDuration(400)
            .setInterpolator(DecelerateInterpolator())
            .withEndAction {
                popScore(result)
            }
            .start()
    }

    private fun popScore(result: GameResult) {
        if (result == GameResult.DRAW) {
            updateUI()
            isAnimating = false
            checkGameOver()
            return
        }

        val target = if (result == GameResult.WIN) scorePlayer else scoreCom
        target.animate()
            .scaleX(1.5f)
            .scaleY(1.5f)
            .setDuration(200)
            .setInterpolator(AccelerateInterpolator())
            .withEndAction {
                updateUI()
                target.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(200)
                    .setInterpolator(BounceInterpolator())
                    .withEndAction {
                        isAnimating = false
                        checkGameOver()
                    }
                    .start()
            }
            .start()
    }

    private fun checkGameOver() {
        if (!engine.isMatchOver) return

        val finalResult = engine.matchResult
        currentState = GameState.GameOver(finalResult, engine.score.playerWins, engine.score.comWins)
        showGameOver(finalResult)
    }

    private fun showGameOver(result: GameResult) {
        gameOverOverlay.visibility = View.VISIBLE
        gameOverOverlay.alpha = 0f
        gameOverOverlay.scaleX = 0.8f
        gameOverOverlay.scaleY = 0.8f

        gameOverText.text = when (result) {
            GameResult.WIN -> getString(R.string.win)
            GameResult.LOSE -> getString(R.string.lose)
            GameResult.DRAW -> getString(R.string.draw)
        }
        gameOverText.setTextColor(
            when (result) {
                GameResult.WIN -> androidx.core.content.ContextCompat.getColor(this, R.color.win_green)
                GameResult.LOSE -> androidx.core.content.ContextCompat.getColor(this, R.color.player_red)
                GameResult.DRAW -> androidx.core.content.ContextCompat.getColor(this, R.color.draw_gold)
            }
        )

        finalScoreText.text = "${getString(R.string.player)} ${engine.score.playerWins} - ${engine.score.comWins} ${getString(R.string.com)}"

        gameOverOverlay.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(500)
            .setInterpolator(DecelerateInterpolator())
            .start()
    }

    private fun resetGame() {
        isAnimating = false
        currentState = GameState.Idle
        engine.reset()
        ivComChoice.setImageResource(R.drawable.ic_refresh)
        ivPlayerChoice.setImageResource(R.drawable.ic_batu)

        gameOverOverlay.animate()
            .alpha(0f)
            .setDuration(200)
            .withEndAction {
                gameOverOverlay.visibility = View.GONE
            }
            .start()

        updateUI()
    }

    private fun updateUI() {
        val player = getString(R.string.player)
        val com = getString(R.string.com)
        scorePlayer.text = "$player  ${engine.score.playerWins}"
        scoreCom.text = "${engine.score.comWins}  $com"
        roundLabel.text = getString(R.string.round_of, engine.currentRound)
        roundProgress.progress = engine.score.round
        resultText.text = getString(R.string.vs)
        resultText.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.text_primary))
        tvPlayerLabel.text = player
        tvComLabel.text = com
    }

    private fun playBounceAnimation(view: View) {
        view.animate()
            .scaleX(1.15f)
            .scaleY(1.15f)
            .setDuration(150)
            .setInterpolator(AccelerateInterpolator())
            .withEndAction {
                view.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(150)
                    .setInterpolator(BounceInterpolator())
                    .start()
            }
            .start()
    }

    private fun updateLanguageButtonStyles() {
        val currentLang = getCurrentLocale().language
        val isEn = currentLang == "en"
        val isId = currentLang == "in" || currentLang == "id"
        val isZh = currentLang == "zh"

        btnEn.setBackgroundResource(if (isEn) R.drawable.bg_active else 0)
        btnId.setBackgroundResource(if (isId) R.drawable.bg_active else 0)
        btnZh.setBackgroundResource(if (isZh) R.drawable.bg_active else 0)
    }

    private fun getCurrentLocale(): Locale {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            resources.configuration.locales[0]
        } else {
            resources.configuration.locale
        }
    }

    private fun setAppLocale(language: String) {
        val locale = Locale(language)
        Locale.setDefault(locale)
        val config = Configuration(resources.configuration)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            config.setLocale(locale)
        } else {
            config.locale = locale
        }
        resources.updateConfiguration(config, resources.displayMetrics)

        getSharedPreferences("settings", Context.MODE_PRIVATE)
            .edit()
            .putString("language", language)
            .apply()

        recreate()
    }

    override fun attachBaseContext(newBase: Context) {
        val prefs = newBase.getSharedPreferences("settings", Context.MODE_PRIVATE)
        val lang = prefs.getString("language", "id") ?: "id"
        val locale = Locale(lang)
        Locale.setDefault(locale)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val config = Configuration(newBase.resources.configuration)
            config.setLocale(locale)
            super.attachBaseContext(newBase.createConfigurationContext(config))
        } else {
            val config = Configuration(newBase.resources.configuration)
            config.locale = locale
            newBase.resources.updateConfiguration(config, newBase.resources.displayMetrics)
            super.attachBaseContext(newBase)
        }
    }

    private val Choice.drawableId: Int
        get() = when (this) {
            Choice.ROCK -> R.drawable.ic_batu
            Choice.PAPER -> R.drawable.ic_kertas
            Choice.SCISSORS -> R.drawable.ic_gunting
        }
}
