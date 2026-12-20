package com.fitplan.app.anim

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import com.fitplan.app.ui.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.fitplan.app.model.Muscle
import com.fitplan.app.ui.theme.FP

private class Region(val muscle: Muscle?, val x: Float, val y: Float, val w: Float, val h: Float, val oval: Boolean = true, val mirror: Boolean = true)

// Coordinates in a 100 × 200 box; regions with mirror=true are drawn on both sides of x = 50.
private val base = listOf(
    Region(null, 50f, 14f, 18f, 22f, mirror = false), // head
    Region(null, 50f, 30f, 10f, 8f, oval = false, mirror = false), // neck
    Region(null, 50f, 62f, 40f, 54f, oval = false, mirror = false), // torso
    Region(null, 50f, 98f, 34f, 18f, oval = false, mirror = false), // pelvis
    Region(null, 26f, 58f, 11f, 34f), // upper arm
    Region(null, 22f, 92f, 9f, 32f), // forearm
    Region(null, 40f, 134f, 15f, 50f), // thigh
    Region(null, 40f, 178f, 11f, 38f), // shin
)

private val frontRegions = listOf(
    Region(Muscle.CHEST, 40f, 48f, 18f, 14f),
    Region(Muscle.FRONT_DELTS, 30f, 41f, 9f, 10f),
    Region(Muscle.SIDE_DELTS, 25f, 44f, 6f, 10f),
    Region(Muscle.BICEPS, 26f, 60f, 8f, 20f),
    Region(Muscle.FOREARMS, 22f, 92f, 7f, 22f),
    Region(Muscle.ABS, 50f, 74f, 14f, 30f, oval = false, mirror = false),
    Region(Muscle.OBLIQUES, 37f, 76f, 7f, 22f),
    Region(Muscle.QUADS, 39f, 132f, 12f, 38f),
    Region(Muscle.ADDUCTORS, 47f, 120f, 5f, 20f),
    Region(Muscle.CALVES, 36f, 176f, 6f, 24f),
)

private val backRegions = listOf(
    Region(Muscle.UPPER_BACK, 50f, 46f, 26f, 22f, mirror = false),
    Region(Muscle.REAR_DELTS, 30f, 42f, 9f, 9f),
    Region(Muscle.SIDE_DELTS, 25f, 45f, 6f, 9f),
    Region(Muscle.LATS, 38f, 66f, 11f, 24f),
    Region(Muscle.TRICEPS, 26f, 60f, 8f, 20f),
    Region(Muscle.FOREARMS, 22f, 92f, 7f, 22f),
    Region(Muscle.LOWER_BACK, 50f, 84f, 14f, 12f, oval = false, mirror = false),
    Region(Muscle.GLUTES, 41f, 102f, 15f, 16f),
    Region(Muscle.HAMSTRINGS, 40f, 136f, 12f, 34f),
    Region(Muscle.CALVES, 40f, 176f, 9f, 26f),
)

private fun DrawScope.region(r: Region, color: Color, sx: Float, sy: Float) {
    fun one(cx: Float) {
        val tl = Offset((cx - r.w / 2) * sx, (r.y - r.h / 2) * sy)
        val sz = Size(r.w * sx, r.h * sy)
        if (r.oval) drawOval(color, tl, sz) else drawRoundRect(color, tl, sz, CornerRadius(4f * sx))
    }
    one(r.x)
    if (r.mirror) one(100f - r.x)
}

@Composable
private fun Body(regions: List<Region>, primary: Set<Muscle>, secondary: Set<Muscle>, modifier: Modifier) {
    Canvas(modifier.aspectRatio(0.5f)) {
        val sx = size.width / 100f
        val sy = size.height / 200f
        base.forEach { region(it, FP.Surface3, sx, sy) }
        regions.forEach { r ->
            val c = when (r.muscle) {
                in primary -> FP.Volt
                in secondary -> FP.Volt.copy(alpha = 0.38f)
                else -> Color(0xFF353B46)
            }
            region(r, c, sx, sy)
        }
    }
}

/** Front and back body maps highlighting primary (bright) and secondary (dim) muscles. */
@Composable
fun MuscleMap(primary: List<Muscle>, secondary: List<Muscle>, modifier: Modifier = Modifier) {
    val p = primary.toSet()
    val s = secondary.toSet()
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Body(frontRegions, p, s, Modifier.fillMaxWidth(0.7f))
            Text("מקדימה", style = MaterialTheme.typography.labelMedium, color = FP.TextDim)
        }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Body(backRegions, p, s, Modifier.fillMaxWidth(0.7f))
            Text("מאחור", style = MaterialTheme.typography.labelMedium, color = FP.TextDim)
        }
    }
}
