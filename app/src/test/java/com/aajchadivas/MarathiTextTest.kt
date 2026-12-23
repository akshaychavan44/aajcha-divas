package com.aajchadivas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class MarathiTextTest {
    private val date = LocalDate.of(2026, 12, 22)
    private val split = Ekadashi(LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 21), "कार्तिकी एकादशी")
    private val single = Ekadashi(LocalDate.of(2027, 1, 3), LocalDate.of(2027, 1, 3), "सफला एकादशी")
    private val day = CalendarDay(
        date, DayInfo(8, false, 12, LocalDateTime.of(2026, 12, 22, 14, 5)),
        emptyList(), null, listOf("श्री दत्त जयंती"), null, single,
    )

    private fun spoken(d: CalendarDay) = MarathiText.announcement(d, 7).joinToString(" ")

    @Test fun `ordinary day says only greeting, weekday and date`() =
        assertEquals("शुभ सकाळ! आज मंगळवार, बावीस डिसेंबर आहे.", spoken(day))

    @Test fun `festival and ekadashi today are announced`() {
        assertEquals(
            "शुभ सकाळ! आज मंगळवार, बावीस डिसेंबर आहे. आज दसरा आहे.",
            spoken(day.copy(festivals = listOf("दसरा"))),
        )
        assertTrue(
            spoken(day.copy(ekadashi = "जया एकादशी", festivals = listOf("दसरा")))
                .endsWith("आज जया एकादशी आणि दसरा आहे."),
        )
    }

    @Test fun `split ekadashi is named by tradition on each date`() {
        assertEquals("कार्तिकी एकादशी, स्मार्त", split.nameOn(split.smarta))
        assertEquals("कार्तिकी एकादशी, भागवत", split.nameOn(split.bhagwat))
        assertNull(split.nameOn(date))
    }

    @Test fun `reminders follow their settings`() {
        val both = day.copy(tomorrowEkadashi = "जया एकादशी")
        assertEquals("उद्या जया एकादशी आणि श्री दत्त जयंती आहे.", MarathiText.reminder(both, true, true))
        assertEquals("उद्या जया एकादशी आहे.", MarathiText.reminder(both, true, false))
        assertNull(MarathiText.reminder(both, false, false))
    }

    @Test fun `date outside the calendar still gives the date`() {
        val text = spoken(CalendarDay(LocalDate.of(2040, 1, 1), null, emptyList(), null, emptyList(), null, null))
        assertEquals("शुभ सकाळ! आज रविवार, एक जानेवारी आहे.", text)
    }

    @Test fun `tithi names and times`() {
        val info = day.info!!
        assertEquals("पौर्णिमा", MarathiText.tithi(info.copy(tithi = 14)))
        assertEquals("अमावास्या", MarathiText.tithi(info.copy(tithi = 29)))
        assertEquals("एकादशी", MarathiText.tithi(info.copy(tithi = 25)))
        assertEquals("कृष्ण पक्ष", MarathiText.paksha(info.copy(tithi = 15)))
        assertEquals("अधिक ज्येष्ठ", MarathiText.lunarMonth(info.copy(month = 2, adhik = true)))
        assertEquals("आज दुपारी २:०५ पर्यंत", MarathiText.tithiUntil(date, info.tithiEnd))
        assertEquals("रात्री १२:००", MarathiText.shownTime(LocalTime.MIDNIGHT))
    }

    @Test fun `announces once a day after the start time`() {
        fun should(h: Int, m: Int, last: String?, every: Boolean = false, auto: Boolean = true) =
            Prefs.shouldAnnounce(date.atTime(h, m), auto, every, 300, last)
        assertFalse(should(4, 59, null))
        assertTrue(should(5, 0, "2026-12-21"))
        assertFalse(should(9, 0, "2026-12-22"))
        assertTrue(should(9, 0, "2026-12-22", every = true))
        assertFalse(should(9, 0, null, auto = false))
    }
}
