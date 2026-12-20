package com.fitplan.app.anim

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.fitplan.app.model.Exercise
import com.fitplan.app.ui.theme.FP

private fun colorOf(r: Role): Color = when (r) {
    Role.BODY, Role.HEAD -> Color(0xFFE6E8EC)
    Role.BODY_FAR -> Color(0xFF6E7480)
    Role.HOT -> FP.Volt
    Role.HOT_FAR -> Color(0xFF82A01E)
    Role.PROP -> FP.Ember
    Role.PROP_DARK -> Color(0xFFAA4628)
    Role.SCENERY -> Color(0xFF3C424E)
    Role.CABLE -> Color(0xFF787878)
    Role.FLOOR -> FP.Outline
}

/**
 * Looping demonstration of an exercise, drawn in code: concentric (~1.1 s), short hold,
 * slower eccentric (~1.6 s), short pause. Worked body parts are highlighted.
 */
@Composable
fun ExerciseAnimation(exercise: Exercise, modifier: Modifier = Modifier, animate: Boolean = true) {
    val hot = remember(exercise.id) { DrawOps.hotFor(exercise.primary) }
    val bounds = remember(exercise.id) { DrawOps.bounds(exercise.motion, exercise.prop, hot) }
    val t = if (animate) {
        val inf = rememberInfiniteTransition(label = "exercise")
        val v by inf.animateFloat(
            initialValue = 0f, targetValue = 0f,
            animationSpec = infiniteRepeatable(
                keyframes {
                    durationMillis = 3600
                    0f at 0 using LinearEasing
                    0f at 300 using androidx.compose.animation.core.FastOutSlowInEasing
                    1f at 1400 using LinearEasing
                    1f at 1750 using androidx.compose.animation.core.FastOutSlowInEasing
                    0f at 3350 using LinearEasing
                },
                RepeatMode.Restart,
            ),
            label = "t",
        )
        v
    } else 0.5f
    Canvas(modifier) {
        val w = bounds[2] - bounds[0]
        val h = bounds[3] - bounds[1]
        val scale = minOf(size.width / w, size.height / h) * 0.92f
        val ox = (size.width - w * scale) / 2 - bounds[0] * scale
        val oy = (size.height - h * scale) / 2 - bounds[1] * scale
        fun p(v: V) = Offset(ox + v.x * scale, oy + v.y * scale)
        for (op in DrawOps.ops(exercise.motion, exercise.prop, t, hot)) when (op) {
            is LineOp -> drawLine(colorOf(op.role), p(op.a), p(op.b), op.w * scale, StrokeCap.Round)
            is CircleOp -> if (op.fill) drawCircle(colorOf(op.role), op.r * scale, p(op.c))
            else drawCircle(colorOf(op.role), op.r * scale, p(op.c), style = Stroke(1.2f * scale))
            is RectOp -> drawRoundRect(
                colorOf(op.role), p(V(op.l, op.t)), Size((op.r - op.l) * scale, (op.b - op.t) * scale),
                CornerRadius(op.radius * scale),
            )
        }
    }
}
