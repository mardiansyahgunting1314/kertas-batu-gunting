package com.arboy.kertasgunitngbatu

import android.content.Context
import android.graphics.Rect
import android.os.Bundle
import android.os.Looper
import android.view.View
import android.widget.TextView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MainActivityTest {

    private val settings
        get() = RuntimeEnvironment.getApplication()
            .getSharedPreferences("settings", Context.MODE_PRIVATE)

    @Before
    fun useIndonesian() {
        settings.edit().putString("language", "id").commit()
    }

    private fun launch(match: Match = Match()) = Robolectric.buildActivity(MainActivity::class.java)
        .setup(Bundle().apply { putIntArray("match", match.toIntArray()) })

    private fun MainActivity.text(id: Int) = findViewById<TextView>(id).text.toString()
    private fun MainActivity.click(id: Int) = findViewById<View>(id).performClick()
    private fun MainActivity.overlayShown() =
        findViewById<View>(R.id.game_over_overlay).visibility == View.VISIBLE

    private fun waitFor(ms: Long) =
        shadowOf(Looper.getMainLooper()).idleFor(ms, TimeUnit.MILLISECONDS)

    @Test
    fun resultStaysVisibleAfterRound() {
        val activity = launch().get()
        activity.click(R.id.btn_rock)
        waitFor(3000)
        val results = listOf(R.string.round_win, R.string.round_lose, R.string.round_draw)
        assertTrue(activity.text(R.id.tv_status) in results.map(activity::getString))
        assertEquals("Ronde 2 dari 5", activity.text(R.id.tv_round))
    }

    @Test
    fun rapidTapsPlayOnlyOneRound() {
        val activity = launch().get()
        repeat(5) { activity.click(R.id.btn_paper) }
        waitFor(3000)
        assertEquals("Ronde 2 dari 5", activity.text(R.id.tv_round))
    }

    @Test
    fun resetDuringRevealCancelsTheRound() {
        val activity = launch().get()
        activity.click(R.id.btn_rock)
        waitFor(200)
        activity.click(R.id.btn_reset)
        waitFor(3000)
        assertEquals("Ronde 1 dari 5", activity.text(R.id.tv_round))
        assertEquals(activity.getString(R.string.choose_move), activity.text(R.id.tv_status))
    }

    @Test
    fun matchPlaysToTheEndAndRestarts() {
        val activity = launch().get()
        repeat(Match.MAX_ROUNDS) {
            activity.click(R.id.btn_scissors)
            waitFor(3000)
        }
        assertTrue(activity.overlayShown())
        activity.click(R.id.btn_play_again)
        waitFor(1000)
        assertFalse(activity.overlayShown())
        assertEquals("0", activity.text(R.id.tv_score_player))
        assertEquals("Ronde 1 dari 5", activity.text(R.id.tv_round))
    }

    @Test
    fun scoreSurvivesRecreationMidReveal() {
        val controller = launch(Match().play(Choice.ROCK, Choice.SCISSORS))
        controller.get().click(R.id.btn_rock)
        waitFor(200)
        controller.recreate()
        waitFor(3000)
        assertEquals("Ronde 3 dari 5", controller.get().text(R.id.tv_round))
        assertTrue(controller.get().text(R.id.tv_score_player).toInt() >= 1)
    }

    @Test
    fun languageSwitchKeepsScore() {
        val controller = launch(Match().play(Choice.ROCK, Choice.SCISSORS))
        controller.get().click(R.id.btn_en)
        assertEquals("en", settings.getString("language", null))
        waitFor(1000)
        val activity = controller.get().takeUnless { it.isDestroyed } ?: controller.recreate().get()
        assertEquals("Round 2 of 5", activity.text(R.id.tv_round))
        assertEquals("Rock beats Scissors", activity.text(R.id.tv_reason))
        assertEquals("1", activity.text(R.id.tv_score_player))
    }

    @Test
    fun introShowsOnlyUntilDismissed() {
        launch()
        val intro = ShadowDialog.getLatestDialog()
        assertTrue(intro.isShowing)
        intro.findViewById<View>(R.id.btn_info_close).performClick()
        waitFor(500)
        ShadowDialog.reset()
        launch()
        assertNull(ShadowDialog.getLatestDialog())
    }

    @Test
    fun aboutCreditsAuthorAndOpensLinkInBrowser() {
        val activity = launch().get()
        activity.click(R.id.btn_about)
        val about = ShadowDialog.getLatestDialog()
        val body = about.findViewById<TextView>(R.id.tv_info_body).text
        assertTrue("Dibuat oleh Mardiansyah Gunting" in body)
        about.findViewById<View>(R.id.tv_info_link).performClick()
        assertEquals(
            "https://github.com/mardiansyahgunting1314",
            shadowOf(activity).nextStartedActivity.dataString
        )
    }

    @Test
    @Config(sdk = [34], qualifiers = "w800dp-h1280dp-xhdpi")
    fun tabletRotationKeepsScoreAndLimitsWidth() {
        val controller = launch(Match().play(Choice.ROCK, Choice.SCISSORS))
        RuntimeEnvironment.setQualifiers("w1280dp-h800dp-land-xhdpi")
        controller.recreate()
        waitFor(500)
        val activity = controller.get()
        assertEquals("1", activity.text(R.id.tv_score_player))
        val button = activity.findViewById<View>(R.id.btn_rock)
        val density = activity.resources.displayMetrics.density
        assertTrue("button stretched", button.width / density in 1f..230f)
    }

    @Test
    fun restartCanBeUndone() {
        val activity = launch(Match().play(Choice.ROCK, Choice.SCISSORS)).get()
        activity.click(R.id.btn_reset)
        waitFor(500)
        assertEquals("0", activity.text(R.id.tv_score_player))
        activity.click(com.google.android.material.R.id.snackbar_action)
        waitFor(500)
        assertEquals("1", activity.text(R.id.tv_score_player))
    }

    @Test
    @Config(sdk = [34], qualifiers = "w800dp-h360dp-land-xhdpi")
    fun phoneLandscapeShowsChoicesWithoutScrolling() {
        val activity = launch().get()
        waitFor(500)
        for (id in listOf(R.id.btn_rock, R.id.btn_paper, R.id.btn_scissors)) {
            val button = activity.findViewById<View>(id)
            val visible = Rect()
            assertTrue(button.getGlobalVisibleRect(visible))
            assertEquals(button.height, visible.height())
        }
    }

    @Test
    fun firstLaunchFollowsPhoneLanguageOrEnglish() {
        val expected = mapOf("in" to "Batu", "zh" to "石头", "en" to "Rock", "fr" to "Rock")
        for ((phoneLanguage, rock) in expected) {
            settings.edit().clear().commit()
            RuntimeEnvironment.setQualifiers(phoneLanguage)
            assertEquals(phoneLanguage, rock, launch().get().getString(R.string.rock))
        }
    }

    @Test
    fun introCanSwitchLanguageAndStaysOpen() {
        val controller = launch()
        val intro = ShadowDialog.getLatestDialog()
        intro.findViewById<View>(R.id.btn_en).performClick()
        waitFor(1000)
        if (controller.get().isDestroyed.not() && ShadowDialog.getLatestDialog() === intro) {
            controller.recreate()
        }
        val title = ShadowDialog.getLatestDialog().findViewById<TextView>(R.id.tv_info_title)
        assertEquals("Welcome!", title.text.toString())
        assertFalse(settings.getBoolean("intro_seen", false))
    }

    @Test
    @Config(sdk = [34], qualifiers = "w800dp-h360dp-land-xhdpi")
    fun phoneLandscapeShowsPlayAgainWithoutScrolling() {
        var match = Match()
        repeat(Match.WINS_NEEDED) { match = match.play(Choice.ROCK, Choice.SCISSORS) }
        val button = launch(match).get().findViewById<View>(R.id.btn_play_again)
        waitFor(500)
        val visible = Rect()
        assertTrue(button.getGlobalVisibleRect(visible))
        assertEquals(button.height, visible.height())
    }

    @Test
    @Config(sdk = [34], qualifiers = "w800dp-h360dp-land-xhdpi")
    fun phoneLandscapeShowsIntroButtonWithoutScrolling() {
        launch()
        waitFor(500)
        val button = ShadowDialog.getLatestDialog().findViewById<View>(R.id.btn_info_close)
        val visible = Rect()
        assertTrue(button.getGlobalVisibleRect(visible))
        assertEquals(button.height, visible.height())
    }
}
