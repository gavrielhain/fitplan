package com.fitplan.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fitplan.app.model.Equip
import com.fitplan.app.model.Exercise
import com.fitplan.app.ui.theme.FP
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TopBar(title: String, onBack: (() -> Unit)? = null, actions: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "חזרה", tint = FP.Text) }
        else androidx.compose.foundation.layout.Spacer(Modifier.padding(start = 16.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f), maxLines = 1)
        actions()
        androidx.compose.foundation.layout.Spacer(Modifier.padding(end = 12.dp))
    }
}

@Composable
fun InfoSection(title: String, body: String, color: Color = FP.Volt) {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, color = color, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
        Text(body, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
fun StatTile(value: String, label: String, modifier: Modifier = Modifier, color: Color = FP.Volt) {
    FPCard(modifier) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = color, fontWeight = FontWeight.Black)
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}

fun Exercise.equipmentText(): String =
    req.joinToString(" או ") { set -> if (set.isEmpty()) "ללא ציוד" else set.joinToString(" + ") { it.he } }

fun Exercise.musclesText(): String = primary.joinToString(", ") { it.he }

private val dateFmt = DateTimeFormatter.ofPattern("EEEE, d בMMMM", Locale.forLanguageTag("he"))
private val shortFmt = DateTimeFormatter.ofPattern("d.M", Locale.forLanguageTag("he"))
fun fmtDate(ms: Long): String = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(dateFmt)
fun fmtShort(ms: Long): String = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(shortFmt)
fun fmtDuration(ms: Long): String {
    val m = ms / 60000
    return if (m >= 60) "${m / 60}:${(m % 60).toString().padStart(2, '0')} שע׳" else "$m דק׳"
}
fun fmtRest(sec: Int): String = if (sec % 60 == 0) "${sec / 60} דק׳" else "${sec / 60}:${(sec % 60).toString().padStart(2, '0')}"

/** Plain-language list of the equipment a profile has. */
fun equipList(e: Set<Equip>) = if (e.isEmpty()) "משקל גוף בלבד" else e.joinToString(", ") { it.he }
