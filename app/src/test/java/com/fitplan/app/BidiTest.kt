package com.fitplan.app

import com.fitplan.app.ui.components.bidi
import org.junit.Assert.assertEquals
import org.junit.Test

class BidiTest {
    private fun iso(s: String) = "\u2066$s\u2069"

    @Test
    fun wrapsNumericExpressions() {
        assertEquals("3 × 8–12 חזרות".replace("3 × 8–12", iso("3 × 8–12")), bidi("3 × 8–12 חזרות"))
        assertEquals("פעם קודמת: ${iso("45×8")}", bidi("פעם קודמת: 45×8"))
        assertEquals(iso("4+"), bidi("4+"))
        assertEquals("(${iso("+28.5%")})", bidi("(+28.5%)"))
    }

    @Test
    fun leavesPlainNumbersAlone() {
        assertEquals("שבוע 3", bidi("שבוע 3"))
        assertEquals("מנוחה 2:30", bidi("מנוחה 2:30"))
        assertEquals("ללא מספרים", bidi("ללא מספרים"))
    }
}
