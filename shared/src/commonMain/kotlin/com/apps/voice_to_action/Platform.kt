package com.apps.voice_to_action

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
