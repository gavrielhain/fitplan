package com.fitplan.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit

/** Numeric expressions such as "6–10", "45×8", "4+", "+2.5%" or "3 × 8–12". */
private val numericExpr = Regex("""[+−]?\d+(?:[.,]\d+)?%?(?:\s?[–×\-]\s?\d+(?:[.,]\d+)?%?)*\+?""")

/**
 * Wraps numeric expressions in Unicode LTR isolates so they read correctly inside Hebrew (RTL) text.
 * Without this, "6–10" renders as "10–6" and "45×8" as "8×45".
 */
fun bidi(s: String): String {
    if (s.none { it.isDigit() }) return s
    return numericExpr.replace(s) { m ->
        val v = m.value
        if (v.any { it == '–' || it == '×' || it == '+' || it == '−' || it == '-' }) "\u2066$v\u2069" else v
    }
}

/** Drop-in replacement for material3 Text that fixes number direction in RTL. */
@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    style: TextStyle = androidx.compose.material3.LocalTextStyle.current,
) {
    androidx.compose.material3.Text(
        bidi(text), modifier, color = color, fontSize = fontSize, fontWeight = fontWeight, textAlign = textAlign,
        maxLines = maxLines, overflow = overflow, style = style,
    )
}
