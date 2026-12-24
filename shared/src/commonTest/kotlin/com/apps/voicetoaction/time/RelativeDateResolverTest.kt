package com.apps.voicetoaction.time

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RelativeDateResolverTest {
    private val today = LocalDate(2026, 12, 22)

    @Test fun tomorrowIsNextDay() =
        assertEquals(LocalDate(2026, 12, 23), RelativeDateResolver.resolve("besok", today))

    @Test fun dayAfterTomorrowCrossesYearBoundary() =
        assertEquals(LocalDate(2027, 1, 1), RelativeDateResolver.resolve("lusa", LocalDate(2026, 12, 30)))

    @Test fun todayPhraseReturnsToday() =
        assertEquals(today, RelativeDateResolver.resolve("hari ini", today))

    @Test fun phraseInsideSentenceIsFound() =
        assertEquals(LocalDate(2026, 12, 23), RelativeDateResolver.resolve("ingetin beli galon besok jam 5", today))

    @Test fun unknownPhraseReturnsNull() =
        assertNull(RelativeDateResolver.resolve("kapan-kapan", today))
}
