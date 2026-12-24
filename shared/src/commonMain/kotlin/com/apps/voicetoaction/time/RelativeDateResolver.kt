package com.apps.voicetoaction.time

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

object RelativeDateResolver {
    private val pattern = Regex("""\b(hari ini|besok|lusa)\b""")

    fun resolve(phrase: String, today: LocalDate): LocalDate? =
        when (pattern.find(phrase.lowercase())?.value) {
            "hari ini" -> today
            "besok" -> today.plus(1, DateTimeUnit.DAY)
            "lusa" -> today.plus(2, DateTimeUnit.DAY)
            else -> null
        }
}
