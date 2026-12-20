package com.fitplan.app.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import com.fitplan.app.ui.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitplan.app.engine.Progression
import com.fitplan.app.engine.Reports
import com.fitplan.app.library.ExerciseLibrary
import com.fitplan.app.model.WeekDay
import com.fitplan.app.ui.AppViewModel
import com.fitplan.app.ui.components.BtnStyle
import com.fitplan.app.ui.components.ChoiceChip
import com.fitplan.app.ui.components.FPButton
import com.fitplan.app.ui.components.FPCard
import com.fitplan.app.ui.components.Pill
import com.fitplan.app.ui.components.fmtDate
import com.fitplan.app.ui.theme.FP
import java.time.LocalDate

@Composable
fun TodayScreen(vm: AppViewModel, onStart: (Int) -> Unit, onContinue: () -> Unit, onGuide: () -> Unit, onOpenExercise: (String) -> Unit) {
    val program by vm.program.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val sessions by vm.sessions.collectAsStateWithLifecycle()
    val active by vm.activeSession.collectAsStateWithLifecycle()
    val remote by vm.remote.collectAsStateWithLifecycle()
    val seen by vm.seenMessageId.collectAsStateWithLifecycle()
    val prog = program ?: return
    val now = System.currentTimeMillis()
    val nextIndex = sessions.firstOrNull()?.let { (it.dayIndex + 1) % prog.days.size } ?: 0
    var chosen by remember(nextIndex) { mutableIntStateOf(nextIndex) }
    val day = prog.days[chosen.coerceIn(0, prog.days.lastIndex)]
    val todayWd = WeekDay.fromIso(LocalDate.now().dayOfWeek.value)
    val trainingToday = profile?.days?.contains(todayWd) ?: true
    val deload = Progression.deloadWeek(prog, now)
    val week = Progression.weekIndex(prog, now)
    val streak = Reports.weekStreak(sessions.map { it.startedAt }, now, maxOf(1, prog.days.size - 1))

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(fmtDate(now), color = FP.TextDim, style = MaterialTheme.typography.bodyMedium)
                Text("האימון של היום", style = MaterialTheme.typography.headlineLarge)
            }
            if (streak > 0) Pill("🔥 $streak שבועות ברצף", FP.Ember)
        }

        val msg = remote.message
        if (msg != null && msg.id != seen) {
            FPCard(Modifier.fillMaxWidth(), selected = true, accent = FP.Cyan) {
                Text(msg.title, fontWeight = FontWeight.Bold, color = FP.Cyan)
                Text(msg.body)
                Spacer(Modifier.height(8.dp))
                FPButton("הבנתי", style = BtnStyle.Ghost, height = 40.dp) { vm.dismissMessage(msg.id) }
            }
        }

        if (active != null) {
            FPCard(Modifier.fillMaxWidth(), selected = true, accent = FP.Ember, onClick = onContinue) {
                Text("⏱️  יש אימון פעיל", fontWeight = FontWeight.Bold, color = FP.Ember)
                Text(active!!.dayTitle)
                Spacer(Modifier.height(8.dp))
                FPButton("המשך אימון", Modifier.fillMaxWidth(), onClick = onContinue)
            }
        }

        WeekStrip(profile?.days ?: emptyList(), sessions.map { it.startedAt }, todayWd)

        if (deload) FPCard(Modifier.fillMaxWidth(), selected = true, accent = FP.Cyan) {
            Text("🧊  שבוע דילואד (שבוע $week)", fontWeight = FontWeight.Bold, color = FP.Cyan)
            Text("השבוע עושים חצי מהסטים באותם משקלים, רחוק מכשל. כך הגוף מתאושש ומתכונן לגל ההתקדמות הבא.", color = FP.TextDim)
        }

        // Day picker
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(prog.days) { i, d ->
                ChoiceChip(d.type.he + if (i == nextIndex) " • הבא" else "", chosen == i) { chosen = i }
            }
        }

        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF263000), FP.Surface2, FP.Surface)))
                .border(1.dp, FP.Volt.copy(alpha = 0.35f), RoundedCornerShape(26.dp))
                .padding(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!trainingToday && chosen == nextIndex) Pill("היום יום מנוחה לפי הלוח – אפשר להתאמן בכל זאת", FP.Cyan)
                Text(day.title, style = MaterialTheme.typography.headlineMedium, color = FP.Volt)
                Text(day.focus, color = FP.TextDim)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("⏱ ~${day.estimatedMinutes} דק׳")
                    Pill("${day.exercises.size} תרגילים", FP.Cyan)
                    Pill("${day.exercises.sumOf { if (deload) (it.sets + 1) / 2 else it.sets }} סטים", FP.Ember)
                }
                Spacer(Modifier.height(4.dp))
                day.exercises.forEachIndexed { i, pe ->
                    val e = ExerciseLibrary[pe.exerciseId] ?: return@forEachIndexed
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(28.dp).clip(CircleShape).background(FP.Surface3), contentAlignment = Alignment.Center) {
                            Text("${i + 1}", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(e.he, Modifier.weight(1f).let { m -> m }, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${if (deload) (pe.sets + 1) / 2 else pe.sets}×${pe.repMin}–${pe.repMax}",
                            color = FP.Volt, fontWeight = FontWeight.Bold, textAlign = TextAlign.End,
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                FPButton(if (active != null) "המשך את האימון הפעיל" else "התחל אימון 💪", Modifier.fillMaxWidth(), height = 62.dp) {
                    if (active != null) onContinue() else onStart(chosen)
                }
            }
        }

        FPCard(Modifier.fillMaxWidth(), onClick = onGuide) {
            Text("📘  איך בונים שריר?", fontWeight = FontWeight.Bold)
            Text("מדריך קצר: נפח, מאמץ, התקדמות, מנוחה, שינה וחלבון.", color = FP.TextDim)
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun WeekStrip(planned: List<WeekDay>, sessionDates: List<Long>, today: WeekDay) {
    val start = Reports.weekStart(LocalDate.now())
    val doneDays = sessionDates.map { Reports.dayOf(it) }.filter { !it.isBefore(start) }.map { WeekDay.fromIso(it.dayOfWeek.value) }.toSet()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        for (d in WeekDay.entries) {
            val done = d in doneDays
            val plan = d in planned
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(d.short, color = if (d == today) FP.Volt else FP.TextDim, style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier.size(38.dp).clip(CircleShape)
                        .background(if (done) FP.Volt else if (plan) FP.Surface3 else FP.Surface)
                        .border(if (d == today) 2.dp else 0.dp, if (d == today) FP.Volt else Color.Transparent, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(if (done) "✓" else if (plan) "•" else "", color = if (done) Color(0xFF111500) else FP.TextDim, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}
