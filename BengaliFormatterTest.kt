package com.example

import com.example.util.BengaliFormatter
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class BengaliFormatterTest {

    @Test
    fun `converts digits and formats taka in bengali`() {
        assertEquals("০১৭১২৩৪৫৬৭৮", BengaliFormatter.toBengaliDigits("01712345678"))
        assertEquals("01712345678", BengaliFormatter.normalizeDigits("০১৭১২৩৪৫৬৭৮"))
        assertEquals("৳ ১,২৫,৪৫০", BengaliFormatter.formatTaka(125450.0))
        assertEquals("৳ ৫০০.৫০", BengaliFormatter.formatTaka(500.5))
        assertEquals(750.25, BengaliFormatter.parseAmount("৭৫০.২৫")!!, 0.001)
    }

    @Test
    fun `formats bengali date and month year`() {
        val cal = Calendar.getInstance().apply {
            clear()
            set(2026, Calendar.DECEMBER, 12, 9, 30)
        }
        assertEquals("১২ ডিসেম্বর, ২০২৬", BengaliFormatter.formatBengaliDate(cal.timeInMillis))
        assertEquals("ডিসেম্বর, ২০২৬", BengaliFormatter.formatBengaliMonthYear(2026, Calendar.DECEMBER))
    }
}
