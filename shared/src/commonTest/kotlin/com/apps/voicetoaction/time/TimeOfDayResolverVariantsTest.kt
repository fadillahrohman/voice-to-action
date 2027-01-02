package com.apps.voicetoaction.time

import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class TimeOfDayResolverVariantsTest {
    private fun resolved(hour: Int, minute: Int = 0) =
        TimeResolution.Resolved(LocalTime(hour, minute))

    @Test fun malemSpellingMeansNight() =
        assertEquals(resolved(21), TimeOfDayResolver.resolve("jam 9 malem"))

    @Test fun mlmAbbreviationMeansNight() =
        assertEquals(resolved(22), TimeOfDayResolver.resolve("jam 10 mlm"))

    @Test fun pmSuffixAddsTwelveHours() =
        assertEquals(resolved(20), TimeOfDayResolver.resolve("jam 8 pm"))

    @Test fun amSuffixKeepsMorningHour() =
        assertEquals(resolved(8), TimeOfDayResolver.resolve("jam 8 am"))

    @Test fun twelvePmIsNoon() =
        assertEquals(resolved(12), TimeOfDayResolver.resolve("jam 12 pm"))

    @Test fun twelveAmIsMidnight() =
        assertEquals(resolved(0), TimeOfDayResolver.resolve("jam 12 am"))

    @Test fun pmAttachedToMinutes() =
        assertEquals(resolved(20, 30), TimeOfDayResolver.resolve("jam 8.30pm"))

    @Test fun periodNextToTheTimeWinsOverEarlierPeriodWord() =
        assertEquals(resolved(19), TimeOfDayResolver.resolve("makan siang jam 7 malam"))

    @Test fun amInsideAnotherWordIsIgnored() =
        assertEquals(TimeResolution.Ambiguous(5, 0), TimeOfDayResolver.resolve("pamit jam 5"))

    @Test fun jamItselfIsNotTreatedAsAm() =
        assertEquals(resolved(8), TimeOfDayResolver.resolve("jam 8"))
}
