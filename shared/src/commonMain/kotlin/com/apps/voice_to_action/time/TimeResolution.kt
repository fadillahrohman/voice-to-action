package com.apps.voice_to_action.time

import kotlinx.datetime.LocalTime

sealed interface TimeResolution {
    data class Resolved(val time: LocalTime) : TimeResolution
    data class Ambiguous(val hour: Int, val minute: Int) : TimeResolution
}
