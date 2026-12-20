package com.fitplan.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import com.fitplan.app.ui.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.fitplan.app.FitPlanApp
import com.fitplan.app.model.Units
import com.fitplan.app.ui.components.pressable
import com.fitplan.app.ui.guide.GuideScreen
import com.fitplan.app.ui.library.ExerciseDetailScreen
import com.fitplan.app.ui.library.LibraryScreen
import com.fitplan.app.ui.onboarding.OnboardingScreen
import com.fitplan.app.ui.program.ProgramScreen
import com.fitplan.app.ui.progress.ExerciseProgressScreen
import com.fitplan.app.ui.progress.ProgressScreen
import com.fitplan.app.ui.settings.SettingsScreen
import com.fitplan.app.ui.theme.FP
import com.fitplan.app.ui.today.TodayScreen
import com.fitplan.app.ui.workout.SessionSummaryScreen
import com.fitplan.app.ui.workout.WorkoutScreen
import com.fitplan.app.update.UpdateDialogs

private enum class TabItem(val route: String, val he: String) {
    TODAY("today", "היום"), PROGRAM("program", "תוכנית"), PROGRESS("progress", "התקדמות"),
    LIBRARY("library", "ספרייה"), SETTINGS("settings", "הגדרות"),
}

@Composable
fun AppRoot() {
    val vm: AppViewModel = viewModel()
    val app = LocalContext.current.applicationContext as FitPlanApp
    val loaded by vm.loaded.collectAsStateWithLifecycle()
    val active by vm.activeSession.collectAsStateWithLifecycle()
    val updateState by app.updates.state.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route

    Box(Modifier.fillMaxSize().background(FP.Bg)) {
        val l = loaded
        when {
            l == null -> Unit // Still reading from disk (the splash covers this).
            l.profile == null || l.program == null -> Box(Modifier.statusBarsPadding().navigationBarsPadding()) {
                OnboardingScreen(initial = l.profile, onCancel = null) { p -> vm.finishOnboarding(p) {} }
            }
            else -> Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).statusBarsPadding()) { Nav(nav, vm) }
                AnimatedVisibility(
                    visible = TabItem.entries.any { it.route == route },
                    enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut(),
                ) { BottomBar(route) { r -> nav.navigate(r) { popUpTo("today") { saveState = true }; launchSingleTop = true; restoreState = true } } }
                if (TabItem.entries.none { it.route == route }) Box(Modifier.navigationBarsPadding())
            }
        }
        // Never interrupt a workout with update prompts.
        if (active == null && route != "workout") {
            UpdateDialogs(app.updates, updateState) {
                runCatching { app.startActivity(app.updates.unknownSourcesIntent().addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }
        }
    }
}

@Composable
private fun Nav(nav: NavHostController, vm: AppViewModel) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val units = profile?.units ?: Units.KG
    NavHost(nav, startDestination = "today") {
        composable("today") {
            TodayScreen(
                vm,
                onStart = { day -> vm.startWorkout(day) { nav.navigate("workout") } },
                onContinue = { nav.navigate("workout") },
                onGuide = { nav.navigate("guide") },
                onOpenExercise = { nav.navigate("exercise/$it") },
            )
        }
        composable("program") {
            ProgramScreen(vm, onOpenExercise = { nav.navigate("exercise/$it") }, onEditAnswers = { nav.navigate("edit") }, onGuide = { nav.navigate("guide") })
        }
        composable("progress") {
            ProgressScreen(vm, onOpenExercise = { nav.navigate("exprogress/$it") }, onOpenSession = { nav.navigate("session/$it") })
        }
        composable("library") { LibraryScreen(profile) { nav.navigate("exercise/$it") } }
        composable("settings") {
            SettingsScreen(vm, onEditAnswers = { nav.navigate("edit") }, onGuide = { nav.navigate("guide") }, onReset = {})
        }
        composable("guide") { GuideScreen { nav.popBackStack() } }
        composable("edit") {
            OnboardingScreen(initial = profile, onCancel = { nav.popBackStack() }) { p -> vm.updateAnswers(p) { nav.popBackStack() } }
        }
        composable("workout") {
            WorkoutScreen(
                onBack = { nav.popBackStack() },
                onFinished = { id ->
                    nav.popBackStack("today", inclusive = false)
                    if (id != null) nav.navigate("summary/$id")
                },
                onOpenExercise = { nav.navigate("exercise/$it") },
            )
        }
        composable("summary/{id}", listOf(navArgument("id") { type = NavType.LongType })) { e ->
            SessionSummaryScreen(e.arguments!!.getLong("id"), units, celebrate = true, onClose = { nav.popBackStack() })
        }
        composable("session/{id}", listOf(navArgument("id") { type = NavType.LongType })) { e ->
            val id = e.arguments!!.getLong("id")
            SessionSummaryScreen(id, units, celebrate = false, onClose = { nav.popBackStack() },
                onDelete = { vm.deleteSession(id); nav.popBackStack() })
        }
        composable("exercise/{id}") { e ->
            ExerciseDetailScreen(e.arguments?.getString("id").orEmpty(), onBack = { nav.popBackStack() })
        }
        composable("exprogress/{id}") { e ->
            val id = e.arguments?.getString("id").orEmpty()
            ExerciseProgressScreen(vm, id, onBack = { nav.popBackStack() }, onDetails = { nav.navigate("exercise/$id") })
        }
    }
}

@Composable
private fun BottomBar(route: String?, onSelect: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(FP.Surface).navigationBarsPadding().padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceAround,
    ) {
        TabItem.entries.forEach { t ->
            val selected = route == t.route
            val a by animateFloatAsState(if (selected) 1f else 0f, label = "tab")
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).pressable { onSelect(t.route) }.padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.clip(RoundedCornerShape(14.dp)).background(FP.Volt.copy(alpha = 0.16f * a)).padding(horizontal = 16.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val c = if (selected) FP.Volt else FP.TextDim
                    Canvas(Modifier.size(24.dp)) { drawTabIcon(t, c) }
                }
                Text(t.he, style = MaterialTheme.typography.labelMedium, color = if (selected) FP.Volt else FP.TextDim,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}

/** Code-drawn line icons for the bottom bar (24×24 grid). */
private fun DrawScope.drawTabIcon(t: TabItem, c: Color) {
    val u = size.width / 24f
    val st = Stroke(width = 2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun p(x: Float, y: Float) = Offset(x * u, y * u)
    when (t) {
        TabItem.TODAY -> { // lightning bolt
            val path = Path().apply { moveTo(13f * u, 2f * u); lineTo(5f * u, 14f * u); lineTo(11.5f * u, 14f * u); lineTo(10.5f * u, 22f * u); lineTo(19f * u, 10f * u); lineTo(12.5f * u, 10f * u); close() }
            drawPath(path, c, style = st)
        }
        TabItem.PROGRAM -> { // calendar
            drawRoundRect(c, p(3f, 5f), Size(18f * u, 16f * u), androidx.compose.ui.geometry.CornerRadius(3f * u), style = st)
            drawLine(c, p(3f, 10f), p(21f, 10f), st.width)
            drawLine(c, p(8f, 3f), p(8f, 7f), st.width, StrokeCap.Round)
            drawLine(c, p(16f, 3f), p(16f, 7f), st.width, StrokeCap.Round)
            drawCircle(c, 1.4f * u, p(8f, 15f)); drawCircle(c, 1.4f * u, p(12f, 15f)); drawCircle(c, 1.4f * u, p(16f, 15f))
        }
        TabItem.PROGRESS -> { // rising chart
            val path = Path().apply { moveTo(3f * u, 18f * u); lineTo(9f * u, 12f * u); lineTo(13f * u, 15f * u); lineTo(21f * u, 6f * u) }
            drawPath(path, c, style = st)
            val head = Path().apply { moveTo(15.5f * u, 6f * u); lineTo(21f * u, 6f * u); lineTo(21f * u, 11.5f * u) }
            drawPath(head, c, style = st)
            drawLine(c, p(3f, 21f), p(21f, 21f), st.width, StrokeCap.Round)
        }
        TabItem.LIBRARY -> { // dumbbell
            drawLine(c, p(7f, 12f), p(17f, 12f), st.width, StrokeCap.Round)
            drawRoundRect(c, p(3.5f, 7f), Size(3.5f * u, 10f * u), androidx.compose.ui.geometry.CornerRadius(1.2f * u), style = st)
            drawRoundRect(c, p(17f, 7f), Size(3.5f * u, 10f * u), androidx.compose.ui.geometry.CornerRadius(1.2f * u), style = st)
            drawLine(c, p(1.5f, 12f), p(3.5f, 12f), st.width, StrokeCap.Round)
            drawLine(c, p(20.5f, 12f), p(22.5f, 12f), st.width, StrokeCap.Round)
        }
        TabItem.SETTINGS -> { // sliders
            listOf(6f to 9f, 12f to 16f, 18f to 7f).forEach { (y, x) ->
                drawLine(c, p(3f, y), p(21f, y), st.width, StrokeCap.Round)
                drawCircle(FP.Surface, 2.6f * u, p(x, y))
                drawCircle(c, 2.6f * u, p(x, y), style = st)
            }
        }
    }
}
