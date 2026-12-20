package com.fitplan.app.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import com.fitplan.app.ui.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fitplan.app.anim.ExerciseAnimation
import com.fitplan.app.anim.MuscleMap
import com.fitplan.app.engine.ProgramGenerator
import com.fitplan.app.library.ExerciseLibrary
import com.fitplan.app.model.Exercise
import com.fitplan.app.model.MuscleGroup
import com.fitplan.app.model.Profile
import com.fitplan.app.ui.components.ChoiceChip
import com.fitplan.app.ui.components.FPCard
import com.fitplan.app.ui.components.InfoSection
import com.fitplan.app.ui.components.Pill
import com.fitplan.app.ui.components.TopBar
import com.fitplan.app.ui.components.equipmentText
import com.fitplan.app.ui.components.musclesText
import com.fitplan.app.ui.theme.FP

@Composable
fun LibraryScreen(profile: Profile?, onOpen: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var group by rememberSaveable { mutableStateOf<MuscleGroup?>(null) }
    var mineOnly by rememberSaveable { mutableStateOf(profile != null) }
    val available = remember(profile) { profile?.let { ProgramGenerator.available(it).map { e -> e.id }.toSet() } }
    val list = ExerciseLibrary.all.filter { e ->
        (query.isBlank() || e.he.contains(query, true) || e.en.contains(query, true)) &&
            (group == null || e.primary.any { it.group == group }) &&
            (!mineOnly || available == null || e.id in available)
    }.sortedBy { it.he }
    Column(Modifier.fillMaxSize()) {
        TopBar("ספריית תרגילים")
        OutlinedTextField(
            value = query, onValueChange = { query = it }, singleLine = true,
            placeholder = { Text("חיפוש תרגיל…") },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FP.Volt, unfocusedBorderColor = FP.Outline),
        )
        LazyRow(contentPadding = PaddingValues(16.dp, 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (available != null) item { ChoiceChip("זמין לי", mineOnly, accent = FP.Cyan) { mineOnly = !mineOnly } }
            item { ChoiceChip("הכל", group == null) { group = null } }
            items(MuscleGroup.entries) { g -> ChoiceChip(g.he, group == g) { group = if (group == g) null else g } }
        }
        Text("${list.size} תרגילים", color = FP.TextDim, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 20.dp))
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(list, key = { it.id }) { e -> ExerciseRow(e) { onOpen(e.id) } }
        }
    }
}

@Composable
fun ExerciseRow(e: Exercise, trailing: String? = null, onClick: () -> Unit) {
    FPCard(Modifier.fillMaxWidth(), padding = PaddingValues(12.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)).background(FP.Bg)) {
                ExerciseAnimation(e, Modifier.fillMaxSize(), animate = false)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(e.he, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(e.musclesText(), style = MaterialTheme.typography.bodySmall)
                Text(e.equipmentText(), style = MaterialTheme.typography.bodySmall, color = FP.TextFaint, maxLines = 1)
            }
            if (trailing != null) Text(trailing, color = FP.Volt, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun ExerciseDetailScreen(id: String, onBack: () -> Unit, extra: @Composable () -> Unit = {}) {
    val e = ExerciseLibrary[id]
    if (e == null) {
        TopBar("תרגיל לא נמצא", onBack); return
    }
    Column(Modifier.fillMaxSize()) {
        TopBar(e.he, onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FPCard(Modifier.fillMaxWidth().height(280.dp), padding = PaddingValues(8.dp)) {
                ExerciseAnimation(e, Modifier.fillMaxSize())
            }
            Text(e.en, color = FP.TextDim, style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(e.difficulty.he, FP.Cyan)
                Pill(e.pattern.he)
                if (e.unilateral) Pill("חד-צדדי", FP.Violet)
                if (e.stretch >= 2) Pill("עומס במתיחה", FP.Ember)
            }
            FPCard(Modifier.fillMaxWidth()) {
                Text("שרירים", fontWeight = FontWeight.Bold)
                Text("עיקריים: ${e.primary.joinToString(", ") { it.he }}", color = FP.Volt)
                if (e.secondary.isNotEmpty()) Text("משניים: ${e.secondary.joinToString(", ") { it.he }}", color = FP.TextDim)
                Spacer(Modifier.height(8.dp))
                MuscleMap(e.primary, e.secondary)
            }
            extra()
            FPCard(Modifier.fillMaxWidth()) {
                InfoSection("הכנה", e.setup)
                InfoSection("ביצוע", e.movement)
                InfoSection("טעויות נפוצות", e.mistakes, FP.Ember)
                InfoSection("נשימה", e.breathing, FP.Cyan)
                InfoSection("בטיחות", e.safety, FP.Pink)
            }
            FPCard(Modifier.fillMaxWidth()) {
                InfoSection("ציוד", e.equipmentText(), FP.TextDim)
                if (e.stress.isNotEmpty()) InfoSection("מעמיס על", e.stress.joinToString(", ") { it.he }, FP.TextDim)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
