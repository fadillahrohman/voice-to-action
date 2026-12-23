package com.apps.voice_to_action.domain

import kotlinx.datetime.LocalDateTime

data class ParseContext(
    val now: LocalDateTime,
    val timeZoneId: String
)
