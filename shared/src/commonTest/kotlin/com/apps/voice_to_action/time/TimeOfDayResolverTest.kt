package com.apps.voice_to_action.time

import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TimeOfDayResolverTest {
    private fun resolved(hour: Int, minute: Int = 0) =
        TimeResolution.Resolved(LocalTime(hour, minute))

    @Test fun afternoonFiveBecomes1700() =
        assertEquals(resolved(17), TimeOfDayResolver.resolve("jam 5 sore"))

    @Test fun morningFiveBecomes0500() =
        assertEquals(resolved(5), TimeOfDayResolver.resolve("jam 5 pagi"))

    @Test fun dawnFourBecomes0400() =
        assertEquals(resolved(4), TimeOfDayResolver.resolve("subuh jam 4"))

    @Test fun twentyFourHourFormatIsKept() =
        assertEquals(resolved(17), TimeOfDayResolver.resolve("jam 17"))

    @Test fun nightSevenBecomes1900() =
        assertEquals(resolved(19), TimeOfDayResolver.resolve("jam 7 malam"))

    @Test fun noonTwelveStays1200() =
        assertEquals(resolved(12), TimeOfDayResolver.resolve("jam 12 siang"))

    @Test fun midnightTwelveBecomes0000() =
        assertEquals(resolved(0), TimeOfDayResolver.resolve("jam 12 malam"))

    @Test fun afternoonOneBecomes1300() =
        assertEquals(resolved(13), TimeOfDayResolver.resolve("jam 1 siang"))

    @Test fun dotSeparatedMinutesAreParsed() =
        assertEquals(resolved(17, 30), TimeOfDayResolver.resolve("jam 5.30 sore"))

    @Test fun colonSeparatedMinutesAreParsed() =
        assertEquals(resolved(17, 30), TimeOfDayResolver.resolve("jam 5:30 sore"))

    @Test fun eightWithoutPeriodIsNotAmbiguous() =
        assertEquals(resolved(8), TimeOfDayResolver.resolve("jam 8"))

    @Test fun fiveWithoutPeriodIsAmbiguous() =
        assertEquals(TimeResolution.Ambiguous(5, 0), TimeOfDayResolver.resolve("jam 5"))

    @Test fun invalidHourReturnsNull() =
        assertNull(TimeOfDayResolver.resolve("jam 25"))

    @Test fun invalidMinuteReturnsNull() =
        assertNull(TimeOfDayResolver.resolve("jam 5.75 sore"))

    @Test fun missingHourReturnsNull() =
        assertNull(TimeOfDayResolver.resolve("besok pagi"))
}
