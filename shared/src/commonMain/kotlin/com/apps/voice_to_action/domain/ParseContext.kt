package com.apps.voice_to_action.domain

import kotlinx.datetime.LocalDateTime

data class ParseContext(
    val now: LocalDateTime,   // waktu sekarang, di-inject supaya mudah dites
    val timeZoneId: String    // mis. "Asia/Jakarta"
)
