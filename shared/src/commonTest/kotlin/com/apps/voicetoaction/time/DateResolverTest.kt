package com.apps.voicetoaction.time

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DateResolverTest {
    private val today = LocalDate(2026, 12, 22)

    @Test fun dayLaterThisMonth() =
        assertEquals(LocalDate(2026, 12, 25), DateResolver.resolve("tanggal 25", today))

    @Test fun abbreviationTglWorks() =
        assertEquals(LocalDate(2026, 12, 25), DateResolver.resolve("tgl 25", today))

    @Test fun dayAlreadyPassedRollsToNextMonth() =
        assertEquals(LocalDate(2027, 1, 10), DateResolver.resolve("tanggal 10", today))

    @Test fun sameDayAsTodayRollsToNextMonth() =
        assertEquals(LocalDate(2027, 1, 22), DateResolver.resolve("tanggal 22", today))

    @Test fun day31SkipsShortMonths() =
        assertEquals(LocalDate(2027, 3, 31), DateResolver.resolve("tanggal 31", LocalDate(2027, 2, 10)))

    @Test fun day31OnThe31stSkipsToNextValidMonth() =
        assertEquals(LocalDate(2027, 3, 31), DateResolver.resolve("tanggal 31", LocalDate(2027, 1, 31)))

    @Test fun dayWithMonthName() =
        assertEquals(LocalDate(2026, 12, 25), DateResolver.resolve("25 desember", today))

    @Test fun dayWithMonthNameAfterTanggal() =
        assertEquals(LocalDate(2026, 12, 25), DateResolver.resolve("tanggal 25 desember", today))

    @Test fun explicitDateEqualToTodayReturnsToday() =
        assertEquals(today, DateResolver.resolve("22 desember", today))

    @Test fun explicitDatePassedThisYearRollsToNextYear() =
        assertEquals(LocalDate(2027, 1, 10), DateResolver.resolve("10 januari", today))

    @Test fun explicitDateLaterNextYear() =
        assertEquals(LocalDate(2027, 8, 17), DateResolver.resolve("17 agustus", today))

    @Test fun shortMonthNameWorks() =
        assertEquals(LocalDate(2027, 3, 5), DateResolver.resolve("5 mar", today))

    @Test fun leapDayFindsNextLeapYear() =
        assertEquals(LocalDate(2028, 2, 29), DateResolver.resolve("29 februari", today))

    @Test fun impossibleDateReturnsNull() =
        assertNull(DateResolver.resolve("31 februari", today))

    @Test fun dayZeroReturnsNull() =
        assertNull(DateResolver.resolve("tanggal 0", today))

    @Test fun day32ReturnsNull() =
        assertNull(DateResolver.resolve("tanggal 32", today))

    @Test fun unrelatedPhraseReturnsNull() =
        assertNull(DateResolver.resolve("besok pagi", today))

    @Test fun timeOnlyPhraseReturnsNull() =
        assertNull(DateResolver.resolve("jam 5 sore", today))
}
