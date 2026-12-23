package com.apps.voice_to_action.time

import kotlinx.datetime.LocalTime

object TimeOfDayResolver {
    private val pattern = Regex("""jam\s+(\d{1,2})(?:[.:](\d{2}))?""")
    private val periods = listOf("subuh", "pagi", "siang", "sore", "malam")

    fun resolve(phrase: String): TimeResolution? {
        val text = phrase.lowercase()
        val match = pattern.find(text) ?: return null

        val hour = match.groupValues[1].toInt()
        val minute = match.groupValues[2].ifEmpty { "0" }.toInt()
        if (hour > 23 || minute > 59) return null

        // 24-hour format or midnight: no time indicator needed
        if (hour == 0 || hour >= 13) return resolved(hour, minute)

        val period = periods.firstOrNull { it in text }
        val hour24: Int? =
            when (period) {
                null -> {
                    if (hour in 7..12) hour else return TimeResolution.Ambiguous(hour, minute)
                }

                "subuh" -> {
                    if (hour in 1..6) hour else null
                }

                "pagi" -> {
                    if (hour in 1..11) hour else null
                }

                "siang" -> {
                    when (hour) {
                        in 10..12 -> hour
                        in 1..3 -> hour + 12
                        else -> null
                    }
                }

                "sore" -> {
                    if (hour in 1..6) hour + 12 else null
                }

                "malam" -> {
                    when (hour) {
                        12 -> 0
                        in 6..11 -> hour + 12
                        in 1..5 -> hour
                        else -> null
                    }
                }

                else -> {
                    null
                }
            }
        return hour24?.let { resolved(it, minute) }
    }

    private fun resolved(
        hour: Int,
        minute: Int,
    ) = TimeResolution.Resolved(LocalTime(hour, minute))
}
