package com.apps.voicetoaction.domain

import kotlinx.datetime.LocalDateTime

data class ParseContext(
    val now: LocalDateTime,
    val timeZoneId: String
)
