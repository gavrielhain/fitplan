package com.fitplan.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitplan.app.ui.theme.FP

/** Big selectable card used throughout the questionnaire. */
@Composable
fun OptionCard(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: String? = null,
    selected: Boolean,
    accent: Color = FP.Volt,
    multi: Boolean = false,
    onClick: () -> Unit,
) {
    FPCard(modifier = modifier.fillMaxWidth(), selected = selected, accent = accent, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Box(
                    Modifier.size(52.dp).clip(RoundedCornerShape(16.dp))
                        .background(Brush.linearGradient(listOf(accent.copy(alpha = if (selected) 0.35f else 0.12f), FP.Surface3))),
                    contentAlignment = Alignment.Center,
                ) { Text(icon, fontSize = 26.sp) }
                Spacer(Modifier.width(14.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = FP.TextDim)
            }
            Spacer(Modifier.width(8.dp))
            CheckMark(selected, multi, accent)
        }
    }
}

@Composable
fun CheckMark(selected: Boolean, square: Boolean, accent: Color = FP.Volt) {
    val shape = if (square) RoundedCornerShape(7.dp) else CircleShape
    Box(
        Modifier.size(26.dp).clip(shape)
            .background(if (selected) accent else Color.Transparent)
            .border(2.dp, if (selected) accent else FP.Outline, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Text("✓", color = Color(0xFF111500), fontWeight = FontWeight.Black, fontSize = 15.sp)
    }
}

/** Large +/- number picker. */
@Composable
fun Stepper(
    value: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    min: Int = 0,
    max: Int = 100,
    step: Int = 1,
    label: String? = null,
    suffix: String = "",
) {
    FPCard(modifier.fillMaxWidth()) {
        if (label != null) Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            RoundIconButton("−", enabled = value > min) { onChange((value - step).coerceAtLeast(min)) }
            AnimatedContent(
                targetState = value,
                transitionSpec = {
                    (slideInVertically(tween(180)) { if (targetState > initialState) it else -it } + fadeIn()) togetherWith
                        (slideOutVertically(tween(180)) { if (targetState > initialState) -it else it } + fadeOut())
                },
                label = "stepper",
            ) { v ->
                Text(
                    "$v$suffix",
                    style = MaterialTheme.typography.displaySmall,
                    color = FP.Volt,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(140.dp),
                )
            }
            RoundIconButton("+", enabled = value < max) { onChange((value + step).coerceAtMost(max)) }
        }
    }
}

@Composable
fun RoundIconButton(symbol: String, enabled: Boolean = true, size: Int = 56, onClick: () -> Unit) {
    Box(
        Modifier.size(size.dp).clip(CircleShape)
            .background(if (enabled) FP.Surface3 else FP.Surface2)
            .pressable(enabled, onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol, fontSize = (size / 2).sp, color = if (enabled) FP.Text else FP.TextFaint, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun ChoiceChip(text: String, selected: Boolean, modifier: Modifier = Modifier, accent: Color = FP.Volt, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier
            .clip(shape)
            .background(if (selected) accent else FP.Surface2)
            .border(1.dp, if (selected) accent else FP.Outline, shape)
            .pressable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (selected) Color(0xFF111500) else FP.Text, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
    }
}
