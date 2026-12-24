package com.apps.voicetoaction.time

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

object DateResolver {
    private val months =
        mapOf(
            "januari" to 1,
            "februari" to 2,
            "maret" to 3,
            "april" to 4,
            "mei" to 5,
            "juni" to 6,
            "juli" to 7,
            "agustus" to 8,
            "september" to 9,
            "oktober" to 10,
            "november" to 11,
            "desember" to 12,
            "jan" to 1,
            "feb" to 2,
            "mar" to 3,
            "apr" to 4,
            "jun" to 6,
            "jul" to 7,
            "agu" to 8,
            "sep" to 9,
            "okt" to 10,
            "nov" to 11,
            "des" to 12,
        )

    // Longest names first so "januari" wins over "jan"
    private val monthAlternatives = months.keys.sortedByDescending { it.length }.joinToString("|")

    private val dayWithMonthPattern = Regex("""\b(\d{1,2})\s+($monthAlternatives)\b""")
    private val dayOnlyPattern = Regex("""\b(?:tanggal|tgl)\s+(\d{1,2})\b""")

    fun resolve(
        phrase: String,
        today: LocalDate,
    ): LocalDate? {
        val text = phrase.lowercase()

        dayWithMonthPattern.find(text)?.let { match ->
            val day = match.groupValues[1].toInt()
            val month = months.getValue(match.groupValues[2])
            return nextOccurrence(day, month, today)
        }

        dayOnlyPattern.find(text)?.let { match ->
            return nextDayOfMonth(match.groupValues[1].toInt(), today)
        }

        return null
    }

    // Explicit day + month: today or later, searching ahead for leap days
    private fun nextOccurrence(
        day: Int,
        month: Int,
        today: LocalDate,
    ): LocalDate? {
        if (day !in 1..31) return null
        for (year in today.year..today.year + 8) {
            val candidate = runCatching { LocalDate(year, month, day) }.getOrNull()
            if (candidate != null && candidate >= today) return candidate
        }
        return null
    }

    // Day only: strictly after today, skipping months that lack that day
    private fun nextDayOfMonth(
        day: Int,
        today: LocalDate,
    ): LocalDate? {
        if (day !in 1..31) return null
        val firstOfThisMonth = LocalDate(today.year, today.month, 1)
        for (offset in 0..13) {
            val first = firstOfThisMonth.plus(offset, DateTimeUnit.MONTH)
            val candidate = runCatching { LocalDate(first.year, first.month, day) }.getOrNull()
            if (candidate != null && candidate > today) return candidate
        }
        return null
    }
}
