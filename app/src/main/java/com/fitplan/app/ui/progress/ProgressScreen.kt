package com.fitplan.app.ui.progress

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import com.fitplan.app.ui.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitplan.app.engine.ChartPoint
import com.fitplan.app.engine.Reports
import com.fitplan.app.engine.UnitFmt
import com.fitplan.app.library.ExerciseLibrary
import com.fitplan.app.model.MuscleGroup
import com.fitplan.app.model.Units
import com.fitplan.app.ui.AppViewModel
import com.fitplan.app.ui.components.BtnStyle
import com.fitplan.app.ui.components.ChoiceChip
import com.fitplan.app.ui.components.FPButton
import com.fitplan.app.ui.components.FPCard
import com.fitplan.app.ui.components.Pill
import com.fitplan.app.ui.components.RoundIconButton
import com.fitplan.app.ui.components.SectionTitle
import com.fitplan.app.ui.components.StatTile
import com.fitplan.app.ui.components.TopBar
import com.fitplan.app.ui.components.fmtDate
import com.fitplan.app.ui.components.fmtDuration
import com.fitplan.app.ui.program.fmt1
import com.fitplan.app.ui.theme.FP
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private enum class Tab(val he: String) { OVERVIEW("סקירה"), EXERCISES("תרגילים"), BODY("משקל גוף"), HISTORY("היסטוריה") }

@Composable
fun ProgressScreen(vm: AppViewModel, onOpenExercise: (String) -> Unit, onOpenSession: (Long) -> Unit) {
    var tab by rememberSaveable { mutableStateOf(Tab.OVERVIEW) }
    Column(Modifier.fillMaxSize()) {
        TopBar("התקדמות")
        Row(Modifier.padding(horizontal = 16.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Tab.entries.forEach { t -> ChoiceChip(t.he, tab == t) { tab = t } }
        }
        Spacer(Modifier.height(8.dp))
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (tab) {
                Tab.OVERVIEW -> Overview(vm)
                Tab.EXERCISES -> ExercisesTab(vm, onOpenExercise)
                Tab.BODY -> BodyTab(vm)
                Tab.HISTORY -> HistoryTab(vm, onOpenSession)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun Overview(vm: AppViewModel) {
    val sessions by vm.sessions.collectAsStateWithLifecycle()
    val sets by vm.allSets.collectAsStateWithLifecycle()
    val program by vm.program.collectAsStateWithLifecycle()
    val now = remember { System.currentTimeMillis() }
    val dates = sessions.mapNotNull { it.finishedAt ?: it.startedAt }
    val perWeek = program?.days?.size ?: 3
    val streak = Reports.weekStreak(dates, now, minSessions = (perWeek - 1).coerceAtLeast(1))
    val consistency = Reports.consistency(dates, now, perWeek)
    val report = remember(sets, sessions, program) { Reports.weekly(sets, dates, program, now) }

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatTile("${sessions.size}", "אימונים", Modifier.weight(1f))
        StatTile("$streak", "שבועות ברצף", Modifier.weight(1f), FP.Ember)
        StatTile("$consistency%", "עקביות (4 שב׳)", Modifier.weight(1f), FP.Cyan)
    }
    SectionTitle("דוח שבועי")
    FPCard(Modifier.fillMaxWidth()) {
        Text("${report.sessions}/${report.planned} אימונים · ${report.totalSets} סטים ב-7 הימים האחרונים", fontWeight = FontWeight.Bold)
        if (report.improved.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text("📈 השתפרו", color = FP.Success, fontWeight = FontWeight.Bold)
            report.improved.take(6).forEach { Text("• ${it.name} (+${fmt1(it.changePct)}%)") }
        }
        if (report.stalled.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text("⏸ תקועים", color = FP.Ember, fontWeight = FontWeight.Bold)
            report.stalled.take(6).forEach { Text("• ${it.name}") }
        }
        if (report.declined.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text("📉 ירדו", color = FP.Danger, fontWeight = FontWeight.Bold)
            report.declined.take(6).forEach { Text("• ${it.name} (${fmt1(it.changePct)}%)") }
        }
        if (report.suggestions.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text("💡 המלצות", color = FP.Volt, fontWeight = FontWeight.Bold)
            report.suggestions.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
        }
        if (report.deloadSuggested) {
            Spacer(Modifier.height(8.dp))
            FPButton("התחל דילואד עכשיו", Modifier.fillMaxWidth(), style = BtnStyle.Secondary, height = 44.dp) { vm.deloadNow() }
        }
        if (sessions.isEmpty()) Text("השלם את האימון הראשון כדי לקבל דוח.", color = FP.TextDim)
    }

    SectionTitle("נפח שבועי לפי שריר")
    var group by rememberSaveable { mutableStateOf(MuscleGroup.CHEST) }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        MuscleGroup.entries.forEach { g -> ChoiceChip(g.he, group == g) { group = g } }
    }
    val weekly = remember(sets) { Reports.weeklyGroupVolume(sets, now, 8) }
    val fmt = DateTimeFormatter.ofPattern("d/M")
    FPCard(Modifier.fillMaxWidth()) {
        val target = program?.volumeTargets?.get(group)?.toDouble()
        Text("סטים קשים בשבוע – ${group.he}" + (target?.let { " (יעד ${it.toInt()})" } ?: ""), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(8.dp))
        BarChart(weekly.map { it.second[group] ?: 0.0 }, weekly.map { it.first.format(fmt) }, target = target)
    }
}

@Composable
private fun ExercisesTab(vm: AppViewModel, onOpen: (String) -> Unit) {
    val sets by vm.allSets.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val units = profile?.units ?: Units.KG
    val byEx = remember(sets) { sets.groupBy { it.set.exerciseId }.entries.sortedByDescending { e -> e.value.maxOf { it.date } } }
    if (byEx.isEmpty()) Text("עדיין לא נרשמו סטים. אחרי האימון הראשון יופיעו כאן גרפים לכל תרגיל.", color = FP.TextDim)
    byEx.forEach { (id, list) ->
        val ex = ExerciseLibrary[id] ?: return@forEach
        val best = list.maxBy { com.fitplan.app.engine.Progression.score(com.fitplan.app.engine.SetPerf(it.set.weightKg, it.set.reps)) }
        FPCard(Modifier.fillMaxWidth(), padding = PaddingValues(14.dp), onClick = { onOpen(id) }) {
            Text(ex.he, fontWeight = FontWeight.Bold)
            Text(
                "שיא: " + (if (best.set.weightKg > 0) "${UnitFmt.withUnit(best.set.weightKg, units)} × " else "") + "${best.set.reps}" +
                    " · ${list.map { it.set.sessionId }.distinct().size} אימונים",
                color = FP.TextDim, style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

/** Charts and history for one exercise. */
@Composable
fun ExerciseProgressScreen(vm: AppViewModel, id: String, onBack: () -> Unit, onDetails: () -> Unit) {
    val sets by vm.allSets.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val units = profile?.units ?: Units.KG
    val ex = ExerciseLibrary[id]
    val mine = remember(sets, id) { sets.filter { it.set.exerciseId == id } }
    val weighted = mine.any { it.set.weightKg > 0 }
    val strength = remember(mine) { Reports.strengthSeries(mine).map { ChartPoint(it.date, if (weighted) UnitFmt.toDisplay(it.value, units) else it.value) } }
    val volume = remember(mine) { Reports.volumeSeries(mine).map { ChartPoint(it.date, if (weighted) UnitFmt.toDisplay(it.value, units) else it.value) } }
    Column(Modifier.fillMaxSize()) {
        TopBar(ex?.he ?: id, onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FPCard(Modifier.fillMaxWidth()) {
                Text(if (weighted) "כוח משוער (1RM, ${units.short})" else "מקסימום חזרות בסט", fontWeight = FontWeight.Bold)
                Text(if (weighted) "מחושב מהסט הטוב בכל אימון (נוסחת Epley)" else "הסט הטוב ביותר בכל אימון", color = FP.TextDim, style = MaterialTheme.typography.bodySmall)
                LineChart(strength, format = { fmt1((it * 10).roundToInt() / 10.0) })
            }
            FPCard(Modifier.fillMaxWidth()) {
                Text(if (weighted) "נפח (משקל × חזרות, ${units.short})" else "סך חזרות באימון", fontWeight = FontWeight.Bold)
                LineChart(volume, color = FP.Cyan)
            }
            SectionTitle("היסטוריה")
            mine.groupBy { it.set.sessionId }.entries.sortedByDescending { it.value.first().date }.forEach { (_, list) ->
                FPCard(Modifier.fillMaxWidth(), padding = PaddingValues(14.dp)) {
                    Text(fmtDate(list.first().date), color = FP.TextDim, style = MaterialTheme.typography.bodySmall)
                    Text(list.sortedBy { it.set.setIndex }.joinToString("  ·  ") { s ->
                        (if (s.set.weightKg > 0) "${UnitFmt.fmt(s.set.weightKg, units)}×" else "") + "${s.set.reps}" + if (s.set.isPr) "🏆" else ""
                    })
                }
            }
            FPButton("הסבר על התרגיל", Modifier.fillMaxWidth(), style = BtnStyle.Ghost, onClick = onDetails)
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun BodyTab(vm: AppViewModel) {
    val list by vm.bodyWeights.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val units = profile?.units ?: Units.KG
    val startKg = list.maxByOrNull { it.date }?.kg ?: profile?.weightKg ?: 75.0
    var value by remember(startKg, units) { mutableDoubleStateOf((UnitFmt.toDisplay(startKg, units) * 10).roundToInt() / 10.0) }
    var toDelete by remember { mutableStateOf<com.fitplan.app.data.db.BodyWeightEntity?>(null) }

    Text("מעקב משקל גוף הוא אופציונלי. שקילה באותה שעה (בבוקר) נותנת מגמה אמינה יותר.", color = FP.TextDim, style = MaterialTheme.typography.bodySmall)
    FPCard(Modifier.fillMaxWidth()) {
        Text("משקל היום (${units.short})", style = MaterialTheme.typography.bodySmall, color = FP.TextDim)
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoundIconButton("−") { value = ((value - 0.1) * 10).roundToInt() / 10.0 }
            RoundIconButton("−1", size = 44) { value = ((value - 1) * 10).roundToInt() / 10.0 }
            Text(fmt1(value), Modifier.weight(1f), style = MaterialTheme.typography.displaySmall, color = FP.Volt,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            RoundIconButton("+1", size = 44) { value = ((value + 1) * 10).roundToInt() / 10.0 }
            RoundIconButton("+") { value = ((value + 0.1) * 10).roundToInt() / 10.0 }
        }
        Spacer(Modifier.height(8.dp))
        FPButton("שמור", Modifier.fillMaxWidth(), enabled = value > 20) { vm.addBodyWeight(UnitFmt.toKg(value, units)) }
    }
    FPCard(Modifier.fillMaxWidth()) {
        Text("מגמה", fontWeight = FontWeight.Bold)
        LineChart(list.sortedBy { it.date }.map { ChartPoint(it.date, UnitFmt.toDisplay(it.kg, units)) }, color = FP.Violet,
            format = { fmt1((it * 10).roundToInt() / 10.0) })
    }
    list.sortedByDescending { it.date }.take(30).forEach { b ->
        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(fmtDate(b.date), Modifier.weight(1f), color = FP.TextDim)
            Text(UnitFmt.withUnit(b.kg, units), fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
            RoundIconButton("×", size = 32) { toDelete = b }
        }
    }
    toDelete?.let { b ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            containerColor = FP.Surface2,
            title = { Text("למחוק את השקילה?") },
            confirmButton = { FPButton("מחק", style = BtnStyle.Danger, height = 44.dp) { vm.deleteBodyWeight(b); toDelete = null } },
            dismissButton = { FPButton("ביטול", style = BtnStyle.Ghost, height = 44.dp) { toDelete = null } },
        )
    }
}

@Composable
private fun HistoryTab(vm: AppViewModel, onOpen: (Long) -> Unit) {
    val sessions by vm.sessions.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val units = profile?.units ?: Units.KG
    if (sessions.isEmpty()) Text("עדיין אין אימונים בהיסטוריה.", color = FP.TextDim)
    sessions.forEach { s ->
        FPCard(Modifier.fillMaxWidth(), padding = PaddingValues(14.dp), onClick = { onOpen(s.id) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(s.dayTitle, fontWeight = FontWeight.Bold)
                    Text("${fmtDate(s.startedAt)} · ${fmtDuration((s.finishedAt ?: s.startedAt) - s.startedAt)} · ${UnitFmt.fmt(s.totalVolumeKg, units).substringBefore('.')} ${units.short}",
                        color = FP.TextDim, style = MaterialTheme.typography.bodySmall)
                }
                if (s.prCount > 0) Pill("🏆 ${s.prCount}", FP.Pink)
                if (s.isDeload) Pill("דילואד", FP.Cyan)
            }
        }
    }
}
