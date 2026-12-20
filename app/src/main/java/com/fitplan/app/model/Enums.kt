package com.fitplan.app.model

import kotlinx.serialization.Serializable

/** Fine-grained muscles, used for the muscle map and exercise metadata. */
@Serializable
enum class Muscle(val he: String, val group: MuscleGroup?) {
    CHEST("חזה", MuscleGroup.CHEST),
    LATS("גב רחב", MuscleGroup.BACK),
    UPPER_BACK("גב עליון וטרפזים", MuscleGroup.BACK),
    LOWER_BACK("גב תחתון", null),
    FRONT_DELTS("כתף קדמית", MuscleGroup.SHOULDERS),
    SIDE_DELTS("כתף צידית", MuscleGroup.SHOULDERS),
    REAR_DELTS("כתף אחורית", MuscleGroup.SHOULDERS),
    BICEPS("יד קדמית", MuscleGroup.BICEPS),
    TRICEPS("יד אחורית", MuscleGroup.TRICEPS),
    FOREARMS("אמות", null),
    QUADS("ארבע ראשי", MuscleGroup.QUADS),
    HAMSTRINGS("המסטרינג", MuscleGroup.HAMSTRINGS),
    GLUTES("ישבן", MuscleGroup.GLUTES),
    ADDUCTORS("מקרבים", null),
    CALVES("שוקיים", MuscleGroup.CALVES),
    ABS("בטן", MuscleGroup.CORE),
    OBLIQUES("אלכסונים", MuscleGroup.CORE),
}

/** Groups that weekly volume targets are computed for. */
@Serializable
enum class MuscleGroup(val he: String, val major: Boolean) {
    CHEST("חזה", true),
    BACK("גב", true),
    SHOULDERS("כתפיים", true),
    BICEPS("יד קדמית", true),
    TRICEPS("יד אחורית", true),
    QUADS("ארבע ראשי", true),
    HAMSTRINGS("המסטרינג", true),
    GLUTES("ישבן", true),
    CALVES("שוקיים", false),
    CORE("בטן", false),
}

/** Equipment flags. An exercise is available if one of its requirement sets is fully owned. */
@Serializable
enum class Equip(val he: String) {
    BARBELL("מוט ומשקולות"),
    RACK("מתקן סקוואט"),
    BENCH("ספסל"),
    CABLE("כבלים"),
    MACHINE("מכונות"),
    DUMBBELL("משקולות יד"),
    KETTLEBELL("קטלבל"),
    BAND("גומיות התנגדות"),
    PULLUP_BAR("מתח"),
    DIP_BARS("מקבילים"),
    LOW_BAR("מוט נמוך"),
    RINGS("טבעות"),
    DOOR_FRAME("משקוף דלת"),
    FURNITURE("כיסא / שולחן יציב"),
    WEIGHT_VEST("אפוד משקולות"),
}

@Serializable
enum class Joint(val he: String) {
    SHOULDER("כתף"),
    KNEE("ברך"),
    LOWER_BACK("גב תחתון"),
    WRIST("שורש כף היד"),
    ELBOW("מרפק"),
}

/** Movement patterns: the generator fills workout slots by pattern. */
@Serializable
enum class Pattern(val he: String, val compound: Boolean) {
    SQUAT("סקוואט", true),
    HINGE("ציר ירך", true),
    LUNGE("רגל אחת", true),
    HORIZONTAL_PUSH("דחיקה אופקית", true),
    INCLINE_PUSH("דחיקה משופעת", true),
    VERTICAL_PUSH("דחיקה מעל הראש", true),
    DIP("מקבילים", true),
    HORIZONTAL_PULL("משיכה אופקית", true),
    VERTICAL_PULL("משיכה אנכית", true),
    CHEST_FLY("פרפר", false),
    LATERAL_RAISE("הרחקת כתף", false),
    REAR_DELT("כתף אחורית", false),
    BICEPS_CURL("כפיפת מרפק", false),
    TRICEPS_EXT("פשיטת מרפק", false),
    QUAD_ISO("בידוד ארבע ראשי", false),
    HAM_CURL("כפיפת ברך", false),
    GLUTE_ISO("בידוד ישבן", false),
    CALF_RAISE("שוקיים", false),
    CORE_FLEX("בטן – כפיפה", false),
    CORE_STABILITY("בטן – ייצוב", false),
    SHRUG("טרפזים", false),
    PULLOVER("פולאובר", false),
}

@Serializable
enum class Difficulty(val he: String, val level: Int) {
    BEGINNER("מתחיל", 1),
    INTERMEDIATE("בינוני", 2),
    ADVANCED("מתקדם", 3),
}

/** How the exercise is loaded – drives progression advice. */
@Serializable
enum class LoadType { BARBELL, DUMBBELL, MACHINE, CABLE, BODYWEIGHT, KETTLEBELL, BAND }

@Serializable
enum class Experience(val he: String, val sub: String) {
    BEGINNER("מתחיל", "פחות מחצי שנה של אימונים"),
    INTERMEDIATE("בינוני", "חצי שנה עד שנתיים"),
    ADVANCED("מתקדם", "יותר משנתיים"),
}

@Serializable
enum class Goal(val he: String, val sub: String) {
    MUSCLE("מקסימום שריר", "היפרטרופיה – בניית מסת שריר"),
    MUSCLE_STRENGTH("שריר + כוח", "גם להיות חזק יותר בתרגילים המרכזיים"),
    MUSCLE_FITNESS("שריר + כושר", "מנוחות קצרות יותר וקצב גבוה"),
}

@Serializable
enum class AgeRange(val he: String) { UNDER_18("מתחת ל-18"), ADULT("18–40"), OVER_40("40+") }

@Serializable
enum class Units(val he: String, val short: String) { KG("קילוגרם", "ק\"ג"), LB("פאונד", "lb") }

/** The seven week days, Sunday first (Israeli week). Index matches java.time DayOfWeek mapping in [weekdayIndex]. */
@Serializable
enum class WeekDay(val he: String, val short: String) {
    SUN("ראשון", "א׳"), MON("שני", "ב׳"), TUE("שלישי", "ג׳"), WED("רביעי", "ד׳"),
    THU("חמישי", "ה׳"), FRI("שישי", "ו׳"), SAT("שבת", "ש׳");

    companion object {
        /** Maps java.time.DayOfWeek.value (Mon=1..Sun=7) to [WeekDay]. */
        fun fromIso(v: Int): WeekDay = entries[v % 7]
    }
}
