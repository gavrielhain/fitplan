package com.fitplan.app.ui.progress

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import com.fitplan.app.ui.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.fitplan.app.engine.ChartPoint
import com.fitplan.app.ui.components.fmtShort
import com.fitplan.app.ui.theme.FP

/**
 * Simple animated line chart. Time flows left-to-right even in RTL (as charts are read),
 * so the canvas is drawn in LTR coordinates.
 */
@Composable
fun LineChart(
    points: List<ChartPoint>,
    modifier: Modifier = Modifier,
    color: Color = FP.Volt,
    height: Dp = 180.dp,
    format: (Double) -> String = { it.toInt().toString() },
) {
    if (points.size < 2) {
        Box(modifier.fillMaxWidth().height(80.dp), contentAlignment = Alignment.Center) {
            Text(if (points.isEmpty()) "אין עדיין נתונים" else "צריך לפחות שני אימונים כדי להציג גרף", color = FP.TextDim)
        }
        return
    }
    val progress = remember(points) { Animatable(0f) }
    LaunchedEffect(points) { progress.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
    val minV = points.minOf { it.value }
    val maxV = points.maxOf { it.value }
    val pad = ((maxV - minV) * 0.15).coerceAtLeast(maxV * 0.02).coerceAtLeast(0.5)
    val lo = minV - pad
    val hi = maxV + pad
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth()) {
            Text("שיא: ${format(maxV)}", color = color, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
            Text("אחרון: ${format(points.last().value)}", color = FP.TextDim, style = MaterialTheme.typography.labelLarge)
        }
        Canvas(Modifier.fillMaxWidth().height(height).padding(vertical = 8.dp)) {
            val w = size.width
            val h = size.height
            val t0 = points.first().date
            val span = (points.last().date - t0).coerceAtLeast(1)
            fun px(p: ChartPoint) = Offset(((p.date - t0).toFloat() / span) * w, (h - ((p.value - lo) / (hi - lo)).toFloat() * h))
            // Grid
            for (i in 0..3) {
                val y = h * i / 3f
                drawLine(FP.Outline.copy(alpha = 0.5f), Offset(0f, y), Offset(w, y), 1f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)))
            }
            val pts = points.map(::px)
            val visibleW = w * progress.value
            val line = Path().apply { pts.forEachIndexed { i, o -> if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) } }
            val fill = Path().apply { addPath(line); lineTo(pts.last().x, h); lineTo(pts.first().x, h); close() }
            clipRectLtr(visibleW) {
                drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = 0.35f), Color.Transparent)))
                drawPath(line, color, style = Stroke(width = 5f, cap = StrokeCap.Round))
                pts.forEach { drawCircle(FP.Bg, 7f, it); drawCircle(color, 5f, it) }
            }
        }
        Row(Modifier.fillMaxWidth()) {
            // Dates: oldest on the left.
            val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
            val first = fmtShort(points.first().date)
            val last = fmtShort(points.last().date)
            Text(if (rtl) last else first, color = FP.TextFaint, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
            Text(if (rtl) first else last, color = FP.TextFaint, style = MaterialTheme.typography.labelSmall)
        }
    }
}

private inline fun androidx.compose.ui.graphics.drawscope.DrawScope.clipRectLtr(right: Float, block: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit) {
    drawContext.canvas.save()
    drawContext.canvas.clipRect(0f, 0f, right + 8f, size.height + 8f)
    block()
    drawContext.canvas.restore()
}

/** Vertical bars (oldest left) with an optional dashed target line. */
@Composable
fun BarChart(values: List<Double>, labels: List<String>, modifier: Modifier = Modifier, target: Double? = null, color: Color = FP.Volt, height: Dp = 150.dp) {
    val progress = remember(values) { Animatable(0f) }
    LaunchedEffect(values) { progress.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
    val maxV = (values.maxOrNull() ?: 0.0).coerceAtLeast(target ?: 0.0).coerceAtLeast(1.0) * 1.1
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Column(modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().height(height)) {
            val n = values.size.coerceAtLeast(1)
            val slot = size.width / n
            val bw = slot * 0.6f
            values.forEachIndexed { i, v ->
                val bh = (v / maxV).toFloat() * size.height * progress.value
                val x = i * slot + (slot - bw) / 2
                val hitTarget = target != null && v >= target * 0.8
                drawRoundRect(
                    if (hitTarget || target == null) color else FP.Ember,
                    Offset(x, size.height - bh), Size(bw, bh), CornerRadius(8f, 8f),
                )
            }
            if (target != null) {
                val y = size.height - (target / maxV).toFloat() * size.height
                drawLine(FP.Cyan, Offset(0f, y), Offset(size.width, y), 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)))
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            val ordered = if (rtl) labels.reversed() else labels
            ordered.forEach { Text(it, Modifier.weight(1f), color = FP.TextFaint, style = MaterialTheme.typography.labelSmall, textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
        }
    }
}
