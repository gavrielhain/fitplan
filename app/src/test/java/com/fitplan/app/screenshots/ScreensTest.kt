package com.fitplan.app.screenshots

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.fitplan.app.FitPlanApp
import com.fitplan.app.data.db.BodyWeightEntity
import com.fitplan.app.data.db.SessionEntity
import com.fitplan.app.data.db.SetEntity
import com.fitplan.app.model.Equip
import com.fitplan.app.model.Experience
import com.fitplan.app.model.Profile
import com.fitplan.app.model.WeekDay
import com.fitplan.app.ui.AppRoot
import com.fitplan.app.ui.theme.FitPlanTheme
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Renders the main screens to PNGs for visual review (run with -Pscreenshots). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h860dp-xhdpi")
class ScreensTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val out = System.getProperty("user.dir") + "/build/shots"

    private fun shot(name: String) {
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("$out/$name.png")
    }

    private fun click(text: String, index: Int = 0, sub: Boolean = false) {
        rule.onAllNodesWithText(text, substring = sub)[index].apply { runCatching { performScrollTo() } }.performClick()
        rule.waitForIdle()
    }

    @Test
    fun screens() {
        val app = rule.activity.application as FitPlanApp
        val gym = setOf(Equip.BARBELL, Equip.RACK, Equip.BENCH, Equip.CABLE, Equip.MACHINE, Equip.DUMBBELL, Equip.PULLUP_BAR, Equip.DIP_BARS)
        val profile = Profile(
            equipment = gym, days = listOf(WeekDay.SUN, WeekDay.MON, WeekDay.WED, WeekDay.THU), minutes = 60,
            experience = Experience.INTERMEDIATE, weightKg = 78.0,
        )
        runBlocking {
            val prog = app.repo.regenerate(profile)
            app.repo.saveProgram(prog.copy(startDate = System.currentTimeMillis() - 20L * 86_400_000))
            val dao = app.repo.dao
            val day = 86_400_000L
            val now = System.currentTimeMillis()
            // Six past sessions with progressing numbers.
            for (i in 0 until 6) {
                val di = i % prog.days.size
                val start = now - (18 - i * 3) * day
                val sid = dao.insertSession(SessionEntity(dayIndex = di, dayTitle = prog.days[di].title, startedAt = start,
                    finishedAt = start + 55 * 60_000, totalVolumeKg = 5000.0 + i * 300, prCount = if (i > 2) 1 else 0))
                prog.days[di].exercises.forEachIndexed { order, pe ->
                    repeat(pe.sets) { s ->
                        dao.insertSet(SetEntity(sessionId = sid, exerciseId = pe.exerciseId, exerciseOrder = order, setIndex = s,
                            weightKg = 40.0 + i * 2.5, reps = pe.repMin + (i % 3), rir = 2, isPr = s == 0 && i > 2, loggedAt = start + order * 600_000L))
                    }
                }
            }
            listOf(79.2, 78.8, 78.9, 78.3, 78.0).forEachIndexed { i, kg -> dao.insertBodyWeight(BodyWeightEntity(date = now - (20 - i * 5) * day, kg = kg)) }
        }
        rule.setContent { FitPlanTheme { AppRoot() } }
        rule.waitUntil(10_000) { rule.onAllNodesWithText("היום").fetchSemanticsNodes().isNotEmpty() }
        shot("01_today")
        click("תוכנית")
        shot("02_program")
        click("התקדמות")
        shot("03_progress")
        click("תרגילים", 0)
        shot("04_progress_exercises")
        click("משקל גוף")
        shot("05_body")
        click("ספרייה")
        shot("06_library")
        click("הגדרות")
        shot("07_settings")
        click("המדריך", sub = true)
        shot("08_guide")
        rule.activity.onBackPressedDispatcher.onBackPressed()
        click("היום")
        click("התחל אימון", sub = true)
        rule.waitUntil(10_000) { rule.onAllNodesWithText("רשום סט", substring = true).fetchSemanticsNodes().isNotEmpty() }
        shot("09_workout")
        click("רשום סט", sub = true)
        rule.waitUntil(10_000) { rule.onAllNodesWithText("סט 2").fetchSemanticsNodes().isNotEmpty() }
        shot("10_workout_rest")
        click("סיום")
        shot("11_finish_dialog")
        click("סיים ושמור")
        rule.waitUntil(10_000) { rule.onAllNodesWithText("כל הכבוד", substring = true).fetchSemanticsNodes().isNotEmpty() }
        rule.mainClock.advanceTimeBy(600)
        shot("12_summary")
        click("סגור")
        click("ספרייה")
        click("בירד דוג")
        shot("13_exercise_detail")
        rule.activity.onBackPressedDispatcher.onBackPressed()
        click("הגדרות")
        click("ערוך תשובות לשאלון")
        shot("14_onboarding_equipment")
        click("המשך", sub = true)
        shot("15_onboarding_next")
    }
}
