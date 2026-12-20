package com.fitplan.app.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import com.fitplan.app.ui.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fitplan.app.ui.components.BtnStyle
import com.fitplan.app.ui.components.FPButton
import com.fitplan.app.ui.components.ProgressBar
import com.fitplan.app.ui.theme.FP
import kotlinx.coroutines.launch

/** Renders whatever dialog the current [UpdateState] calls for. */
@Composable
fun UpdateDialogs(manager: UpdateManager, state: UpdateState, onOpenSettings: () -> Unit) {
    val scope = rememberCoroutineScope()
    when (state) {
        is UpdateState.Available -> AlertDialog(
            onDismissRequest = { scope.launch { manager.postpone() } },
            containerColor = FP.Surface2,
            title = { Text("גרסה חדשה זמינה", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column {
                    Text("גרסה 1.0.${state.info.buildNumber} (מותקנת: 1.0.${manager.installedBuild})", color = FP.Volt)
                    Spacer(Modifier.height(10.dp))
                    Column(Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())) {
                        Text(state.info.notes.ifBlank { "שיפורים ותיקונים." }, style = MaterialTheme.typography.bodyMedium, color = FP.TextDim)
                    }
                }
            },
            confirmButton = {
                FPButton("עדכן עכשיו", height = 48.dp) { scope.launch { manager.download(state.info) } }
            },
            dismissButton = {
                FPButton("אחר כך", style = BtnStyle.Ghost, height = 48.dp) { scope.launch { manager.postpone() } }
            },
        )

        is UpdateState.Downloading -> AlertDialog(
            onDismissRequest = {},
            containerColor = FP.Surface2,
            title = { Text("מוריד עדכון…", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ProgressBar(state.progress, Modifier.fillMaxWidth(), height = 12.dp)
                    Text("${(state.progress * 100).toInt()}%", style = MaterialTheme.typography.titleLarge, color = FP.Volt)
                }
            },
            confirmButton = {},
        )

        is UpdateState.NeedsPermission -> AlertDialog(
            onDismissRequest = { manager.dismiss() },
            containerColor = FP.Surface2,
            title = { Text("צריך אישור להתקנה", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Text(
                    "כדי להתקין את העדכון, אנדרואיד מבקש לאשר לאפליקציה \"להתקין אפליקציות לא מוכרות\".\n\n" +
                        "1. לחץ \"פתח הגדרות\".\n2. הפעל את המתג \"אישור מהמקור הזה\".\n3. חזור לאפליקציה – ההתקנה תתחיל.",
                    color = FP.TextDim,
                )
            },
            confirmButton = { FPButton("פתח הגדרות", height = 48.dp) { onOpenSettings() } },
            dismissButton = { FPButton("ביטול", style = BtnStyle.Ghost, height = 48.dp) { manager.dismiss() } },
        )

        is UpdateState.ReadyToInstall -> AlertDialog(
            onDismissRequest = { manager.dismiss() },
            containerColor = FP.Surface2,
            title = { Text("העדכון מוכן", style = MaterialTheme.typography.headlineSmall) },
            text = { Text("לחץ \"התקן\" ואשר במסך ההתקנה של המערכת. הנתונים שלך יישמרו.", color = FP.TextDim) },
            confirmButton = { FPButton("התקן", height = 48.dp) { manager.launchInstaller(state.file) } },
            dismissButton = { FPButton("אחר כך", style = BtnStyle.Ghost, height = 48.dp) { manager.dismiss() } },
        )

        is UpdateState.Failed -> AlertDialog(
            onDismissRequest = { manager.dismiss() },
            containerColor = FP.Surface2,
            title = { Text("עדכון", style = MaterialTheme.typography.headlineSmall) },
            text = { Text(state.message, color = FP.TextDim) },
            confirmButton = { FPButton("הבנתי", height = 48.dp) { manager.dismiss() } },
        )

        UpdateState.UpToDate -> AlertDialog(
            onDismissRequest = { manager.dismiss() },
            containerColor = FP.Surface2,
            title = { Text("הכל מעודכן ✓", style = MaterialTheme.typography.headlineSmall) },
            text = { Text("יש לך את הגרסה האחרונה (1.0.${manager.installedBuild}).", color = FP.TextDim) },
            confirmButton = { FPButton("מעולה", height = 48.dp) { manager.dismiss() } },
        )

        else -> Unit
    }
}
