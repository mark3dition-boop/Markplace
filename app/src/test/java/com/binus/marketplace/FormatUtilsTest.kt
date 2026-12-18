package com.binus.marketplace

import com.binus.marketplace.ui.util.FormatUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatUtilsTest {
    @Test
    fun formatsRupiahAndShortDate() {
        val formatted = FormatUtils.formatRupiah(285000)
        assertTrue(formatted.startsWith("Rp "))
        assertTrue(formatted.contains("285"))
        assertEquals("2026-12-18 11:10", FormatUtils.formatShortDate("2026-12-18T11:10:00"))
    }
}
