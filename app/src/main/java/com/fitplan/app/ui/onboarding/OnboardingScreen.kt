package com.fitplan.app.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import com.fitplan.app.ui.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitplan.app.model.AgeRange
import com.fitplan.app.model.Experience
import com.fitplan.app.model.Goal
import com.fitplan.app.model.Joint
import com.fitplan.app.model.Profile
import com.fitplan.app.model.Units
import com.fitplan.app.model.WeekDay
import com.fitplan.app.ui.components.ChoiceChip
import com.fitplan.app.ui.components.FPButton
import com.fitplan.app.ui.components.FPCard
import com.fitplan.app.ui.components.OptionCard
import com.fitplan.app.ui.components.ProgressBar
import com.fitplan.app.ui.components.Stepper
import com.fitplan.app.ui.theme.FP

@Composable
fun OnboardingScreen(initial: Profile?, onCancel: (() -> Unit)?, onDone: (Profile) -> Unit) {
    val state = remember { OnboardingState(initial) }
    var index by rememberSaveable { mutableIntStateOf(if (initial != null) 1 else 0) }
    val steps = state.steps
    val step = steps[index.coerceIn(0, steps.lastIndex)]

    fun back() {
        if (index > 0 && !(initial != null && index == 1)) index-- else onCancel?.invoke()
    }
    BackHandler(enabled = index > 0 || onCancel != null) { back() }

    val canContinue = when (step) {
        Step.EQUIPMENT -> state.equipmentValid
        Step.DAYS -> state.days.size in 2..6
        else -> true
    }

    Column(Modifier.fillMaxSize().background(FP.Bg).systemBarsPadding().imePadding()) {
        if (step != Step.WELCOME) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { back() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "חזרה", tint = FP.Text)
                }
                ProgressBar(index / steps.lastIndex.toFloat(), Modifier.weight(1f))
                Text("${index}/${steps.lastIndex}", color = FP.TextDim, modifier = Modifier.padding(horizontal = 12.dp), style = MaterialTheme.typography.labelMedium)
            }
        }
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                val forward = steps.indexOf(targetState) > steps.indexOf(initialState)
                (slideInHorizontally(tween(260)) { if (forward) -it / 3 else it / 3 } + fadeIn(tween(260))) togetherWith
                    (slideOutHorizontally(tween(200)) { if (forward) it / 3 else -it / 3 } + fadeOut(tween(200)))
            },
            modifier = Modifier.weight(1f),
            label = "step",
        ) { s ->
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StepContent(s, state)
                Spacer(Modifier.height(12.dp))
            }
        }
        Box(Modifier.padding(20.dp)) {
            val label = when (step) {
                Step.WELCOME -> "בוא נתחיל"
                Step.SUMMARY -> "צור את התוכנית שלי ⚡"
                else -> "המשך"
            }
            FPButton(label, Modifier.fillMaxWidth(), enabled = canContinue, height = 60.dp) {
                if (step == Step.SUMMARY) onDone(state.toProfile()) else index = (index + 1).coerceAtMost(steps.lastIndex)
            }
        }
    }
}

@Composable
private fun Header(title: String, subtitle: String? = null) {
    Column(Modifier.padding(top = 8.dp, bottom = 6.dp)) {
        Text(title, style = MaterialTheme.typography.headlineMedium)
        if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyLarge, color = FP.TextDim, modifier = Modifier.padding(top = 4.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepContent(step: Step, st: OnboardingState) {
    when (step) {
        Step.WELCOME -> Welcome()

        Step.EQUIPMENT -> {
            Header("איזה ציוד יש לך?", "אפשר לבחור יותר מאפשרות אחת")
            OptionCard("חדר כושר מלא", subtitle = "מוטות, מתקנים, ספסלים, כבלים, מכונות ומשקולות יד", icon = "🏋️", selected = st.has("gym"), multi = true) { st.toggle("gym") }
            OptionCard("משקולות יד בלבד", subtitle = "בבית או במקום אחר", icon = "💪", selected = st.has("dumbbells"), multi = true) { st.toggle("dumbbells") }
            OptionCard("משקל גוף בלבד", subtitle = "בלי ציוד, או עם מוט מתח / כיסא", icon = "🤸", selected = st.has("bodyweight"), multi = true) { st.toggle("bodyweight") }
            OptionCard("פארק כושר / קליסטניקס", subtitle = "מתח, מקבילים, מוטות נמוכים, טבעות", icon = "🌳", selected = st.has("park"), multi = true) { st.toggle("park") }
        }

        Step.DUMBBELLS -> {
            Header("פרטים על המשקולות", "כדי להתאים תרגילים ומשקלים")
            OptionCard("משקולות מתכווננות", subtitle = "אפשר לשנות משקל בקלות", icon = "🔧", selected = st.has("db_adjustable"), multi = false) {
                if (!st.has("db_adjustable")) st.toggle("db_adjustable")
            }
            OptionCard("משקולות קבועות", subtitle = "זוג אחד או כמה זוגות", icon = "⚫", selected = !st.has("db_adjustable"), multi = false) {
                if (st.has("db_adjustable")) st.toggle("db_adjustable")
            }
            Stepper(st.maxDb, { st.maxDb = it }, min = 2, max = 60, step = 1, label = "המשקל הכבד ביותר (לכל יד)", suffix = " ק\"ג")
            OptionCard("יש לי ספסל", subtitle = "שטוח או מתכוונן", icon = "🛋️", selected = st.has("db_bench"), multi = true) { st.toggle("db_bench") }
        }

        Step.BODYWEIGHT -> {
            Header("מה יש לך בבית?", "גם פריטים פשוטים פותחים הרבה תרגילים")
            OptionCard("מוט מתח", subtitle = "על המשקוף או על הקיר", icon = "➖", selected = st.has("bw_bar"), multi = true) { st.toggle("bw_bar") }
            OptionCard("משקוף דלת יציב", subtitle = "לחתירות ולתרגילי משיכה", icon = "🚪", selected = st.has("bw_door"), multi = true) { st.toggle("bw_door") }
            OptionCard("כיסא / שולחן יציב", subtitle = "לחתירות, מקבילים ובולגרי", icon = "🪑", selected = st.has("bw_furniture"), multi = true) { st.toggle("bw_furniture") }
        }

        Step.PARK -> {
            Header("מה יש בפארק?", "סמן את המתקנים הזמינים")
            OptionCard("מוט מתח", icon = "➖", selected = st.has("park_bar"), multi = true) { st.toggle("park_bar") }
            OptionCard("מקבילים", icon = "⏸️", selected = st.has("park_dips"), multi = true) { st.toggle("park_dips") }
            OptionCard("מוט נמוך", subtitle = "לחתירה הפוכה (אוסטרלי)", icon = "📏", selected = st.has("park_low"), multi = true) { st.toggle("park_low") }
            OptionCard("טבעות", icon = "⭕", selected = st.has("park_rings"), multi = true) { st.toggle("park_rings") }
            OptionCard("סולם קופים", icon = "🪜", selected = st.has("park_monkey"), multi = true) { st.toggle("park_monkey") }
            OptionCard("ספסל / משטח מוגבה", icon = "🟫", selected = st.has("park_bench"), multi = true) { st.toggle("park_bench") }
        }

        Step.EXTRAS -> {
            Header("ציוד נוסף?", "לא חובה – דלג אם אין")
            OptionCard("גומיות התנגדות", icon = "🎗️", selected = st.has("x_band"), multi = true) { st.toggle("x_band") }
            OptionCard("קטלבל", icon = "🔔", selected = st.has("x_kb"), multi = true) { st.toggle("x_kb") }
            OptionCard("מוט מתח בבית", icon = "➖", selected = st.has("x_bar"), multi = true) { st.toggle("x_bar") }
            OptionCard("טבעות", icon = "⭕", selected = st.has("x_rings"), multi = true) { st.toggle("x_rings") }
            OptionCard("אפוד משקולות", icon = "🦺", selected = st.has("x_vest"), multi = true) { st.toggle("x_vest") }
            OptionCard("מוט ומשקולות בבית", icon = "🏋️", selected = st.has("x_barbell"), multi = true) { st.toggle("x_barbell") }
            OptionCard("מתקן סקוואט וספסל בבית", icon = "🏗️", selected = st.has("x_rack"), multi = true) { st.toggle("x_rack") }
        }

        Step.DAYS -> {
            Header("כמה ימים בשבוע?", "ואילו ימים – כדי שימי המנוחה ייפלו במקום הנכון")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                for (n in 2..6) {
                    ChoiceChip("$n", st.days.size == n, Modifier.weight(1f)) { st.days = OnboardingState.suggestDays(n) }
                }
            }
            Text("הימים שנבחרו (אפשר לשנות):", style = MaterialTheme.typography.titleSmall, color = FP.TextDim, modifier = Modifier.padding(top = 8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (d in WeekDay.entries) {
                    ChoiceChip(d.he, d in st.days) {
                        st.days = if (d in st.days) st.days - d else (st.days + d).sortedBy { it.ordinal }
                    }
                }
            }
            val n = st.days.size
            FPCard(Modifier.fillMaxWidth()) {
                Text(
                    when {
                        n < 2 -> "בחר לפחות 2 ימים."
                        n > 6 -> "מקסימום 6 ימים – צריך לפחות יום מנוחה אחד."
                        n <= 3 -> "$n ימים → אימוני גוף מלא. כל שריר 2–3 פעמים בשבוע."
                        n == 4 -> "4 ימים → עליון / תחתון. כל שריר פעמיים בשבוע."
                        n == 5 -> "5 ימים → עליון/תחתון + דחיקה/משיכה/רגליים."
                        else -> "6 ימים → דחיקה / משיכה / רגליים פעמיים."
                    },
                    color = if (n in 2..6) FP.Volt else FP.Ember,
                )
                if (n in 2..6 && hasBackToBack(st.days)) Text("טיפ: התוכנית מסודרת כך ששרירים שעבדו יקבלו מנוחה גם בימים צמודים.", color = FP.TextDim, style = MaterialTheme.typography.bodySmall)
            }
        }

        Step.TIME -> {
            Header("כמה זמן לכל אימון?", "כולל חימום. התוכנית תיכנס בדיוק בזמן הזה")
            for (m in listOf(30, 45, 60, 75, 90)) {
                OptionCard(
                    "$m דקות",
                    subtitle = when (m) { 30 -> "קצר וממוקד"; 45 -> "יעיל"; 60 -> "מומלץ לרוב האנשים"; 75 -> "נפח גבוה"; else -> "למתקדמים עם זמן" },
                    icon = "⏱️", selected = st.minutes == m,
                ) { st.minutes = m }
            }
        }

        Step.EXPERIENCE -> {
            Header("מה הניסיון שלך באימוני כוח?")
            for (e in Experience.entries) {
                OptionCard(e.he, subtitle = e.sub, icon = when (e) { Experience.BEGINNER -> "🌱"; Experience.INTERMEDIATE -> "🔥"; else -> "🏆" }, selected = st.experience == e) { st.experience = e }
            }
        }

        Step.ABILITY -> {
            Header("בדיקת יכולת קצרה", "הערכה כנה – כדי להתאים את רמת התרגילים. אפשר לנחש")
            Stepper(st.pushUps, { st.pushUps = it }, min = 0, max = 100, label = "כמה שכיבות סמיכה ברצף?")
            Stepper(st.pullUps, { st.pullUps = it }, min = 0, max = 40, label = "כמה עליות מתח ברצף?")
            Stepper(st.squats, { st.squats = it }, min = 0, max = 150, step = 5, label = "כמה סקוואטים במשקל גוף ברצף?")
            Stepper(st.dips, { st.dips = it }, min = 0, max = 50, label = "כמה מקבילים ברצף?")
        }

        Step.GOAL -> {
            Header("מה המטרה העיקרית?")
            for (g in Goal.entries) {
                OptionCard(g.he, subtitle = g.sub, icon = when (g) { Goal.MUSCLE -> "💪"; Goal.MUSCLE_STRENGTH -> "🏋️"; else -> "❤️‍🔥" }, selected = st.goal == g) { st.goal = g }
            }
        }

        Step.EMPHASIS -> {
            Header("להדגיש שרירים מסוימים?", "לא חובה. שרירים מודגשים יקבלו יותר סטים")
            OptionCard("מאוזן", subtitle = "כל השרירים באופן שווה", icon = "⚖️", selected = st.emphasis.isEmpty(), multi = true) { st.emphasis = emptySet() }
            for (o in EmphasisOption.entries) {
                OptionCard(o.he, icon = o.icon, selected = o in st.emphasis, multi = true) {
                    st.emphasis = if (o in st.emphasis) st.emphasis - o else (st.emphasis + o).let { if (it.size > 3) it.drop(1).toSet() else it }
                }
            }
            Text("עד 3 קבוצות – הדגשה של הכל = אין הדגשה.", color = FP.TextDim, style = MaterialTheme.typography.bodySmall)
        }

        Step.LIMITS -> {
            Header("יש אזורים שצריך לשמור עליהם?", "התוכנית תימנע מתרגילים שמעמיסים עליהם ותבחר חלופות")
            OptionCard("אין מגבלות", icon = "✅", selected = st.limits.isEmpty(), multi = true) { st.limits = emptySet() }
            for (j in Joint.entries) {
                OptionCard(j.he, icon = when (j) { Joint.SHOULDER -> "🦴"; Joint.KNEE -> "🦵"; Joint.LOWER_BACK -> "🔙"; Joint.WRIST -> "✋"; Joint.ELBOW -> "💪" },
                    selected = j in st.limits, multi = true, accent = FP.Ember) {
                    st.limits = if (j in st.limits) st.limits - j else st.limits + j
                }
            }
            Text("אם יש כאב או פציעה – התייעץ עם רופא או פיזיותרפיסט.", color = FP.TextDim, style = MaterialTheme.typography.bodySmall)
        }

        Step.BODY -> {
            Header("קצת עליך", "גובה ומשקל – לא חובה")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (a in AgeRange.entries) ChoiceChip(a.he, st.age == a, Modifier.weight(1f)) { st.age = a }
            }
            if (st.age == AgeRange.UNDER_18) FPCard(Modifier.fillMaxWidth(), accent = FP.Cyan, selected = true) {
                Text("מתחת לגיל 18: התוכנית תתמקד בטכניקה ובהתקדמות הדרגתית, בלי בדיקות משקל מקסימלי ובלי כשל מלא.", color = FP.Text)
            }
            NumberField("גובה (ס\"מ)", st.height) { st.height = it }
            NumberField("משקל גוף (ק\"ג)", st.weight) { st.weight = it }
        }

        Step.UNITS -> {
            Header("יחידות משקל")
            for (u in Units.entries) OptionCard(u.he, subtitle = u.short, icon = if (u == Units.KG) "🇮🇱" else "🇺🇸", selected = st.units == u) { st.units = u }
        }

        Step.SUMMARY -> Summary(st)
    }
}

private fun hasBackToBack(days: List<WeekDay>): Boolean {
    val idx = days.map { it.ordinal }.sorted()
    return idx.zipWithNext().any { (a, b) -> b - a == 1 }
}

@Composable
private fun NumberField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { v -> onChange(v.filter { it.isDigit() || it == '.' || it == ',' }.take(5)) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FP.Volt, unfocusedBorderColor = FP.Outline, focusedLabelColor = FP.Volt),
        textStyle = MaterialTheme.typography.titleLarge,
    )
}

@Composable
private fun Welcome() {
    Column(Modifier.fillMaxWidth().padding(top = 32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.size(120.dp).clip(RoundedCornerShape(36.dp)).background(FP.VoltGradient), contentAlignment = Alignment.Center) {
            Text("⚡", fontSize = 60.sp)
        }
        Text("תוכנית כוח", style = MaterialTheme.typography.displayMedium, color = FP.Volt)
        Text(
            "כמה שאלות קצרות – ונבנה לך תוכנית אימונים מלאה לבניית שריר, מבוססת מחקר, עם כל התרגילים, הסטים, החזרות והמנוחות.",
            style = MaterialTheme.typography.bodyLarge, color = FP.TextDim,
        )
        FPCard(Modifier.fillMaxWidth()) {
            Text("🔒  פרטיות מלאה", fontWeight = FontWeight.Bold)
            Text("בלי פרסומות, בלי חשבון, בלי איסוף מידע. הכל נשמר רק בטלפון שלך.", color = FP.TextDim)
        }
        FPCard(Modifier.fillMaxWidth(), accent = FP.Ember, selected = true) {
            Text("⚠️  חשוב לדעת", fontWeight = FontWeight.Bold, color = FP.Ember)
            Text(
                "האפליקציה נותנת הנחיות אימון כלליות ואינה ייעוץ רפואי. אם משהו כואב – עצור. במקרה של בעיה רפואית, פציעה או ספק – התייעץ עם רופא או איש מקצוע מוסמך.",
                color = FP.Text,
            )
        }
    }
}

@Composable
private fun Summary(st: OnboardingState) {
    Header("סיכום", "בדוק שהכל נכון – אפשר לחזור ולשנות")
    val p = st.toProfile()
    val rows = listOf(
        "ציוד" to p.equipment.joinToString(", ") { it.he }.ifBlank { "משקל גוף בלבד" },
        "ימים" to "${p.days.size} – ${p.days.joinToString(", ") { it.he }}",
        "זמן" to "${p.minutes} דקות",
        "ניסיון" to p.experience.he,
        "מטרה" to p.goal.he,
        "הדגשה" to st.emphasis.joinToString(", ") { it.he }.ifBlank { "מאוזן" },
        "מגבלות" to p.limitations.joinToString(", ") { it.he }.ifBlank { "אין" },
        "גיל" to p.age.he,
        "יחידות" to p.units.he,
    )
    FPCard(Modifier.fillMaxWidth()) {
        rows.forEach { (k, v) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Text(k, color = FP.TextDim, modifier = Modifier.width(80.dp))
                Text(v, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            }
        }
    }
}
