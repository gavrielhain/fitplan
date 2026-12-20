package com.fitplan.app.ui.guide

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import com.fitplan.app.ui.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitplan.app.ui.components.FPCard
import com.fitplan.app.ui.components.TopBar
import com.fitplan.app.ui.theme.FP

private data class Topic(val icon: String, val title: String, val short: String, val body: List<String>)

private val topics = listOf(
    Topic("📊", "נפח: כמה סטים?", "10–20 סטים קשים לשריר בשבוע", listOf(
        "נפח = מספר הסטים הקשים (קרובים לכשל) לכל שריר בשבוע. זה המדד הכי חשוב לבניית שריר.",
        "למתחילים כ-10 סטים לשריר בשבוע מספיקים. מתקדמים נהנים מ-12–20.",
        "עדיף לחלק את הנפח לפחות לשני אימונים בשבוע לכל שריר – כך כל אימון איכותי יותר.",
        "יותר זה לא תמיד יותר: מעל ~20 סטים, ההתאוששות נפגעת והתועלת קטנה.",
    )),
    Topic("🔥", "מאמץ: כמה קרוב לכשל?", "1–3 חזרות לפני כשל (RIR)", listOf(
        "RIR = כמה חזרות נשארו לך במאגר בסוף הסט. RIR 2 אומר שיכולת לעשות עוד 2 חזרות בטכניקה טובה.",
        "רוב הסטים צריכים להסתיים ב-1–3 חזרות לפני כשל. זה מספיק קשה כדי לגרות את השריר, בלי להתיש.",
        "כשל מלא מתאים בעיקר לסט האחרון בתרגילי בידוד בטוחים (כמו כפיפות מרפקים), לא לסקוואט או דדליפט.",
        "בהתחלה קשה להעריך RIR – זה בסדר. תשתפר עם הזמן. אם הספקת יותר חזרות ממה שחשבת, הסט היה קל מדי.",
    )),
    Topic("📈", "התקדמות כפולה", "קודם חזרות, אחר כך משקל", listOf(
        "לכל תרגיל יש טווח חזרות, למשל 8–12.",
        "בכל אימון נסה להוסיף חזרה. כשאתה מגיע לראש הטווח (12) בכל הסטים – מעלים משקל, וחוזרים לתחתית הטווח (8).",
        "בתרגילי משקל גוף, במקום להעלות משקל עוברים לגרסה קשה יותר (למשל משכיבות בשיפוע → רגילות → רגליים מוגבהות).",
        "האפליקציה מחשבת לך את היעד הבא אוטומטית לפי האימון הקודם.",
    )),
    Topic("⏱", "מנוחה בין סטים", "2–3 דק׳ למורכבים, 1–2 לבידוד", listOf(
        "מנוחה ארוכה מספיק מאפשרת לבצע יותר חזרות בסט הבא – ולכן יותר גירוי לשריר.",
        "תרגילים מורכבים וכבדים (סקוואט, לחיצות, חתירות): 2–3 דקות.",
        "תרגילי בידוד: 1–2 דקות.",
        "הטיימר באפליקציה מתחיל לבד אחרי כל סט ומצלצל גם כשהמסך כבוי.",
    )),
    Topic("😴", "התאוששות ודילואד", "השריר גדל במנוחה", listOf(
        "השריר לא גדל באימון – הוא גדל בזמן ההתאוששות אחריו.",
        "כל 5–7 שבועות מגיע שבוע דילואד: חצי מהסטים, אותו משקל, הרבה רזרבה. זה נותן לגוף ולמפרקים להתאושש ולחזור חזקים יותר.",
        "אם הביצועים יורדים כמה אימונים ברצף, או שאתה עייף מאוד – אפשר להתחיל דילואד מוקדם יותר.",
    )),
    Topic("🛌", "שינה", "7–9 שעות בלילה", listOf(
        "שינה היא כלי ההתאוששות החזק ביותר. חוסר שינה פוגע בכוח, בתיאבון ובבניית שריר.",
        "נסה לישון 7–9 שעות, בשעות קבועות, בחדר חשוך וקריר.",
    )),
    Topic("🍗", "חלבון ותזונה", "כ-1.6–2.2 גרם לק\"ג ביום", listOf(
        "כדי לבנות שריר צריך מספיק חלבון: בערך 1.6–2.2 גרם לכל ק\"ג משקל גוף ביום.",
        "עדיף לחלק ל-3–5 ארוחות עם 20–40 גרם חלבון כל אחת.",
        "לבניית שריר מקסימלית – עודף קלורי קטן (כ-200–300 קלוריות ביום). בירידה במשקל אפשר עדיין לשמור ואף לבנות שריר אם האימונים והחלבון טובים.",
        "זה לא ייעוץ תזונתי אישי – במקרה של מצב רפואי, התייעץ עם דיאטנית.",
    )),
    Topic("🎯", "טכניקה וטווח תנועה", "טווח מלא, דגש על מתיחה", listOf(
        "בצע תנועה בטווח מלא ושליטה, במיוחד בחלק שבו השריר נמתח – מחקרים מראים שזה תורם לצמיחה.",
        "ירידה מבוקרת (2–3 שניות) עדיפה על הפלת המשקל.",
        "כאב חד או כאב במפרק אינו 'חלק מהאימון' – עצור, הקל או החלף תרגיל.",
    )),
    Topic("🔁", "עקביות", "הגורם החשוב מכולם", listOf(
        "תוכנית טובה שמבצעים באופן קבוע עדיפה על תוכנית מושלמת שמדלגים עליה.",
        "קבע ימים ושעות קבועים, והתייחס אליהם כמו לפגישה.",
        "פספסת אימון? פשוט המשך מהאימון הבא בתור – האפליקציה זוכרת איפה עצרת.",
    )),
)

@Composable
fun GuideScreen(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TopBar("המדריך", onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("העקרונות שעליהם בנויה התוכנית שלך – בקצרה ובפשטות.", color = FP.TextDim)
            topics.forEach { t ->
                var open by rememberSaveable(t.title) { mutableStateOf(false) }
                FPCard(Modifier.fillMaxWidth().animateContentSize(), selected = open, onClick = { open = !open }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(t.icon, fontSize = 28.sp)
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(t.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(t.short, color = FP.Volt, style = MaterialTheme.typography.bodyMedium)
                        }
                        Text(if (open) "▲" else "▼", color = FP.TextDim)
                    }
                    if (open) {
                        Spacer(Modifier.height(10.dp))
                        t.body.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 3.dp)) }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
