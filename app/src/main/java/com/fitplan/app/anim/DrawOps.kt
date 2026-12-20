package com.fitplan.app.anim

import com.fitplan.app.model.Motion
import com.fitplan.app.model.Muscle
import com.fitplan.app.model.Prop
import kotlin.math.max
import kotlin.math.min

enum class Role { BODY, BODY_FAR, HOT, HOT_FAR, HEAD, PROP, PROP_DARK, SCENERY, CABLE, FLOOR }

sealed interface Op
data class LineOp(val a: V, val b: V, val w: Float, val role: Role) : Op
data class CircleOp(val c: V, val r: Float, val role: Role, val fill: Boolean = true) : Op
data class RectOp(val l: Float, val t: Float, val r: Float, val b: Float, val role: Role, val radius: Float = 1.5f) : Op

/** Turns a motion + animation phase into drawing primitives (shared by Compose and tests). */
object DrawOps {
    /** Body parts to highlight for the worked muscles. */
    data class Hot(val arms: Boolean, val legs: Boolean, val torso: Boolean)

    fun hotFor(primary: List<Muscle>): Hot {
        val arms = primary.any { it in setOf(Muscle.BICEPS, Muscle.TRICEPS, Muscle.FOREARMS, Muscle.FRONT_DELTS, Muscle.SIDE_DELTS, Muscle.REAR_DELTS) }
        val legs = primary.any { it in setOf(Muscle.QUADS, Muscle.HAMSTRINGS, Muscle.GLUTES, Muscle.CALVES, Muscle.ADDUCTORS) }
        val torso = primary.any { it in setOf(Muscle.CHEST, Muscle.LATS, Muscle.UPPER_BACK, Muscle.LOWER_BACK, Muscle.ABS, Muscle.OBLIQUES) }
        return Hot(arms, legs, torso)
    }

    fun ops(motion: Motion, prop: Prop, t: Float, hot: Hot): List<Op> {
        val spec = Figure.spec(motion)
        val pose = spec.a.lerpTo(spec.b, t)
        val s = Figure.solve(pose, spec.front)
        val out = ArrayList<Op>()

        if (spec.floor) out += LineOp(V(-20f, 92.5f), V(130f, 92.5f), 1.5f, Role.FLOOR)
        for (sh in spec.scenery) out += when (sh) {
            is Rect -> RectOp(sh.l, sh.t, sh.r, sh.b, Role.SCENERY)
            is Line -> LineOp(sh.a, sh.b, sh.w, Role.SCENERY)
            is Circle -> CircleOp(sh.c, sh.r, Role.SCENERY)
        }
        if (prop == Prop.MACHINE && spec.scenery.isEmpty()) {
            out += RectOp(78f, 10f, 86f, 92f, Role.SCENERY)
        }
        // Cable / band lines go behind the body.
        val anchor = spec.anchor
        if (anchor != null && (prop == Prop.CABLE || prop == Prop.BAND)) {
            val role = if (prop == Prop.BAND) Role.HOT_FAR else Role.CABLE
            out += LineOp(anchor, s.handF, 1.2f, role)
            if (spec.front) out += LineOp(V(100f - anchor.x, anchor.y), s.handN, 1.2f, role)
            else out += LineOp(anchor, s.handN, 1.2f, role)
        } else if (prop == Prop.BAND && spec.loadAt == LoadAt.HANDS) {
            out += LineOp(s.toeN, s.handN, 1.2f, Role.HOT_FAR)
        }

        fun limb(a: V, b: V, c: V, far: Boolean, isHot: Boolean, w: Float) {
            val role = when {
                isHot && far -> Role.HOT_FAR
                isHot -> Role.HOT
                far -> Role.BODY_FAR
                else -> Role.BODY
            }
            out += LineOp(a, b, w, role)
            out += LineOp(b, c, w * 0.92f, role)
        }

        val farFirst = !s.front
        // Far limbs (side view) are drawn first and darker.
        limb(s.hipF, s.kneeF, s.ankleF, farFirst, hot.legs, 5.5f)
        out += LineOp(s.ankleF, s.toeF, 3.5f, if (farFirst) Role.BODY_FAR else Role.BODY)
        limb(s.shoulderF, s.elbowF, s.handF, farFirst, hot.arms, 4.5f)
        // Torso
        val hipC = V((s.hipN.x + s.hipF.x) / 2, (s.hipN.y + s.hipF.y) / 2)
        val shC = V((s.shoulderN.x + s.shoulderF.x) / 2, (s.shoulderN.y + s.shoulderF.y) / 2)
        if (s.front) {
            out += LineOp(s.shoulderN, s.shoulderF, 6f, if (hot.torso) Role.HOT else Role.BODY)
            out += LineOp(s.hipN, s.hipF, 6f, if (hot.torso) Role.HOT else Role.BODY)
            out += LineOp(shC, hipC, 11f, if (hot.torso) Role.HOT else Role.BODY)
        } else {
            out += LineOp(shC, hipC, 9f, if (hot.torso) Role.HOT else Role.BODY)
        }
        out += LineOp(shC, s.neck, 4f, Role.BODY)
        out += CircleOp(s.head, s.headR, Role.HEAD)
        limb(s.hipN, s.kneeN, s.ankleN, false, hot.legs, 5.5f)
        out += LineOp(s.ankleN, s.toeN, 3.5f, Role.BODY)

        // Load / prop
        val handMid = V((s.handN.x + s.handF.x) / 2, (s.handN.y + s.handF.y) / 2)
        when (spec.loadAt) {
            LoadAt.HANDS -> when (prop) {
                Prop.BARBELL -> if (motion == Motion.SQUAT) barbell(out, shC + V(-2f, -1f), s.front) else barbell(out, handMid, s.front)
                Prop.DUMBBELL -> { dumbbell(out, s.handF, s.front, far = !s.front); dumbbell(out, s.handN, s.front, far = false) }
                Prop.KETTLEBELL -> out += CircleOp(handMid + V(0f, 4.5f), 4f, Role.PROP)
                Prop.CABLE, Prop.BAND -> out += CircleOp(handMid, 1.8f, Role.PROP_DARK)
                else -> Unit
            }
            LoadAt.BACK -> if (prop == Prop.BARBELL) barbell(out, shC, s.front)
            LoadAt.HIPS -> when (prop) {
                Prop.BARBELL -> barbell(out, hipC + V(0f, -5f), s.front)
                Prop.DUMBBELL -> dumbbell(out, hipC + V(0f, -4f), s.front, false)
                else -> Unit
            }
            LoadAt.FEET -> if (prop == Prop.MACHINE || prop == Prop.CABLE || prop == Prop.BAND) {
                out += CircleOp(s.ankleN + V(0f, -1f), 3f, Role.PROP)
                if (motion == Motion.LEG_PRESS) out += LineOp(s.ankleN + V(-6f, -7f), s.ankleN + V(6f, 7f), 4f, Role.PROP)
            } else if (prop == Prop.DUMBBELL) dumbbell(out, s.ankleN, s.front, false)
            LoadAt.NONE -> Unit
        }
        // Near arm last so it is on top of the bar.
        limb(s.shoulderN, s.elbowN, s.handN, false, hot.arms, 4.5f)
        if (prop == Prop.RINGS) {
            out += LineOp(s.handN + V(0f, -2f), V(s.handN.x, -10f), 0.8f, Role.CABLE)
            out += CircleOp(s.handN, 2.4f, Role.PROP, fill = false)
        }
        return out
    }

    private fun barbell(out: MutableList<Op>, c: V, front: Boolean) {
        if (front) {
            out += LineOp(c + V(-34f, 0f), c + V(34f, 0f), 2f, Role.PROP_DARK)
            out += RectOp(c.x - 34f, c.y - 8f, c.x - 30f, c.y + 8f, Role.PROP)
            out += RectOp(c.x + 30f, c.y - 8f, c.x + 34f, c.y + 8f, Role.PROP)
        } else {
            out += CircleOp(c, 8.5f, Role.PROP)
            out += CircleOp(c, 2f, Role.PROP_DARK)
        }
    }

    private fun dumbbell(out: MutableList<Op>, c: V, front: Boolean, far: Boolean) {
        val role = if (far) Role.PROP_DARK else Role.PROP
        if (front) {
            out += RectOp(c.x - 1.6f, c.y - 6f, c.x + 1.6f, c.y + 6f, role)
        } else {
            out += LineOp(c + V(-4f, 0f), c + V(4f, 0f), 1.5f, role)
            out += CircleOp(c + V(-4f, 0f), 3.2f, role)
            out += CircleOp(c + V(4f, 0f), 3.2f, role)
        }
    }

    /** Bounding box over the whole animation for auto-fit: (minX, minY, maxX, maxY). */
    fun bounds(motion: Motion, prop: Prop, hot: Hot): FloatArray {
        var minX = Float.MAX_VALUE; var minY = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
        for (i in 0..8) {
            for (op in ops(motion, prop, i / 8f, hot)) {
                val pts: List<Pair<V, Float>> = when (op) {
                    is LineOp -> if (op.role == Role.FLOOR || op.role == Role.CABLE || (op.role == Role.HOT_FAR && op.w < 2f)) emptyList() else listOf(op.a to op.w / 2, op.b to op.w / 2)
                    is CircleOp -> listOf(op.c to op.r)
                    is RectOp -> listOf(V(op.l, op.t) to 0f, V(op.r, op.b) to 0f)
                }
                for ((p, r) in pts) {
                    minX = min(minX, p.x - r); minY = min(minY, p.y - r); maxX = max(maxX, p.x + r); maxY = max(maxY, p.y + r)
                }
            }
        }
        val spec = Figure.spec(motion)
        if (spec.floor) maxY = max(maxY, 93.5f)
        return floatArrayOf(minX, minY, maxX, maxY)
    }
}
