package com.apps.voicetoaction.time

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WeekdayResolverTest {
    private val tuesday = LocalDate(2026, 12, 22)

    @Test fun upcomingFridayFromTuesday() =
        assertEquals(LocalDate(2026, 12, 25), WeekdayResolver.resolve("jumat", tuesday))

    @Test fun capitalizationAndPrefixAreIgnored() =
        assertEquals(LocalDate(2026, 12, 25), WeekdayResolver.resolve("hari Jumat", tuesday))

    @Test fun alternativeSpellingWithApostrophe() =
        assertEquals(LocalDate(2026, 12, 25), WeekdayResolver.resolve("jum'at", tuesday))

    @Test fun sameWeekdayAsTodayMeansNextWeek() =
        assertEquals(LocalDate(2026, 12, 29), WeekdayResolver.resolve("selasa", tuesday))

    @Test fun mondayFromTuesdayIsNextWeek() =
        assertEquals(LocalDate(2026, 12, 28), WeekdayResolver.resolve("senin", tuesday))

    @Test fun sundayWordMeansSunday() =
        assertEquals(LocalDate(2026, 12, 27), WeekdayResolver.resolve("hari minggu", tuesday))

    @Test fun ahadMeansSunday() =
        assertEquals(LocalDate(2026, 12, 27), WeekdayResolver.resolve("ahad", tuesday))

    @Test fun fridayNextWeek() =
        assertEquals(LocalDate(2027, 1, 1), WeekdayResolver.resolve("jumat depan", tuesday))

    @Test fun weekdayBeforeNextWeekPhrase() =
        assertEquals(LocalDate(2027, 1, 1), WeekdayResolver.resolve("jumat minggu depan", tuesday))

    @Test fun mondayNextWeek() =
        assertEquals(LocalDate(2026, 12, 28), WeekdayResolver.resolve("senin depan", tuesday))

    @Test fun bareNextWeekIsSevenDaysLater() =
        assertEquals(LocalDate(2026, 12, 29), WeekdayResolver.resolve("minggu depan", tuesday))

    @Test fun crossesYearBoundary() =
        assertEquals(LocalDate(2027, 1, 4), WeekdayResolver.resolve("senin", LocalDate(2026, 12, 30)))

    @Test fun mondayNextWeekFromSundayIsTomorrow() =
        assertEquals(LocalDate(2026, 12, 28), WeekdayResolver.resolve("senin depan", LocalDate(2026, 12, 27)))

    @Test fun unknownPhraseReturnsNull() =
        assertNull(WeekdayResolver.resolve("kapan-kapan", tuesday))
}
