package com.fitplan.app.ui.workout

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import com.fitplan.app.ui.components.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fitplan.app.anim.ExerciseAnimation
import com.fitplan.app.data.db.SetEntity
import com.fitplan.app.engine.ProgramGenerator
import com.fitplan.app.engine.Progression
import com.fitplan.app.engine.UnitFmt
import com.fitplan.app.library.ExerciseLibrary
import com.fitplan.app.model.LoadType
import com.fitplan.app.model.Units
import com.fitplan.app.timer.RestTimer
import com.fitplan.app.ui.components.BtnStyle
import com.fitplan.app.ui.components.ChoiceChip
import com.fitplan.app.ui.components.FPButton
import com.fitplan.app.ui.components.FPCard
import com.fitplan.app.ui.components.Pill
import com.fitplan.app.ui.components.ProgressBar
import com.fitplan.app.ui.components.RoundIconButton
import com.fitplan.app.ui.components.TopBar
import com.fitplan.app.ui.components.fmtRest
import com.fitplan.app.ui.library.ExerciseRow
import com.fitplan.app.ui.program.line
import com.fitplan.app.ui.theme.FP
import kotlin.math.roundToInt

@Composable
fun WorkoutScreen(onBack: () -> Unit, onFinished: (Long?) -> Unit, onOpenExercise: (String) -> Unit) {
    val vm: WorkoutViewModel = viewModel()
    LaunchedEffect(Unit) { vm.load() }
    val ui by vm.ui.collectAsStateWithLifecycle()
    val sets by vm.sets.collectAsStateWithLifecycle()
    val pr by vm.pr.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Keep the screen on while working out.
    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    // The rest timer notification needs this permission on Android 13+.
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    val u = ui
    if (u == null) {
        Column(Modifier.fillMaxSize()) {
            TopBar("אימון", onBack)
            Text("אין אימון פעיל.", Modifier.padding(16.dp))
        }
        return
    }

    var confirmFinish by remember { mutableStateOf(false) }
    var swapFor by remember { mutableStateOf<WorkoutItem?>(null) }
    var showWarmup by remember { mutableStateOf(true) }
    val elapsed by produceState(0L, u.session.startedAt) {
        while (true) { value = System.currentTimeMillis() - u.session.startedAt; kotlinx.coroutines.delay(1000) }
    }
    val plannedSets = u.items.filter { it.order !in u.extras.skipped }.sumOf { it.target.sets }
    val doneSets = sets.size
    val listState = rememberLazyListState()

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopBar(u.day.title, onBack) {
                Text(clock(elapsed), color = FP.Cyan, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 8.dp))
                FPButton("סיום", height = 38.dp, style = BtnStyle.Secondary) { confirmFinish = true }
            }
            Column(Modifier.padding(horizontal = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProgressBar(if (plannedSets == 0) 0f else doneSets / plannedSets.toFloat(), Modifier.weight(1f), height = 10.dp)
                    Text("  $doneSets/$plannedSets סטים", style = MaterialTheme.typography.labelLarge)
                }
                if (u.session.isDeload) Pill("שבוע דילואד – קל ומתאושש", FP.Cyan, Modifier.padding(top = 6.dp))
            }
            RestBanner()
            LazyColumn(
                Modifier.weight(1f), state = listState,
                contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    FPCard(Modifier.fillMaxWidth().animateContentSize(), onClick = { showWarmup = !showWarmup }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("🔥 חימום", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Text(if (showWarmup) "הסתר" else "הצג", color = FP.Volt)
                        }
                        if (showWarmup) u.day.warmup.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
                    }
                }
                items(u.items, key = { it.order }) { item ->
                    val mySets = sets.filter { it.exerciseOrder == item.order }.sortedBy { it.setIndex }
                    ExerciseBlock(
                        item = item,
                        sets = mySets,
                        units = u.profile.units,
                        expanded = item.order == u.extras.current,
                        skipped = item.order in u.extras.skipped,
                        isFirstCompound = item == u.items.firstOrNull { it.exercise.isCompound },
                        onExpand = { vm.select(item.order) },
                        onLog = { kg, reps, rir ->
                            vm.logSet(item, kg, reps, rir) {
                                val total = mySets.size + 1
                                if (total < item.target.sets) {
                                    RestTimer.start(context, item.planned.restSec, item.exercise.he)
                                } else {
                                    // Exercise done: rest, then move to the next one.
                                    val next = u.items.firstOrNull { it.order > item.order && it.order !in u.extras.skipped }
                                    if (next != null) {
                                        RestTimer.start(context, item.planned.restSec, "הבא: ${next.exercise.he}")
                                        vm.select(next.order)
                                    }
                                }
                            }
                        },
                        onDelete = { vm.deleteSet(it) },
                        onSkip = { vm.toggleSkip(item.order) },
                        onSwap = { swapFor = item },
                        onLevelUp = { id -> vm.substitute(item.order, id) },
                        onInfo = { onOpenExercise(item.exercise.id) },
                    )
                }
                item {
                    Spacer(Modifier.height(8.dp))
                    FPButton("סיים אימון", Modifier.fillMaxWidth()) { confirmFinish = true }
                    Spacer(Modifier.height(40.dp))
                }
            }
        }
        PrCelebration(pr) { vm.clearPr() }
    }

    if (confirmFinish) {
        val left = (plannedSets - doneSets).coerceAtLeast(0)
        AlertDialog(
            onDismissRequest = { confirmFinish = false },
            containerColor = FP.Surface2,
            title = { Text(if (doneSets == 0) "לא נרשמו סטים" else "לסיים את האימון?") },
            text = {
                Text(
                    when {
                        doneSets == 0 -> "האימון לא יישמר כי לא נרשם אף סט."
                        left > 0 -> "נשארו עוד $left סטים מתוכננים. אפשר לסיים בכל זאת – מה שנרשם יישמר."
                        else -> "כל הכבוד! כל הסטים הושלמו."
                    }
                )
            },
            confirmButton = {
                FPButton(if (doneSets == 0) "צא בלי לשמור" else "סיים ושמור", height = 44.dp) {
                    confirmFinish = false
                    RestTimer.stop(context)
                    if (doneSets == 0) vm.discard { onFinished(null) } else vm.finish { s -> onFinished(s?.id) }
                }
            },
            dismissButton = { FPButton("המשך להתאמן", style = BtnStyle.Ghost, height = 44.dp) { confirmFinish = false } },
        )
    }

    swapFor?.let { item -> SwapSheet(item, u.profile, onDismiss = { swapFor = null }) { id -> vm.substitute(item.order, id); swapFor = null } }
}

private fun clock(ms: Long): String {
    val s = ms / 1000
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) "$h:${m.toString().padStart(2, '0')}:${sec.toString().padStart(2, '0')}"
    else "${m.toString().padStart(2, '0')}:${sec.toString().padStart(2, '0')}"
}

/** Weight step (in display units) for the +/- buttons. */
private fun weightStep(load: LoadType, units: Units): Double = when {
    units == Units.LB -> if (load == LoadType.BARBELL || load == LoadType.MACHINE) 5.0 else 2.5
    load == LoadType.BARBELL -> 2.5
    load == LoadType.KETTLEBELL -> 4.0
    load == LoadType.MACHINE || load == LoadType.CABLE -> 2.5
    else -> 1.0
}

private fun fmtNum(v: Double): String {
    val r = (v * 100).roundToInt() / 100.0
    return if (r == r.toLong().toDouble()) r.toLong().toString() else r.toString()
}

@Composable
private fun ExerciseBlock(
    item: WorkoutItem,
    sets: List<SetEntity>,
    units: Units,
    expanded: Boolean,
    skipped: Boolean,
    isFirstCompound: Boolean,
    onExpand: () -> Unit,
    onLog: (Double, Int, Int?) -> Unit,
    onDelete: (SetEntity) -> Unit,
    onSkip: () -> Unit,
    onSwap: () -> Unit,
    onLevelUp: (String) -> Unit,
    onInfo: () -> Unit,
) {
    val ex = item.exercise
    val t = item.target
    val done = sets.size >= t.sets
    val accent = when { skipped -> FP.TextFaint; done -> FP.Success; else -> FP.Volt }
    FPCard(
        Modifier.fillMaxWidth().animateContentSize(),
        selected = expanded && !skipped, accent = accent,
        onClick = if (expanded) null else onExpand,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(34.dp).clip(CircleShape).background(if (done) FP.Success else FP.Surface3),
                contentAlignment = Alignment.Center,
            ) {
                Text(if (done) "✓" else "${item.order + 1}", color = if (done) Color(0xFF06210F) else FP.Text, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(ex.he, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                    color = if (skipped) FP.TextFaint else FP.Text)
                Text(
                    if (skipped) "דולג" else "${sets.size}/${t.sets} סטים · ${t.repMin}–${t.repMax} חזרות · RIR ${t.rir}",
                    style = MaterialTheme.typography.bodySmall, color = FP.TextDim,
                )
            }
        }
        if (!expanded) return@FPCard

        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.Top) {
            FPCard(Modifier.size(110.dp), padding = PaddingValues(4.dp), onClick = onInfo) {
                ExerciseAnimation(ex, Modifier.fillMaxSize())
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(t.headline, color = FP.Volt, fontWeight = FontWeight.SemiBold)
                t.weightKg?.let { Text("משקל מוצע: ${UnitFmt.withUnit(it, units)}", style = MaterialTheme.typography.bodyMedium) }
                t.detail?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = FP.TextDim) }
                item.planned.tempo?.let { Text("קצב: $it", style = MaterialTheme.typography.bodySmall) }
                Text("מנוחה: ${fmtRest(item.planned.restSec)}", style = MaterialTheme.typography.bodySmall, color = FP.TextDim)
            }
        }
        if (item.last.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                "פעם קודמת: " + item.last.joinToString("  ·  ") { s ->
                    (if (s.weightKg > 0) "${UnitFmt.fmt(s.weightKg, units)}×" else "") + "${s.reps}"
                },
                style = MaterialTheme.typography.bodyMedium, color = FP.Cyan,
            )
        }
        if (isFirstCompound && sets.isEmpty() && ex.load != LoadType.BODYWEIGHT && ex.load != LoadType.BAND) {
            val w = t.weightKg ?: item.last.maxOfOrNull { it.weightKg }?.takeIf { it > 0 }
            Spacer(Modifier.height(6.dp))
            Text(
                "סטי עלייה (לא נספרים): " + if (w != null)
                    "8 × ${UnitFmt.withUnit(Progression.roundWeight(w * 0.5, ex, units), units)}, 4 × ${UnitFmt.withUnit(Progression.roundWeight(w * 0.75, ex, units), units)}"
                else "2 סטים קלים (8 ואז 4 חזרות) לפני הסט הראשון",
                style = MaterialTheme.typography.bodySmall, color = FP.Ember,
            )
        }
        t.levelUpTo?.let { id ->
            ExerciseLibrary[id]?.let { next ->
                Spacer(Modifier.height(8.dp))
                FPButton("⬆ עבור ל${next.he}", Modifier.fillMaxWidth(), style = BtnStyle.Secondary, height = 44.dp) { onLevelUp(id) }
            }
        }

        if (sets.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            sets.forEachIndexed { i, s -> LoggedSetRow(i, s, units) { onDelete(s) } }
        }

        if (!skipped) {
            Spacer(Modifier.height(10.dp))
            SetEditor(item, sets, units, onLog)
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FPButton("החלף תרגיל", Modifier.weight(1f), style = BtnStyle.Ghost, height = 42.dp, onClick = onSwap)
            FPButton(if (skipped) "בטל דילוג" else "דלג", Modifier.weight(1f), style = BtnStyle.Ghost, height = 42.dp, onClick = onSkip)
        }
    }
}

@Composable
private fun LoggedSetRow(i: Int, s: SetEntity, units: Units, onDelete: () -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(12.dp)).background(FP.Surface2)
            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("סט ${i + 1}", color = FP.TextDim, modifier = Modifier.width(52.dp))
        Text(
            (if (s.weightKg > 0) "${UnitFmt.withUnit(s.weightKg, units)} × " else "") + "${s.reps} חזרות",
            fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f),
        )
        s.rir?.let { Text("RIR $it", color = FP.TextDim, style = MaterialTheme.typography.bodySmall) }
        if (s.isPr) Text(" 🏆", fontSize = 16.sp)
        RoundIconButton("×", size = 36) { confirm = true }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        containerColor = FP.Surface2,
        title = { Text("למחוק את סט ${i + 1}?") },
        confirmButton = { FPButton("מחק", style = BtnStyle.Danger, height = 44.dp) { onDelete(); confirm = false } },
        dismissButton = { FPButton("ביטול", style = BtnStyle.Ghost, height = 44.dp) { confirm = false } },
    )
}

/** Big-button editor for the next set: weight, reps and reps-in-reserve. */
@Composable
private fun SetEditor(item: WorkoutItem, sets: List<SetEntity>, units: Units, onLog: (Double, Int, Int?) -> Unit) {
    val ex = item.exercise
    val t = item.target
    val haptic = LocalHapticFeedback.current
    val weighted = ex.load != LoadType.BODYWEIGHT && ex.load != LoadType.BAND
    val lastSet = sets.lastOrNull()
    val initialKg = lastSet?.weightKg ?: t.weightKg ?: item.last.firstOrNull()?.weightKg ?: 0.0
    val initialReps = lastSet?.reps ?: item.last.getOrNull(sets.size)?.reps?.coerceIn(t.repMin, t.repMax + 3) ?: t.repMin
    // Re-initialise when the exercise changes.
    var weight by remember(ex.id) { mutableDoubleStateOf(UnitFmt.toDisplay(initialKg, units).let { (it * 4).roundToInt() / 4.0 }) }
    var reps by remember(ex.id) { mutableIntStateOf(initialReps) }
    var rir by remember(ex.id) { mutableStateOf<Int?>(t.rir) }
    var addedWeight by remember(ex.id) { mutableStateOf(!weighted && initialKg > 0) }
    val step = weightStep(ex.load, units)

    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(FP.Bg).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("סט ${sets.size + 1}" + if (sets.size >= t.sets) " (נוסף)" else "", style = MaterialTheme.typography.titleSmall, color = FP.TextDim)
        if (weighted || addedWeight) {
            NumberRow(
                label = if (weighted) "משקל (${units.short})" else "משקל נוסף (${units.short})",
                value = fmtNum(weight),
                onMinus = { weight = (weight - step).coerceAtLeast(0.0) },
                onPlus = { weight += step },
            )
        } else if (ex.load == LoadType.BODYWEIGHT) {
            FPButton("+ הוסף משקל (אפוד/תיק)", style = BtnStyle.Ghost, height = 40.dp) { addedWeight = true }
        }
        NumberRow(
            label = "חזרות${if (item.planned.perSide) " (לכל צד)" else ""}",
            value = "$reps",
            onMinus = { reps = (reps - 1).coerceAtLeast(0) },
            onPlus = { reps = (reps + 1).coerceAtMost(100) },
        )
        Text("כמה חזרות נשארו לך במאגר? (RIR)", style = MaterialTheme.typography.bodySmall, color = FP.TextDim)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(0, 1, 2, 3, 4).forEach { v ->
                ChoiceChip(if (v == 4) "4+" else "$v", rir == v, Modifier.weight(1f)) { rir = if (rir == v) null else v }
            }
        }
        FPButton("✓ רשום סט", Modifier.fillMaxWidth(), height = 60.dp, enabled = reps > 0) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            val kg = if (weighted || addedWeight) UnitFmt.toKg(weight, units) else 0.0
            onLog(kg, reps, rir)
        }
    }
}

@Composable
private fun NumberRow(label: String, value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    Column {
        Text(label, style = MaterialTheme.typography.bodySmall, color = FP.TextDim)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            RoundIconButton("−", size = 60, onClick = onMinus)
            Text(value, Modifier.weight(1f), style = MaterialTheme.typography.displaySmall, color = FP.Volt, textAlign = TextAlign.Center)
            RoundIconButton("+", size = 60, onClick = onPlus)
        }
    }
}

/** Countdown shown while resting. The service keeps it running (and rings) with the screen off. */
@Composable
private fun RestBanner() {
    val context = LocalContext.current
    val state by RestTimer.state.collectAsStateWithLifecycle()
    val now by produceState(System.currentTimeMillis(), state) {
        while (true) { value = System.currentTimeMillis(); kotlinx.coroutines.delay(200) }
    }
    val s = state
    val remaining = if (s == null) 0L else (s.endAt - now).coerceAtLeast(0)
    AnimatedVisibility(
        visible = s != null && remaining > 0,
        enter = slideInVertically() + fadeIn(), exit = slideOutVertically() + fadeOut(),
    ) {
        if (s == null) return@AnimatedVisibility
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).clip(RoundedCornerShape(22.dp))
                .background(Brush.horizontalGradient(listOf(FP.Surface3, FP.Surface2))).padding(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("מנוחה", color = FP.TextDim, style = MaterialTheme.typography.labelLarge)
                    Text(clock(remaining + 999), style = MaterialTheme.typography.displayMedium, color = FP.Cyan, fontWeight = FontWeight.Bold)
                    Text(s.label, style = MaterialTheme.typography.bodySmall, color = FP.TextDim)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FPButton("−15", style = BtnStyle.Secondary, height = 40.dp) { RestTimer.add(context, -15) }
                        FPButton("+15", style = BtnStyle.Secondary, height = 40.dp) { RestTimer.add(context, 15) }
                    }
                    FPButton("דלג", style = BtnStyle.Ghost, height = 40.dp) { RestTimer.stop(context) }
                }
            }
            Spacer(Modifier.height(8.dp))
            ProgressBar(remaining / (s.totalSec * 1000f), height = 6.dp,
                color = Brush.horizontalGradient(listOf(FP.Cyan, FP.Volt)))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwapSheet(item: WorkoutItem, profile: com.fitplan.app.model.Profile, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val alts = remember(item.exercise.id) { ProgramGenerator.alternatives(item.exercise, profile).take(25) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = FP.Surface) {
        Text("החלפה לאימון הזה", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 16.dp))
        Text("מכשיר תפוס? בחר חלופה. כדי להחליף לצמיתות – השתמש במסך התוכנית.", color = FP.TextDim, modifier = Modifier.padding(horizontal = 16.dp))
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (alts.isEmpty()) item { Text("אין חלופות זמינות.") }
            items(alts, key = { it.id }) { a -> ExerciseRow(a, trailing = if (a.pattern == item.exercise.pattern) "אותה תנועה" else null) { onPick(a.id) } }
        }
    }
}

/** Full-screen celebration when a personal record is logged. */
@Composable
private fun PrCelebration(name: String?, onDone: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(name) {
        if (name != null) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            kotlinx.coroutines.delay(2600)
            onDone()
        }
    }
    AnimatedVisibility(name != null, enter = fadeIn() + scaleIn(initialScale = 0.7f), exit = fadeOut()) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
            Confetti(Modifier.fillMaxSize())
            Column(
                Modifier.clip(RoundedCornerShape(28.dp)).background(FP.Surface2).padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("🏆", fontSize = 64.sp)
                Text("שיא אישי חדש!", style = MaterialTheme.typography.headlineMedium, color = FP.Volt, fontWeight = FontWeight.Black)
                Text(name ?: "", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
