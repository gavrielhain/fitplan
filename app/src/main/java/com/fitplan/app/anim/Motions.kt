package com.fitplan.app.anim

import com.fitplan.app.model.Motion

private fun v(x: Number, y: Number) = V(x.toFloat(), y.toFloat())

private fun p(
    hip: V, torso: Number, footN: V, footF: V, handN: V, handF: V = handN,
    kneeN: Number = -1, kneeF: Number = kneeN, elbowN: Number = 1, elbowF: Number = elbowN, shrug: Number = 0,
) = Pose(hip, torso.toFloat(), footN, footF, handN, handF, kneeN.toFloat(), kneeF.toFloat(), elbowN.toFloat(), elbowF.toFloat(), shrug.toFloat())

/** Key poses for every motion archetype. */
internal object Motions {
    private val flatBench = listOf(Rect(14f, 72f, 66f, 77f), Line(v(22, 77), v(22, 92), 3f), Line(v(58, 77), v(58, 92), 3f))
    private val inclineBench = listOf(Line(v(30, 52), v(52, 76), 5f), Rect(46f, 74f, 66f, 78f), Line(v(56, 78), v(56, 92), 3f))
    private fun highBar(y: Number = 2) = listOf(Line(v(30, y), v(70, y), 3f), Line(v(32, y), v(32, -14), 2f), Line(v(68, y), v(68, -14), 2f))
    private val machineSeat = listOf(Line(v(24, 46), v(36, 74), 5f), Rect(34f, 72f, 56f, 77f), Line(v(45, 77), v(45, 92), 3f))
    private val uprightSeat = listOf(Line(v(36, 36), v(38, 68), 5f), Rect(36f, 66f, 64f, 71f), Line(v(48, 71), v(48, 92), 3f))
    private val wall = listOf(Line(v(34, 20), v(34, 92), 4f))

    fun spec(m: Motion): Spec = when (m) {
        Motion.SQUAT -> Spec(
            p(v(50, 52), 0, v(52, 92), v(49, 92), v(62, 36)),
            p(v(37, 73), 40, v(52, 92), v(49, 92), v(64, 58)),
        )
        Motion.DEADLIFT -> Spec(
            p(v(40, 66), 60, v(55, 92), v(53, 92), v(62, 83)),
            p(v(52, 52), 0, v(55, 92), v(53, 92), v(54, 80)),
        )
        Motion.HINGE -> Spec(
            p(v(50, 52), 0, v(53, 92), v(51, 92), v(53, 78)),
            p(v(38, 55), 72, v(53, 92), v(51, 92), v(62, 82)),
        )
        Motion.LUNGE -> Spec(
            p(v(50, 52), 0, v(54, 92), v(48, 92), v(50, 80)),
            p(v(46, 70), 4, v(62, 92), v(26, 92), v(48, 96)),
        )
        Motion.SPLIT_SQUAT -> Spec(
            p(v(48, 54), 4, v(62, 92), v(24, 68), v(48, 82)),
            p(v(44, 72), 16, v(62, 92), v(24, 68), v(48, 98)),
            scenery = listOf(Rect(10f, 70f, 30f, 92f)),
        )
        Motion.STEP_UP -> Spec(
            p(v(44, 52), 0, v(64, 74), v(44, 92), v(44, 80)),
            p(v(62, 35), 4, v(64, 74), v(56, 68), v(62, 63)),
            scenery = listOf(Rect(54f, 74f, 82f, 92f)),
        )
        Motion.PISTOL -> Spec(
            p(v(50, 52), 0, v(50, 92), v(60, 90), v(64, 34)),
            p(v(38, 80), 42, v(50, 92), v(80, 80), v(76, 56)),
        )
        Motion.HIP_THRUST -> Spec(
            p(v(50, 80), -48, v(66, 92), v(64, 92), v(50, 78)),
            p(v(52, 64), -86, v(66, 92), v(64, 92), v(52, 62)),
            scenery = listOf(Rect(8f, 66f, 30f, 92f)), loadAt = LoadAt.HIPS,
        )
        Motion.GLUTE_BRIDGE -> Spec(
            p(v(48, 86), -93, v(66, 92), v(64, 92), v(34, 92)),
            p(v(50, 72), -120, v(66, 92), v(64, 92), v(34, 92)),
            loadAt = LoadAt.HIPS,
        )
        Motion.LEG_PRESS -> Spec(
            p(v(40, 70), -50, v(52, 50), v(50, 52), v(44, 74)),
            p(v(40, 70), -50, v(72, 44), v(70, 46), v(44, 74)),
            scenery = machineSeat, loadAt = LoadAt.FEET,
        )
        Motion.LEG_EXTENSION -> Spec(
            p(v(44, 66), -4, v(64, 86), v(62, 86), v(46, 70)),
            p(v(44, 66), -4, v(83, 60), v(81, 60), v(46, 70)),
            scenery = uprightSeat, loadAt = LoadAt.FEET,
        )
        Motion.LEG_CURL -> Spec(
            p(v(50, 70), -90, v(89, 72), v(88, 72), v(12, 80), kneeN = 1, kneeF = 1),
            p(v(50, 70), -90, v(66, 50), v(65, 50), v(12, 80), kneeN = 1, kneeF = 1),
            scenery = listOf(Rect(4f, 74f, 80f, 79f), Line(v(20, 79), v(20, 92), 3f), Line(v(66, 79), v(66, 92), 3f)),
            loadAt = LoadAt.FEET,
        )
        Motion.NORDIC -> Spec(
            p(v(50, 70), 0, v(28, 90), v(27, 90), v(60, 42)),
            p(v(62, 78), 50, v(28, 90), v(27, 90), v(88, 80)),
            loadAt = LoadAt.NONE,
        )
        Motion.CALF_RAISE -> Spec(
            p(v(50, 52), 0, v(50, 92), v(48, 92), v(50, 80)),
            p(v(50, 45), 0, v(50, 85), v(48, 85), v(50, 73)),
            scenery = listOf(Rect(46f, 92f, 76f, 98f)),
        )
        Motion.WALL_SIT -> Spec(
            p(v(41, 70), 0, v(61, 92), v(59, 92), v(52, 74)),
            p(v(41, 73), 0, v(61, 92), v(59, 92), v(52, 77)),
            scenery = wall, loadAt = LoadAt.NONE,
        )
        Motion.KICKBACK_GLUTE -> Spec(
            p(v(50, 54), 25, v(50, 92), v(53, 92), v(72, 46)),
            p(v(50, 54), 25, v(26, 76), v(53, 92), v(72, 46), kneeN = 1),
            scenery = listOf(Line(v(76, 30), v(76, 92), 3f)), loadAt = LoadAt.FEET, anchor = v(2, 90),
        )
        Motion.ABDUCTION -> Spec(
            p(v(50, 54), 0, v(56, 92), v(44, 92), v(58, 60), v(42, 60)),
            p(v(50, 54), 0, v(72, 90), v(28, 90), v(58, 60), v(42, 60)),
            front = true, loadAt = LoadAt.NONE,
        )
        Motion.BENCH_PRESS -> Spec(
            p(v(60, 70), -90, v(74, 92), v(72, 92), v(36, 42)),
            p(v(60, 70), -90, v(74, 92), v(72, 92), v(38, 62)),
            scenery = flatBench,
        )
        Motion.INCLINE_PRESS -> Spec(
            p(v(56, 74), -50, v(74, 92), v(72, 92), v(42, 28)),
            p(v(56, 74), -50, v(74, 92), v(72, 92), v(45, 50)),
            scenery = inclineBench,
        )
        Motion.PUSH_UP -> Spec(
            p(v(50, 76), -69, v(88, 90), v(87, 90), v(26, 92), elbowN = -1),
            p(v(52, 86), -81, v(88, 90), v(87, 90), v(26, 92), elbowN = -1),
            loadAt = LoadAt.NONE,
        )
        Motion.DIP -> Spec(
            p(v(52, 48), 0, v(42, 80), v(41, 80), v(52, 51), kneeN = 1),
            p(v(48, 62), 15, v(38, 92), v(37, 92), v(53, 51), kneeN = 1),
            scenery = listOf(Line(v(38, 52), v(66, 52), 3f), Line(v(62, 52), v(62, 96), 2.5f)), floor = false,
        )
        Motion.BENCH_DIP -> Spec(
            p(v(40, 60), -4, v(78, 92), v(76, 92), v(30, 62)),
            p(v(40, 75), -2, v(78, 92), v(76, 92), v(30, 62)),
            scenery = listOf(Rect(12f, 62f, 32f, 66f), Line(v(14, 66), v(14, 92), 2.5f), Line(v(30, 66), v(30, 92), 2.5f), Line(v(14, 62), v(14, 36), 2.5f)),
            loadAt = LoadAt.NONE,
        )
        Motion.OVERHEAD_PRESS -> Spec(
            p(v(50, 52), 0, v(52, 92), v(49, 92), v(57, 26)),
            p(v(50, 52), 0, v(52, 92), v(49, 92), v(51, -2)),
        )
        Motion.PIKE_PUSH_UP -> Spec(
            p(v(60, 50), -129, v(80, 92), v(79, 92), v(36, 92)),
            p(v(58, 48), -150, v(80, 92), v(79, 92), v(36, 92), elbowN = -1),
            loadAt = LoadAt.NONE,
        )
        Motion.HANDSTAND_PUSH_UP -> Spec(
            p(v(50, 37), 180, v(51, -3), v(49, -3), v(50, 92)),
            p(v(51, 54), 180, v(53, 14), v(51, 14), v(50, 92)),
            scenery = listOf(Line(v(60, -10), v(60, 92), 4f)), loadAt = LoadAt.NONE,
        )
        Motion.FLY -> Spec(
            p(v(50, 54), 0, v(56, 92), v(44, 92), v(80, 34), v(20, 34)),
            p(v(50, 54), 0, v(56, 92), v(44, 92), v(55, 40), v(45, 40)),
            front = true,
        )
        Motion.CABLE_FLY -> Spec(
            p(v(50, 54), 0, v(57, 92), v(43, 92), v(84, 30), v(16, 30)),
            p(v(50, 54), 0, v(57, 92), v(43, 92), v(54, 44), v(46, 44)),
            front = true, anchor = v(0, 26),
        )
        Motion.BENT_ROW -> Spec(
            p(v(40, 54), 70, v(52, 92), v(50, 92), v(64, 76)),
            p(v(40, 54), 70, v(52, 92), v(50, 92), v(52, 58)),
        )
        Motion.SEATED_ROW -> Spec(
            p(v(40, 74), 18, v(76, 80), v(75, 80), v(78, 62)),
            p(v(40, 74), -8, v(76, 80), v(75, 80), v(50, 62)),
            scenery = listOf(Rect(26f, 78f, 54f, 82f), Line(v(80, 72), v(80, 92), 4f)), anchor = v(100, 66),
        )
        Motion.INVERTED_ROW -> Spec(
            p(v(59, 84), -79, v(98, 92), v(97, 92), v(34, 50)),
            p(v(63, 73), -62, v(98, 92), v(97, 92), v(34, 50), elbowN = -1),
            scenery = listOf(Line(v(22, 50), v(46, 50), 3f), Line(v(24, 50), v(24, 92), 2.5f)), loadAt = LoadAt.NONE,
        )
        Motion.PULL_UP -> Spec(
            p(v(50, 57), 0, v(46, 95), v(45, 95), v(56, 2), kneeN = 1),
            p(v(50, 40), 0, v(45, 78), v(44, 78), v(56, 2), kneeN = 1),
            scenery = highBar(), floor = false, loadAt = LoadAt.NONE,
        )
        Motion.PULLDOWN -> Spec(
            p(v(50, 70), 0, v(58, 92), v(42, 92), v(70, 14), v(30, 14)),
            p(v(50, 70), 0, v(58, 92), v(42, 92), v(63, 42), v(37, 42)),
            front = true, anchor = v(50, -14),
            scenery = listOf(Rect(36f, 70f, 64f, 75f)),
        )
        Motion.PULLOVER -> Spec(
            p(v(50, 52), 20, v(54, 92), v(51, 92), v(82, 8)),
            p(v(50, 52), 20, v(54, 92), v(51, 92), v(62, 56)),
            anchor = v(104, -12),
        )
        Motion.LATERAL_RAISE -> Spec(
            p(v(50, 52), 0, v(55, 92), v(45, 92), v(61, 55), v(39, 55)),
            p(v(50, 52), 0, v(55, 92), v(45, 92), v(85, 30), v(15, 30)),
            front = true,
        )
        Motion.REAR_FLY -> Spec(
            p(v(40, 54), 75, v(52, 92), v(50, 92), v(64, 76)),
            p(v(40, 54), 75, v(52, 92), v(50, 92), v(56, 48)),
        )
        Motion.FACE_PULL -> Spec(
            p(v(50, 52), -6, v(54, 92), v(51, 92), v(78, 20)),
            p(v(50, 52), -6, v(54, 92), v(51, 92), v(56, 17), elbowN = -1),
            anchor = v(104, 18),
        )
        Motion.CURL -> Spec(
            p(v(50, 52), 0, v(53, 92), v(50, 92), v(52, 55)),
            p(v(50, 52), 0, v(53, 92), v(50, 92), v(57, 29)),
        )
        Motion.OVERHEAD_TRICEPS -> Spec(
            p(v(50, 52), 0, v(54, 92), v(50, 92), v(44, 24)),
            p(v(50, 52), 0, v(54, 92), v(50, 92), v(52, -2)),
        )
        Motion.PUSHDOWN -> Spec(
            p(v(50, 52), 10, v(54, 92), v(51, 92), v(62, 34)),
            p(v(50, 52), 10, v(54, 92), v(51, 92), v(57, 56)),
            anchor = v(64, -12),
        )
        Motion.SKULL_CRUSHER -> Spec(
            p(v(60, 70), -90, v(74, 92), v(72, 92), v(36, 42)),
            p(v(60, 70), -90, v(74, 92), v(72, 92), v(25, 56)),
            scenery = flatBench,
        )
        Motion.KICKBACK_TRICEPS -> Spec(
            p(v(42, 56), 65, v(54, 92), v(52, 92), v(51, 60)),
            p(v(42, 56), 65, v(54, 92), v(52, 92), v(38, 46)),
        )
        Motion.CRUNCH -> Spec(
            p(v(50, 88), -90, v(70, 92), v(68, 92), v(16, 84)),
            p(v(50, 88), -64, v(70, 92), v(68, 92), v(19, 70)),
            loadAt = LoadAt.NONE,
        )
        Motion.HANGING_RAISE -> Spec(
            p(v(50, 57), 0, v(49, 96), v(48, 96), v(56, 2)),
            p(v(50, 56), -8, v(68, 64), v(67, 64), v(56, 2), kneeN = -1),
            scenery = highBar(), floor = false, loadAt = LoadAt.NONE,
        )
        Motion.LEG_RAISE -> Spec(
            p(v(50, 88), -90, v(89, 88), v(88, 88), v(36, 92)),
            p(v(50, 88), -90, v(55, 48), v(54, 48), v(36, 92)),
            loadAt = LoadAt.NONE,
        )
        Motion.PLANK -> Spec(
            p(v(56, 80), -77, v(90, 90), v(89, 90), v(44, 90)),
            p(v(56, 79), -78, v(90, 90), v(89, 90), v(44, 90)),
            loadAt = LoadAt.NONE,
        )
        Motion.BIRD_DOG -> Spec(
            p(v(64, 69), -90, v(84, 91), v(85, 91), v(38, 92), v(39, 92), kneeN = 1, elbowN = 0, elbowF = 0),
            p(v(64, 69), -90, v(84, 91), v(103, 67), v(38, 92), v(10, 64), kneeN = 1, kneeF = 0, elbowN = 0, elbowF = 0),
            loadAt = LoadAt.NONE,
        )
        Motion.SIDE_PLANK -> Spec(
            p(v(56, 78), -72, v(90, 90), v(89, 88), v(32, 90), v(34, 46)),
            p(v(56, 74), -70, v(90, 90), v(89, 88), v(32, 90), v(34, 44)),
            loadAt = LoadAt.NONE,
        )
        Motion.DEAD_BUG -> Spec(
            p(v(50, 86), -90, v(66, 68), v(65, 68), v(26, 58), v(28, 58), kneeN = -1),
            p(v(50, 86), -90, v(66, 68), v(88, 84), v(2, 84), v(28, 58), kneeN = -1),
            loadAt = LoadAt.NONE,
        )
        Motion.AB_ROLLOUT -> Spec(
            p(v(60, 70), 60, v(42, 90), v(41, 90), v(84, 86)),
            p(v(70, 82), 84, v(42, 90), v(41, 90), v(116, 86)),
            loadAt = LoadAt.NONE, scenery = listOf(Circle(v(84, 88), 4f)),
        )
        Motion.PALLOF -> Spec(
            p(v(50, 52), 0, v(54, 92), v(46, 92), v(58, 38)),
            p(v(50, 52), 0, v(54, 92), v(46, 92), v(78, 36)),
            anchor = v(-4, 38),
        )
        Motion.CARRY -> Spec(
            p(v(50, 52), 0, v(58, 92), v(42, 92), v(51, 56)),
            p(v(52, 52), 0, v(44, 92), v(60, 92), v(53, 56)),
        )
        Motion.SHRUG -> Spec(
            p(v(50, 52), 0, v(53, 92), v(50, 92), v(51, 56)),
            p(v(50, 52), 0, v(53, 92), v(50, 92), v(51, 51), shrug = 5),
        )
        Motion.SWING -> Spec(
            p(v(40, 56), 60, v(54, 92), v(52, 92), v(50, 76)),
            p(v(50, 52), 0, v(54, 92), v(52, 92), v(78, 32)),
        )
    }
}
