package com.fitplan.app

import com.fitplan.app.anim.CircleOp
import com.fitplan.app.anim.DrawOps
import com.fitplan.app.anim.LineOp
import com.fitplan.app.anim.RectOp
import com.fitplan.app.anim.Role
import com.fitplan.app.library.ExerciseLibrary
import com.fitplan.app.model.Motion
import com.fitplan.app.model.Prop
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Renders every motion archetype (start, middle, end) into an SVG contact sheet under build/
 * for visual inspection, and asserts that all geometry is finite.
 */
class AnimationRenderTest {
    private fun color(r: Role) = when (r) {
        Role.BODY, Role.HEAD -> "#E6E8EC"
        Role.BODY_FAR -> "#6E7480"
        Role.HOT -> "#D4FF3A"
        Role.HOT_FAR -> "#82A01E"
        Role.PROP -> "#FF6B3D"
        Role.PROP_DARK -> "#AA4628"
        Role.SCENERY -> "#3C424E"
        Role.CABLE -> "#787878"
        Role.FLOOR -> "#2F3540"
    }

    @Test
    fun renderContactSheet() {
        val motions = Motion.entries
        val cell = 150f
        val cols = 3
        val sb = StringBuilder()
        val width = cell * cols * 2
        val height = cell * ((motions.size + 1) / 2)
        sb.append("""<svg xmlns="http://www.w3.org/2000/svg" width="$width" height="$height"><rect width="100%" height="100%" fill="#0B0D10"/>""")
        motions.forEachIndexed { mi, m ->
            val ex = ExerciseLibrary.builtIn.firstOrNull { it.motion == m }
            val prop = ex?.prop ?: Prop.NONE
            val hot = DrawOps.hotFor(ex?.primary ?: emptyList())
            val b = DrawOps.bounds(m, prop, hot)
            for (f in 0 until cols) {
                val t = f / (cols - 1f)
                val ox = (mi % 2) * cell * cols + f * cell
                val oy = (mi / 2) * cell
                val w = b[2] - b[0]; val h = b[3] - b[1]
                val scale = (cell - 20) / maxOf(w, h)
                fun x(v: Float) = ox + 10 + (v - b[0]) * scale + ((cell - 20) - w * scale) / 2
                fun y(v: Float) = oy + 10 + (v - b[1]) * scale + ((cell - 20) - h * scale) / 2
                sb.append("""<rect x="$ox" y="$oy" width="$cell" height="$cell" fill="none" stroke="#1C2027"/>""")
                for (op in DrawOps.ops(m, prop, t, hot)) when (op) {
                    is LineOp -> {
                        assertTrue(m.name, op.a.x.isFinite() && op.a.y.isFinite() && op.b.x.isFinite() && op.b.y.isFinite())
                        sb.append("""<line x1="${x(op.a.x)}" y1="${y(op.a.y)}" x2="${x(op.b.x)}" y2="${y(op.b.y)}" stroke="${color(op.role)}" stroke-width="${op.w * scale}" stroke-linecap="round"/>""")
                    }
                    is CircleOp -> sb.append("""<circle cx="${x(op.c.x)}" cy="${y(op.c.y)}" r="${op.r * scale}" ${if (op.fill) "fill=\"${color(op.role)}\"" else "fill=\"none\" stroke=\"${color(op.role)}\""}/>""")
                    is RectOp -> sb.append("""<rect x="${x(op.l)}" y="${y(op.t)}" width="${(op.r - op.l) * scale}" height="${(op.b - op.t) * scale}" rx="2" fill="${color(op.role)}"/>""")
                }
                if (f == 0) sb.append("""<text x="${ox + 4}" y="${oy + 12}" fill="#999" font-size="11" font-family="sans-serif">${m.name}</text>""")
            }
        }
        sb.append("</svg>")
        val out = File("build/anim-preview.svg")
        out.parentFile.mkdirs()
        out.writeText(sb.toString())
        println("Wrote ${out.absolutePath}")
    }
}
