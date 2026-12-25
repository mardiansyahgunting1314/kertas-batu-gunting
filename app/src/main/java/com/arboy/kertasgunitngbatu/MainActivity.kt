package com.arboy.kertasgunitngbatu

import android.app.Dialog
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.os.ConfigurationCompat
import androidx.core.view.isVisible
import com.arboy.kertasgunitngbatu.databinding.ActivityMainBinding
import com.arboy.kertasgunitngbatu.databinding.DialogInfoBinding
import com.arboy.kertasgunitngbatu.databinding.LanguageBarBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val handler = Handler(Looper.getMainLooper())

    private var infoDialog: Dialog? = null
    private var undoBar: Snackbar? = null

    private var match = Match()

    /** True from the player's tap until the COM hand is revealed. */
    private var isRevealing = false

    private val choiceButtons: Map<Choice, View>
        get() = mapOf(
            Choice.ROCK to binding.btnRock,
            Choice.PAPER to binding.btnPaper,
            Choice.SCISSORS to binding.btnScissors
        )

    private val roundDots: List<TextView>
        get() = with(binding) { listOf(dot1, dot2, dot3, dot4, dot5) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        savedInstanceState?.getIntArray(KEY_MATCH)?.let { match = Match.fromIntArray(it) }

        choiceButtons.forEach { (choice, button) ->
            button.setOnClickListener { onPlayerChoice(choice) }
        }
        binding.btnReset.setOnClickListener { restartWithUndo() }
        binding.btnPlayAgain.setOnClickListener { resetGame() }
        binding.btnAbout.setOnClickListener { showAbout() }
        setupLanguageButtons(binding.languageBar)

        render()
        binding.gameOverOverlay.isVisible = match.isOver
        if (!preferences(this).getBoolean(KEY_INTRO_SEEN, false)) showIntro()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putIntArray(KEY_MATCH, match.toIntArray())
    }

    override fun onDestroy() {
        // Detach first, so recreating the screen does not count as the user closing the intro.
        infoDialog?.setOnDismissListener(null)
        infoDialog?.dismiss()
        cancelAnimations()
        super.onDestroy()
    }

    // region Game flow

    private fun onPlayerChoice(choice: Choice) {
        if (isRevealing || match.isOver) return
        undoBar?.dismiss()

        // The round is decided up front, so rotating mid-animation never loses or repeats it.
        match = match.play(choice, Choice.values().random())
        isRevealing = true

        choiceButtons.getValue(choice).performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        renderControls()
        showHand(isPlayer = true, choice = choice)
        pop(binding.ivPlayerChoice)
        binding.tvStatus.setText(R.string.com_choosing)
        binding.tvStatus.setTextColor(color(R.color.text_primary))
        binding.tvReason.text = ""
        shuffleComHand(SHUFFLE_STEPS)
    }

    private fun shuffleComHand(stepsLeft: Int) {
        if (stepsLeft == 0) {
            revealRound()
            return
        }
        val choices = Choice.values()
        binding.ivComChoice.setImageResource(choices[stepsLeft % choices.size].image)
        handler.postDelayed({ shuffleComHand(stepsLeft - 1) }, SHUFFLE_STEP_MS)
    }

    private fun revealRound() {
        isRevealing = false
        render()
        pop(binding.ivComChoice)

        binding.tvStatus.alpha = 0f
        binding.tvStatus.translationY = resources.displayMetrics.density * 16
        binding.tvStatus.animate().alpha(1f).translationY(0f)
            .setDuration(300).setInterpolator(DecelerateInterpolator()).start()

        when (match.rounds.last().result) {
            GameResult.WIN -> pop(binding.tvScorePlayer)
            GameResult.LOSE -> pop(binding.tvScoreCom)
            GameResult.DRAW -> Unit
        }

        // Leave the last round on screen long enough to be read.
        if (match.isOver) handler.postDelayed(::showGameOver, GAME_OVER_DELAY_MS)
    }

    private fun showGameOver() {
        binding.gameOverOverlay.apply {
            isVisible = true
            alpha = 0f
            animate().alpha(1f).setDuration(250).start()
        }
        pop(binding.gameOverCard)
    }

    private fun resetGame() {
        cancelAnimations()
        match = Match()
        isRevealing = false
        binding.gameOverOverlay.isVisible = false
        render()
    }

    /** Restarting mid-match throws the score away, so offer a way back. */
    private fun restartWithUndo() {
        val previous = match
        resetGame()
        undoBar = Snackbar.make(binding.root, R.string.match_restarted, UNDO_MS)
            .setAction(R.string.undo) {
                match = previous
                render()
                binding.gameOverOverlay.isVisible = match.isOver
            }
            .also { it.show() }
    }

    private fun cancelAnimations() {
        handler.removeCallbacksAndMessages(null)
        with(binding) {
            listOf(
                ivPlayerChoice, ivComChoice, tvStatus, tvScorePlayer, tvScoreCom,
                gameOverOverlay, gameOverCard
            )
        }.forEach {
            it.animate().cancel()
            it.alpha = 1f
            it.scaleX = 1f
            it.scaleY = 1f
            it.translationY = 0f
        }
    }

    // endregion

    // region Rendering

    private fun render() {
        val lastRound = match.rounds.lastOrNull()

        binding.tvScorePlayer.text = match.playerWins.toString()
        binding.tvScoreCom.text = match.comWins.toString()
        binding.tvRound.text = getString(
            R.string.round_of,
            if (match.isOver) match.rounds.size else match.rounds.size + 1,
            Match.MAX_ROUNDS
        )
        roundDots.forEachIndexed { index, dot ->
            val result = match.rounds.getOrNull(index)?.result
            dot.background.mutate().setTint(color(result?.color ?: R.color.surface_stroke))
            // A symbol as well as a colour, for players who cannot tell the colours apart.
            dot.text = when (result) {
                GameResult.WIN -> "✓"
                GameResult.LOSE -> "✕"
                GameResult.DRAW -> "="
                null -> ""
            }
            dot.contentDescription = when (result) {
                GameResult.WIN -> getString(R.string.round_win)
                GameResult.LOSE -> getString(R.string.round_lose)
                GameResult.DRAW -> getString(R.string.round_draw)
                null -> null
            }
        }

        showHand(isPlayer = true, choice = lastRound?.player)
        showHand(isPlayer = false, choice = lastRound?.com)

        if (lastRound == null) {
            binding.tvStatus.setText(R.string.choose_move)
            binding.tvStatus.setTextColor(color(R.color.text_primary))
            binding.tvReason.setText(R.string.rules_hint)
        } else {
            binding.tvStatus.showResult(
                lastRound.result, R.string.round_win, R.string.round_lose, R.string.round_draw
            )
            binding.tvReason.text = describe(lastRound)
        }

        renderControls()
        renderGameOver()
    }

    private fun renderControls() {
        val enabled = !isRevealing && !match.isOver
        choiceButtons.values.forEach {
            it.isEnabled = enabled
            it.alpha = if (enabled) 1f else 0.5f
        }
        binding.btnReset.isEnabled = match.rounds.isNotEmpty()
        binding.btnReset.alpha = if (binding.btnReset.isEnabled) 1f else 0.4f
    }

    private fun renderGameOver() {
        binding.tvGameOver.showResult(match.result, R.string.win, R.string.lose, R.string.draw)
        binding.tvGameOverMessage.setText(
            when (match.result) {
                GameResult.WIN -> R.string.win_message
                GameResult.LOSE -> R.string.lose_message
                GameResult.DRAW -> R.string.draw_message
            }
        )
        binding.tvFinalScore.text =
            getString(R.string.final_score, match.playerWins, match.comWins)
        match.rounds.lastOrNull()?.let { binding.ivGameOver.setImageResource(it.player.image) }
    }

    private fun showHand(isPlayer: Boolean, choice: Choice?) {
        val view = if (isPlayer) binding.ivPlayerChoice else binding.ivComChoice
        view.setImageResource(choice?.image ?: R.drawable.ic_question)
        view.contentDescription = choice?.let { getString(it.label) }
    }

    private fun describe(round: Round): String = when (round.result) {
        GameResult.DRAW -> getString(R.string.reason_draw, getString(round.player.label))
        GameResult.WIN ->
            getString(R.string.reason_beats, getString(round.player.label), getString(round.com.label))
        GameResult.LOSE ->
            getString(R.string.reason_beats, getString(round.com.label), getString(round.player.label))
    }

    private fun TextView.showResult(result: GameResult, win: Int, lose: Int, draw: Int) {
        setText(
            when (result) {
                GameResult.WIN -> win
                GameResult.LOSE -> lose
                GameResult.DRAW -> draw
            }
        )
        setTextColor(color(result.color))
    }

    private fun pop(view: View) {
        view.scaleX = 0.6f
        view.scaleY = 0.6f
        view.animate().scaleX(1f).scaleY(1f)
            .setDuration(350).setInterpolator(OvershootInterpolator(2.5f)).start()
    }

    private fun color(id: Int) = ContextCompat.getColor(this, id)

    private val Choice.image: Int
        get() = when (this) {
            Choice.ROCK -> R.drawable.ic_hand_rock
            Choice.PAPER -> R.drawable.ic_hand_paper
            Choice.SCISSORS -> R.drawable.ic_hand_scissors
        }

    private val Choice.label: Int
        get() = when (this) {
            Choice.ROCK -> R.string.rock
            Choice.PAPER -> R.string.paper
            Choice.SCISSORS -> R.string.scissors
        }

    private val GameResult.color: Int
        get() = when (this) {
            GameResult.WIN -> R.color.win_green
            GameResult.LOSE -> R.color.lose_red
            GameResult.DRAW -> R.color.draw_gold
        }

    // endregion

    // region Intro and about

    private fun showIntro() {
        showInfo(R.string.intro_title, getString(R.string.intro_body), R.string.intro_start, isIntro = true)
            .setOnDismissListener {
                preferences(this).edit().putBoolean(KEY_INTRO_SEEN, true).apply()
            }
    }

    private fun showAbout() {
        val version = packageManager.getPackageInfo(packageName, 0).versionName
        showInfo(R.string.app_name, getString(R.string.about_body, version), R.string.close, isIntro = false)
    }

    private fun showInfo(title: Int, body: String, button: Int, isIntro: Boolean): Dialog {
        val info = DialogInfoBinding.inflate(layoutInflater)
        val dialog = MaterialAlertDialogBuilder(this)
            .setBackground(ContextCompat.getDrawable(this, R.drawable.bg_dialog))
            .setView(info.root)
            .create()
        info.tvInfoTitle.setText(title)
        info.tvInfoBody.text = body
        info.infoLanguageBar.root.isVisible = isIntro
        setupLanguageButtons(info.infoLanguageBar)
        info.tvInfoLink.isVisible = !isIntro
        info.tvInfoLink.setOnClickListener { openAuthorPage() }
        info.btnInfoClose.setText(button)
        info.btnInfoClose.setOnClickListener { dialog.dismiss() }
        dialog.show()
        infoDialog = dialog
        return dialog
    }

    /** Opens in the browser, so the app itself needs no INTERNET permission. */
    private fun openAuthorPage() {
        val uri = Uri.parse("https://" + getString(R.string.author_link))
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (e: ActivityNotFoundException) {
            // No browser installed; the address stays readable in the dialog.
        }
    }

    // endregion

    // region Language

    private fun setupLanguageButtons(bar: LanguageBarBinding) {
        val current = savedLanguage(this)
        mapOf("id" to bar.btnId, "en" to bar.btnEn, "zh" to bar.btnZh)
            .forEach { (language, button) ->
                button.isSelected = language == current
                button.setOnClickListener {
                    if (language != current) {
                        preferences(this).edit().putString(KEY_LANGUAGE, language).apply()
                        recreate()
                    }
                }
            }
    }

    override fun attachBaseContext(newBase: Context) {
        val locale = Locale(savedLanguage(newBase))
        Locale.setDefault(locale)
        val config = Configuration(newBase.resources.configuration)
        config.setLocale(locale)
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    private fun preferences(context: Context) =
        context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** The player's choice, else the phone's language, else English. */
    private fun savedLanguage(context: Context): String =
        preferences(context).getString(KEY_LANGUAGE, null)
            ?: when (ConfigurationCompat.getLocales(context.resources.configuration)[0]?.language) {
                "id", "in" -> "id"
                "zh" -> "zh"
                else -> "en"
            }

    // endregion

    private companion object {
        const val KEY_MATCH = "match"
        const val KEY_INTRO_SEEN = "intro_seen"
        const val KEY_LANGUAGE = "language"
        const val SHUFFLE_STEPS = 8
        const val SHUFFLE_STEP_MS = 90L
        const val GAME_OVER_DELAY_MS = 1200L
        const val UNDO_MS = 6000
    }
}
