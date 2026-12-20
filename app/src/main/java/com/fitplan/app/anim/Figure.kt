package com.fitplan.app.anim

import com.fitplan.app.model.Motion
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Pure-Kotlin geometry for the stylized exercise figure (no Android types, so it is unit-testable). */
data class V(val x: Float, val y: Float) {
    operator fun plus(o: V) = V(x + o.x, y + o.y)
    operator fun minus(o: V) = V(x - o.x, y - o.y)
    operator fun times(k: Float) = V(x * k, y * k)
    fun len() = sqrt(x * x + y * y)
}

private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
private fun lerp(a: V, b: V, t: Float) = V(lerp(a.x, b.x, t), lerp(a.y, b.y, t))

/**
 * A key pose. Coordinates: x to the right (the figure faces right in side view), y down, floor ≈ 92.
 * [torso] is the hip→shoulder direction in degrees: 0 = straight up, positive = leaning forward (right).
 * Limbs are solved with two-bone IK from hip/shoulder to the given foot/hand targets;
 * the bend signs choose which way knees/elbows point.
 */
data class Pose(
    val hip: V,
    val torso: Float,
    val footN: V,
    val footF: V,
    val handN: V,
    val handF: V,
    val kneeN: Float = -1f,
    val kneeF: Float = -1f,
    val elbowN: Float = 1f,
    val elbowF: Float = 1f,
    val shrug: Float = 0f,
) {
    fun lerpTo(o: Pose, t: Float) = Pose(
        lerp(hip, o.hip, t), lerp(torso, o.torso, t),
        lerp(footN, o.footN, t), lerp(footF, o.footF, t), lerp(handN, o.handN, t), lerp(handF, o.handF, t),
        if (t < 0.5f) kneeN else o.kneeN, if (t < 0.5f) kneeF else o.kneeF,
        if (t < 0.5f) elbowN else o.elbowN, if (t < 0.5f) elbowF else o.elbowF,
        lerp(shrug, o.shrug, t),
    )
}

enum class LoadAt { HANDS, BACK, HIPS, FEET, NONE }

sealed interface Shape
data class Rect(val l: Float, val t: Float, val r: Float, val b: Float) : Shape
data class Line(val a: V, val b: V, val w: Float = 2.5f) : Shape
data class Circle(val c: V, val r: Float) : Shape

data class Spec(
    val a: Pose,
    val b: Pose,
    val front: Boolean = false,
    val scenery: List<Shape> = emptyList(),
    val loadAt: LoadAt = LoadAt.HANDS,
    val anchor: V? = null,
    /** Draw a floor line. */
    val floor: Boolean = true,
)

/** Solved joint positions for drawing. */
data class Skeleton(
    val head: V, val headR: Float, val neck: V,
    val shoulderN: V, val shoulderF: V, val hipN: V, val hipF: V,
    val elbowN: V, val elbowF: V, val handN: V, val handF: V,
    val kneeN: V, val kneeF: V, val ankleN: V, val ankleF: V,
    val toeN: V, val toeF: V,
    val front: Boolean,
)

object Figure {
    const val TORSO = 26f
    const val THIGH = 20f
    const val SHIN = 20f
    const val UPPER_ARM = 15f
    const val FOREARM = 14f
    const val HEAD_R = 6f

    private fun dir(deg: Float): V {
        val r = Math.toRadians(deg.toDouble())
        return V(sin(r).toFloat(), -cos(r).toFloat())
    }

    /** Two-bone IK: joint position between [root] and [target]. */
    fun ik(root: V, target: V, l1: Float, l2: Float, bend: Float): V {
        val d = target - root
        val dist = d.len().coerceIn(0.01f, l1 + l2 - 0.01f)
        val base = atan2(d.y, d.x)
        val cosA = ((l1 * l1 + dist * dist - l2 * l2) / (2 * l1 * dist)).coerceIn(-1f, 1f)
        val a = acos(cosA)
        val ang = base + bend * a
        return root + V(cos(ang), sin(ang)) * l1
    }

    /** End point clamped to the reachable length (so limbs never stretch). */
    private fun reach(root: V, joint: V, target: V, l2: Float): V {
        val d = target - joint
        val len = d.len()
        return if (len <= l2 || len == 0f) target else joint + d * (l2 / len)
    }

    fun solve(p: Pose, front: Boolean): Skeleton {
        val up = dir(p.torso)
        val shoulderC = p.hip + up * (TORSO - 0f) + V(0f, -p.shrug)
        val neck = shoulderC + up * 3f
        val head = shoulderC + up * (3f + HEAD_R + 1f)
        val side = if (front) V(1f, 0f) else V(0f, 0f)
        val hipN = p.hip + side * 4.5f
        val hipF = p.hip - side * 4.5f
        val shN = shoulderC + side * 8f
        val shF = shoulderC - side * 8f
        // In front view the far side mirrors bend direction so both limbs bend outward symmetrically.
        val mirror = if (front) -1f else 1f
        val kneeN = ik(hipN, p.footN, THIGH, SHIN, p.kneeN)
        val kneeF = ik(hipF, p.footF, THIGH, SHIN, p.kneeF * mirror)
        val ankleN = reach(hipN, kneeN, p.footN, SHIN)
        val ankleF = reach(hipF, kneeF, p.footF, SHIN)
        val elbowN = ik(shN, p.handN, UPPER_ARM, FOREARM, p.elbowN)
        val elbowF = ik(shF, p.handF, UPPER_ARM, FOREARM, p.elbowF * mirror)
        val handN = reach(shN, elbowN, p.handN, FOREARM)
        val handF = reach(shF, elbowF, p.handF, FOREARM)
        fun toe(ankle: V, knee: V): V {
            if (front) return ankle + V(0f, 1.5f)
            // Foot points forward, perpendicular-ish to the shin; flat on the floor when standing.
            val shin = ankle - knee
            val n = V(-shin.y, shin.x).let { val l = it.len().coerceAtLeast(0.01f); V(it.x / l, it.y / l) }
            val fwd = if (n.x < 0) n * -1f else n
            return ankle + fwd * 6f
        }
        return Skeleton(head, HEAD_R, neck, shN, shF, hipN, hipF, elbowN, elbowF, handN, handF,
            kneeN, kneeF, ankleN, ankleF, toe(ankleN, kneeN), toe(ankleF, kneeF), front)
    }

    fun spec(m: Motion): Spec = Motions.spec(m)
}
