package com.apps.voicetoaction.time

import kotlinx.datetime.LocalTime

object TimeOfDayResolver {
    private val pattern = Regex("""jam\s+(\d{1,2})(?:[.:](\d{2}))?""")

    // Whole words only: a plain substring check would find "am" inside "jam" or "pamit"
    private const val PERIOD_WORDS = "subuh|pagi|siang|sore|malam|malem|mlm|am|pm"
    private val anyPeriod = Regex("""\b($PERIOD_WORDS)\b""")
    private val periodRightAfter = Regex("""^\s*($PERIOD_WORDS)\b""")
    private val periodRightBefore = Regex("""\b($PERIOD_WORDS)\s*$""")

    fun resolve(phrase: String): TimeResolution? {
        val text = phrase.lowercase()
        val match = pattern.find(text) ?: return null

        val hour = match.groupValues[1].toInt()
        val minute = match.groupValues[2].ifEmpty { "0" }.toInt()
        if (hour > 23 || minute > 59) return null

        // 24-hour format or midnight: no period keyword needed
        if (hour == 0 || hour >= 13) return resolved(hour, minute)

        val hour24: Int? = when (findPeriod(text, match)) {
            null -> if (hour in 7..12) hour else return TimeResolution.Ambiguous(hour, minute)
            "subuh" -> if (hour in 1..6) hour else null
            "pagi" -> if (hour in 1..11) hour else null
            "siang" -> when (hour) {
                in 10..12 -> hour
                in 1..3 -> hour + 12
                else -> null
            }
            "sore" -> if (hour in 1..6) hour + 12 else null
            "malam", "malem", "mlm" -> when (hour) {
                12 -> 0
                in 6..11 -> hour + 12
                in 1..5 -> hour
                else -> null
            }
            "am" -> if (hour == 12) 0 else hour
            "pm" -> if (hour == 12) 12 else hour + 12
            else -> null
        }
        return hour24?.let { resolved(it, minute) }
    }

    // The period word touching the time wins ("makan siang jam 7 malam" means 19:00),
    // then the one right before "jam" ("subuh jam 4"), then any period word in the phrase.
    private fun findPeriod(text: String, match: MatchResult): String? =
        periodRightAfter.find(text.substring(match.range.last + 1))?.groupValues?.get(1)
            ?: periodRightBefore.find(text.substring(0, match.range.first))?.groupValues?.get(1)
            ?: anyPeriod.find(text)?.groupValues?.get(1)

    private fun resolved(hour: Int, minute: Int) =
        TimeResolution.Resolved(LocalTime(hour, minute))
}
