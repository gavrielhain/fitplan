package com.fitplan.app.ui.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import com.fitplan.app.ui.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitplan.app.BuildConfig
import com.fitplan.app.model.Units
import com.fitplan.app.ui.AppViewModel
import com.fitplan.app.ui.components.BtnStyle
import com.fitplan.app.ui.components.ChoiceChip
import com.fitplan.app.ui.components.FPButton
import com.fitplan.app.ui.components.FPCard
import com.fitplan.app.ui.components.SectionTitle
import com.fitplan.app.ui.components.TopBar
import com.fitplan.app.ui.theme.FP
import com.fitplan.app.update.UpdateState
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun SettingsScreen(vm: AppViewModel, onEditAnswers: () -> Unit, onGuide: () -> Unit, onReset: () -> Unit) {
    val context = LocalContext.current
    val profile by vm.profile.collectAsStateWithLifecycle()
    val updateState by vm.fit.updates.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var confirmReset by remember { mutableStateOf(false) }
    var confirmImport by remember { mutableStateOf<android.net.Uri?>(null) }
    fun toast(msg: String) = Toast.makeText(context, msg, Toast.LENGTH_LONG).show()

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.exportBackup(uri) { ok -> toast(if (ok) "הגיבוי נשמר" else "שמירת הגיבוי נכשלה") }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) confirmImport = uri
    }

    Column(Modifier.fillMaxSize()) {
        TopBar("הגדרות")
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionTitle("יחידות משקל")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Units.entries.forEach { u ->
                    ChoiceChip(if (u == Units.KG) "קילוגרם (ק\"ג)" else "פאונד (lb)", profile?.units == u, Modifier.weight(1f)) { vm.setUnits(u) }
                }
            }

            SectionTitle("תוכנית")
            FPButton("ערוך תשובות לשאלון", Modifier.fillMaxWidth(), style = BtnStyle.Secondary, onClick = onEditAnswers)
            FPButton("צור תוכנית מחדש", Modifier.fillMaxWidth(), style = BtnStyle.Secondary) { vm.regenerate { toast("התוכנית נוצרה מחדש") } }
            FPButton("התחל שבוע דילואד עכשיו", Modifier.fillMaxWidth(), style = BtnStyle.Secondary) { vm.deloadNow(); toast("שבוע דילואד התחיל") }

            SectionTitle("גיבוי")
            Text("הנתונים נשמרים רק במכשיר. כדאי לגבות מדי פעם לקובץ (למשל ל-Google Drive) – כך תוכל לשחזר בטלפון חדש.",
                color = FP.TextDim, style = MaterialTheme.typography.bodySmall)
            FPButton("ייצא גיבוי לקובץ", Modifier.fillMaxWidth(), style = BtnStyle.Secondary) { exportLauncher.launch("fitplan-backup-${LocalDate.now()}.json") }
            FPButton("שחזר מגיבוי", Modifier.fillMaxWidth(), style = BtnStyle.Secondary) { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }

            SectionTitle("עדכונים")
            FPCard(Modifier.fillMaxWidth()) {
                Text("גרסה ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})", fontWeight = FontWeight.Bold)
                Text(
                    when (val s = updateState) {
                        is UpdateState.Checking -> "בודק…"
                        is UpdateState.UpToDate -> "יש לך את הגרסה האחרונה ✓"
                        is UpdateState.Failed -> s.message
                        is UpdateState.Downloading -> "מוריד… ${(s.progress * 100).toInt()}%"
                        else -> "האפליקציה בודקת עדכונים אוטומטית כל כמה שעות."
                    },
                    color = FP.TextDim, style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(8.dp))
                FPButton("בדוק עדכונים", Modifier.fillMaxWidth()) { scope.launch { vm.fit.updates.check(manual = true) } }
            }

            SectionTitle("מידע")
            FPButton("המדריך: איך בונים שריר", Modifier.fillMaxWidth(), style = BtnStyle.Secondary, onClick = onGuide)
            FPCard(Modifier.fillMaxWidth()) {
                Text("🔒 פרטיות", fontWeight = FontWeight.Bold)
                Text("אין פרסומות, אין חשבון ואין איסוף מידע. כל הנתונים נשמרים במכשיר שלך בלבד. האינטרנט משמש רק לבדיקת עדכונים ולהורדת הגדרות תוכן מהמאגר הציבורי של האפליקציה.",
                    style = MaterialTheme.typography.bodyMedium)
            }
            FPCard(Modifier.fillMaxWidth(), accent = FP.Ember, selected = true) {
                Text("⚠️ הבהרה", fontWeight = FontWeight.Bold)
                Text("האפליקציה אינה ייעוץ רפואי. אם יש לך מצב רפואי, פציעה או כאב – התייעץ עם רופא או פיזיותרפיסט. אם תרגיל כואב (כאב חד, לא מאמץ שרירי) – עצור מיד.",
                    style = MaterialTheme.typography.bodyMedium)
            }
            Text("גופן Rubik ברישיון SIL Open Font License.", color = FP.TextFaint, style = MaterialTheme.typography.bodySmall)

            SectionTitle("איפוס")
            FPButton("מחק את כל הנתונים", Modifier.fillMaxWidth(), style = BtnStyle.Danger) { confirmReset = true }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmReset) AlertDialog(
        onDismissRequest = { confirmReset = false },
        containerColor = FP.Surface2,
        title = { Text("למחוק הכול?") },
        text = { Text("כל ההיסטוריה, התוכנית והתשובות יימחקו לצמיתות. מומלץ לייצא גיבוי קודם.") },
        confirmButton = { FPButton("מחק הכול", style = BtnStyle.Danger, height = 44.dp) { confirmReset = false; vm.resetAll(onReset) } },
        dismissButton = { FPButton("ביטול", style = BtnStyle.Ghost, height = 44.dp) { confirmReset = false } },
    )
    confirmImport?.let { uri ->
        AlertDialog(
            onDismissRequest = { confirmImport = null },
            containerColor = FP.Surface2,
            title = { Text("לשחזר מהגיבוי?") },
            text = { Text("הנתונים הנוכחיים יוחלפו בנתונים מהקובץ.") },
            confirmButton = {
                FPButton("שחזר", height = 44.dp) {
                    confirmImport = null
                    vm.importBackup(uri) { ok -> toast(if (ok) "הגיבוי שוחזר" else "הקובץ אינו גיבוי תקין של FitPlan") }
                }
            },
            dismissButton = { FPButton("ביטול", style = BtnStyle.Ghost, height = 44.dp) { confirmImport = null } },
        )
    }
}
