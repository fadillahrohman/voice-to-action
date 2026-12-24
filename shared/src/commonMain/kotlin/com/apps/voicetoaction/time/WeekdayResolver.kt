package com.apps.voicetoaction.time

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus

object WeekdayResolver {
    private val weekdayPattern =
        Regex("""\b(senin|selasa|rabu|kamis|jum'?at|sabtu|minggu|ahad)\b""")

    // ISO day numbers: Monday = 1 ... Sunday = 7
    private val isoDayByName = mapOf(
        "senin" to 1, "selasa" to 2, "rabu" to 3, "kamis" to 4,
        "jumat" to 5, "sabtu" to 6, "minggu" to 7, "ahad" to 7,
    )

    fun resolve(phrase: String, today: LocalDate): LocalDate? {
        val text = phrase.lowercase()
        val nextWeek = "depan" in text

        // "minggu depan" means "next week", not "Sunday"
        val withoutNextWeekPhrase = text.replace("minggu depan", " ")
        val name = weekdayPattern.find(withoutNextWeekPhrase)?.value
            ?: return if ("minggu depan" in text) today.plus(7, DateTimeUnit.DAY) else null

        val target = isoDayByName.getValue(name.replace("'", ""))
        val todayIso = today.dayOfWeek.isoDayNumber

        val daysAhead = if (nextWeek) {
            (8 - todayIso) + (target - 1) // jump to next Monday, then offset
        } else {
            ((target - todayIso + 7) % 7).let { if (it == 0) 7 else it }
        }
        return today.plus(daysAhead, DateTimeUnit.DAY)
    }
}
