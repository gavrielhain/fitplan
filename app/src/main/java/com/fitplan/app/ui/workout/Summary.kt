package com.fitplan.app.ui.workout

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import com.fitplan.app.ui.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fitplan.app.FitPlanApp
import com.fitplan.app.data.db.SessionEntity
import com.fitplan.app.data.db.SetEntity
import com.fitplan.app.engine.UnitFmt
import com.fitplan.app.library.ExerciseLibrary
import com.fitplan.app.model.Units
import com.fitplan.app.ui.components.BtnStyle
import com.fitplan.app.ui.components.FPButton
import com.fitplan.app.ui.components.FPCard
import com.fitplan.app.ui.components.StatTile
import com.fitplan.app.ui.components.TopBar
import com.fitplan.app.ui.components.fmtDate
import com.fitplan.app.ui.components.fmtDuration
import com.fitplan.app.ui.theme.FP
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class Particle(val x: Float, val vx: Float, val vy: Float, val size: Float, val rot: Float, val spin: Float, val color: Int, val delay: Float)

/** Lightweight code-drawn confetti burst. */
@Composable
fun Confetti(modifier: Modifier = Modifier, durationMs: Int = 2400) {
    val colors = listOf(FP.Volt, FP.Ember, FP.Cyan, FP.Violet, FP.Pink)
    val particles = remember {
        val r = Random(System.nanoTime())
        List(90) {
            val a = (r.nextFloat() * 120f + 30f) * (Math.PI / 180f).toFloat()
            val speed = 0.6f + r.nextFloat() * 0.9f
            Particle(
                x = 0.2f + r.nextFloat() * 0.6f, vx = cos(a) * speed * 0.5f, vy = -sin(a) * speed * 1.4f,
                size = 6f + r.nextFloat() * 10f, rot = r.nextFloat() * 360f, spin = (r.nextFloat() - 0.5f) * 900f,
                color = r.nextInt(5), delay = r.nextFloat() * 0.15f,
            )
        }
    }
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) { t.animateTo(1f, tween(durationMs, easing = LinearEasing)) }
    Canvas(modifier) {
        val time = t.value
        particles.forEach { p ->
            val tt = ((time - p.delay) / (1f - p.delay)).coerceIn(0f, 1f)
            if (tt <= 0f) return@forEach
            val x = (p.x + p.vx * tt) * size.width
            val y = size.height * 0.75f + (p.vy * tt + 1.8f * tt * tt) * size.height * 0.6f
            val alpha = (1f - tt).coerceIn(0f, 1f)
            rotate(p.rot + p.spin * tt, Offset(x, y)) {
                drawRect(colors[p.color].copy(alpha = alpha), Offset(x - p.size / 2, y - p.size / 4), Size(p.size, p.size / 2))
            }
        }
    }
}

/**
 * Summary of a finished workout. With [celebrate] it is shown right after finishing (confetti);
 * otherwise it's the history detail view with a delete option.
 */
@Composable
fun SessionSummaryScreen(sessionId: Long, units: Units, celebrate: Boolean, onClose: () -> Unit, onDelete: (() -> Unit)? = null) {
    val app = LocalContext.current.applicationContext as FitPlanApp
    val data by produceState<Pair<SessionEntity, List<SetEntity>>?>(null, sessionId) {
        val s = app.repo.dao.session(sessionId)
        value = s?.let { it to app.repo.dao.setsForSessionOnce(sessionId) }
    }
    var confirmDelete by remember { mutableStateOf(false) }
    val d = data
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopBar(if (celebrate) "סיכום אימון" else (d?.first?.dayTitle ?: "אימון"), onClose)
            if (d == null) return@Column
            val (s, sets) = d
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (celebrate) {
                    Text("💪 כל הכבוד!", style = MaterialTheme.typography.headlineLarge, color = FP.Volt, fontWeight = FontWeight.Black)
                    Text("עוד אימון בכיס. ההתמדה היא מה שבונה שריר.", color = FP.TextDim)
                }
                Text("${s.dayTitle} · ${fmtDate(s.startedAt)}", color = FP.TextDim)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(fmtDuration((s.finishedAt ?: s.startedAt) - s.startedAt), "משך", Modifier.weight(1f), FP.Cyan)
                    StatTile("${sets.size}", "סטים", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(UnitFmt.fmt(s.totalVolumeKg, units).substringBefore('.'), "נפח (${units.short})", Modifier.weight(1f), FP.Ember)
                    StatTile("${s.prCount}", "שיאים אישיים", Modifier.weight(1f), FP.Pink)
                }
                val prs = sets.filter { it.isPr }
                if (prs.isNotEmpty()) FPCard(Modifier.fillMaxWidth(), selected = true, accent = FP.Pink) {
                    Text("🏆 שיאים חדשים", fontWeight = FontWeight.Bold)
                    prs.forEach { p ->
                        Text("${ExerciseLibrary[p.exerciseId]?.he ?: p.exerciseId}: " +
                            (if (p.weightKg > 0) "${UnitFmt.withUnit(p.weightKg, units)} × " else "") + "${p.reps}")
                    }
                }
                sets.groupBy { it.exerciseOrder to it.exerciseId }.toSortedMap(compareBy { it.first }).forEach { (k, list) ->
                    FPCard(Modifier.fillMaxWidth()) {
                        Text(ExerciseLibrary[k.second]?.he ?: k.second, fontWeight = FontWeight.Bold)
                        list.sortedBy { it.setIndex }.forEachIndexed { i, st ->
                            Text(
                                "סט ${i + 1}: " + (if (st.weightKg > 0) "${UnitFmt.withUnit(st.weightKg, units)} × " else "") +
                                    "${st.reps}" + (st.rir?.let { " · RIR $it" } ?: "") + if (st.isPr) " 🏆" else "",
                                color = FP.TextDim,
                            )
                        }
                    }
                }
                FPButton(if (celebrate) "סגור" else "חזרה", Modifier.fillMaxWidth(), onClick = onClose)
                if (onDelete != null) FPButton("מחק אימון מההיסטוריה", Modifier.fillMaxWidth(), style = BtnStyle.Danger) { confirmDelete = true }
                Spacer(Modifier.height(24.dp))
            }
        }
        if (celebrate) Confetti(Modifier.fillMaxSize())
    }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        containerColor = FP.Surface2,
        title = { Text("למחוק את האימון?") },
        text = { Text("האימון וכל הסטים שלו יימחקו לצמיתות.") },
        confirmButton = { FPButton("מחק", style = BtnStyle.Danger, height = 44.dp) { confirmDelete = false; onDelete?.invoke() } },
        dismissButton = { FPButton("ביטול", style = BtnStyle.Ghost, height = 44.dp) { confirmDelete = false } },
    )
}
