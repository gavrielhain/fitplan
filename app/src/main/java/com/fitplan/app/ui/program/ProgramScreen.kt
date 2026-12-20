package com.fitplan.app.ui.program

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import com.fitplan.app.ui.components.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitplan.app.engine.ProgramGenerator
import com.fitplan.app.engine.Progression
import com.fitplan.app.library.ExerciseLibrary
import com.fitplan.app.model.MuscleGroup
import com.fitplan.app.model.PlannedExercise
import com.fitplan.app.ui.AppViewModel
import com.fitplan.app.ui.components.BtnStyle
import com.fitplan.app.ui.components.FPButton
import com.fitplan.app.ui.components.FPCard
import com.fitplan.app.ui.components.Pill
import com.fitplan.app.ui.components.ProgressBar
import com.fitplan.app.ui.components.SectionTitle
import com.fitplan.app.ui.components.TopBar
import com.fitplan.app.ui.components.fmtRest
import com.fitplan.app.ui.library.ExerciseRow
import com.fitplan.app.ui.theme.FP

/** Formats a prescription line, e.g. "3 × 8–12 · RIR 2 · מנוחה 2:30". */
fun PlannedExercise.line(): String =
    "$sets × $repMin–$repMax${if (perSide) " לכל צד" else ""} · RIR $rir · מנוחה ${fmtRest(restSec)}"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgramScreen(vm: AppViewModel, onOpenExercise: (String) -> Unit, onEditAnswers: () -> Unit, onGuide: () -> Unit) {
    val program by vm.program.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val prog = program ?: return
    var swapTarget by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var confirmRegen by remember { mutableStateOf(false) }
    var showWhy by remember { mutableStateOf(false) }
    val now = System.currentTimeMillis()

    Column(Modifier.fillMaxSize()) {
        TopBar("התוכנית שלי")
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FPCard(Modifier.fillMaxWidth(), selected = true) {
                Text(prog.split.he, style = MaterialTheme.typography.headlineSmall, color = FP.Volt)
                Text(prog.split.explain, color = FP.TextDim)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("שבוע ${Progression.weekIndex(prog, now)}")
                    Pill("דילואד כל ${prog.deloadEveryWeeks} שבועות", FP.Cyan)
                }
                Spacer(Modifier.height(8.dp))
                FPButton(if (showWhy) "הסתר הסבר" else "למה התוכנית בנויה כך?", style = BtnStyle.Ghost, height = 44.dp) { showWhy = !showWhy }
                AnimatedVisibility(showWhy) {
                    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        prog.reasoning.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
                        Text("למדריך המלא ←", color = FP.Volt, modifier = Modifier.padding(top = 4.dp).let { it }, fontWeight = FontWeight.Bold)
                        FPButton("פתח את המדריך", style = BtnStyle.Secondary, height = 44.dp, onClick = onGuide)
                    }
                }
            }
            prog.notes.forEach { n ->
                FPCard(Modifier.fillMaxWidth(), accent = FP.Ember, selected = true) { Text("💡 $n") }
            }

            prog.days.forEachIndexed { di, day ->
                SectionTitle(day.title + (day.weekday?.let { " · יום ${it.he}" } ?: "")) {
                    Pill("~${day.estimatedMinutes} דק׳", FP.Cyan)
                }
                Text(day.focus, color = FP.TextDim, modifier = Modifier.padding(bottom = 4.dp))
                day.exercises.forEachIndexed { ei, pe ->
                    val e = ExerciseLibrary[pe.exerciseId] ?: return@forEachIndexed
                    FPCard(Modifier.fillMaxWidth(), padding = PaddingValues(14.dp), onClick = { onOpenExercise(e.id) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(e.he, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(pe.line(), color = FP.Volt, style = MaterialTheme.typography.bodyMedium)
                                pe.tempo?.let { Text("קצב: $it", style = MaterialTheme.typography.bodySmall) }
                                pe.note?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                            }
                            Spacer(Modifier.width(8.dp))
                            FPButton("החלף", style = BtnStyle.Secondary, height = 40.dp) { swapTarget = di to ei }
                        }
                    }
                }
                Column(Modifier.padding(top = 4.dp)) {
                    Text("חימום:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    day.warmup.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                }
            }

            SectionTitle("נפח שבועי לכל שריר")
            FPCard(Modifier.fillMaxWidth()) {
                Text("סטים קשים בשבוע (שריר משני = חצי סט) מול היעד", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                MuscleGroup.entries.forEach { g ->
                    val v = prog.weeklyVolume[g] ?: 0.0
                    val t = prog.volumeTargets[g] ?: 10
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(g.he, Modifier.width(84.dp), style = MaterialTheme.typography.bodyMedium)
                        ProgressBar((v / 20.0).toFloat(), Modifier.weight(1f), height = 10.dp,
                            color = if (v >= t * 0.8) FP.VoltGradient else FP.EmberGradient)
                        Text("${fmt1(v)}/$t", Modifier.width(56.dp).padding(start = 8.dp), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            SectionTitle("פעולות")
            FPButton("צור תוכנית מחדש", Modifier.fillMaxWidth(), style = BtnStyle.Secondary) { confirmRegen = true }
            FPButton("ערוך תשובות לשאלון", Modifier.fillMaxWidth(), style = BtnStyle.Secondary, onClick = onEditAnswers)
            FPButton("התחל שבוע דילואד עכשיו", Modifier.fillMaxWidth(), style = BtnStyle.Ghost) { vm.deloadNow() }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmRegen) AlertDialog(
        onDismissRequest = { confirmRegen = false },
        containerColor = FP.Surface2,
        title = { Text("ליצור תוכנית מחדש?") },
        text = { Text("התוכנית תיבנה מחדש לפי התשובות שלך (החלפות תרגילים יאופסו). ההיסטוריה נשמרת.") },
        confirmButton = { FPButton("צור מחדש", height = 44.dp) { vm.regenerate(); confirmRegen = false } },
        dismissButton = { FPButton("ביטול", style = BtnStyle.Ghost, height = 44.dp) { confirmRegen = false } },
    )

    val target = swapTarget
    if (target != null && profile != null) {
        val (di, ei) = target
        val current = prog.days.getOrNull(di)?.exercises?.getOrNull(ei)?.let { ExerciseLibrary[it.exerciseId] }
        if (current != null) {
            val alts = remember(current.id, profile) { ProgramGenerator.alternatives(current, profile!!).take(25) }
            ModalBottomSheet(onDismissRequest = { swapTarget = null }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = FP.Surface) {
                Text("החלפה ל${current.he}", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 16.dp))
                Text("חלופות שמתאימות לציוד ולמגבלות שלך, שמאמנות את אותם שרירים", color = FP.TextDim, modifier = Modifier.padding(horizontal = 16.dp))
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (alts.isEmpty()) item { Text("אין חלופות זמינות עם הציוד הנוכחי.") }
                    items(alts, key = { it.id }) { a ->
                        ExerciseRow(a, trailing = if (a.pattern == current.pattern) "אותה תנועה" else null) {
                            vm.swap(di, ei, a.id); swapTarget = null
                        }
                    }
                }
            }
        }
    }
}

fun fmt1(v: Double): String = if (v == v.toLong().toDouble()) v.toLong().toString() else String.format(java.util.Locale.US, "%.1f", v)
